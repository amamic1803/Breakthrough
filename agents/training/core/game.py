from enum import Enum
from typing import Generator

import numpy as np


class Player(Enum):
    WHITE = 0
    BLACK = 1

    def opponent(self):
        return Player.BLACK if self == Player.WHITE else Player.WHITE


class Game:
    """
    Breakthrough game state representation and logic.
    """

    ROWS = 8
    COLS = 8
    TOTAL_MOVES = (ROWS - 1) * COLS * 3

    _MASK64 = (1 << 64) - 1
    _BYTE_REV_LOOKUP = bytes(int(f"{i:08b}"[::-1], 2) for i in range(256))
    _BLOCKED_MOVE_DIRECTIONS = (0x01_01_01_01_01_01_01_01, 0, 0x80_80_80_80_80_80_80_80)

    @classmethod
    def _rotate_bitboard(cls, bitboard: int) -> int:
        """ Rotate bitboard 180 degrees (flip vertically and horizontally).
        :param bitboard: Bitboard to rotate.
        :return: Rotated bitboard."""
        return int.from_bytes(bitboard.to_bytes(8, "little").translate(cls._BYTE_REV_LOOKUP), "big")

    def __init__(self):
        self._currentPieces: int
        self._opponentPieces: int
        self._turn: Player
        self._winner: Player | None
        self.reset()

    def __copy__(self) -> Game:
        new_game = object.__new__(Game)
        new_game._currentPieces = self._currentPieces
        new_game._opponentPieces = self._opponentPieces
        new_game._turn = self._turn
        new_game._winner = self._winner
        return new_game

    def __deepcopy__(self, memo):
        return self.__copy__()

    def reset(self):
        """ Reset the game to the initial state. """
        self._currentPieces = 0x0000_0000_0000_FFFF
        self._opponentPieces = 0xFFFF_0000_0000_0000
        self._turn = Player.WHITE
        self._winner = None

    def winner(self) -> Player | None:
        """ Return the winner if the game is over.
        :return: Player.WHITE, Player.BLACK, or None if the game is not over.
        """
        return self._winner

    def turn(self) -> Player:
        """ Return the player whose turn it is to move.
        :return: Player.WHITE or Player.BLACK.
        """
        return self._turn

    def current_pieces(self) -> int:
        """ Return the bitboard of the current player's pieces.
        :return: Bitboard of current player's pieces.
        """
        return self._currentPieces

    def opponent_pieces(self) -> int:
        """ Return the bitboard of the opponent's pieces.
        :return: Bitboard of opponent's pieces.
        """
        return self._opponentPieces

    def move(self, move: int) -> bool:
        """ Make a move for the current player.

        Move is specified as an integer ID, explained under the moves method.
        :param move: Move ID.
        :return: True if the move was successful, False otherwise (invalid move or game over).
        """
        if self._winner is not None or not 0 <= move < self.TOTAL_MOVES:
            return False

        loc, direction = divmod(move, 3)
        loc_bb = 1 << loc

        if not self._currentPieces & loc_bb & ~self._BLOCKED_MOVE_DIRECTIONS[direction]:
            # no own piece, or diagonal off the board
            return False

        dest_bb = loc_bb << (7 + direction)

        if self._currentPieces & dest_bb:
            # own piece in the way
            return False

        if direction == 1 and self._opponentPieces & dest_bb:
            # can't capture straight ahead
            return False

        # move the piece
        self._currentPieces ^= loc_bb | dest_bb
        # capture (no-op if the square was empty)
        self._opponentPieces &= ~dest_bb

        self._currentPieces, self._opponentPieces = self._rotate_bitboard(self._opponentPieces), self._rotate_bitboard(self._currentPieces)
        self._turn = self._turn.opponent()

        if self._opponentPieces & 0xFF or not self._currentPieces:
            self._winner = self._turn.opponent()

        return True

    def moves(self) -> Generator[int, None, None]:
        """ Generate all valid moves for the current player.

        Move IDs are integers in the range [0, TOTAL_MOVES),
        where each move ID corresponds to a piece location and a direction
        (the location is given as (move // 3) and the direction as (move % 3)).
        :return: A generator of valid move IDs.
        """

        if self._winner is not None:
            return

        empty = ~(self._currentPieces | self._opponentPieces) & self._MASK64
        not_cur = ~self._currentPieces & self._MASK64

        for direction, allowed in enumerate((not_cur, empty, not_cur)):
            shift = 7 + direction
            targets = ((self._currentPieces & ~self._BLOCKED_MOVE_DIRECTIONS[direction]) << shift) & allowed
            while targets:
                lsb = targets & -targets
                # from = to - shift
                yield (lsb.bit_length() - 1 - shift) * 3 + direction
                targets ^= lsb

    def moves_mask(self) -> np.ndarray:
        """ Return a mask of all valid moves for the current player.

        Move IDs are the same as in the moves method.
        :return: Boolean array of shape (TOTAL_MOVES,), where mask[move] is True if the move is valid.
        """

        if self._winner is not None:
            return np.zeros(self.TOTAL_MOVES, dtype=bool)

        empty = ~(self._currentPieces | self._opponentPieces) & self._MASK64
        not_cur = ~self._currentPieces & self._MASK64

        # for each direction: bitboard of the squares whose piece can move in that direction
        raw = b"".join(
            ((((self._currentPieces & ~self._BLOCKED_MOVE_DIRECTIONS[direction]) << (7 + direction)) & allowed)
             >> (7 + direction)).to_bytes(8, "little")
            for direction, allowed in enumerate((not_cur, empty, not_cur))
        )
        # (3 * 64,) ordered by direction, then square
        bits = np.unpackbits(np.frombuffer(raw, dtype=np.uint8), bitorder="little")
        # move id = square * 3 + direction -> order by square, then direction, and drop the last row
        return bits.reshape(3, 64).T.reshape(-1)[: self.TOTAL_MOVES].astype(bool)
