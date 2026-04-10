import numpy as np
import torch
import torch.distributions as distributions
import torch.nn as nn
import torch.optim as optim

from core import Game, Player
from checkpoint import save_checkpoint, load_latest_checkpoint, find_latest_checkpoint


CHECKPOINT_PREFIX = "policy_network"


class PolicyNetwork(nn.Module):
    def __init__(self, rows: int = 8, cols: int = 8, channels: int = 3):
        super().__init__()
        board = rows * cols
        moves = board * board  # from any square to any square
        self.conv = nn.Sequential(
            nn.Conv2d(channels, board, kernel_size=3, padding=1),
            nn.ReLU(),
            nn.Conv2d(board, board * 2, kernel_size=3, padding=1),
            nn.ReLU(),
            nn.Conv2d(board * 2, board * 2, kernel_size=3, padding=1),
            nn.ReLU(),
        )
        self.fc = nn.Sequential(
            nn.Flatten(),
            nn.Linear(board * 2 * board, moves * 2),
            nn.ReLU(),
            nn.Linear(moves * 2, moves),
        )

    def forward(self, x: torch.Tensor) -> torch.Tensor:
        x = self.conv(x)
        logits = self.fc(x)
        return logits


def play_episode(game: Game, model: PolicyNetwork) -> tuple[list[torch.Tensor], list[torch.Tensor]]:
    game.reset()

    move_players: list[Player] = []  # which player made each move
    log_probs: list[torch.Tensor] = []

    while True:
        state = game.state  # (1, 3, rows, cols)

        # forward pass
        logits = model(state)  # (1, moves)

        # mask illegal moves
        mask = torch.full_like(logits, float("-inf"))
        for m in game.legal_moves():
            mask[0, m] = logits[0, m]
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
    episodes: int = 5000,
    learning_rate: float = 0.001,
    checkpoint_frequency: int = 1000,
):
    if episodes <= 0 or learning_rate <= 0 or checkpoint_frequency <= 0:
        return

    optimizer = optim.Adam(model.parameters(), lr=learning_rate)

    start_episode = load_latest_checkpoint(model, optimizer, CHECKPOINT_PREFIX)
    end_episode = start_episode + episodes - 1  # inclusive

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
            save_checkpoint(model, optimizer, ep, CHECKPOINT_PREFIX)
            print("    checkpoint saved")

    # always save progress at end if not already saved
    latest_checkpoint = find_latest_checkpoint(CHECKPOINT_PREFIX)
    if latest_checkpoint is None or latest_checkpoint < end_episode:
        save_checkpoint(model, optimizer, end_episode, CHECKPOINT_PREFIX)
        print("    checkpoint saved")

    print("Training finished!")


@torch.no_grad()
def get_best_move(model: PolicyNetwork, game: Game) -> int:
    state = game.state  # (1, 3, rows, cols)
    legal = game.legal_moves()

    logits = model(state)
    mask = torch.full_like(logits, float("-inf"))
    for m in legal:
        mask[0, m] = logits[0, m]
    probs = torch.softmax(mask, dim=1)

    return int(torch.argmax(probs, dim=1).item())


if __name__ == "__main__":
    game = Game()
    model = PolicyNetwork()

    train(game, model, episodes=20, checkpoint_frequency=3)


    def random_move(legal: list[int]) -> int:
        return np.random.choice(legal)

    # wins = 0
    # draws = 0
    # games_to_test = 100
    # for _ in range(games_to_test):
    #     game.reset()
    #     done = False
    #     while not done:
    #         if game.turn == Player.WHITE:
    #             move = get_best_move(model, game)
    #         else:
    #             move = random_move(game.legal_moves())
    #         winner, done = game.step(move)
    #         if winner == 1:
    #             wins += 1
    #         elif winner == 0:
    #             draws += 1
    # print(f"\nTest results vs random opponent ({games_to_test} games):")
    # print(f"  Wins:  {wins} ({wins / games_to_test * 100:.1f}%)")
    # print(f"  Draws: {draws} ({draws / games_to_test * 100:.1f}%)")
