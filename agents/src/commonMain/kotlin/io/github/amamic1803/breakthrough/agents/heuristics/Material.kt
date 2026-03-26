package io.github.amamic1803.breakthrough.agents.heuristics

import io.github.amamic1803.breakthrough.core.Game
import io.github.amamic1803.breakthrough.core.Player


class Material : Heuristic {
    companion object {
        private const val MINIMUM: Double = 0.0
        private const val MAXIMUM: Double = 2.0 * Game.COLS
        private const val IDENTIFIER: String = "Material"
        private const val DESCRIPTION: String = "The number of pieces the player has on the board."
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

    override fun evaluate(gameState: Game, player: Player): Double {
        return when (player) {
            Player.WHITE -> gameState.whitePiecesBitboard.countOneBits().toDouble()
            Player.BLACK -> gameState.blackPiecesBitboard.countOneBits().toDouble()
            Player.NONE -> throw IllegalArgumentException("Player.NONE is not a valid player for evaluation")
        }
    }
}
