package io.github.amamic1803.breakthrough.agents.heuristics

import io.github.amamic1803.breakthrough.core.Game
import io.github.amamic1803.breakthrough.core.Player
import kotlin.math.min


class CornersProximity : Heuristic() {
    companion object {
        // minimum and maximum values are hand calculated for 8x8 board
        private const val MINIMUM =
            4 * (1.0 / (1.0 + 4.0) + 1.0 / (1.0 + 6.0) + 2.0 * 1.0 / (1.0 + 5.0))
        private const val MAXIMUM = 4 * (1.0 + 2.0 * 1.0 / (1.0 + 1.0) + 1.0 / (1.0 + 2.0))
        private const val IDENTIFIER = "CornersProximity"
        private const val DESCRIPTION =
            "The proximity of the player's pieces to the nearest corner of the board. The closer the pieces are to the corner, the higher the score."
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
            val firstRev = Game.ROWS - 1 - piece.first
            val secondRev = Game.COLS - 1 - piece.second
            return acc + 1.0 / (1.0 + min(
                min(
                    min(
                        piece.first + piece.second,  // bottom left corner
                        piece.first + secondRev  // bottom right corner
                    ),
                    firstRev + piece.second  // top left corner
                ),
                firstRev + secondRev  // top right corner
            ))
        }
    }

    override fun copy(): CornersProximity {
        return CornersProximity()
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
