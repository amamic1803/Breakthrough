package io.github.amamic1803.breakthrough.agents.heuristics

import io.github.amamic1803.breakthrough.core.Game
import io.github.amamic1803.breakthrough.core.Player


class VictoryRankProximity : Heuristic() {
    companion object {
        private const val MINIMUM = Game.COLS * (1.0 / (Game.ROWS - 1.0) + 1.0 / (Game.ROWS - 2.0))
        private const val MAXIMUM = Game.COLS * (1.0 / 1.0 + 1.0 / 2.0)
        private const val IDENTIFIER = "VictoryRankProximity"
        private const val DESCRIPTION =
            "The proximity of pieces to the opponent's back rank, with higher scores for pieces closer to the opponent's back rank."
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
        return if (player == Player.WHITE) {
            gameState.pieces(player).asSequence().fold(0.0) { acc, piece ->
                acc + 1.0 / (Game.ROWS - 1 - piece.first)
            }
        } else {
            gameState.pieces(player).asSequence().fold(0.0) { acc, piece ->
                acc + 1.0 / piece.first
            }
        }
    }

    override fun copy(): VictoryRankProximity {
        return VictoryRankProximity()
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
