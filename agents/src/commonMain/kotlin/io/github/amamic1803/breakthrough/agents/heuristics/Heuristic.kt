package io.github.amamic1803.breakthrough.agents.heuristics

import io.github.amamic1803.breakthrough.core.Game
import io.github.amamic1803.breakthrough.core.Player

/**
 * An abstract class representing a heuristic evaluation function for the Breakthrough game.
 * Heuristics are used to evaluate the favorability of a game state for a player.
 */
abstract class Heuristic {
    /**
     * The minimum possible score that this heuristic can return.
     * This is used to normalize scores when combining multiple heuristics.
     * It can be an estimate if it is hard to determine the exact minimum score.
     */
    abstract fun minimum(): Double

    /**
     * The maximum possible score that this heuristic can return.
     * This is used to normalize scores when combining multiple heuristics.
     * It can be an estimate if it is hard to determine the exact maximum score.
     */
    abstract fun maximum(): Double

    /**
     * Returns a unique identifier for the heuristic.
     *
     * @return A string representing the heuristic's identifier.
     */
    abstract fun identifier(): String

    /**
     * Returns a human-readable description of the heuristic.
     *
     * @return A string describing the heuristic.
     */
    abstract fun description(): String

    /**
     * Evaluates the given game state and returns a score representing how favorable the state is for the player.
     *
     * @param gameState The current state of the game to evaluate.
     * @param player The player for whom the game state is being evaluated (does not have to be the player whose turn it is).
     * @return A score representing the favorability of the game state for the player. Higher scores indicate more favorable states.
     */
    abstract suspend fun evaluate(gameState: Game, player: Player): Double

    /**
     * Creates and returns a copy of this heuristic. This is useful for algorithms that need to modify heuristics without affecting the original instance.
     *
     * @return A new instance of the heuristic that is a copy of this one.
     */
    abstract fun copy(): Heuristic

    /**
     * Determines whether this heuristic is equal to another object.
     * @param other The object to compare with this heuristic.
     * @return true if the other object is a [Heuristic] equal to this one, false otherwise.
     */
    abstract override fun equals(other: Any?): Boolean

    /**
     * Returns a hash code value for the heuristic.
     * @return A hash code value for this heuristic.
     */
    abstract override fun hashCode(): Int
}
