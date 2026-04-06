package io.github.amamic1803.breakthrough.agents

import io.github.amamic1803.breakthrough.core.Game
import io.github.amamic1803.breakthrough.core.Move

class Human : Agent {
    override fun identifier(): String {
        return "Human"
    }

    override fun selectMove(gameState: Game): Move {
        TODO("Not yet implemented")
    }
}