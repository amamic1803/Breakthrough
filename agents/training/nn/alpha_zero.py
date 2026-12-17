import math
import numpy as np
from collections import deque
from pathlib import Path
import random
import sys
import torch
import torch.nn as nn
import torch.nn.functional as F
import torch.optim as optim
from ..core.game import Game, Player
from ..utils.checkpoint import save_checkpoint, load_latest_checkpoint, find_latest_checkpoint


EXPORT_PREFIX = "policy_value_network"
EXPORT_DIR = Path(__file__).resolve().parents[1] / "exports"


def conv_bn(in_ch, out_ch, k):
    """ Convolution followed by BatchNorm. No bias in convolution. Keeps the spatial dimensions the same using padding. """
    return nn.Sequential(
        nn.Conv2d(in_ch, out_ch, k, padding=k // 2, bias=False),
        nn.BatchNorm2d(out_ch),
    )

class ResBlock(nn.Module):
    def __init__(self, ch):
        super().__init__()
        self.conv1 = conv_bn(ch, ch, 3)
        self.conv2 = conv_bn(ch, ch, 3)

    def forward(self, x):
        y = F.relu(self.conv1(x))
        y = self.conv2(y)
        return F.relu(x + y)  # skip connection

class AlphaZeroNet(nn.Module):
    """ AlphaZero policy/value network for Breakthrough (8x8).

    Input  : (B, 4, 8, 8), 4 planes for each board (row 0 is the home row, row 7 the goal row):
             0: own pieces

             1: opponent pieces

             2: all ones

             3: row index / 7
    Policy : (B, 168) logits, index = i * 3 + direction
    Value  : (B,) in [-1, 1], expected result for the side to move.
    """

    def __init__(self, channels=128, blocks=10):
        super().__init__()

        self.stem = conv_bn(4, channels, 3)
        self.body = nn.Sequential(*[ResBlock(channels) for _ in range(blocks)])

        # policy head
        self.policy_conv = conv_bn(channels, 32, 1)
        self.policy_out = nn.Conv2d(32, 3, 1)  # keeps its bias (no BN after)

        # value head
        self.value_conv = conv_bn(channels, 4, 1)
        self.value_fc1 = nn.Linear(4 * 8 * 8, 128)
        self.value_fc2 = nn.Linear(128, 1)

    def forward(self, x):
        x = F.relu(self.stem(x))
        x = self.body(x)

        p = F.relu(self.policy_conv(x))
        p = self.policy_out(p)[:, :, :7, :]  # (B, 3, 7, 8), drop goal row
        p = p.permute(0, 2, 3, 1).reshape(-1, 168)  # (B, 168), i * 3 + dir

        v = F.relu(self.value_conv(x)).flatten(1)  # (B, 256)
        v = F.relu(self.value_fc1(v))
        v = torch.tanh(self.value_fc2(v)).squeeze(1)  # (B,)

        return p, v


def masked_log_softmax(logits, legal_mask):
    """legal_mask: (B, 168) bool, True for legal moves. Illegal -> -inf."""
    logits = logits.float().masked_fill(~legal_mask, float("-inf"))
    return F.log_softmax(logits, dim=1)

def policy_probs(logits, legal_mask):
    """Move probabilities for self-play; illegal moves get exactly 0."""
    return masked_log_softmax(logits, legal_mask).exp()

def alphazero_loss(logits, value, target_pi, target_z, legal_mask=None):
    """Cross-entropy against MCTS visit distribution + MSE against game result.

    target_pi: (B, 168) visit-count distribution, zero on illegal moves.
    target_z : (B,) game result from the side to move's view, +1 or -1.
    legal_mask is optional in training: target_pi is already 0 on illegal
    moves, so the network learns to ignore them without it.
    """
    if legal_mask is None:
        logp = F.log_softmax(logits.float(), dim=1)
    else:
        # Zero out illegal entries so 0 * -inf doesn't produce NaN.
        logp = masked_log_softmax(logits, legal_mask).masked_fill(~legal_mask, 0.0)
    policy_loss = -(target_pi * logp).sum(dim=1).mean()
    value_loss = F.mse_loss(value.float(), target_z)
    return policy_loss + value_loss, policy_loss, value_loss

def make_optimizer(model, lr=1e-3, weight_decay=1e-2):
    """AdamW with no weight decay on BatchNorm parameters and biases."""
    decay, no_decay = [], []
    for p in model.parameters():
        (decay if p.ndim > 1 else no_decay).append(p)
    return optim.AdamW(
        [
            {"params": decay, "weight_decay": weight_decay},
            {"params": no_decay, "weight_decay": 0.0},
        ],
        lr=lr,
    )

def mirror(planes, target_pi):
    """Left-right mirror augmentation: flip columns, swap the two diagonals."""
    planes = planes.flip(-1)
    target_pi = (
        target_pi.view(-1, 7, 8, 3)  # (B, row, col, dir)
        .flip(2)[..., [2, 1, 0]]
        .reshape(-1, 168)
    )
    return planes, target_pi


# if __name__ == "__main__":
#     net = BreakthroughNet()
#     n_params = sum(p.numel() for p in net.parameters())
#     print(f"parameters: {n_params:,}")  # expect 2,996,908
#
#     net.eval()
#     with torch.no_grad():
#         logits, v = net(torch.zeros(2, IN_PLANES, BOARD, BOARD))
#     print("policy:", tuple(logits.shape), "value:", tuple(v.shape))

    # Typical use:
    #   training:  net.train(); loss, lp, lv = alphazero_loss(...); loss.backward()
    #   self-play: net.eval(); with torch.no_grad(),
    #              torch.autocast("cuda", dtype=torch.bfloat16): logits, v = net(x)



class MCTSNode:
    def __init__(self, model: AlphaZeroNet, state: Game, prior = 1.0, total_value = 0.0, visits = 0):
        self.total_value: float = total_value
        self.visits: int = visits
        self.state: Game = state
        self.prior: float = prior
        self.model: AlphaZeroNet = model
        self.children: list[MCTSNode] | None = None
        self.moves: list[int] | None = None

    def mean_value(self):
        return self.total_value / self.visits

    def expand(self) -> float:
        self.moves = list(self.state.legal_moves())

        policy_logits, value = self.model.forward(self.state.state)

        policy_logits_masked = torch.full_like(policy_logits, float("-inf"))
        for move in self.moves:
            policy_logits_masked[0, move] = policy_logits[0, move]
        move_probabilities = torch.softmax(policy_logits_masked, dim=1)

        self.children = []
        for move in self.moves:
            new_state = self.state.clone()
            new_state.move(move)
            self.children.append(MCTSNode(self.model, new_state, move_probabilities[0, move].item()))

        return value[0].item()

    def is_leaf(self):
        return self.children is None

def choose_move(game: Game, model: AlphaZeroNet, iterations = 800, c = 1.5):
    root = MCTSNode(model, game)
    root.expand()

    # add dirichlet noise to root children priors (for exploration)
    dirichlet_alpha = 0.3   # ~ 10 / (average available moves per turn)
    noise_weight = 0.25
    noise = np.random.dirichlet([dirichlet_alpha] * len(root.children))
    for i, child in enumerate(root.children):
        child.prior = (1.0 - noise_weight) * child.prior + noise_weight * noise[i]

    path = []
    for i in range(iterations):
        path.clear()
        path.append(root)

        # find leaf
        last_node = path[-1]
        while not last_node.is_leaf():
            total_visit_sqrt = math.sqrt(last_node.visits)
            children_puct = [float("inf") if child.visits == 0 else -child.mean_value() + c * child.prior * total_visit_sqrt / (child.visits + 1) for child in last_node.children]
            max_puct = max(children_puct)
            max_children = [i for i in range(len(children_puct)) if children_puct[i] == max_puct]
            best_child = last_node.children[random.choice(max_children)]

            path.append(best_child)
            last_node = best_child

        # find value
        winner = last_node.state.winner
        if winner is not None:
            # terminal

            # the player who just moved is the winner, so the value for the current player is -1
            value = -1
        else:
            # non-terminal

            # expand node, get value from value head
            value = last_node.expand()

        # backpropagation
        for j in range(len(path) - 1, -1, -1):
            path[j].visits += 1
            path[j].total_value += value
            value = -value

    mcts_probs = np.zeros(Game.TOTAL_MOVES, dtype=np.float32)
    total_visits = 0
    for j, move in enumerate(root.moves):
        visits = root.children[j].visits
        mcts_probs[move] = visits
        total_visits += visits
    mcts_probs = mcts_probs / total_visits
    mcts_probs = torch.tensor(mcts_probs)

    # returns mcts move probabilities (not raw logits!)
    return mcts_probs

def play_game(game: Game, model: AlphaZeroNet) -> list[tuple[torch.Tensor, torch.Tensor, torch.Tensor]]:
    game.reset()
    trajectory = []  # (state, mcts_probs, outcome)

    while game.winner is None:
        current_state = game.state
        mcts_probs = choose_move(game, model)
        chosen_move = int(torch.multinomial(mcts_probs, 1).item())
        game.move(chosen_move)
        trajectory.append((current_state, mcts_probs, None))

    if game.winner == Player.WHITE:
        value = 1
    else:
        value = -1
    for i in range(len(trajectory)):
        trajectory[i] = (trajectory[i][0], trajectory[i][1], torch.tensor(value))
        value = -value

    return trajectory

def train(
    game: Game,
    model: AlphaZeroNet,
    episodes: int = 65_536,
    games_per_episode: int = 4,
    subepochs_per_episode: int = 128,
    learning_rate: float = 0.01,
    checkpoint_frequency: int = 8,
    batch_size: int = 256,
) -> int:
    if learning_rate <= 0 or checkpoint_frequency <= 0 or games_per_episode <= 0 or subepochs_per_episode <= 0 or batch_size <= 0:
        raise ValueError("learning_rate, checkpoint_frequency, games_per_episode, subepochs_per_episode and batch_size must be positive")
    if episodes < 0:
        raise ValueError("episodes must be positive or equal to 0")

    optimizer = optim.Adam(model.parameters(), lr=learning_rate, weight_decay=0.0001)

    start_episode = load_latest_checkpoint(model, optimizer, EXPORT_PREFIX)
    end_episode = start_episode + episodes - 1  # inclusive
    if episodes == 0:
        return end_episode

    print(f"Training started (episodes {start_episode}-{end_episode}):")

    replay_buffer = deque(maxlen=2048)  # (state, mcts_probs, outcome)
    for episode in range(start_episode, end_episode + 1):
        print(f"    episode {episode:7d}", end="")

        # self play
        model.eval()
        for i in range(games_per_episode):
            data = play_game(game, model)
            replay_buffer.extend(data)

        print(f" | replay buffer: {len(replay_buffer):5d}", end="")

        # training
        model.train()
        if len(replay_buffer) < batch_size:
            print(" | not enough data for training, skipping")
            continue

        total_loss = 0
        for subepoch in range(subepochs_per_episode):
            batch = random.sample(replay_buffer, batch_size)

            # each batch element is (state, mcts_probs, outcome)
            states, mcts_probs, outcomes = zip(*batch)

            # (1, C, W, H) -> (batch_size, C, W, H)
            states = torch.cat(states)

            # (TOTAL_MOVES) -> (batch_size, TOTAL_MOVES)
            mcts_probs = torch.stack(mcts_probs)

            # (1) -> (batch_size, 1)
            outcomes = torch.stack(outcomes).unsqueeze(1).float()

            # zeroing gradients before backward pass
            optimizer.zero_grad()

            # forward pass
            policy_logits, values = model(states)

            # loss calculation
            value_loss = F.mse_loss(values, outcomes)
            policy_loss = F.cross_entropy(policy_logits, mcts_probs)
            loss = value_loss + policy_loss

            # training step
            loss.backward()
            optimizer.step()

            total_loss += loss.item()

        # print training progress
        average_loss = total_loss / subepochs_per_episode
        print(f" | avg loss: {average_loss:.6f}")

        # save checkpoint maybe
        if (episode - start_episode + 1) % checkpoint_frequency == 0:
            save_checkpoint(model, optimizer, episode, EXPORT_PREFIX)
            print("    checkpoint saved")

    # always save progress at end if not already saved
    latest_checkpoint = find_latest_checkpoint(EXPORT_PREFIX)
    if latest_checkpoint is None or latest_checkpoint < end_episode:
        save_checkpoint(model, optimizer, end_episode, EXPORT_PREFIX)
        print("    checkpoint saved")

    print("Training finished!")

    return end_episode


def main():
    # setup
    game = Game()
    model = AlphaZeroNet()

    if sys.argv[1] == "train":
        # training
        train(game, model, learning_rate=0.01)
    elif sys.argv[1] == "export":
        # loading checkpoint
        last_episode = train(game, model, episodes=0)
        # exporting
        model.eval()
        example_inputs = (game.state,)
        onnx_program = torch.onnx.export(
            model,
            example_inputs,
            dynamo=True,
            input_names=["board"],
            output_names=["policy", "value"],
        )
        if onnx_program is not None:
            EXPORT_DIR.mkdir(parents=True, exist_ok=True)
            path = EXPORT_DIR / f"{EXPORT_PREFIX}_{last_episode:07d}.onnx"
            onnx_program.save(path)
            print("Model exported to ONNX")
        else:
            raise ValueError("ONNX export failed")
    else:
        raise ValueError("First argument must be 'train' or 'export'")


if __name__ == "__main__":
    main()
