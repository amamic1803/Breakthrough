package io.github.amamic1803.breakthrough

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class Game {
    companion object Constants {
        // standard chessboard size, can be changed for different board sizes
        const val ROWS = 8
        const val COLS = 8
    }

    var turn by mutableStateOf("white")
    var board = mutableStateListOf<String>()

    constructor() {
        reset()
    }

    fun indexToPosition(index: Int): Pair<Int, Int> {
        return Pair(index / COLS, index % COLS)
    }

    fun positionToIndex(position: Pair<Int, Int>): Int {
        return position.first * COLS + position.second
    }

    /** Resets the game to the initial state with pieces in their starting positions. */
    fun reset() {
        turn = "white"
        board.clear()
        // initialize white pieces
        for (i in 0 until 2 * COLS) {
            board.add("white")
        }
        // initialize empty spaces
        for (i in 2 * COLS until (ROWS - 2) * COLS) {
            board.add("")
        }
        // initialize black pieces
        for (i in (ROWS - 2) * COLS until ROWS * COLS) {
            board.add("black")
        }
    }

    /**
     * Attempts to move a piece from its current location to a new location.
     * @param piece The current location of the piece to move, represented as a pair of (row, column) indices.
     * @param dst The desired new location for the piece, represented as a pair of (row, column) indices.
     * @return true if the move was successful, false if the move was invalid (e.g., wrong turn, invalid move, destination occupied by own piece).
     */
    fun move(piece: Pair<Int, Int>, dst: Pair<Int, Int>): Boolean {
        // check if the piece and destination are within bounds
        if (piece.first !in 0 until ROWS || piece.second !in 0 until COLS ||
            dst.first !in 0 until ROWS || dst.second !in 0 until COLS) {
            return false
        }

        // calculate the indices in the board list for the piece and location
        val pieceIndex = positionToIndex(piece)
        val dstIndex = positionToIndex(dst)

        // check if the piece belongs to the current player
        if (board[pieceIndex] != turn) {
            return false
        }

        // check if the move is valid
        if (turn == "white" && (dst.first != piece.first + 1 || dst.second !in (piece.second - 1..piece.second + 1))) {
            return false
        }
        if (turn == "black" && (dst.first != piece.first - 1 || dst.second !in (piece.second - 1..piece.second + 1))) {
            return false
        }

        // check that destination isn't occupied by own piece
        if (board[dstIndex] == turn) {
            return false
        }

        // check that straight ahead destination isn't occupied by opponent's piece
        if (dst.second == piece.second && board[dstIndex].isNotEmpty()) {
            return false
        }

        // make the move
        board[dstIndex] = turn
        board[pieceIndex] = ""

        // switch turns
        turn = if (turn == "white") "black" else "white"

        return true
    }

    /**
     * Returns a list of valid moves for the piece at the given location, or null if the piece is out of bounds or doesn't belong to the current player.
     * @param piece The location of the piece to check, represented as a pair of (row, column) indices.
     * @return A list of valid destination locations for the piece, where each location is represented as a pair of (row, column) indices. Returns null if the piece is out of bounds or doesn't belong to the current player.
     */
    fun availableMoves(piece: Pair<Int, Int>): List<Pair<Int, Int>>? {
        // check if piece is within bounds
        if (piece.first !in 0 until ROWS || piece.second !in 0 until COLS) {
            return null
        }

        // calculate the piece index in the board list
        val pieceIndex = positionToIndex(piece)

        // check if the piece belongs to the current player
        if (board[pieceIndex] != turn) {
            return null
        }

        // generate potential moves based on the piece's current position and the rules of movement
        val moves = mutableListOf<Pair<Int, Int>>()
        if (turn == "white" && piece.first + 1 < ROWS) {
            if (piece.second - 1 >= 0 && board[positionToIndex(piece.first + 1 to piece.second - 1)] != "white") {
                moves.add(piece.first + 1 to piece.second - 1)
            }
            if (board[positionToIndex(piece.first + 1 to piece.second)].isEmpty()) {
                moves.add(piece.first + 1 to piece.second)
            }
            if (piece.second + 1 < COLS && board[positionToIndex(piece.first + 1 to piece.second + 1)] != "white") {
                moves.add(piece.first + 1 to piece.second + 1)
            }
        } else if (turn == "black" && piece.first - 1 >= 0) {
            if (piece.second - 1 >= 0 && board[positionToIndex(piece.first - 1 to piece.second - 1)] != "black") {
                moves.add(piece.first - 1 to piece.second - 1)
            }
            if (board[positionToIndex(piece.first - 1 to piece.second)].isEmpty()) {
                moves.add(piece.first - 1 to piece.second)
            }
            if (piece.second + 1 < COLS && board[positionToIndex(piece.first - 1 to piece.second + 1)] != "black") {
                moves.add(piece.first - 1 to piece.second + 1)
            }
        }

        return moves
    }
}
