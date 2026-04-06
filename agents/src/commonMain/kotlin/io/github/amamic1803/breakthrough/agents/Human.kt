package io.github.amamic1803.breakthrough.agents

import io.github.amamic1803.breakthrough.core.Game
import io.github.amamic1803.breakthrough.core.Move

class Human : Agent {
    override fun identifier(): String {
        return "Human"
    }

    override fun selectMove(gameState: Game): Move {
        throw NotImplementedError("Human agent can't select moves programmatically as moves are made by user input. This method should not be called for Human agent.")
    }
}
