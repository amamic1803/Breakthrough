package io.github.amamic1803.breakthrough.agents.heuristics

import io.github.amamic1803.breakthrough.agents.shared.OnnxPredictor
import io.github.amamic1803.breakthrough.agents.shared.ResourceLoader
import io.github.amamic1803.breakthrough.core.Game
import io.github.amamic1803.breakthrough.core.Player

class ValueNetwork : Heuristic() {
    companion object {
        private const val MINIMUM: Double = -1.0
        private const val MAXIMUM: Double = 1.0
        private const val IDENTIFIER: String = "ValueNetwork"
        private const val DESCRIPTION: String =
            "A value network that estimates the probability of winning for the specified player from the given game state."
    }

    private var predictor: OnnxPredictor? = null

    private suspend fun loadModel() {
        if (predictor == null) {
            val bytes = ResourceLoader.readBytes("models/value_network_0000130.onnx")
            predictor = OnnxPredictor(
                modelBytes = bytes
            )
        }
    }

    private suspend fun predict(gameState: Game): Float {
        loadModel()
        val inputData = listOf(gameState.state())
        val inputShapes = listOf(longArrayOf(1, 2, 8, 8))
        val inputNames = listOf("board")
        val outputNames = listOf("value")
        val outputData = predictor!!.predict(
            inputData = inputData,
            inputShapes = inputShapes,
            inputNames = inputNames,
            outputNames = outputNames
        )
        return outputData[0][0]
    }

    override fun minimum(): Double {
        return MINIMUM
    }

    override fun maximum(): Double {
        return MAXIMUM
    }

    override fun identifier(): String {
        return IDENTIFIER
    }

    override fun description(): String {
        return DESCRIPTION
    }

    override suspend fun evaluate(
        gameState: Game,
        player: Player
    ): Double {
        val value = predict(gameState).toDouble()

        return if (player == gameState.turn) {
            value
        } else {
            -value
        }
    }

    override fun copy(): Heuristic {
        val copy = ValueNetwork()
        copy.predictor = this.predictor
        return copy
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false

        other as ValueNetwork

        return predictor == other.predictor
    }

    override fun hashCode(): Int {
        return predictor?.hashCode() ?: 0
    }
}
