package io.github.amamic1803.breakthrough.agents.heuristics

import io.github.amamic1803.breakthrough.core.Game
import io.github.amamic1803.breakthrough.core.Game.Companion.reverseBits
import io.github.amamic1803.breakthrough.core.Player


class LineCompletion : Heuristic() {
    companion object {
        // minimum and maximum are calculated by hand for 8x8 board,
        // additionally, they are not exact, but rather rough estimates
        private const val MINIMUM =
            4.0 * 3.0 * 16.0 * 2.0  // each piece is matched only alone, 4 masks, 3 matches per mask, 16 pieces, minimum score of 2 for each match
        private const val MAXIMUM =
            (14.0 + 14.0 + 8.0 + 8.0) * 2.0 + (8.0 + 8.0 + 10.0 + 10.0) * 6.0 + (8.0 + 8.0 + 4.0 + 4.0) * 12.0  // matching 1 piece -> 14+14 diagonal, 8 horizontal, 8 vertical, matching 2 pieces -> 10+10 diagonal, 8 horizontal, 8 vertical, matching 3 pieces -> 4+4 diagonal, 8 horizontal, 8 vertical
        private const val IDENTIFIER = "LineCompletion"
        private const val DESCRIPTION =
            "Evaluates lines of 3 positions horizontally, vertically and diagonally. For each try, the score is given by how many player's pieces are in these positions. This heuristic encourages the player to create lines of pieces, which can lead to winning positions."
        private const val HORIZONTAL_MASK: ULong = 0x0000000000000007uL
        private const val VERTICAL_MASK: ULong = 0x0000000000010101uL
        private const val DIAGONAL_RIGHT_MASK: ULong = 0x0000000000040201uL
        private const val DIAGONAL_LEFT_MASK: ULong = 0x0000000000010204uL
    }

    override fun minimum(): Double {
        return MINIMUM
    }

    override fun maximum(): Double {
        return MAXIMUM
    }

    override fun identifier(): String {
        return IDENTIFIER
    }

    override fun description(): String {
        return DESCRIPTION
    }

    override suspend fun evaluate(gameState: Game, player: Player): Double {
        val piecesBitboard: ULong = when (gameState.turn) {
            Player.WHITE -> {
                when (player) {
                    Player.WHITE -> gameState.currentPiecesBitboard
                    Player.BLACK -> gameState.opponentPiecesBitboard
                }
            }

            Player.BLACK -> {
                when (player) {
                    Player.WHITE -> reverseBits(gameState.opponentPiecesBitboard)
                    Player.BLACK -> reverseBits(gameState.currentPiecesBitboard)
                }
            }
        }
        var score = 0.0

        var mask = VERTICAL_MASK
        repeat(Game.COLS * (Game.ROWS - 2)) {
            val count = (piecesBitboard and mask).countOneBits()
            score += count * (count + 1)
            mask = mask shl 1
        }

        mask = HORIZONTAL_MASK
        repeat(Game.ROWS) {
            repeat(Game.COLS - 2) {
                val count = (piecesBitboard and mask).countOneBits()
                score += count * (count + 1)
                mask = mask shl 1
            }
            mask = mask shl 2
        }

        mask = DIAGONAL_RIGHT_MASK
        repeat(Game.ROWS - 2) {
            repeat(Game.COLS - 2) {
                val count = (piecesBitboard and mask).countOneBits()
                score += count * (count + 1)
                mask = mask shl 1
            }
            mask = mask shl 2
        }

        mask = DIAGONAL_LEFT_MASK
        repeat(Game.ROWS - 2) {
            repeat(Game.COLS - 2) {
                val count = (piecesBitboard and mask).countOneBits()
                score += count * (count + 1)
                mask = mask shl 1
            }
            mask = mask shl 2
        }

        return score
    }

    override fun copy(): LineCompletion {
        return LineCompletion()
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false
        return true
    }

    override fun hashCode(): Int {
        return this::class.hashCode()
    }
}
