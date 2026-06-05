package io.github.amamic1803.breakthrough.scripts

import io.github.amamic1803.breakthrough.agents.Minimax
import io.github.amamic1803.breakthrough.agents.heuristics.CentreProximity
import io.github.amamic1803.breakthrough.agents.heuristics.Combined
import io.github.amamic1803.breakthrough.agents.heuristics.CornersProximity
import io.github.amamic1803.breakthrough.agents.heuristics.Influence
import io.github.amamic1803.breakthrough.agents.heuristics.Material
import io.github.amamic1803.breakthrough.agents.heuristics.Mobility
import io.github.amamic1803.breakthrough.agents.heuristics.OwnBackRankCount
import io.github.amamic1803.breakthrough.agents.heuristics.SidesProximity
import io.github.amamic1803.breakthrough.agents.heuristics.VictoryRankProximity
import io.github.amamic1803.breakthrough.scripts.benchmark.Benchmark
import kotlin.random.Random
import kotlin.system.measureTimeMillis


fun main() {
    val depth = 3
    val simulations = 100
    val heuristic = Combined(
        Pair(CentreProximity(), 0.125),
        Pair(CornersProximity(), 0.125),
        Pair(Influence(), 0.125),
        Pair(Material(), 0.125),
        Pair(Mobility(), 0.125),
        Pair(OwnBackRankCount(), 0.125),
        Pair(SidesProximity(), 0.125),
        Pair(VictoryRankProximity(), 0.125)
    )
    var bestHeuristic = heuristic.copy()
    val printWeights = { h: Combined ->
        println(h.heuristics.map { it.second }.toList())
    }
    printWeights(bestHeuristic)

    var c = 0
    while (true) {
        heuristic.heuristics = heuristic.heuristics.asSequence().map { it.first to Random.nextDouble(0.0, 1.0) }.toList()

        print("Iteration $c: ")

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

        c++
    }
}
