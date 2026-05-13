package io.github.amamic1803.breakthrough.core

/** Represents a move in the Breakthrough game, consisting of a source tile and a destination tile. Moves are always represented from the perspective of the player whose turn it is. */
class Move {
    companion object {
        // move counts for different groups of tiles, used for move encoding/decoding
        // moves don't encode turn information, therefore they are only encoded from the
        // perspective of the player whose turn it is

        // obviously, moves from the top row are not possible (since the game is won)

        // group1 are moves from non-side tiles (3 possible moves from each tile)
        private const val GROUP1 = (Game.ROWS - 1) * (Game.COLS - 2) * 3
        // group2 are moves from left side tiles (2 possible moves from each tile)
        private const val GROUP2 = GROUP1 + (Game.ROWS - 1) * 2
        // group3 are moves from right side tiles (2 possible moves from each tile)
        private const val GROUP3 = GROUP2 + (Game.ROWS - 1) * 2

        /** Total number of different possible moves in the game, which can be used for indexing in neural network outputs. */
        const val TOTAL_MOVES = GROUP3
    }

    internal val src: Pair<Int, Int>
    internal val dst: Pair<Int, Int>

    /** Constructs a Move from source and destination tile coordinates.
     * The coordinates are automatically transformed to be from the perspective of the current player. */
    constructor(src: Pair<Int, Int>, dst: Pair<Int, Int>) {
        if (src.first < dst.first) {
            this.src = src
            this.dst = dst
        } else {
            this.src = Game.ROWS - 1 - src.first to Game.COLS - 1 - src.second
            this.dst = Game.ROWS - 1 - dst.first to Game.COLS - 1 - dst.second
        }

        if (this.src.first + 1 != this.dst.first ||
            this.src.first < 0 || this.src.first >= Game.ROWS - 1 ||
            this.src.second < 0 || this.src.second >= Game.COLS ||
            this.dst.first < 1 || this.dst.first >= Game.ROWS ||
            this.dst.second < 0 || this.dst.second >= Game.COLS ||
            this.dst.second - this.src.second !in -1..1
        ) {
            throw IllegalArgumentException("move is not valid: $this (moves must be from the perspective of the current player)")
        }
    }

    /**
     * Constructs a Move from a unique integer ID, which can be used for indexing in neural network outputs.
     * The ID must be in the range [0, TOTAL_MOVES).
     */
    constructor(id: Int) {
        require(id >= 0) { "Move ID must be non-negative" }

        if (id < GROUP1) {
            var index = id / 3
            src = (index / (Game.COLS - 2)) to (index % (Game.COLS - 2) + 1)
            dst = (src.first + 1) to (src.second + id % 3 - 1)
        } else if (id < GROUP2) {
            val newId = id - GROUP1
            src = newId / 2 to 0
            dst = (src.first + 1) to (src.second + newId % 2)
        } else if (id < GROUP3) {
            val newId = id - GROUP2
            src = newId / 2 to Game.COLS - 1
            dst = (src.first + 1) to (src.second + newId % 2 - 1)
        } else {
            throw IllegalArgumentException("Invalid move id: $id")
        }
    }

    /**
     * Returns a unique integer ID for this move, which can be used for indexing in neural network outputs.
     */
    fun id(): Int {
        val direction = dst.second - src.second

        return when (src.second) {
            // group1
            in 1 until Game.COLS - 1 -> {
                val baseId = (src.first * (Game.COLS - 2) + src.second - 1) * 3
                val offsetId = direction + 1
                baseId + offsetId
            }
            // group2
            0 -> {
                val baseId = GROUP1 + src.first * 2
                baseId + direction
            }
            // group3
            Game.COLS - 1 -> {
                val baseId = GROUP2 + src.first * 2
                val offsetId = direction + 1
                baseId + offsetId
            }
            // invalid move
            else -> throw IllegalStateException("Invalid move: $this")
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Move) return false
        return src == other.src && dst == other.dst
    }

    override fun hashCode(): Int {
        return src.hashCode() * 31 + dst.hashCode()
    }

    override fun toString(): String {
        return "Move(src=$src, dst=$dst)"
    }

    fun copy(src: Pair<Int, Int> = this.src, dst: Pair<Int, Int> = this.dst): Move {
        return Move(src, dst)
    }

    operator fun component1(): Pair<Int, Int> = src
    operator fun component2(): Pair<Int, Int> = dst
}
