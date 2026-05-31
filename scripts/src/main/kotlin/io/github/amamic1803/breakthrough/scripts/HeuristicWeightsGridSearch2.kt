package io.github.amamic1803.breakthrough.scripts

import io.github.amamic1803.breakthrough.agents.Minimax
import io.github.amamic1803.breakthrough.agents.heuristics.SidesProximity
import io.github.amamic1803.breakthrough.agents.heuristics.VictoryRankProximity
import io.github.amamic1803.breakthrough.scripts.benchmark.Benchmark
import io.github.amamic1803.breakthrough.agents.heuristics.Mobility
import io.github.amamic1803.breakthrough.agents.heuristics.LineCompletion
import io.github.amamic1803.breakthrough.agents.heuristics.Combined
import kotlin.system.measureTimeMillis

// victory rank 1, sides 0
fun main() {
    val depth = 3
    val simulations = 100
    val heuristic = Combined(
        Pair(SidesProximity(), 0.25),
        Pair(VictoryRankProximity(), 0.25),
        Pair(LineCompletion(), 0.25),
        Pair(Mobility(), 0.25)
    )
    var bestHeuristic = heuristic.copy()
    val printWeights = { h: Combined ->
        println(h.heuristics.map { it.second }.toList())
    }
    printWeights(bestHeuristic)

    for (i in 0..5) {
        for (j in 0..5) {
            for (k in 0..5) {
                for (l in 0..5) {
                    heuristic.heuristics = listOf(
                        Pair(SidesProximity(), i / 5.0),
                        Pair(VictoryRankProximity(), j / 5.0),
                        Pair(LineCompletion(), k / 5.0),
                        Pair(Mobility(), l / 5.0)
                    )

                    print("Iteration $i,$j,$k,$l: ")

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
    }
}
