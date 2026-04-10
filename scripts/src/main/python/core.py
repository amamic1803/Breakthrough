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

    def __init__(self):
        self.whitePieces = np.zeros((self.ROWS, self.COLS), dtype=int)
        self.blackPieces = np.zeros((self.ROWS, self.COLS), dtype=int)
        self.turn = Player.WHITE
        self.winner = None
        self.reset()

    def reset(self):
        self.whitePieces[:2, :] = 1
        self.whitePieces[2:, :] = 0
        self.blackPieces[-2:, :] = 1
        self.blackPieces[:-2, :] = 0
        self.turn = Player.WHITE
        self.winner = None

    @property
    def state(self) -> torch.Tensor:
        # 3 channels: white pieces, black pieces, and turn (0 for white's turn, 1 for black's turn)
        state = np.zeros((3, self.ROWS, self.COLS), dtype=np.float32)
        state[0] = self.whitePieces
        state[1] = self.blackPieces
        state[2] = np.full((self.ROWS, self.COLS), self.turn.value, dtype=np.float32)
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
                if self.whitePieces[-1, :].sum() > 0:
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
                if self.blackPieces[0, :].sum() > 0:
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

    @classmethod
    def encode_move(cls, src_row: int, src_col: int, dst_row: int, dst_col: int) -> int:
        return (src_row * cls.COLS + src_col) * (cls.COLS * cls.ROWS) + (
            dst_row * cls.COLS + dst_col
        )

    @classmethod
    def decode_move(cls, move: int) -> tuple[int, int, int, int]:
        src, dst = divmod(move, cls.COLS * cls.ROWS)
        src_row, src_col = divmod(src, cls.COLS)
        dst_row, dst_col = divmod(dst, cls.COLS)
        return src_row, src_col, dst_row, dst_col
