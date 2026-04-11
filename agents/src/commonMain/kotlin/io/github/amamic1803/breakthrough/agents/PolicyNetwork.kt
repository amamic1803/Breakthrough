package io.github.amamic1803.breakthrough.agents

import io.github.amamic1803.breakthrough.agents.onnx.OnnxPredictor
import io.github.amamic1803.breakthrough.core.Game
import io.github.amamic1803.breakthrough.core.Move


class PolicyNetwork : Agent {
    private val predictor = OnnxPredictor(modelBytes = loadModelBytes())

    override fun identifier(): String {
        return "PolicyNetwork"
    }

    override suspend fun selectMove(gameState: Game): Move {
        val inputData = gameState.state()
        val outputData = predictor.predict(inputData)

        // mask + argmax

        val legalMoves = gameState.movesAll(gameState.turn)
        require(legalMoves != null) { "No legal moves available for the current game state." }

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

    private fun loadModelBytes(): ByteArray {
        // Load the ONNX model bytes from resources or file system
        // This is a placeholder implementation and should be replaced with actual loading logic
        return ByteArray(0) // Replace with actual model bytes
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
