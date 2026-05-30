package io.github.amamic1803.breakthrough.agents

import io.github.amamic1803.breakthrough.agents.shared.OnnxPredictor
import io.github.amamic1803.breakthrough.agents.shared.ResourceLoader
import io.github.amamic1803.breakthrough.core.Game
import io.github.amamic1803.breakthrough.core.Move
import kotlin.math.exp
import kotlin.math.round
import kotlin.math.sqrt

class AlphaZero(val iterations: Int = 800, val c: Double = sqrt(2.0)) : Agent {
    private var predictor: OnnxPredictor? = null

    override fun identifier(): String {
        return "AlphaZero(iters=$iterations, c=${round(c * 100.0) / 100.0})"
    }

    override suspend fun selectMove(gameState: Game): Move {
        val root = Node(gameState)
        root.expand()

        val path: MutableList<Node> = mutableListOf()
        val childrenPuctValues: MutableList<Double> = mutableListOf()
        val maxChildren: MutableList<Node> = mutableListOf()
        repeat(iterations) {
            path.clear()
            path.add(root)

            // find leaf
            var lastNode = path.last()
            while (!lastNode.isLeaf()) {
                val childrenVisitSumSqrt = sqrt(lastNode.children!!.sumOf { it.visits }.toDouble())
                childrenPuctValues.clear()
                for (child in lastNode.children!!) {
                    if (child.visits == 0) {
                        childrenPuctValues.add(Double.POSITIVE_INFINITY)
                    } else {
                        val uctValue = -child.meanValue() + child.prior * childrenVisitSumSqrt / (1 + child.visits)
                        childrenPuctValues.add(uctValue)
                    }
                }
                val maxPuct = childrenPuctValues.maxOrNull() ?: Double.NEGATIVE_INFINITY
                maxChildren.clear()
                for (i in lastNode.children!!.indices) {
                    if (childrenPuctValues[i] == maxPuct) {
                        maxChildren.add(lastNode.children!![i])
                    }
                }
                val bestChild = maxChildren.random()
                path.add(bestChild)
                lastNode = bestChild
            }

            // find value
            val winner = lastNode.state.winner()
            var value = if (winner != null) {
                -1.0
            } else {
                lastNode.expand()
            }

            // backpropagation
            for (node in path.asReversed()) {
                node.visits++
                node.totalValue += value
                value = -value
            }
        }

        // argmax visit count
        val bestMoves: MutableList<Move> = mutableListOf()
        var bestVisitCount = -1
        for (i in root.children!!.indices) {
            val child = root.children!![i]
            if (child.visits > bestVisitCount) {
                bestVisitCount = child.visits
                bestMoves.clear()
                bestMoves.add(root.moves!![i].first)
            } else if (child.visits == bestVisitCount) {
                bestMoves.add(root.moves!![i].first)
            }
        }

        return bestMoves.random()
    }

    private suspend fun loadModel() {
        if (predictor == null) {
            val bytes = ResourceLoader.readBytes("models/policy_value_network_0000520.onnx")
            predictor = OnnxPredictor(
                modelBytes = bytes
            )
        }
    }

    private suspend fun predict(gameState: Game): Pair<FloatArray, Float> {
        loadModel()
        val inputData = listOf(gameState.state())
        val inputShapes = listOf(longArrayOf(1, 2, 8, 8))
        val inputNames = listOf("board")
        val outputNames = listOf("policy", "value")
        val outputData = predictor!!.predict(
            inputData = inputData,
            inputShapes = inputShapes,
            inputNames = inputNames,
            outputNames = outputNames
        )
        val policyLogits = outputData[0]
        val value = outputData[1][0]
        return policyLogits to value
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false

        other as AlphaZero

        if (iterations != other.iterations) return false
        if (c != other.c) return false

        return true
    }

    override fun hashCode(): Int {
        var result = iterations
        result = 31 * result + c.hashCode()
        return result
    }

    private inner class Node {
        val state: Game
        val prior: Double
        var totalValue: Double
        var visits: Int
        var children: MutableList<Node>? = null
        var moves: List<Pair<Move, Int>>? = null

        constructor(state: Game, prior: Double = 1.0, totalValue: Double = 0.0, visits: Int = 0) {
            this.state = state
            this.prior = prior
            this.totalValue = totalValue
            this.visits = visits
        }

        fun meanValue(): Double {
            return totalValue / visits
        }

        suspend fun expand(): Double {
            moves = state.movesAll(state.turn).asSequence().map { it to it.id() }.toList()

            val (policyLogits, value) = predict(state)

            val policyLogitsMasked = MutableList(policyLogits.size) { Double.NEGATIVE_INFINITY }
            for ((_, id) in moves!!) {
                policyLogitsMasked[id] = policyLogits[id].toDouble()
            }

            // softmax
            val maxLogit = policyLogitsMasked.maxOrNull() ?: Double.NEGATIVE_INFINITY
            val expValues = policyLogitsMasked.map { logit ->
                if (logit.isFinite()) exp(logit - maxLogit) else 0.0
            }
            val sumExp = expValues.sum().takeIf { it > 0.0 } ?: 1.0
            val moveProbs = expValues.map { it / sumExp }

            children = mutableListOf()
            for ((move, id) in moves) {
                val newState = state.copy()
                newState.move(move)
                children!!.add(Node(newState, moveProbs[id]))
            }

            return value.toDouble()
        }

        fun isLeaf(): Boolean {
            return children == null
        }
    }
}
