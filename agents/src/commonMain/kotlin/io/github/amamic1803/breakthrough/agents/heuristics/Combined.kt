package io.github.amamic1803.breakthrough.agents.heuristics

import io.github.amamic1803.breakthrough.core.Game
import io.github.amamic1803.breakthrough.core.Player

class Combined : Heuristic {
    companion object {
        private const val IDENTIFIER = "Combined"
        private const val DESCRIPTION =
            "A heuristic that combines multiple heuristics by taking a weighted sum of their normalized scores. The weights are determined by the user and can be adjusted to prioritize certain heuristics over others."
    }

    var heuristics: List<Pair<Heuristic, Double>>

    constructor(heuristics: List<Pair<Heuristic, Double>>) {
        this.heuristics = heuristics
    }

    constructor(vararg heuristics: Pair<Heuristic, Double>) : this(heuristics.toList())

    override fun minimum(): Double {
        return heuristics.asSequence().map { it.second }.filter { it < 0 }.sum()
    }

    override fun maximum(): Double {
        return heuristics.asSequence().map { it.second }.filter { it > 0 }.sum()
    }

    override fun identifier(): String {
        return "$IDENTIFIER(${heuristics.size})"
    }

    override fun description(): String {
        return DESCRIPTION
    }

    override suspend fun evaluate(
        gameState: Game,
        player: Player
    ): Double {
        return heuristics.fold(0.0) { acc, (heuristic, weight) ->
            val hMin = heuristic.minimum()
            val hMax = heuristic.maximum()
            val normScore = (heuristic.evaluate(gameState, player) - hMin) / (hMax - hMin)
            acc + weight * normScore
        }
    }

    override fun copy(): Combined {
        return Combined(heuristics.map { it.first.copy() to it.second }.toList())
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false

        other as Combined

        return heuristics == other.heuristics
    }

    override fun hashCode(): Int {
        return heuristics.hashCode()
    }
}