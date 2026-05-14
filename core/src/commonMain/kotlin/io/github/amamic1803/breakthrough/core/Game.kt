package io.github.amamic1803.breakthrough.core

class Game {
    companion object {
        /** The number of rows on the game board. Default is 8 for a standard chessboard. */
        const val ROWS: Int = 8

        /** The number of columns on the game board. Default is 8 for a standard chessboard. */
        const val COLS: Int = 8

        /** Reverse the bits of a [ULong] value. */
        fun reverseBits(x: ULong): ULong {
            var n = x
            n = (n and 0x5555555555555555uL) shl 1 or (n shr 1 and 0x5555555555555555uL)
            n = (n and 0x3333333333333333uL) shl 2 or (n shr 2 and 0x3333333333333333uL)
            n = (n and 0x0F0F0F0F0F0F0F0FuL) shl 4 or (n shr 4 and 0x0F0F0F0F0F0F0F0FuL)
            n = (n and 0x00FF00FF00FF00FFuL) shl 8 or (n shr 8 and 0x00FF00FF00FF00FFuL)
            n = (n and 0x0000FFFF0000FFFFuL) shl 16 or (n shr 16 and 0x0000FFFF0000FFFFuL)
            n = (n and 0x00000000FFFFFFFFuL) shl 32 or (n shr 32 and 0x00000000FFFFFFFFuL)
            return n
        }
    }





    // which player's turn it is, true for white, false for black
    var turn: Player = Player.WHITE
        private set

    // bitboards to represent the positions of pieces for each player,
    // where each bit corresponds to a square on the board (1 for occupied, 0 for empty)
    // each row is represented by 8 bits (1 byte), so the least significant byte
    // corresponds to the first row, the next byte to the second row, and so on
    // the least significant bit is the left-bottom square (0,0) and
    // the most significant bit is the top-right square (7,7)

    /** The pieces of the player whose turn it is, represented as a bitboard. */
    var currentPiecesBitboard: ULong = 0u
        private set

    /** The pieces of the opponent player, represented as a bitboard. */
    var opponentPiecesBitboard: ULong = 0u
        private set

    // flag to indicate if the game is over (used for faster game over checks without having to
    // check win conditions every time, it is automatically updated whenever a move is made)
    private var gameOver: Boolean = false





    /** Initializes a new game with the default starting positions for both players and sets the turn to white. */
    constructor() {
        reset()
    }

    /** Initializes a new game with the specified state. */
    private constructor(turn: Player, currentPiecesBitboard: ULong, opponentPiecesBitboard: ULong, gameOver: Boolean) {
        this.turn = turn
        this.currentPiecesBitboard = currentPiecesBitboard
        this.opponentPiecesBitboard = opponentPiecesBitboard
        this.gameOver = gameOver
    }





    /** Resets the game to the initial state with pieces in their starting positions. */
    fun reset() {
        turn = Player.WHITE
        currentPiecesBitboard = 0x000000000000FFFFu
        opponentPiecesBitboard = 0xFFFF000000000000u
        gameOver = false
    }

    /** Flattened state tensor from current player's perspective (original shape (1, 2, rows, cols)).
     * First channel are the current player's pieces, second channel are the opponent's pieces.
     * Used as input for neural networks. */
    fun state(): FloatArray {
        val flat = FloatArray(2 * ROWS * COLS)
        var current = currentPiecesBitboard
        var opponent = opponentPiecesBitboard
        // currents pieces in channel 0
        for (i in 0 until ROWS * COLS) {
            if (current and 1uL != 0uL) {
                flat[i] = 1f
            } else {
                flat[i] = 0f
            }
            current = current shr 1
        }
        // opponents pieces in channel 1
        for (i in ROWS * COLS until 2 * ROWS * COLS) {
            if (opponent and 1uL != 0uL) {
                flat[i] = 1f
            } else {
                flat[i] = 0f
            }
            opponent = opponent shr 1
        }
        return flat
    }

    /** Return the winning player if the game is over, or null if the game is still ongoing. */
    fun winner(): Player? {
        if (gameOver) {
            return turn.opponent()
        }
        return null
    }

