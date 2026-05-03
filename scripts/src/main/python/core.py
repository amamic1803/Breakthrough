from enum import Enum
from typing import Generator

import numpy as np
import torch


class Player(Enum):
    WHITE = 0
    BLACK = 1


class Game:
    ROWS = 8
    COLS = 8

    # move counts for different groups of tiles, used for move encoding/decoding
    # moves don't encode turn information, therefore they are only encoded from the
    # perspective of the player whose turn it is

    # obviously, moves from the top row are not possible (since the game is won)

    # group1 are moves from non-side tiles (3 possible moves from each tile)
    __GROUP1 = (ROWS - 1) * (COLS - 2) * 3
    # group2 are moves from left side tiles (2 possible moves from each tile)
    __GROUP2 = __GROUP1 + (ROWS - 1) * 2
    # group3 are moves from right side tiles (2 possible moves from each tile)
    __GROUP3 = __GROUP2 + (ROWS - 1) * 2

    # the total number of different possible moves
    TOTAL_MOVES = __GROUP3

    def __init__(self):
        self.whitePieces = np.zeros((self.ROWS, self.COLS), dtype=int)
        self.blackPieces = np.zeros((self.ROWS, self.COLS), dtype=int)
        self.turn = Player.WHITE
        self.winner = None
        self.reset()

    def clone(self):
        new_game = Game()
        new_game.whitePieces = self.whitePieces.copy()
        new_game.blackPieces = self.blackPieces.copy()
        new_game.turn = self.turn
        new_game.winner = self.winner
        return new_game

    def reset(self):
        self.whitePieces[:2, :] = 1
        self.whitePieces[2:, :] = 0
        self.blackPieces[-2:, :] = 1
        self.blackPieces[:-2, :] = 0
        self.turn = Player.WHITE
        self.winner = None

    @property
    def state(self) -> torch.Tensor:
        """ State tensor from current player's perspective, shape (1, 2, rows, cols) """

        # state from current player's perspective (1, 2, rows, cols)
        # 2 channels: current player's pieces, opponents pieces
        state = np.zeros((2, self.ROWS, self.COLS), dtype=np.float32)
        if self.turn == Player.WHITE:
            state[0] = self.whitePieces
            state[1] = self.blackPieces
        else:
            state[0] = self.blackPieces[::-1, ::-1]
            state[1] = self.whitePieces[::-1, ::-1]
        return torch.tensor(state).unsqueeze(0)

    def move(self, move: int) -> bool:
        if self.winner is not None:
            return False

        src_row, src_col, dst_row, dst_col = self.decode_move(move)

        if self.turn == Player.WHITE:
            if (
                self.whitePieces[src_row, src_col] == 1
                and dst_row == src_row + 1 < self.ROWS
                and max(0, src_col - 1) <= dst_col <= min(src_col + 1, self.COLS - 1)
                and self.whitePieces[dst_row, dst_col] == 0
            ):
                self.whitePieces[src_row, src_col] = 0
                self.whitePieces[dst_row, dst_col] = 1
                self.blackPieces[dst_row, dst_col] = 0
                self.turn = Player.BLACK
                if self.whitePieces[-1, :].sum() > 0 or self.blackPieces.sum() == 0:
                    self.winner = Player.WHITE
            else:
                return False
        else:
            if (
                self.blackPieces[src_row, src_col] == 1
                and dst_row == src_row - 1 >= 0
                and max(0, src_col - 1) <= dst_col <= min(src_col + 1, self.COLS - 1)
                and self.blackPieces[dst_row, dst_col] == 0
            ):
                self.blackPieces[src_row, src_col] = 0
                self.blackPieces[dst_row, dst_col] = 1
                self.whitePieces[dst_row, dst_col] = 0
                self.turn = Player.WHITE
                if self.blackPieces[0, :].sum() > 0 or self.whitePieces.sum() == 0:
                    self.winner = Player.BLACK
            else:
                return False

        return True

    def legal_moves(self) -> Generator[int, None, None]:
        if self.winner is not None:
            return
        if self.turn == Player.WHITE:
            for r in range(self.ROWS):
                for c in range(self.COLS):
                    if self.whitePieces[r, c] == 1 and r + 1 < self.ROWS:
                        # Forward
                        if (
                            self.whitePieces[r + 1, c] == 0
                            and self.blackPieces[r + 1, c] == 0
                        ):
                            yield self.encode_move(r, c, r + 1, c)
                        # Diagonals
                        if c - 1 >= 0 and self.whitePieces[r + 1, c - 1] == 0:
                            yield self.encode_move(r, c, r + 1, c - 1)
                        if c + 1 < self.COLS and self.whitePieces[r + 1, c + 1] == 0:
                            yield self.encode_move(r, c, r + 1, c + 1)
        else:
            for r in range(self.ROWS):
                for c in range(self.COLS):
                    if self.blackPieces[r, c] == 1 and r - 1 >= 0:
                        # Forward
                        if (
                            self.blackPieces[r - 1, c] == 0
                            and self.whitePieces[r - 1, c] == 0
                        ):
                            yield self.encode_move(r, c, r - 1, c)
                        # Diagonals
                        if c - 1 >= 0 and self.blackPieces[r - 1, c - 1] == 0:
                            yield self.encode_move(r, c, r - 1, c - 1)
                        if c + 1 < self.COLS and self.blackPieces[r - 1, c + 1] == 0:
                            yield self.encode_move(r, c, r - 1, c + 1)

    def encode_move(self, src_row: int, src_col: int, dst_row: int, dst_col: int) -> int:
        """ Encode move from src, dst and turn information """

        # mirror coordinates from blacks perspective
        if src_row >= dst_row:
            if self.turn == Player.BLACK:
                src_row = self.ROWS - 1 - src_row
                src_col = self.COLS - 1 - src_col
                dst_row = self.ROWS - 1 - dst_row
                dst_col = self.COLS - 1 - dst_col
            else:
                raise ValueError("Invalid move direction for current player")

        direction = dst_col - src_col

        if dst_row - src_row != 1 or direction not in (-1, 0, 1):
            raise ValueError("Invalid move")

        if 0 <= src_row < self.ROWS - 1 and 1 <= src_col < self.COLS - 1:
            # group1
            id_base = (src_row * (self.COLS - 2) + src_col - 1) * 3
            id_offset = (-1, 0, 1).index(direction)
        elif 0 <= src_row < self.ROWS - 1 and src_col == 0:
            # group2
            id_base = self.__GROUP1 + src_row * 2
            id_offset = (0, 1).index(direction)
        elif 0 <= src_row < self.ROWS - 1 and src_col == self.COLS - 1:
            # group3
            id_base = self.__GROUP2 + src_row * 2
            id_offset = (-1, 0).index(direction)
        else:
            raise ValueError("Invalid move")

        return id_base + id_offset

    def decode_move(self, move: int) -> tuple[int, int, int, int]:
        """ Decode move from id and turn information into src, dst """

        if move < 0:
            raise ValueError("Move must be non-negative")

        if move < self.__GROUP1:
            ind = move // 3
            src_row = ind // (self.COLS - 2)
            src_col = ind % (self.COLS - 2) + 1
            dst_row = src_row + 1
            dst_col = src_col + move % 3 - 1
        elif move < self.__GROUP2:
            move = move - self.__GROUP1
            src_row = move // 2
            src_col = 0
            dst_row = src_row + 1
            dst_col = src_col + move % 2
        elif move < self.__GROUP3:
            move = move - self.__GROUP2
            src_row = move // 2
            src_col = self.COLS - 1
            dst_row = src_row + 1
            dst_col = src_col + move % 2 - 1
        else:
            raise ValueError(f"Invalid move id: {move}")

        # mirror if move is from blacks perspective
        if self.turn == Player.BLACK:
            src_row = self.ROWS - 1 - src_row
            src_col = self.COLS - 1 - src_col
            dst_row = self.ROWS - 1 - dst_row
            dst_col = self.COLS - 1 - dst_col

        return src_row, src_col, dst_row, dst_col
