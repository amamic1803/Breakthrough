from pathlib import Path
import sys
import torch
import torch.distributions as distributions
import torch.nn.functional as F
import torch.nn as nn
import torch.optim as optim

from ..core.game import Game, Player
from ..utils.checkpoint import save_checkpoint, load_latest_checkpoint, find_latest_checkpoint


EXPORT_PREFIX = "policy_network"
EXPORT_DIR = Path(__file__).resolve().parents[1] / "exports"


class PolicyNetwork(nn.Module):
    def __init__(self, rows: int = Game.ROWS, cols: int = Game.COLS, channels: int = 2):
        super().__init__()

        board_size = rows * cols

        self.conv1 = nn.Conv2d(channels, board_size // 2, kernel_size=3, padding=1)
        self.conv2 = nn.Conv2d(board_size // 2, board_size, kernel_size=3, padding=1)
        self.conv3 = nn.Conv2d(board_size, board_size, kernel_size=3, padding=1)

        self.fc1 = nn.Linear(board_size * board_size, board_size * board_size // 4)
        self.fc2 = nn.Linear(board_size * board_size // 4, board_size * board_size // 8)
        self.fc3 = nn.Linear(board_size * board_size // 8, Game.TOTAL_MOVES)

        self.dropout = nn.Dropout(0.15)

    def forward(self, x: torch.Tensor) -> torch.Tensor:
        x = F.relu(self.conv1(x))
        x = F.relu(self.conv2(x))
        x = F.relu(self.conv3(x))

        x = torch.flatten(x, 1)
        x = self.dropout(x)

        x = F.relu(self.fc1(x))
        x = self.dropout(x)

        x = F.relu(self.fc2(x))
        x = self.dropout(x)

        logits = self.fc3(x)

        return logits


def sample_gumbel(shape, eps=1e-20):
    uniform = torch.rand(shape)
    return -torch.log(-torch.log(uniform + eps) + eps)


def play_episode(game: Game, model: PolicyNetwork) -> tuple[list[torch.Tensor], list[torch.Tensor]]:
    game.reset()

    move_players: list[Player] = []  # which player made each move
    log_probs: list[torch.Tensor] = []

    while True:
        state = game.state  # (1, 2, rows, cols)

        # forward pass
        logits = model(state)  # (1, moves)

        # add noise
        gumbel_noise = sample_gumbel(logits.shape)
        noisy_logits = logits + gumbel_noise

        # mask illegal moves
        mask = torch.full_like(noisy_logits, float("-inf"))
        for m in game.legal_moves():
            mask[0, m] = noisy_logits[0, m]
        probabilities = torch.softmax(mask, dim=1)

        # Sample action
        dist = distributions.Categorical(probabilities)
        action = dist.sample()  # 1 element tensor
        log_prob = dist.log_prob(action)  # 1 element tensor

        log_probs.append(log_prob)
        move_players.append(game.turn)  # record who is moving

        # Execute move
        game.move(int(action.item()))
        winner = game.winner

        if winner is not None:
            break

    # Assign terminal reward to EVERY move of that player
    # +1 if that player eventually won, -1 if they lost
    returns: list[torch.Tensor] = []
    for player in move_players:
        if winner == player:
            r = torch.tensor(1.0)
        else:
            r = torch.tensor(-1.0)
        returns.append(r)

    return log_probs, returns


def train(
    game: Game,
    model: PolicyNetwork,
    episodes: int = 100000,
    learning_rate: float = 0.01,
    checkpoint_frequency: int = 5000,
) -> int:
    if learning_rate <= 0 or checkpoint_frequency <= 0:
        raise ValueError("learning_rate and checkpoint_frequency must be positive")
    if episodes < 0:
        raise ValueError("episodes must be positive or equal to 0")

    optimizer = optim.Adam(model.parameters(), lr=learning_rate)

    start_episode = load_latest_checkpoint(model, optimizer, EXPORT_PREFIX)
    end_episode = start_episode + episodes - 1  # inclusive
    if episodes == 0:
        return end_episode

    print(f"Training started (episodes {start_episode}-{end_episode}):")

    for ep in range(start_episode, end_episode + 1):
        log_probs, returns = play_episode(game, model)

        if not log_probs:
            continue

        # REINFORCE loss: -log_prob * return  (averaged over the episode)
        loss = torch.tensor(0.0, requires_grad=True)
        for logp, ret in zip(log_probs, returns):
            loss = loss + (-logp * ret)  # logp and ret are both tensors

        loss = loss / len(log_probs)

        optimizer.zero_grad()
        loss.backward()
        optimizer.step()

        print(f"    episode {ep:7d} | loss: {loss.item():.6f}")

        if (ep - start_episode + 1) % checkpoint_frequency == 0:
            save_checkpoint(model, optimizer, ep, EXPORT_PREFIX)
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
    model = PolicyNetwork()

    if sys.argv[1] == "train":
        # training
        train(game, model)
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
            output_names=["policy"],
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
