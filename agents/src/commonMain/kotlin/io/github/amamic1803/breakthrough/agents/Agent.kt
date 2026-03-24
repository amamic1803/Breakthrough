package io.github.amamic1803.breakthrough.agents

import io.github.amamic1803.breakthrough.core.Game
import io.github.amamic1803.breakthrough.core.Move

interface Agent {
    /**
     * Selects a move to play given the current game state.
     *
     * @param gameState The current state of the game.
     * @return The move selected by the agent.
     */
    fun selectMove(gameState: Game): Move
}
