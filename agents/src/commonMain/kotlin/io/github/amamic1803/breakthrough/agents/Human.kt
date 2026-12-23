package io.github.amamic1803.breakthrough.agents

import io.github.amamic1803.breakthrough.core.Game
import io.github.amamic1803.breakthrough.core.Move

class Human : Agent() {
    companion object {
        private const val IDENTIFIER: String = "Human"
    }
    override fun identifier(): String {
        return IDENTIFIER
    }

    override suspend fun selectMove(gameState: Game): Move {
        throw NotImplementedError("Human agent can't select moves programmatically as moves are made by user input. This method should not be called for Human agent.")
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
