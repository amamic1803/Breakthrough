package io.github.amamic1803.breakthrough.agents.heuristics

import io.github.amamic1803.breakthrough.core.Game
import io.github.amamic1803.breakthrough.core.Player


class Influence : Heuristic() {
    companion object {
        private const val MINIMUM: Double = 0.0
        private const val MAXIMUM: Double = 2.0 * Game.COLS * 3.0
        private const val IDENTIFIER: String = "Influence"
        private const val DESCRIPTION: String =
            "The number of tiles the player's pieces can move to, including captures."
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
        return gameState.movesAllBitboard(player)?.countOneBits()?.toDouble() ?: 0.0
    }

    override fun copy(): Influence {
        return Influence()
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
