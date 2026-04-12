package io.github.amamic1803.breakthrough.agents

import io.github.amamic1803.breakthrough.agents.heuristics.Heuristic
import io.github.amamic1803.breakthrough.core.Game
import io.github.amamic1803.breakthrough.core.Move
import io.github.amamic1803.breakthrough.core.Player
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.yield
import kotlin.math.max
import kotlin.math.min

class Minimax(val depth: Int = 5, val heuristic: Heuristic) : Agent {
    private var exploredNodes: Int = 0

    override fun identifier(): String {
        return "Minimax(d=$depth, h=${heuristic.identifier()})"
    }

    override suspend fun selectMove(gameState: Game): Move {
        val maximizingPlayer = gameState.turn
        val bestMoves: MutableList<Move> = mutableListOf()
        var bestValue = Double.NEGATIVE_INFINITY
        val moves = gameState.movesAll(maximizingPlayer)
            ?: throw IllegalStateException("No moves available for player $maximizingPlayer in state $gameState")

        for (move in moves) {
            val newGameState = gameState.copy()
            newGameState.move(move)
            val moveValue = minimax(newGameState, maximizingPlayer, depth = 1)
            if (moveValue == bestValue) {
                bestMoves.add(move)
            } else if (moveValue > bestValue) {
                bestValue = moveValue
                bestMoves.clear()
                bestMoves.add(move)
            }
        }

        return bestMoves.randomOrNull()
            ?: throw IllegalStateException("No valid moves found for player $maximizingPlayer in state $gameState")
    }

    suspend fun checkpoint() {
        exploredNodes++
        if (exploredNodes % 2048 == 0) {
            // On web/wasm this gives the event loop a chance to render and process input.
            currentCoroutineContext().ensureActive()
            yield()
        }
    }

    suspend fun minimax(
        gameState: Game,
        maximizingPlayer: Player,
        depth: Int = 0,
        alpha: Double = Double.NEGATIVE_INFINITY,
        beta: Double = Double.POSITIVE_INFINITY,
    ): Double {
        checkpoint()

        val winner = gameState.status().winner()
        if (winner != null) {
            return if (maximizingPlayer == winner) {
                Double.POSITIVE_INFINITY
            } else {
                Double.NEGATIVE_INFINITY
            }
        }

        if (depth == this.depth) {
            return heuristic.evaluate(gameState, maximizingPlayer)
        }

        val moves = gameState.movesAll(gameState.turn)
            ?: throw IllegalStateException("No moves available for player ${gameState.turn} in state $gameState")

        if (maximizingPlayer == gameState.turn) {
            var maxVal = Double.NEGATIVE_INFINITY
            for (move in moves) {
                val newGameState = gameState.copy()
                newGameState.move(move)
                val eval = minimax(newGameState, maximizingPlayer, depth + 1, maxVal, beta)
                maxVal = max(maxVal, eval)
                if (maxVal >= beta) {
                    return beta
                }
            }
            return maxVal
        } else {
            var minVal = Double.POSITIVE_INFINITY
            for (move in moves) {
                val newGameState = gameState.copy()
                newGameState.move(move)
                val eval = minimax(newGameState, maximizingPlayer, depth + 1, alpha, minVal)
                minVal = min(minVal, eval)
                if (minVal <= alpha) {
                    return alpha
                }
            }
            return minVal
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false

        other as Minimax

        if (depth != other.depth) return false
        if (heuristic != other.heuristic) return false

        return true
    }

    override fun hashCode(): Int {
        var result = depth
        result = 31 * result + heuristic.hashCode()
        return result
    }
}
