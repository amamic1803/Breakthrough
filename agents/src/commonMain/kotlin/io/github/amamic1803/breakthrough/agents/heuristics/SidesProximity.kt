package io.github.amamic1803.breakthrough.agents.heuristics

import io.github.amamic1803.breakthrough.core.Game
import io.github.amamic1803.breakthrough.core.Player
import kotlin.math.min


class SidesProximity : Heuristic() {
    companion object {
        private const val MINIMUM = 2.0 * Game.COLS / (1.0 + Game.COLS / 2.0)
        private const val MAXIMUM = 2.0 * Game.COLS
        private const val IDENTIFIER = "SidesProximity"
        private const val DESCRIPTION =
            "The proximity of the player's pieces to the sides of the board. The closer the pieces are to the sides, the higher the score."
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
        return gameState.pieces(player).asSequence().fold(0.0) { acc, piece ->
            acc + 1.0 / (1.0 + min(piece.second, Game.COLS - 1 - piece.second))
        }
    }

    override fun copy(): SidesProximity {
        return SidesProximity()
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