    /**
     * Attempts to move a piece from its current location to a new location.
     * @param move A Move object representing the source and destination positions of the piece to be moved.
     * @return true if the move was successful, false if the move was invalid.
     */
    fun move(move: Move): Boolean {
        if (gameOver) {
            return false
        }

        val pieceMask = 1uL shl (move.src.first * COLS + move.src.second)
        val dstMask = 1uL shl (move.dst.first * COLS + move.dst.second)

        // check if the piece belongs to the current player
        if ((currentPiecesBitboard and pieceMask) == 0uL) {
            return false
        }

        // check that destination isn't occupied by current player's piece
        if ((currentPiecesBitboard and dstMask) != 0uL) {
            return false
        }

        // check that possible straight ahead destination isn't occupied by opponent's piece
        if (move.dst.second == move.src.second && (opponentPiecesBitboard and dstMask) != 0uL) {
            return false
        }

        // make the move
        currentPiecesBitboard = (currentPiecesBitboard and pieceMask.inv()) or dstMask
        opponentPiecesBitboard = opponentPiecesBitboard and dstMask.inv()

        // check for game over
        if (currentPiecesBitboard and 0xFF00000000000000uL != 0uL || opponentPiecesBitboard == 0uL) {
            gameOver = true
        }

        // switch perspective by swapping and reversing the bitboards
        // (since the board is symmetric, we can just reverse the bits to get the opponent's perspective)
        val temp = currentPiecesBitboard
        currentPiecesBitboard = reverseBits(opponentPiecesBitboard)
        opponentPiecesBitboard = reverseBits(temp)

        // switch turns
        turn = turn.opponent()

        return true
    }





    /** Returns a 2D array representing the current state of the game board (from white's perspective),
     *  where each element is a [Player] enum value indicating which player occupies that tile or null.
     *  The array is structured such that the first dimension corresponds to rows and the second
     *  dimension corresponds to columns, with the bottom-left corner of the board at index (0,0)
     *  and the top-right corner at index (ROWS-1, COLS-1).
     *  @return A 2D array of Player values representing the current state of the game board.
     */
    fun board(): Array<Array<Player?>> {
        val board: Array<Array<Player?>> = Array(ROWS) { Array(COLS) { null } }
        var white: ULong
        var black: ULong
        when (turn) {
            Player.WHITE -> {
                white = currentPiecesBitboard
                black = opponentPiecesBitboard
            }
            Player.BLACK -> {
                white = reverseBits(opponentPiecesBitboard)
                black = reverseBits(currentPiecesBitboard)
            }
        }
        for (row in 0 until ROWS) {
            for (col in 0 until COLS) {
                if (white and 1uL != 0uL) {
                    board[row][col] = Player.WHITE
                } else if (black and 1uL != 0uL) {
                    board[row][col] = Player.BLACK
                }
                white = white shr 1
                black = black shr 1
            }
        }
        return board
    }

    /**
     * Returns an iterator of positions (from white's perspective) for all pieces belonging to the specified player.
     * @param player The player for whom to retrieve piece positions (WHITE or BLACK).
     * @return An iterator of pairs of integers representing the row and column of each piece belonging to the specified player.
     */
    fun pieces(player: Player): Iterator<Pair<Int, Int>> {
        val piecesBitboard = when (player) {
            Player.WHITE -> {
                when (turn) {
                    Player.WHITE -> currentPiecesBitboard
                    Player.BLACK -> reverseBits(opponentPiecesBitboard)
                }
            }

            Player.BLACK -> {
                when (turn) {
                    Player.WHITE -> opponentPiecesBitboard
                    Player.BLACK -> reverseBits(currentPiecesBitboard)
                }
            }
        }

        return object : Iterator<Pair<Int, Int>> {
            private var remainingPieces = piecesBitboard

            override fun hasNext(): Boolean = remainingPieces != 0uL

            override fun next(): Pair<Int, Int> {
                if (remainingPieces == 0uL) {
                    throw NoSuchElementException()
                }
                val pieceIndex = remainingPieces.countTrailingZeroBits()
                remainingPieces = remainingPieces and (1uL shl pieceIndex).inv()
                return pieceIndex / COLS to pieceIndex % COLS
            }
        }
    }

