package io.github.amamic1803.breakthrough.agents

import io.github.amamic1803.breakthrough.core.Game
import io.github.amamic1803.breakthrough.core.Move

/**
 * An interface representing an agent that can play the Breakthrough game.
 */
abstract class Agent {
    /**
     * Returns a unique identifier for the agent.
     *
     * @return A string representing the agent's identifier.
     */
    abstract fun identifier(): String

    /**
     * Selects a move to play given the current game state.
     *
     * @param gameState The current state of the game.
     * @return The move selected by the agent.
     */
    abstract suspend fun selectMove(gameState: Game): Move

    /**
     * Determines whether this agent is equal to another object.
     * @param other The object to compare with this agent.
     * @return true if the other object is an Agent equal to this one, false otherwise.
     */
    abstract override fun equals(other: Any?): Boolean

    /**
     * Returns a hash code value for the agent.
     * @return A hash code value for this agent.
     */
    abstract override fun hashCode(): Int
}
