package io.github.amamic1803.breakthrough.agents

import io.github.amamic1803.breakthrough.agents.heuristics.Heuristic
import io.github.amamic1803.breakthrough.core.Game
import io.github.amamic1803.breakthrough.core.Move
import io.github.amamic1803.breakthrough.core.Player
import io.github.amamic1803.breakthrough.core.Status

class Minimax(val depth: Int, val heuristic: Heuristic) : Agent {
    override fun identifier(): String {
        return "Minimax(depth=$depth, heuristic=${heuristic.identifier()})"
    }

    override fun selectMove(gameState: Game): Move {

    }

    private fun maximizer(gameState: Game, depth: Int, alpha: Int, beta: Int): Int {
        if (gameState.status() != Status.ONGOING) {
            return when (gameState.status()) {
                Status.WHITE_WINS -> if (gameState.turn == Player.WHITE) Int.MAX_VALUE else Int.MIN_VALUE
                Status.BLACK_WINS -> if (gameState.turn == Player.BLACK) Int.MAX_VALUE else Int.MIN_VALUE
                Status.ONGOING -> throw IllegalStateException("Game is still ongoing")
            }
        } else if (depth == 0) {
            return heuristic.evaluate(gameState, gameState.turn)
        } else {
            var maxEval = Int.MIN_VALUE
            for (move in gameState.moves()) {
                val eval = minimizer(gameState.applyMove(move), depth - 1, alpha, beta)
                maxEval = maxOf(maxEval, eval)
                if (maxEval >= beta) {
                    break
                }
                alpha = maxOf(alpha, maxEval)
            }
            return maxEval
        }
    }

    private fun minimizer(gameState: Game, depth: Int, alpha: Int, beta: Int): Int {
    }
}
