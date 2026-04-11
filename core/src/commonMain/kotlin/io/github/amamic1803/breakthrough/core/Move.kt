package io.github.amamic1803.breakthrough.core

import kotlin.math.max
import kotlin.math.min

class Move {
    companion object {
        // group1 are moves from non-edge tiles (6 possible moves from each tile)
        private const val GROUP1 = (Game.ROWS - 1) * (Game.COLS - 1) * 6
        // group2 are moves from left edge tiles without corners (4 possible moves from each tile)
        private const val GROUP2 = GROUP1 + (Game.ROWS - 2) * 4
        // group3 are moves from right edge tiles without corners (4 possible moves from each tile)
        private const val GROUP3 = GROUP2 + (Game.ROWS - 2) * 4
        // group4 are moves from bottom edge tiles without corners (3 possible moves from each tile)
        private const val GROUP4 = GROUP3 + (Game.COLS - 2) * 3
        // group5 are moves from top edge tiles without corners (3 possible moves from each tile)
        private const val GROUP5 = GROUP4 + (Game.COLS - 2) * 3
        // group6 are moves from the bottom-left corner tile (2 possible moves)
        private const val GROUP6 = GROUP5 + 2
        // group7 are moves from the bottom-right corner tile (2 possible moves)
        private const val GROUP7 = GROUP6 + 2
        // group8 are moves from the top-left corner tile (2 possible moves)
        private const val GROUP8 = GROUP7 + 2
        // group9 are moves from the top-right corner tile (2 possible moves)
        private const val GROUP9 = GROUP8 + 2

        /** Total number of possible moves in the game, which can be used for indexing in neural network outputs. */
        const val TOTAL_MOVES = GROUP9
    }

    val src: Pair<Int, Int>
    val dst: Pair<Int, Int>

    constructor(src: Pair<Int, Int>, dst: Pair<Int, Int>) {
        this.src = src
        this.dst = dst
    }

    /**
     * Constructs a Move from a unique integer ID, which can be used for indexing in neural network outputs.
     * The ID must be in the range [0, TOTAL_MOVES).
     */
    constructor(id: Int) {
        require(id >= 0) { "id must be non-negative" }

        if (id < GROUP1) {
            var index = id / 6
            index += 1          // add left edge
            index += Game.COLS  // add bottom edge

            src = Game.indexToPosition(index)
            dst = when (id % 6) {
                0 -> src.first + 1 to src.second - 1
                1 -> src.first + 1 to src.second
                2 -> src.first + 1 to src.second + 1
                3 -> src.first - 1 to src.second - 1
                4 -> src.first - 1 to src.second
                5 -> src.first - 1 to src.second + 1
                else -> throw IllegalStateException("Invalid move type: ${id % 6}")
            }
        } else if (id < GROUP2) {
            val newId = id - GROUP1

            var row = newId / 4
            row += 1 // add bottom edge
            val col = 0

            src = row to col
            dst = when (newId % 4) {
                0 -> src.first + 1 to src.second
                1 -> src.first + 1 to src.second + 1
                2 -> src.first - 1 to src.second
                3 -> src.first - 1 to src.second + 1
                else -> throw IllegalStateException("Invalid move type: ${newId % 4}")
            }
        } else if (id < GROUP3) {
            val newId = id - GROUP2

            var row = newId / 4
            row += 1 // add bottom edge
            val col = Game.COLS - 1

            src = row to col
            dst = when (newId % 4) {
                0 -> src.first + 1 to src.second - 1
                1 -> src.first + 1 to src.second
                2 -> src.first - 1 to src.second - 1
                3 -> src.first - 1 to src.second
                else -> throw IllegalStateException("Invalid move type: ${newId % 4}")
            }
        } else if (id < GROUP4) {
            val newId = id - GROUP3

            val row = 0
            var col = newId / 3
            col += 1 // add left edge

            src = row to col
            dst = when (newId % 3) {
                0 -> src.first + 1 to src.second - 1
                1 -> src.first + 1 to src.second
                2 -> src.first + 1 to src.second + 1
                else -> throw IllegalStateException("Invalid move type: ${newId % 3}")
            }
        } else if (id < GROUP5) {
            val newId = id - GROUP4

            val row = Game.ROWS - 1
            var col = newId / 3
            col += 1 // add left edge

            src = row to col
            dst = when (newId % 3) {
                0 -> src.first - 1 to src.second - 1
                1 -> src.first - 1 to src.second
                2 -> src.first - 1 to src.second + 1
                else -> throw IllegalStateException("Invalid move type: ${newId % 3}")
            }
        } else if (id < GROUP6) {
            val newId = id - GROUP5

            val row = 0
            val col = 0

            src = row to col
            dst = when (newId) {
                0 -> src.first + 1 to src.second
                1 -> src.first + 1 to src.second + 1
                else -> throw IllegalStateException("Invalid move type: $newId")
            }
        } else if (id < GROUP7) {
            val newId = id - GROUP6

            val row = 0
            val col = Game.COLS - 1

            src = row to col
            dst = when (newId) {
                0 -> src.first + 1 to src.second - 1
                1 -> src.first + 1 to src.second
                else -> throw IllegalStateException("Invalid move type: $newId")
            }
        } else if (id < GROUP8) {
            val newId = id - GROUP7

            val row = Game.ROWS - 1
            val col = 0

            src = row to col
            dst = when (newId) {
                0 -> src.first - 1 to src.second
                1 -> src.first - 1 to src.second + 1
                else -> throw IllegalStateException("Invalid move type: $newId")
            }
        } else if (id < GROUP9) {
            val newId = id - GROUP8

            val row = Game.ROWS - 1
            val col = Game.COLS - 1

            src = row to col
            dst = when (newId) {
                0 -> src.first - 1 to src.second - 1
                1 -> src.first - 1 to src.second
                else -> throw IllegalStateException("Invalid move type: $newId")
            }
        } else {
            throw IllegalArgumentException("Invalid move id: $id")
        }
    }

