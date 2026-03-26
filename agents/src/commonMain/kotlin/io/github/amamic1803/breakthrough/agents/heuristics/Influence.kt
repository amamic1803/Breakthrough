package io.github.amamic1803.breakthrough.agents.heuristics

import io.github.amamic1803.breakthrough.core.Game
import io.github.amamic1803.breakthrough.core.Player

class Influence : Heuristic {
    companion object {
        const val IDENTIFIER: String = "Influence"
        const val DESCRIPTION: String = "The number of pieces the player has on the board, plus the number of legal moves available to the player."
    }

    override fun minimum(): Double {
        TODO("Not yet implemented")
    }

    override fun maximum(): Double {
        TODO("Not yet implemented")
    }

    override fun identifier(): String {
        TODO("Not yet implemented")
    }

    override fun description(): String {
        TODO("Not yet implemented")
    }

    override fun evaluate(gameState: Game, player: Player): Double {
        return gameState.movesAllBitboard(player)?.countOneBits() ?: 0L.toDouble()
    }
}