    /**
     * Returns an iterator of valid moves for the piece at the given position, from white's perspective.
     * The piece doesn't have to belong to the player whose turn it is.
     * @param piece A pair of integers representing the row and column of the piece for which to generate valid moves (row, column).
     * @return An iterator of [Pair<Int, Int>] objects representing valid moves for the specified piece.
     */
    fun moves(piece: Pair<Int, Int>): Iterator<Pair<Int, Int>> {
        val movesBitboard = movesBitboard(piece)

        return object : Iterator<Pair<Int, Int>> {
            private var dstIndex = movesBitboard.countTrailingZeroBits()
            private var moveBits = movesBitboard shr dstIndex

            override fun hasNext(): Boolean = moveBits != 0uL

            override fun next(): Pair<Int, Int> {
                while (true) {
                    var ret: Pair<Int, Int>? = null
                    if (moveBits and 0x1uL != 0uL) {
                        ret = dstIndex / COLS to dstIndex % COLS
                    }
                    dstIndex++
                    moveBits = moveBits shr 1
                    if (ret != null) {
                        return ret
                    }
                }
            }
        }
    }

    /**
     * Returns a bitboard representing the valid moves for the piece at the given position, from white's perspective.
     * The piece doesn't have to belong to the player whose turn it is.
     * @param piece A pair of integers representing the row and column of the piece for which to generate valid moves (row, column).
     * @return A ULong bitboard where bits set to 1 represent valid moves for the specified piece, or null if there is no piece at that position or if the game is over.
     */
    fun movesBitboard(piece: Pair<Int, Int>): ULong {
        if (gameOver) {
            return 0uL
        }

        if (piece.first !in 0 until ROWS || piece.second !in 0 until COLS) {
            return 0uL
        }

        val pieceIndex = piece.first * COLS + piece.second
        val pieceMask = 1uL shl pieceIndex

        val whiteBitboard: ULong
        val blackBitboard: ULong
        when (turn) {
            Player.WHITE -> {
                whiteBitboard = currentPiecesBitboard
                blackBitboard = opponentPiecesBitboard
            }
            Player.BLACK -> {
                whiteBitboard = reverseBits(opponentPiecesBitboard)
                blackBitboard = reverseBits(currentPiecesBitboard)
            }
        }

        var myPieces: ULong
        var opponentPieces: ULong
        var nextRow: Int
        if (whiteBitboard and pieceMask != 0uL) {
            myPieces = whiteBitboard
            opponentPieces = blackBitboard
            nextRow = piece.first + 1
        } else if (blackBitboard and pieceMask != 0uL) {
            myPieces = blackBitboard
            opponentPieces = whiteBitboard
            nextRow = piece.first - 1
        } else {
            // no piece at the given position
            return 0uL
        }

        var movesBitboard: ULong = 0u

        val moveIndex = nextRow * COLS + piece.second
        val moveMask = 1uL shl moveIndex

        if ((myPieces or opponentPieces) and moveMask == 0uL) {
            movesBitboard = movesBitboard or moveMask
        }
        if (piece.second > 0) {
            val moveMask2 = moveMask shr 1
            if (myPieces and moveMask2 == 0uL) {
                movesBitboard = movesBitboard or moveMask2
            }
        }
        if (piece.second + 1 < COLS) {
            val moveMask2 = moveMask shl 1
            if (myPieces and moveMask2 == 0uL) {
                movesBitboard = movesBitboard or moveMask2
            }
        }

        return movesBitboard
    }