    /**
     * Returns a unique integer ID for this move, which can be used for indexing in neural network outputs.
     */
    fun id(): Int {
        if (src.first !in 0 until Game.ROWS || src.second !in 0 until Game.COLS ||
            dst.first !in max(0, src.first - 1)..min(Game.ROWS - 1, src.first + 1) ||
            dst.second !in max(0, src.second - 1)..min(Game.COLS - 1, src.second + 1) ||
            dst == src
        ) {
            throw IllegalStateException("move is not valid: $this")
        }

        val diff = dst.first - src.first to dst.second - src.second

        return when (src.first) {
            // group1
            in 1 until Game.ROWS - 1 if src.second in 1 until Game.COLS - 1 -> {
                val baseId = ((src.first - 1) * (Game.COLS - 2) + src.second - 1) * 6
                baseId + when (diff) {
                    1 to -1 -> 0
                    1 to 0 -> 1
                    1 to 1 -> 2
                    -1 to -1 -> 3
                    -1 to 0 -> 4
                    -1 to 1 -> 5
                    else -> throw IllegalStateException("Invalid move: $this")
                }
            }
            // group2
            in 1 until Game.ROWS - 1 if src.second == 0 -> {
                val baseId = GROUP1 + (src.first - 1) * 4
                baseId + when (diff) {
                    1 to 0 -> 0
                    1 to 1 -> 1
                    -1 to 0 -> 2
                    -1 to 1 -> 3
                    else -> throw IllegalStateException("Invalid move: $this")
                }
            }
            // group3
            in 1 until Game.ROWS - 1 if src.second == Game.COLS - 1 -> {
                val baseId = GROUP2 + (src.first - 1) * 4
                baseId + when (diff) {
                    1 to -1 -> 0
                    1 to 0 -> 1
                    -1 to -1 -> 2
                    -1 to 0 -> 3
                    else -> throw IllegalStateException("Invalid move: $this")
                }
            }
            // group4
            0 if src.second in 1 until Game.COLS - 1 -> {
                val baseId = GROUP3 + (src.second - 1) * 3
                baseId + when (diff) {
                    1 to -1 -> 0
                    1 to 0 -> 1
                    1 to 1 -> 2
                    else -> throw IllegalStateException("Invalid move: $this")
                }
            }
            // group5
            Game.ROWS - 1 if src.second in 1 until Game.COLS - 1 -> {
                val baseId = GROUP4 + (src.second - 1) * 3
                baseId + when (diff) {
                    -1 to -1 -> 0
                    -1 to 0 -> 1
                    -1 to 1 -> 2
                    else -> throw IllegalStateException("Invalid move: $this")
                }
            }
            // group6
            0 if src.second == 0 -> {
                val baseId = GROUP5
                baseId + when (diff) {
                    1 to 0 -> 0
                    1 to 1 -> 1
                    else -> throw IllegalStateException("Invalid move: $this")
                }
            }
            // group7
            0 if src.second == Game.COLS - 1 -> {
                val baseId = GROUP6
                baseId + when (diff) {
                    1 to -1 -> 0
                    1 to 0 -> 1
                    else -> throw IllegalStateException("Invalid move: $this")
                }
            }
            // group8
            Game.ROWS - 1 if src.second == 0 -> {
                val baseId = GROUP7
                baseId + when (diff) {
                    -1 to 0 -> 0
                    -1 to 1 -> 1
                    else -> throw IllegalStateException("Invalid move: $this")
                }
            }
            // group9
            Game.ROWS - 1 if src.second == Game.COLS - 1 -> {
                val baseId = GROUP8
                baseId + when (diff) {
                    -1 to -1 -> 0
                    -1 to 0 -> 1
                    else -> throw IllegalStateException("Invalid move: $this")
                }
            }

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
