package io.github.amamic1803.breakthrough.core

class Game {
    companion object {
        /** The number of rows on the game board. Default is 8 for a standard chessboard. */
        const val ROWS: Int = 8

        /** The number of columns on the game board. Default is 8 for a standard chessboard. */
        const val COLS: Int = 8

        /** Converts an index in the internal board representation to a corresponding board position represented as a pair of (row, column) indices.
         * The board is represented as a one-dimensional list (bitboard) where the index is calculated based on the row and column.
         * @param index An integer index corresponding to a position in the internal board representation.
         * @return A pair of integers representing the row and column of the board position (row, column) corresponding to the given index.
         */
        internal fun indexToPosition(index: Int): Pair<Int, Int> {
            if (index !in 0 until ROWS * COLS) {
                throw IllegalArgumentException("Index out of bounds")
            }
            return Pair(index / COLS, index % COLS)
        }

        /** Converts a board position represented as a pair of (row, column) indices to a corresponding index in the internal board representation.
         * The board is represented as a one-dimensional list (bitboard) where the index is calculated based on the row and column.
         * @param position A pair of integers representing the row and column of the board position (row, column).
         * @return An integer index corresponding to the given board position in the internal representation.
         */
        internal fun positionToIndex(position: Pair<Int, Int>): Int {
            if (position.first !in 0 until ROWS || position.second !in 0 until COLS) {
                throw IllegalArgumentException("Position out of bounds")
            }
            return position.first * COLS + position.second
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
    var whitePiecesBitboard: ULong = 0u
        private set
    var blackPiecesBitboard: ULong = 0u
        private set

    /** Initializes a new game with the default starting positions for both players and sets the turn to white. */
    constructor() {
        reset()
    }

    /** Initializes a new game with the specified turn and piece positions. */
    constructor(turn: Player, whitePieces: ULong, blackPieces: ULong) {
        this.turn = turn
        this.whitePiecesBitboard = whitePieces
        this.blackPiecesBitboard = blackPieces
    }

    /** Returns the current status of the game, based on the positions of the pieces on the board.
     *  The method checks if either player has won by reaching the opposite side of the board or
     *  if one player has no pieces left.
     *  If neither condition is met, it returns ONGOING.
     *  @return The current status of the game as a [Status] enum value (ONGOING, WHITE_WINS, or BLACK_WINS).
     */
    fun status(): Status {
        if (blackPiecesBitboard == 0uL || whitePiecesBitboard and 0xFF00000000000000uL != 0uL) {
            return Status.WHITE_WINS
        }
        if (whitePiecesBitboard == 0uL || blackPiecesBitboard and 0x00000000000000FFuL != 0uL) {
            return Status.BLACK_WINS
        }
        return Status.ONGOING
    }

    /** Returns a 2D array representing the current state of the game board, where each element is a
     *  [Player] enum value indicating which player occupies that tile (or NONE if the tile is empty).
     *  The array is structured such that the first dimension corresponds to rows and the second
     *  dimension corresponds to columns, with the bottom-left corner of the board at index (0,0)
     *  and the top-right corner at index (ROWS-1,COLS-1).
     *  @return A 2D array of Player values representing the current state of the game board.
     */
    fun board(): Array<Array<Player>> {
        val board = Array(ROWS) { Array(COLS) { Player.NONE } }
        for (row in 0 until ROWS) {
            for (col in 0 until COLS) {
                board[row][col] = tile(row to col)
            }
        }
        return board
    }

    fun state(): FloatArray {
        val board = board()
        val flat = FloatArray(3 * ROWS * COLS)
        // white pieces in channel 0
        for (row in 0 until ROWS) {
            for (col in 0 until COLS) {
                if (board[row][col] == Player.WHITE) {
                    flat[positionToIndex(row to col)] = 1f
                }
            }
        }
        // black pieces in channel 1
        for (row in 0 until ROWS) {
            for (col in 0 until COLS) {
                if (board[row][col] == Player.BLACK) {
                    flat[ROWS * COLS + positionToIndex(row to col)] = 1f
                }
            }
        }
        // turn in channel 2 (0 for white, 1 for black)
        val turnValue = if (turn == Player.WHITE) 0f else 1f
        for (i in 2 * ROWS * COLS until 3 * ROWS * COLS) {
            flat[i] = turnValue
        }
        return flat
    }

    /**
     * Returns an iterator of positions for all pieces belonging to the specified player.
     * @param player The player for whom to retrieve piece positions (WHITE or BLACK).
     * @return An iterator of pairs of integers representing the row and column of each piece belonging to the specified player.
     */
    fun pieces(player: Player): Iterator<Pair<Int, Int>> {
        val piecesBitboard = when (player) {
            Player.WHITE -> whitePiecesBitboard
            Player.BLACK -> blackPiecesBitboard
            Player.NONE -> throw IllegalArgumentException("Player.NONE is not a valid player for piece retrieval")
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
                return indexToPosition(pieceIndex)
            }
        }
    }

    /** Resets the game to the initial state with pieces in their starting positions. */
    fun reset() {
        turn = Player.WHITE
        whitePiecesBitboard = 0x000000000000FFFFu
        blackPiecesBitboard = 0xFFFF000000000000u
    }

    /**
     * Attempts to move a piece from its current location to a new location.
     * @param move A Move object representing the source and destination positions of the piece to be moved.
     * @return true if the move was successful, false if the move was invalid (e.g., wrong turn, invalid move, destination occupied by my own piece).
     */
    fun move(move: Move): Boolean {
        if (status() != Status.ONGOING) {
            return false
        }

        val pieceMask = 1uL shl positionToIndex(move.src)
        val dstMask = 1uL shl positionToIndex(move.dst)

        var myPieces: ULong
        var opponentPieces: ULong

        if (turn == Player.WHITE) {
            // check if the move is valid
            if (move.dst.first != move.src.first + 1 || move.dst.second !in (move.src.second - 1..move.src.second + 1)) {
                return false
            }
            myPieces = whitePiecesBitboard
            opponentPieces = blackPiecesBitboard
        } else {
            // check if the move is valid
            if (move.dst.first != move.src.first - 1 || move.dst.second !in (move.src.second - 1..move.src.second + 1)) {
                return false
            }
            myPieces = blackPiecesBitboard
            opponentPieces = whitePiecesBitboard
        }

        // check if the piece belongs to the current player
        if ((myPieces and pieceMask) == 0uL) {
            return false
        }

        // check that straight ahead destination isn't occupied by opponent's piece
        if (move.dst.second == move.src.second && (opponentPieces and dstMask) != 0uL) {
            return false
        }

        // check that destination isn't occupied by my own piece
        if ((myPieces and dstMask) != 0uL) {
            return false
        }

        // make the move
        myPieces = (myPieces and pieceMask.inv()) or dstMask
        opponentPieces = opponentPieces and dstMask.inv()
        if (turn == Player.WHITE) {
            whitePiecesBitboard = myPieces
            blackPiecesBitboard = opponentPieces
        } else {
            blackPiecesBitboard = myPieces
            whitePiecesBitboard = opponentPieces
        }

        // switch turns
        turn = turn.opponent()

        return true
    }

    /**
     * Returns an iterator of valid moves for the piece at the given position.
     * The piece doesn't have to belong to the player whose turn it is.
     * @param piece A pair of integers representing the row and column of the piece for which to generate valid moves (row, column).
     * @return An iterator of [Move] objects representing valid moves for the specified piece, or null if there is no piece at that position or if the game is over.
     */
    fun moves(piece: Pair<Int, Int>): Iterator<Move>? {
        val movesBitboard = movesBitboard(piece) ?: return null

        return object : Iterator<Move> {
            private var src = piece
            private var dstIndex = movesBitboard.countTrailingZeroBits()
            private var moveBits = movesBitboard shr dstIndex

            override fun hasNext(): Boolean = moveBits != 0uL

            override fun next(): Move {
                while (true) {
                    if (moveBits and 0x1uL == 0uL) {
                        dstIndex++
                        moveBits = moveBits shr 1
                    } else {
                        moveBits = moveBits shr 1
                        return Move(src, indexToPosition(dstIndex++))
                    }
                }
            }
        }
    }

    /**
     * Returns a bitboard representing the valid moves for the piece at the given position.
     * The piece doesn't have to belong to the player whose turn it is.
     * @param piece A pair of integers representing the row and column of the piece for which to generate valid moves (row, column).
     * @return A ULong bitboard where bits set to 1 represent valid moves for the specified piece, or null if there is no piece at that position or if the game is over.
     */
    fun movesBitboard(piece: Pair<Int, Int>): ULong? {
        if (status() != Status.ONGOING) {
            return null
        }

        val turn = tile(piece)
        if (turn == Player.NONE) {
            return null
        }

        var myPieces: ULong
        var opponentPieces: ULong
        var nextRow: Int
        if (turn == Player.WHITE) {
            myPieces = whitePiecesBitboard
            opponentPieces = blackPiecesBitboard
            nextRow = piece.first + 1
        } else {
            myPieces = blackPiecesBitboard
            opponentPieces = whitePiecesBitboard
            nextRow = piece.first - 1
        }

        var movesBitboard: ULong = 0u

        val moveMask = 1uL shl positionToIndex(nextRow to piece.second)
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
     * @param player The player for whom to generate valid moves (WHITE or BLACK).
     * @return An iterator of [Move] objects representing valid moves for all pieces belonging to the specified player, or null if the game is over.
     */
    fun movesAll(player: Player): Iterator<Move>? {
        if (status() != Status.ONGOING) {
            return null
        }

        var remainingPieces = when (player) {
            Player.WHITE -> whitePiecesBitboard
            Player.BLACK -> blackPiecesBitboard
            Player.NONE -> throw IllegalArgumentException("Player.NONE is not a valid player for move generation")
        }

        return object : Iterator<Move> {
            private var currentMoves: Iterator<Move>? = null

            init {
                advance()
            }

            private fun advance() {
                while (true) {
                    if (currentMoves != null && currentMoves!!.hasNext()) {
                        return
                    }

                    if (remainingPieces == 0uL) {
                        currentMoves = null
                        return
                    }

                    val pieceIndex = remainingPieces.countTrailingZeroBits()
                    remainingPieces = remainingPieces and (1uL shl pieceIndex).inv()
                    val piecePosition = indexToPosition(pieceIndex)
                    currentMoves = moves(piecePosition)
                }
            }

            override fun hasNext(): Boolean {
                return currentMoves != null
            }

            override fun next(): Move {
                val it = currentMoves ?: throw NoSuchElementException()
                val ret = it.next()
                advance()
                return ret
            }
        }
    }

    /**
     * Returns a bitboard representing all valid moves for the specified player,
     * where bits set to 1 represent valid destination squares for some (one or more) piece belonging to that player.
     * @param player The player for whom to generate valid moves (WHITE or BLACK).
     * @return A ULong bitboard where bits set to 1 represent valid destination squares for any piece belonging to the specified player, or null if the game is over.
     */
    fun movesAllBitboard(player: Player): ULong? {
        if (status() != Status.ONGOING) {
            return null
        }

        var pieces = when (player) {
            Player.WHITE -> whitePiecesBitboard
            Player.BLACK -> blackPiecesBitboard
            Player.NONE -> throw IllegalArgumentException("Player.NONE is not a valid player for move generation")
        }

        var moves = 0uL

        while (pieces != 0uL) {
            val pieceIndex = pieces.countTrailingZeroBits()
            val piecePosition = indexToPosition(pieceIndex)
            val pieceMoves = movesBitboard(piecePosition) ?: continue
            moves = moves or pieceMoves
            pieces = pieces and (1uL shl pieceIndex).inv()
        }

        return moves
    }

    /** Returns the player occupying the tile at the given position, or NONE if the tile is empty.
     * @param position A pair of integers representing the row and column of the board position (row, column) to check.
     * @return The Player occupying the specified tile, or NONE if the tile is empty.
     */
    fun tile(position: Pair<Int, Int>): Player {
        val mask = 1uL shl positionToIndex(position)
        return when {
            (whitePiecesBitboard and mask) != 0uL -> Player.WHITE
            (blackPiecesBitboard and mask) != 0uL -> Player.BLACK
            else -> Player.NONE
        }
    }

    /** Returns a copy of the current game state, allowing for modifications without affecting the original game.
     * @param turn The turn to set in the copied game state. Defaults to the current turn of the original game.
     * @param whitePiecesBitboard The white pieces bitboard to set in the copied game state. Defaults to the current white pieces bitboard of the original game.
     * @param blackPiecesBitboard The black pieces bitboard to set in the copied game state. Defaults to the current black pieces bitboard of the original game.
     * @return A new Game instance with the specified turn, white pieces, and black pieces. If any parameter is not provided, it will default to the corresponding value from the original game state.
     */
    fun copy(
        turn: Player = this.turn,
        whitePiecesBitboard: ULong = this.whitePiecesBitboard,
        blackPiecesBitboard: ULong = this.blackPiecesBitboard
    ) = Game(turn, whitePiecesBitboard, blackPiecesBitboard)

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false

        other as Game

        if (turn != other.turn) return false
        if (whitePiecesBitboard != other.whitePiecesBitboard) return false
        if (blackPiecesBitboard != other.blackPiecesBitboard) return false

        return true
    }

    override fun hashCode(): Int {
        var result = turn.hashCode()
        result = 31 * result + whitePiecesBitboard.hashCode()
        result = 31 * result + blackPiecesBitboard.hashCode()
        return result
    }

    override fun toString(): String {
        val turnStr = turn.toString().lowercase()
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        var ret = "Game:\n  turn: $turnStr\n  board:\n"
        for (row in (ROWS - 1) downTo 0) {
            ret += "   "
            for (col in 0 until COLS) {
                val piece = when (tile(row to col)) {
                    Player.WHITE -> "W"
                    Player.BLACK -> "B"
                    Player.NONE -> "."
                }
                ret += " $piece"
            }
            ret += "\n"
        }
        return ret
    }
}
