package io.github.amamic1803.breakthrough.agents

import io.github.amamic1803.breakthrough.agents.heuristics.Combined
import io.github.amamic1803.breakthrough.agents.heuristics.Heuristic
import io.github.amamic1803.breakthrough.agents.heuristics.Mobility
import io.github.amamic1803.breakthrough.agents.heuristics.SidesProximity
import io.github.amamic1803.breakthrough.core.Game
import io.github.amamic1803.breakthrough.core.Move
import io.github.amamic1803.breakthrough.core.Player
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.yield
import kotlin.math.max
import kotlin.math.min

class Minimax(
    var depth: Int = 5,
    var heuristic: Heuristic = Combined(
        Pair(SidesProximity(), 0.2),
        Pair(Mobility(), 1.0)
    )
) : Agent() {
    companion object {
        private const val IDENTIFIER: String = "Minimax"
    }

    private var exploredNodes: Int = 0

    override fun identifier(): String {
        return IDENTIFIER
    }

    override suspend fun selectMove(gameState: Game): Move {
        val bestMoves: MutableList<Move> = mutableListOf()
        var bestValue = Double.NEGATIVE_INFINITY
        val moves = gameState.movesAll(gameState.turn)

        for (move in moves) {
            val newGameState = gameState.copy()
            newGameState.move(move)
            val moveValue = minimax(newGameState, gameState.turn, depth = 1)
            if (moveValue == bestValue) {
                bestMoves.add(move)
            } else if (moveValue > bestValue) {
                bestValue = moveValue
                bestMoves.clear()
                bestMoves.add(move)
            }
        }

        return bestMoves.randomOrNull()
            ?: throw IllegalStateException("No valid moves found for player ${gameState.turn} in state $gameState")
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

        val winner = gameState.winner()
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

        if (maximizingPlayer == gameState.turn) {
            var maxVal = alpha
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
            var minVal = beta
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
