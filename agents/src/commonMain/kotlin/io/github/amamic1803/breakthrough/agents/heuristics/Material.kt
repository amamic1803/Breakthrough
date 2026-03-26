package io.github.amamic1803.breakthrough.agents.heuristics

import io.github.amamic1803.breakthrough.core.Game
import io.github.amamic1803.breakthrough.core.Player


class Material : Heuristic {
    companion object {
        const val MINIMUM: Double = 0.0
        const val MAXIMUM: Double = 2.0 * Game.COLS
        const val IDENTIFIER: String = "Material"
        const val DESCRIPTION: String = "The number of pieces the player has on the board."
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
            Player.WHITE -> gameState.whitePieces.countOneBits().toDouble()
            Player.BLACK -> gameState.blackPieces.countOneBits().toDouble()
            Player.NONE -> throw IllegalArgumentException("Player.NONE is not a valid player for evaluation")
        }
    }
}
