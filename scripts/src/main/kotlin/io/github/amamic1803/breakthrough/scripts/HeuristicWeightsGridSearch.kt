package io.github.amamic1803.breakthrough.scripts

import io.github.amamic1803.breakthrough.agents.Minimax
import io.github.amamic1803.breakthrough.agents.heuristics.SidesProximity
import io.github.amamic1803.breakthrough.agents.heuristics.VictoryRankProximity
import io.github.amamic1803.breakthrough.scripts.benchmark.Benchmark
import io.github.amamic1803.breakthrough.agents.heuristics.Combined
import kotlin.system.measureTimeMillis

// victory rank 1, sides 0
fun main() {
    val depth = 3
    val simulations = 100
    val heuristic = Combined(
        Pair(SidesProximity(), 0.5),
        Pair(VictoryRankProximity(), 0.5)
    )
    var bestHeuristic = heuristic.copy()
    val printWeights = { h: Combined ->
        println(h.heuristics.map { it.second }.toList())
    }
    printWeights(bestHeuristic)

    for (i in 0..40) {
        for (j in 0..40) {
            heuristic.heuristics = listOf(
                Pair(SidesProximity(), i / 40.0),
                Pair(VictoryRankProximity(), j / 40.0)
            )

            print("Iteration $i,$j: ")

            val agent1 = Minimax(depth = depth, heuristic = heuristic)
            val agent2 = Minimax(depth = depth, heuristic = bestHeuristic)

            val benchmark = Benchmark(agent1, agent2, n = simulations)
            val time = measureTimeMillis {
                benchmark.run()
            }

            print("${benchmark.wins1} / ${benchmark.wins2} (${time} ms)")

            if (benchmark.wins1.toDouble() / simulations.toDouble() >= 0.6) {
                bestHeuristic = heuristic.copy()
                print("   --> ")
                printWeights(bestHeuristic)
            } else {
                println()
            }
        }
    }
}
