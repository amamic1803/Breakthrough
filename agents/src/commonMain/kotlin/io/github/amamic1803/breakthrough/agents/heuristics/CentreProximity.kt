package io.github.amamic1803.breakthrough.agents.heuristics

import io.github.amamic1803.breakthrough.core.Game
import io.github.amamic1803.breakthrough.core.Player
import kotlin.math.abs


class CentreProximity : Heuristic() {
    companion object {
        // minimum and maximum values are hand calculated for 8x8 board
        private const val MINIMUM =
            4 * (1.0 / (1.0 + 0.5 + 0.5) + 2 * 1.0 / (1.0 + 0.5 + 1.5) + 1.0 / (1.0 + 1.5 + 1.5))
        private const val MAXIMUM =
            4 * (1.0 / (1.0 + 2.5 + 2.5) + 2 * 1.0 / (1.0 + 2.5 + 3.5) + 1.0 / (1.0 + 3.5 + 3.5))
        private const val IDENTIFIER = "CentreProximity"
        private const val DESCRIPTION =
            "The proximity of the player's pieces to the centre of the board. The closer the pieces are to the centre, the higher the score."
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
            acc + 1.0 / (1.0 + abs(piece.first - (Game.ROWS - 1.0) / 2.0) + abs(piece.second - (Game.COLS - 1.0) / 2.0))
        }
    }

    override fun copy(): CentreProximity {
        return CentreProximity()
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
