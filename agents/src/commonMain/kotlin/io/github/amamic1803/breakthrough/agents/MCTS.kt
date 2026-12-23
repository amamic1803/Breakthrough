package io.github.amamic1803.breakthrough.agents

import io.github.amamic1803.breakthrough.core.Game
import io.github.amamic1803.breakthrough.core.Move
import io.github.amamic1803.breakthrough.core.Player
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.yield
import kotlin.math.ln
import kotlin.math.sqrt

class MCTS(var iterations: Int = 1000) : Agent() {
    companion object {
        private const val IDENTIFIER: String = "MCTS"
    }

    override fun identifier(): String {
        return IDENTIFIER
    }

    override suspend fun selectMove(gameState: Game): Move {
        if (gameState.winner() != null) {
            throw IllegalStateException("Game is already over")
        }
        val root = MCTSNode(gameState)
        root.expand()
        val path: MutableList<MCTSNode> = mutableListOf()
        for (i in 0 until iterations) {
            if (i % 16 == 0) {
                // On web/wasm this gives the event loop a chance to render and process input.
                currentCoroutineContext().ensureActive()
                yield()
            }

            path.clear()
            path.add(root)

            // find leaf
            var lastNode = path.last()
            while (!lastNode.isLeaf()) {
                val lastNodeVisitsLn = ln(lastNode.visits.toDouble())
                val bestChild = lastNode.children!!.maxBy { child ->
                    if (child.visits == 0) {
                        Double.POSITIVE_INFINITY
                    } else {
                        -child.meanValue() + sqrt(2 * lastNodeVisitsLn / child.visits.toDouble())
                    }
                }
                path.add(bestChild)
                lastNode = bestChild
            }

            // find value
            val winner = lastNode.state.winner()
            var value = if (winner != null) {
                -1.0
            } else {
                // non-terminal

                // if not first visit, expand node
                if (lastNode.visits != 0) {
                    lastNode.expand()
                    lastNode = lastNode.children!!.random()  // choose random, since all have same uct
                    path.add(lastNode)
                }

                lastNode.rollout()
            }

            // backpropagation
            for (j in path.indices.reversed()) {
                path[j].visits += 1
                path[j].totalValue += value
                value = -value
            }
        }

        val moves = root.state.movesAll(root.state.turn).asSequence().toList()
        val maxIndex = root.children!!.indices.maxBy { i -> root.children!![i].visits }
        return moves[maxIndex]
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false

        other as MCTS

        return iterations == other.iterations
    }

    override fun hashCode(): Int {
        return iterations
    }
}

private class MCTSNode {
    var totalValue: Double
    var visits: Int
    private val randomAgent: Random
    val state: Game
    var children: MutableList<MCTSNode>? = null

    constructor(state: Game, randomAgent: Random = Random(), totalValue: Double = 0.0, visits: Int = 0) {
        this.totalValue = totalValue
        this.visits = visits
        this.randomAgent = randomAgent
        this.state = state
    }

    fun meanValue(): Double {
        return if (visits == 0) {
            Double.POSITIVE_INFINITY
        } else {
            totalValue / visits
        }
    }

    fun expand() {
        children = mutableListOf()
        for (move in state.movesAll(state.turn)) {
            val newState = state.copy()
            newState.move(move)
            children?.add(MCTSNode(newState, randomAgent))
        }
    }

    fun isLeaf(): Boolean {
        return children == null
    }

    suspend fun rollout(): Double {
        val copyState = state.copy()
        var winner: Player? = copyState.winner()
        while (winner == null) {
            val move = randomAgent.selectMove(copyState)
            copyState.move(move)
            winner = copyState.winner()
        }
        return if (winner == state.turn) {
            1.0
        } else {
            -1.0
        }
    }
}
