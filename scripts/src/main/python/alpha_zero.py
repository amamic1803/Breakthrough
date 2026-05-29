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

from core import Game, Player
from checkpoint import save_checkpoint, load_latest_checkpoint, find_latest_checkpoint


EXPORT_PREFIX = "policy_value_network"
EXPORT_DIR = Path(__file__).resolve().parent / "exports"


class PolicyValueNetwork(nn.Module):
    def __init__(self, rows: int = Game.ROWS, cols: int = Game.COLS, channels: int = 2):
        super().__init__()

        board_size = rows * cols

        self.conv1 = nn.Conv2d(channels, board_size // 2, kernel_size=3, padding=1)
        self.conv2 = nn.Conv2d(board_size // 2, board_size, kernel_size=3, padding=1)
        self.conv3 = nn.Conv2d(board_size, board_size, kernel_size=3, padding=1)

        # shared fully-connected layers
        self.fc_shared1 = nn.Linear(board_size * board_size, board_size * board_size // 4)
        self.fc_shared2 = nn.Linear(board_size * board_size // 4, board_size * board_size // 8)

        # policy head: outputs logits for each move
        self.policy_head = nn.Linear(board_size * board_size // 8, Game.TOTAL_MOVES)

        # value head: outputs single scalar value in [-1, 1]
        self.value_head = nn.Linear(board_size * board_size // 8, 1)

        # dropout while training to prevent overfitting; disabled during evaluation
        self.dropout = nn.Dropout(0.15)

    def forward(self, x: torch.Tensor) -> tuple[torch.Tensor, torch.Tensor]:
        x = F.relu(self.conv1(x))
        x = F.relu(self.conv2(x))
        x = F.relu(self.conv3(x))

        x = torch.flatten(x, 1)
        x = self.dropout(x)

        x = F.relu(self.fc_shared1(x))
        x = self.dropout(x)

        x = F.relu(self.fc_shared2(x))
        x = self.dropout(x)

        # raw logits (not probabilities -> need softmax)
        policy_logits = self.policy_head(x)

        value = self.value_head(x)
        value = torch.tanh(value)

        return policy_logits, value


class MCTSNode:
    @torch.no_grad()
    def __init__(self, model: PolicyValueNetwork, state: Game, prior = 1.0, total_value = 0.0, visits = 0):
        self.total_value = total_value
        self.visits = visits
        self.state = state
        self.prior = prior
        self.model = model
        self.children = None
        self.moves = None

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


@torch.no_grad()
def choose_move(game: Game, model: PolicyValueNetwork, iterations = 800, c = math.sqrt(2)):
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
            children_visit_sum_sqrt = math.sqrt(sum(map(lambda x: x.visits, last_node.children)))
            children_puct = [float("inf") if child.visits == 0 else -child.mean_value() + c * child.prior * children_visit_sum_sqrt / (child.visits + 1) for child in last_node.children]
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


@torch.no_grad()
def play_game(game: Game, model: PolicyValueNetwork) -> list[tuple[torch.Tensor, torch.Tensor, torch.Tensor]]:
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
    model: PolicyValueNetwork,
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
    model = PolicyValueNetwork()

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
