package io.github.amamic1803.breakthrough.agents.heuristics

import io.github.amamic1803.breakthrough.core.Game
import io.github.amamic1803.breakthrough.core.Player

class OwnBackRankCount : Heuristic() {
    companion object {
        private const val MINIMUM = 0.0
        private const val MAXIMUM = Game.COLS.toDouble()
        private const val IDENTIFIER = "OwnBackRankCount"
        private const val DESCRIPTION =
            "The number of pieces in the player's own back rank, with higher scores for less pieces in the back rank."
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
        val count = if (player == gameState.turn) {
            (gameState.currentPiecesBitboard and 0x00000000000000FFuL).countOneBits()
        } else {
            (gameState.opponentPiecesBitboard and 0xFF00000000000000uL).countOneBits()
        }
        return MAXIMUM - count.toDouble()
    }

    override fun copy(): OwnBackRankCount {
        return OwnBackRankCount()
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
