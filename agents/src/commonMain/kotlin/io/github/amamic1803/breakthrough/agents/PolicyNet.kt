package io.github.amamic1803.breakthrough.agents

import io.github.amamic1803.breakthrough.agents.shared.OnnxPredictor
import io.github.amamic1803.breakthrough.agents.shared.ResourceLoader
import io.github.amamic1803.breakthrough.core.Game
import io.github.amamic1803.breakthrough.core.Move


class PolicyNet : Agent() {
    private companion object {
        private const val IDENTIFIER: String = "PolicyNet"
    }

    private var predictor: OnnxPredictor? = null

    override fun identifier(): String {
        return IDENTIFIER
    }

    override suspend fun selectMove(gameState: Game): Move {
        val outputData = predict(gameState)

        // mask + argmax

        val legalMoves = gameState.movesAll(gameState.turn)

        var bestMoveIndex = -1
        var bestMoveValue = Float.NEGATIVE_INFINITY
        for (legalMove in legalMoves) {
            val moveIndex = legalMove.id()
            val moveValue = outputData[moveIndex]
            if (moveValue > bestMoveValue) {
                bestMoveValue = moveValue
                bestMoveIndex = moveIndex
            }
        }

        require(bestMoveIndex != -1) { "No legal moves found in the output data." }

        return Move(bestMoveIndex)
    }

    private suspend fun loadModel() {
        if (predictor == null) {
            val bytes = ResourceLoader.readBytes("models/policy_network_0030000.onnx")
            predictor = OnnxPredictor(
                modelBytes = bytes
            )
        }
    }

    private suspend fun predict(gameState: Game): FloatArray {
        loadModel()
        val inputData = listOf(gameState.state())
        val inputShapes = listOf(longArrayOf(1, 2, 8, 8))
        val inputNames = listOf("board")
        val outputNames = listOf("policy")
        val outputData = predictor!!.predict(
            inputData = inputData,
            inputShapes = inputShapes,
            inputNames = inputNames,
            outputNames = outputNames
        )
        return outputData[0]
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false
        return true
    }

    override fun hashCode(): Int {
        return this::class.hashCode()
    }
}
