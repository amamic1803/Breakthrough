package io.github.amamic1803.breakthrough.agents.heuristics

import io.github.amamic1803.breakthrough.core.Game
import io.github.amamic1803.breakthrough.core.Player

class Mobility : Heuristic {
    companion object {
        private const val MINIMUM: Double = 0.0
        private const val MAXIMUM: Double = 2.0 * Game.COLS * 3.0
        private const val IDENTIFIER: String = "Mobility"
        private const val DESCRIPTION: String = "The number of legal moves available to the player."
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
        return gameState.movesAll(player)?.asSequence()?.count()?.toDouble() ?: 0.0
    }
}
