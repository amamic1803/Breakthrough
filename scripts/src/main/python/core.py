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

    # group1 are moves from non-edge tiles (6 possible moves from each tile)
    __GROUP1 = (ROWS - 2) * (COLS - 2) * 6
    # group2 are moves from left edge tiles without corners (4 possible moves from each tile)
    __GROUP2 = __GROUP1 + (ROWS - 2) * 4
    # group3 are moves from right edge tiles without corners (4 possible moves from each tile)
    __GROUP3 = __GROUP2 + (ROWS - 2) * 4
    # group4 are moves from bottom edge tiles without corners (3 possible moves from each tile)
    __GROUP4 = __GROUP3 + (COLS - 2) * 3
    # group5 are moves from top edge tiles without corners (3 possible moves from each tile)
    __GROUP5 = __GROUP4 + (COLS - 2) * 3
    # group6 are moves from the bottom-left corner tile (2 possible moves)
    __GROUP6 = __GROUP5 + 2
    # group7 are moves from the bottom-right corner tile (2 possible moves)
    __GROUP7 = __GROUP6 + 2
    # group8 are moves from the top-left corner tile (2 possible moves)
    __GROUP8 = __GROUP7 + 2
    # group9 are moves from the top-right corner tile (2 possible moves)
    __GROUP9 = __GROUP8 + 2

    # the total number of different possible moves
    TOTAL_MOVES = __GROUP9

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
        diff = (dst_row - src_row, dst_col - src_col)

        if 1 <= src_row < cls.ROWS - 1 and 1 <= src_col < cls.COLS - 1:
            # group1
            id_base = ((src_row - 1) * (cls.COLS - 2) + src_col - 1) * 6
            id_offset = (
                (1, -1),
                (1, 0),
                (1, 1),
                (-1, -1),
                (-1, 0),
                (-1, 1)
            ).index(diff)
        elif 1 <= src_row < cls.ROWS - 1 and src_col == 0:
            # group2
            id_base = cls.__GROUP1 + (src_row - 1) * 4
            id_offset = (
                (1, 0),
                (1, 1),
                (-1, 0),
                (-1, 1)
            ).index(diff)
        elif 1 <= src_row < cls.ROWS - 1 and src_col == cls.COLS - 1:
            # group3
            id_base = cls.__GROUP2 + (src_row - 1) * 4
            id_offset = (
                (1, -1),
                (1, 0),
                (-1, -1),
                (-1, 0),
            ).index(diff)
        elif src_row == 0 and 1 <= src_col < cls.COLS - 1:
            # group4
            id_base = cls.__GROUP3 + (src_col - 1) * 3
            id_offset = (
                (1, -1),
                (1, 0),
                (1, 1),
            ).index(diff)
        elif src_row == cls.ROWS - 1 and 1 <= src_col < cls.COLS - 1:
            # group5
            id_base = cls.__GROUP4 + (src_col - 1) * 3
            id_offset = (
                (-1, -1),
                (-1, 0),
                (-1, 1)
            ).index(diff)
        elif src_row == 0 and src_col == 0:
            # group6
            id_base = cls.__GROUP5
            id_offset = (
                (1, 0),
                (1, 1),
            ).index(diff)
        elif src_row == 0 and src_col == cls.COLS - 1:
            # group7
            id_base = cls.__GROUP6
            id_offset = (
                (1, -1),
                (1, 0),
            ).index(diff)
        elif src_row == cls.ROWS - 1 and src_col == 0:
            # group8
            id_base = cls.__GROUP7
            id_offset = (
                (-1, 0),
                (-1, 1),
            ).index(diff)
        elif src_row == cls.ROWS - 1 and src_col == cls.COLS - 1:
            # group9
            id_base = cls.__GROUP8
            id_offset = (
                (-1, -1),
                (-1, 0),
            ).index(diff)
        else:
            raise ValueError("Invalid move")

        return id_base + id_offset

    @classmethod
    def decode_move(cls, move: int) -> tuple[int, int, int, int]:
        if move < 0:
            raise ValueError("Move must be non-negative")

        if move < cls.__GROUP1:
            ind = move // 6
            src_row = ind // (cls.COLS - 2) + 1
            src_col = ind % (cls.COLS - 2) + 1

            match move % 6:
                case 0:
                    dst_row = src_row + 1
                    dst_col = src_col - 1
                case 1:
                    dst_row = src_row + 1
                    dst_col = src_col
                case 2:
                    dst_row = src_row + 1
                    dst_col = src_col + 1
                case 3:
                    dst_row = src_row - 1
                    dst_col = src_col - 1
                case 4:
                    dst_row = src_row - 1
                    dst_col = src_col
                case 5:
                    dst_row = src_row - 1
                    dst_col = src_col + 1
        elif move < cls.__GROUP2:
            move = move - cls.__GROUP1

            src_row = move // 4
            src_row += 1
            src_col = 0

            match move % 4:
                case 0:
                    dst_row = src_row + 1
                    dst_col = src_col
                case 1:
                    dst_row = src_row + 1
                    dst_col = src_col + 1
                case 2:
                    dst_row = src_row - 1
                    dst_col = src_col
                case 3:
                    dst_row = src_row - 1
                    dst_col = src_col + 1
        elif move < cls.__GROUP3:
            move = move - cls.__GROUP2

            src_row = move // 4
            src_row += 1
            src_col = cls.COLS - 1

            match move % 4:
                case 0:
                    dst_row = src_row + 1
                    dst_col = src_col - 1
                case 1:
                    dst_row = src_row + 1
                    dst_col = src_col
                case 2:
                    dst_row = src_row - 1
                    dst_col = src_col - 1
                case 3:
                    dst_row = src_row - 1
                    dst_col = src_col
        elif move < cls.__GROUP4:
            move = move - cls.__GROUP3

            src_row = 0
            src_col = move // 3
            src_col += 1

            match move % 3:
                case 0:
                    dst_row = src_row + 1
                    dst_col = src_col - 1
                case 1:
                    dst_row = src_row + 1
                    dst_col = src_col
                case 2:
                    dst_row = src_row + 1
                    dst_col = src_col + 1
        elif move < cls.__GROUP5:
            move = move - cls.__GROUP4

            src_row = cls.ROWS - 1
            src_col = move // 3
            src_col += 1

            match move % 3:
                case 0:
                    dst_row = src_row - 1
                    dst_col = src_col - 1
                case 1:
                    dst_row = src_row - 1
                    dst_col = src_col
                case 2:
                    dst_row = src_row - 1
                    dst_col = src_col + 1
        elif move < cls.__GROUP6:
            move = move - cls.__GROUP5

            src_row = 0
            src_col = 0

            match move:
                case 0:
                    dst_row = src_row + 1
                    dst_col = src_col
                case 1:
                    dst_row = src_row + 1
                    dst_col = src_col + 1
        elif move < cls.__GROUP7:
            move = move - cls.__GROUP6

            src_row = 0
            src_col = cls.COLS - 1

            match move:
                case 0:
                    dst_row = src_row + 1
                    dst_col = src_col - 1
                case 1:
                    dst_row = src_row + 1
                    dst_col = src_col
        elif move < cls.__GROUP8:
            move = move - cls.__GROUP7

            src_row = cls.ROWS - 1
            src_col = 0

            match move:
                case 0:
                    dst_row = src_row - 1
                    dst_col = src_col
                case 1:
                    dst_row = src_row - 1
                    dst_col = src_col + 1
        elif move < cls.__GROUP9:
            move = move - cls.__GROUP8

            src_row = cls.ROWS - 1
            src_col = cls.COLS - 1

            match move:
                case 0:
                    dst_row = src_row - 1
                    dst_col = src_col - 1
                case 1:
                    dst_row = src_row - 1
                    dst_col = src_col
        else:
            raise ValueError(f"Invalid move id: {move}")

        return src_row, src_col, dst_row, dst_col
