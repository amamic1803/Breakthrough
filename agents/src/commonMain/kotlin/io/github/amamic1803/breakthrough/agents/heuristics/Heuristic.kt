package io.github.amamic1803.breakthrough.agents.heuristics

import io.github.amamic1803.breakthrough.core.Game
import io.github.amamic1803.breakthrough.core.Player

/**
 * An interface representing a heuristic evaluation function for the Breakthrough game.
 * Heuristics are used to evaluate the favorability of a game state for a player.
 */
interface Heuristic {
    /**
     * The minimum possible score that this heuristic can return.
     * This is used to normalize scores when combining multiple heuristics.
     * It can be an estimate if it is hard to determine the exact minimum score.
     */
    fun minimum(): Double

    /**
     * The maximum possible score that this heuristic can return.
     * This is used to normalize scores when combining multiple heuristics.
     * It can be an estimate if it is hard to determine the exact maximum score.
     */
    fun maximum(): Double

    /**
     * Returns a unique identifier for the heuristic.
     *
     * @return A string representing the heuristic's identifier.
     */
    fun identifier(): String

    /**
     * Returns a human-readable description of the heuristic.
     *
     * @return A string describing the heuristic.
     */
    fun description(): String

    /**
     * Evaluates the given game state and returns a score representing how favorable the state is for the player.
     *
     * @param gameState The current state of the game to evaluate.
     * @param player The player for whom the game state is being evaluated (does not have to be the player whose turn it is).
     * @return A score representing the favorability of the game state for the player. Higher scores indicate more favorable states.
     */
    fun evaluate(gameState: Game, player: Player): Double
}