    /**
     * Returns an iterator of valid moves for all pieces belonging to the specified player.
     * Note that it is a logical error to call [move] method with a one of the moves generated for
     * a player who doesn't have the turn.
     * @param player The player for whom to generate valid moves (WHITE or BLACK).
     * @return An iterator of [Move] objects representing valid moves for all pieces belonging to the specified player.
     */
    fun movesAll(player: Player): Iterator<Move> {
        if (gameOver) {
            return emptyList<Move>().iterator()
        }

        var remainingPieces: ULong
        when (turn) {
            Player.WHITE -> {
                remainingPieces = when (player) {
                    Player.WHITE -> {
                        currentPiecesBitboard
                    }

                    Player.BLACK -> {
                        opponentPiecesBitboard
                    }
                }
            }
            Player.BLACK -> {
                remainingPieces = when (player) {
                    Player.WHITE -> {
                        reverseBits(opponentPiecesBitboard)
                    }

                    Player.BLACK -> {
                        reverseBits(currentPiecesBitboard)
                    }
                }
            }
        }

        return object : Iterator<Move> {
            private var currentMoves: Iterator<Pair<Int, Int>>? = null
            private var currentPosition: Pair<Int, Int> = 0 to 0

            init {
                advance()
            }

            private fun advance() {
                while (true) {
                    if (this.hasNext()) {
                        return
                    }

                    if (remainingPieces == 0uL) {
                        currentMoves = null
                        return
                    }

                    val pieceIndex = remainingPieces.countTrailingZeroBits()
                    remainingPieces = remainingPieces and (1uL shl pieceIndex).inv()
                    currentPosition = pieceIndex / COLS to pieceIndex % COLS
                    currentMoves = moves(currentPosition)
                }
            }

            override fun hasNext(): Boolean {
                return currentMoves != null && currentMoves!!.hasNext()
            }

            override fun next(): Move {
                val it = currentMoves ?: throw NoSuchElementException()
                val ret = Move(currentPosition, it.next())
                advance()
                return ret
            }
        }
    }

    /**
     * Returns a bitboard representing all valid moves for the specified player, from white's perspective.
     * @param player The player for whom to generate valid moves (WHITE or BLACK).
     * @return A ULong bitboard where bits set to 1 represent valid destination squares for any piece belonging to the specified player, or null if the game is over.
     */
    fun movesAllBitboard(player: Player): ULong {
        if (gameOver) {
            return 0uL
        }

        var pieces: ULong
        when (turn) {
            Player.WHITE -> {
                pieces = when (player) {
                    Player.WHITE -> {
                        currentPiecesBitboard
                    }

                    Player.BLACK -> {
                        opponentPiecesBitboard
                    }
                }
            }
            Player.BLACK -> {
                pieces = when (player) {
                    Player.WHITE -> {
                        reverseBits(opponentPiecesBitboard)
                    }

                    Player.BLACK -> {
                        reverseBits(currentPiecesBitboard)
                    }
                }
            }
        }

        var moves = 0uL

        while (pieces != 0uL) {
            val pieceIndex = pieces.countTrailingZeroBits()
            pieces = pieces and (1uL shl pieceIndex).inv()
            val piecePosition = pieceIndex / COLS to pieceIndex % COLS
            val pieceMoves = movesBitboard(piecePosition)
            moves = moves or pieceMoves
        }

        return moves
    }




    /** Returns a copy of the current game state. */
    fun copy() = Game(turn, currentPiecesBitboard, opponentPiecesBitboard, gameOver)

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false

        other as Game

        if (turn != other.turn) return false
        if (currentPiecesBitboard != other.currentPiecesBitboard) return false
        if (opponentPiecesBitboard != other.opponentPiecesBitboard) return false
        if (gameOver != other.gameOver) return false

        return true
    }

    override fun hashCode(): Int {
        var result = turn.hashCode()
        result = 31 * result + currentPiecesBitboard.hashCode()
        result = 31 * result + opponentPiecesBitboard.hashCode()
        result = 31 * result + gameOver.hashCode()
        return result
    }

    override fun toString(): String {
        val turnStr = turn.toString().lowercase()
        var ret = "Game:\n  - turn: $turnStr\n  - board:\n"
        val board = board()
        for (row in (ROWS - 1) downTo 0) {
            ret += "       "
            for (col in 0 until COLS) {
                val piece = when (board[row][col]) {
                    Player.WHITE -> "W"
                    Player.BLACK -> "B"
                    null -> "."
                }
                ret += " $piece"
            }
            ret += "\n"
        }
        return ret
    }
}
