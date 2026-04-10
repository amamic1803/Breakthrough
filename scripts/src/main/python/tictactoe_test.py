import torch
import torch.nn as nn
import torch.optim as optim
import torch.distributions as distributions
import numpy as np
from typing import List, Tuple

# ===================================================================
# 1. YOUR BOARD GAME CLASS (REPLACE THIS WITH YOUR OWN GAME)
# ===================================================================
# This example uses Tic-Tac-Toe so you can run the code immediately.
# To use your own board game:
#   - Keep the same method names and signatures.
#   - Players must be labeled +1 and -1 (standard zero-sum convention).
#   - get_state() must return a torch.Tensor of shape (1, state_size).
#   - legal_moves() must return a list of integers 0..(action_size-1).
#   - step(action) must:
#       • Apply the move for the current player
#       • Return (winner, done) where winner is +1 / -1 (who won) or 0 (draw)
#       • Switch current_player ONLY if the game is NOT done
#       • action_size must be defined (number of possible moves)

class TicTacToe:
    def __init__(self):
        self.board = np.zeros((3, 3), dtype=int)   # 0 = empty, +1 = player 1, -1 = player 2
        self.current_player = 1
        self.action_size = 9

    def reset(self) -> torch.Tensor:
        self.board = np.zeros((3, 3), dtype=int)
        self.current_player = 1
        return self.get_state()

    def get_state(self) -> torch.Tensor:
        # Simple flattened board (you can replace with CNN input, multi-channel, etc.)
        return torch.tensor(self.board.flatten(), dtype=torch.float32).unsqueeze(0)

    def legal_moves(self) -> List[int]:
        moves = []
        for i in range(9):
            r, c = divmod(i, 3)
            if self.board[r, c] == 0:
                moves.append(i)
        return moves

    def step(self, action: int) -> Tuple[int, bool]:
        """Apply move and return (winner, done). Switch player only if not terminal."""
        r, c = divmod(action, 3)
        if self.board[r, c] != 0:
            raise ValueError("Illegal move")
        self.board[r, c] = self.current_player

        # Check winner
        winner = self._get_winner()
        done = (winner != 0) or np.all(self.board != 0)

        if not done:
            self.current_player = -self.current_player

        return winner, done

    def _get_winner(self) -> int:
        # Rows
        for i in range(3):
            if abs(self.board[i].sum()) == 3:
                return self.board[i, 0]
        # Columns
        for j in range(3):
            if abs(self.board[:, j].sum()) == 3:
                return self.board[0, j]
        # Diagonals
        if abs(self.board[0, 0] + self.board[1, 1] + self.board[2, 2]) == 3:
            return self.board[0, 0]
        if abs(self.board[0, 2] + self.board[1, 1] + self.board[2, 0]) == 3:
            return self.board[0, 2]
        return 0


# ===================================================================
# 2. SIMPLE POLICY NETWORK (MLP)
# ===================================================================
class PolicyNetwork(nn.Module):
    def __init__(self, state_size: int = 9, hidden_size: int = 512, action_size: int = 9):
        super().__init__()
        self.fc1 = nn.Linear(state_size, hidden_size)
        self.fc2 = nn.Linear(hidden_size, hidden_size)
        self.fc3 = nn.Linear(hidden_size, action_size)

    def forward(self, x: torch.Tensor) -> torch.Tensor:
        x = torch.relu(self.fc1(x))
        x = torch.relu(self.fc2(x))
        logits = self.fc3(x)
        return logits


# ===================================================================
# 3. PLAY ONE FULL GAME (EPISODE) AND COLLECT DATA
# ===================================================================
def play_episode(game: TicTacToe, model: PolicyNetwork) -> Tuple[List[torch.Tensor], List[torch.Tensor]]:
    game.reset()

    log_probs: List[torch.Tensor] = []
    move_players: List[int] = []   # which player made each move (+1 or -1)

    while True:
        state = game.get_state()                    # shape (1, state_size)
        legal = game.legal_moves()

        if not legal:
            break

        # Forward pass
        logits = model(state)                       # (1, action_size)

        # Mask illegal moves
        mask = torch.full_like(logits, float('-inf'))
        for m in legal:
            mask[0, m] = logits[0, m]
        probs = torch.softmax(mask, dim=1)

        # Sample action
        dist = distributions.Categorical(probs)
        action = dist.sample()                      # tensor of shape (1,)
        log_prob = dist.log_prob(action)            # tensor of shape (1,)

        log_probs.append(log_prob)
        move_players.append(game.current_player)    # record who is moving

        # Execute move
        winner, done = game.step(action.item())

        if done:
            break

    # Assign terminal reward to EVERY move of that player
    # +1 if that player eventually won, -1 if they lost, 0 for draw
    returns: List[torch.Tensor] = []
    for p in move_players:
        if winner == 0:
            r = torch.tensor(0.0)
        elif winner == p:
            r = torch.tensor(1.0)
        else:
            r = torch.tensor(-1.0)
        returns.append(r)

    return log_probs, returns


# ===================================================================
# 4. TRAINING LOOP (REINFORCE / Monte-Carlo Policy Gradient)
# ===================================================================
def train(model: PolicyNetwork, game: TicTacToe, num_episodes: int = 5000, lr: float = 0.001):
    optimizer = optim.Adam(model.parameters(), lr=lr)

    for ep in range(num_episodes):
        log_probs, returns = play_episode(game, model)

        if not log_probs:
            continue

        # REINFORCE loss: -log_prob * return  (averaged over the episode)
        loss = torch.tensor(0.0, requires_grad=True)
        for logp, ret in zip(log_probs, returns):
            loss = loss + (-logp * ret)          # logp and ret are both tensors

        loss = loss / len(log_probs)

        optimizer.zero_grad()
        loss.backward()
        optimizer.step()

        if ep % 500 == 0:
            print(f"Episode {ep:5d} | Loss: {loss.item():.4f}")

    print("Training finished!")


# ===================================================================
# 5. OPTIONAL: PLAY AGAINST THE TRAINED MODEL (greedy inference)
# ===================================================================
@torch.no_grad()
def get_best_move(model: PolicyNetwork, game: TicTacToe) -> int:
    state = game.get_state()
    legal = game.legal_moves()

    logits = model(state)
    mask = torch.full_like(logits, float('-inf'))
    for m in legal:
        mask[0, m] = logits[0, m]
    probs = torch.softmax(mask, dim=1)

    return torch.argmax(probs, dim=1).item()


# ===================================================================
# 6. RUN EVERYTHING
# ===================================================================
if __name__ == "__main__":
    game = TicTacToe()
    model = PolicyNetwork(state_size=9, action_size=9)

    print("Starting training (self-play with REINFORCE)...")
    train(model, game, num_episodes=5000)   # increase for stronger play

    # Quick test: let the trained model play as Player 1 against a random opponent
    def random_move(legal: List[int]) -> int:
        return np.random.choice(legal)

    wins = 0
    draws = 0
    games_to_test = 100
    for _ in range(games_to_test):
        game.reset()
        done = False
        while not done:
            if game.current_player == 1:          # model plays as +1
                move = get_best_move(model, game)
            else:
                move = random_move(game.legal_moves())
            winner, done = game.step(move)

        if winner == 1:
            wins += 1
        elif winner == 0:
            draws += 1

    print(f"\nTest results vs random opponent ({games_to_test} games):")
    print(f"  Wins:  {wins} ({wins/games_to_test*100:.1f}%)")
    print(f"  Draws: {draws} ({draws/games_to_test*100:.1f}%)")