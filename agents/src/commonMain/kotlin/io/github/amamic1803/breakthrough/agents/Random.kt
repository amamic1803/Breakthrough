package io.github.amamic1803.breakthrough.agents

import io.github.amamic1803.breakthrough.core.Game
import io.github.amamic1803.breakthrough.core.Move

class Random : Agent() {
    companion object {
        private const val IDENTIFIER: String = "Random"
    }

    override fun identifier(): String {
        return IDENTIFIER
    }

    override suspend fun selectMove(gameState: Game): Move {
        val moves = gameState.movesAll(gameState.turn).asSequence().toList()
        return moves.randomOrNull()
            ?: throw IllegalStateException("No moves available for player ${gameState.turn} in state $gameState")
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
