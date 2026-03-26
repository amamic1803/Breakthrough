package io.github.amamic1803.breakthrough.agents

import io.github.amamic1803.breakthrough.core.Game
import io.github.amamic1803.breakthrough.core.Move

/**
 * An interface representing an agent that can play the Breakthrough game.
 */
interface Agent {
    /**
     * Returns a unique identifier for the agent.
     *
     * @return A string representing the agent's identifier.
     */
    fun identifier(): String

    /**
     * Selects a move to play given the current game state.
     *
     * @param gameState The current state of the game.
     * @return The move selected by the agent.
     */
    fun selectMove(gameState: Game): Move
}
