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


EXPORT_PREFIX = "value_network"
EXPORT_DIR = Path(__file__).resolve().parent / "exports"


class ValueNetwork(nn.Module):
    def __init__(self, rows: int = Game.ROWS, cols: int = Game.COLS, channels: int = 2):
        super().__init__()

        board_size = rows * cols

        self.conv1 = nn.Conv2d(channels, board_size // 2, kernel_size=3, padding=1)
        self.conv2 = nn.Conv2d(board_size // 2, board_size, kernel_size=3, padding=1)
        self.conv3 = nn.Conv2d(board_size, board_size, kernel_size=3, padding=1)

        self.fc1 = nn.Linear(board_size * board_size, board_size * board_size // 4)
        self.fc2 = nn.Linear(board_size * board_size // 4, board_size * board_size // 8)
        self.fc3 = nn.Linear(board_size * board_size // 8, 1)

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

        x = F.relu(self.fc3(x))

        x = F.tanh(x)

        return x


@torch.no_grad()
def minimax(game: Game, depth: int, maximizing_player: Player, value_net: ValueNetwork, alpha: float = -float("inf"), beta: float = float("inf")) -> float:
    if game.winner is not None:
        return 1 if game.winner == maximizing_player else -1

    if depth == 0:
        val = value_net(game.state).item()
        if maximizing_player == game.turn:
            return val
        else:
            return -val

    if game.turn == maximizing_player:
        max_val = alpha
        for move in game.legal_moves():
            new_game = game.clone()
            new_game.move(move)
            val = minimax(new_game, depth - 1, maximizing_player, value_net, max_val, beta)
            max_val = max(max_val, val)
            if beta <= max_val:
                return beta
        return max_val
    else:
        min_val = beta
        for move in game.legal_moves():
            new_game = game.clone()
            new_game.move(move)
            val = minimax(new_game, depth - 1, maximizing_player, value_net, alpha, min_val)
            min_val = min(min_val, val)
            if min_val <= alpha:
                return alpha
        return min_val

def choose_move(game: Game, model: ValueNetwork, epsilon = 0.035) -> int:
    best_move = None
    best_value = -float("inf")

    moves = list(game.legal_moves())

    # epsilon greedy exploration
    if random.random() < epsilon:
        random_move = random.choice(moves)
        return random_move

    for move in moves:
        new_game = game.clone()
        new_game.move(move)
        value = minimax(new_game, depth=1, maximizing_player=game.turn, value_net=model)
        if value >= best_value:
            best_value = value
            best_move = move

    return best_move

@torch.no_grad()
def play_game_td0(game: Game, value_net: ValueNetwork, target_net: ValueNetwork, gamma = 0.975):
    game.reset()
    trajectory = []  # (state, reward)

    while game.winner is None:
        current_state = game.state
        chosen_move = choose_move(game, value_net)
        game.move(chosen_move)

        if game.winner == Player.WHITE:
            reward = 1
        elif game.winner == Player.BLACK:
            reward = -1
        else:
            reward = 0

        trajectory.append((current_state, reward))
        print(",", end="")

    data = []
    for i, (state, reward) in enumerate(trajectory):
        if i < len(trajectory) - 1:
            target = reward + gamma * target_net(trajectory[i + 1][0])  # todo fix flipping
        else:
            target = torch.tensor(reward, dtype=torch.float32)
        data.append((state, target))

    return data


def train(
    game: Game,
    value_net: ValueNetwork,
    episodes: int = 100000,
    games_per_episode: int = 3,
    subepochs_per_episode: int = 50,
    learning_rate: float = 0.001,
    checkpoint_frequency: int = 50,
    batch_size: int = 10,
) -> int:
    if learning_rate <= 0 or checkpoint_frequency <= 0 or games_per_episode <= 0 or subepochs_per_episode <= 0 or batch_size <= 0:
        raise ValueError("learning_rate, checkpoint_frequency, games_per_episode, subepochs_per_episode and batch_size must be positive")
    if episodes < 0:
        raise ValueError("episodes must be positive or equal to 0")

    optimizer = optim.Adam(value_net.parameters(), lr=learning_rate)

    start_episode = load_latest_checkpoint(value_net, optimizer, EXPORT_PREFIX)
    end_episode = start_episode + episodes - 1  # inclusive
    if episodes == 0:
        return end_episode

    # moves are evaluated against older copy of value network (for better training stability)
    target_net = ValueNetwork()
    target_net.load_state_dict(value_net.state_dict())

    replay_buffer = deque(maxlen=100_000)

    loss_function = nn.MSELoss()

    print(f"Training started (episodes {start_episode}-{end_episode}):")

    for episode in range(start_episode, end_episode + 1):
        print(f"    episode {episode:7d}", end="")

        # self play
        for i in range(games_per_episode):
            data = play_game_td0(game, value_net, target_net)
            replay_buffer.extend(data)
            print(".", end="")

        print(f" | replay buffer: {len(replay_buffer):5d}", end="")

        # training
        if len(replay_buffer) < batch_size:
            continue
        total_loss = 0
        for subepoch in range(subepochs_per_episode):
            batch = random.sample(replay_buffer, batch_size)
            states, targets = zip(*batch)
            print(states)  # todo fix targets
            print(targets)
            states = torch.cat(states)
            targets = torch.cat(targets)

            optimizer.zero_grad()

            outputs = value_net(states)
            loss = loss_function(outputs, targets)
            loss.backward()

            optimizer.step()

            total_loss += loss.item()

        # print training progress
        average_loss = total_loss / subepochs_per_episode
        print(f" | avg loss: {average_loss:.6f}")

        # save checkpoint maybe
        if (episode - start_episode + 1) % checkpoint_frequency == 0:
            save_checkpoint(value_net, optimizer, episode, EXPORT_PREFIX)
            print("    checkpoint saved")

        # update target_net every 4 episodes
        if (episode - start_episode) % 4 == 3:
            target_net.load_state_dict(value_net.state_dict())

    # always save progress at end if not already saved
    latest_checkpoint = find_latest_checkpoint(EXPORT_PREFIX)
    if latest_checkpoint is None or latest_checkpoint < end_episode:
        save_checkpoint(value_net, optimizer, end_episode, EXPORT_PREFIX)
        print("    checkpoint saved")

    print("Training finished!")

    return end_episode


def main():
    # setup
    game = Game()
    model = ValueNetwork()

    if sys.argv[1] == "train":
        # training
        train(game, model, episodes=100000, checkpoint_frequency=500)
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
            output_names=["value"],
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
