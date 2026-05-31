package io.github.amamic1803.breakthrough.scripts

import io.github.amamic1803.breakthrough.agents.Minimax
import io.github.amamic1803.breakthrough.agents.heuristics.CentreProximity
import io.github.amamic1803.breakthrough.agents.heuristics.Combined
import io.github.amamic1803.breakthrough.agents.heuristics.CornersProximity
import io.github.amamic1803.breakthrough.agents.heuristics.Influence
import io.github.amamic1803.breakthrough.agents.heuristics.LineCompletion
import io.github.amamic1803.breakthrough.agents.heuristics.Material
import io.github.amamic1803.breakthrough.agents.heuristics.Mobility
import io.github.amamic1803.breakthrough.agents.heuristics.OwnBackRankCount
import io.github.amamic1803.breakthrough.agents.heuristics.SidesProximity
import io.github.amamic1803.breakthrough.agents.heuristics.VictoryRankProximity
import io.github.amamic1803.breakthrough.scripts.benchmark.Benchmark
import kotlin.random.Random
import kotlin.system.measureTimeMillis

// 3500 [0.908513511662697, 0.6128578148796683, 0.6915097851194675, 0.5877827704448843, 0.4600683890822821, 0.7902552420637884, 0.6484737795617685, 0.234704839054116, 0.42976448792861266]
// 6000 [0.35199687188251194, 0.732393411664613, 0.556885669404711, 0.09406663719349306, 0.4418334494091015, 0.8992146054426535, 0.008646534611546963, 0.025454286857276687, 0.31564061602227333]
fun main() {
    val depth = 3
    val simulations = 100
    val heuristic = Combined(
        Pair(CentreProximity(), 0.908513511662697),
        Pair(CornersProximity(), 0.6128578148796683),
        Pair(Influence(), 0.6915097851194675),
        Pair(LineCompletion(), 0.5877827704448843),
        Pair(Material(), 0.4600683890822821),
        Pair(Mobility(), 0.7902552420637884),
        Pair(OwnBackRankCount(), 0.6484737795617685),
        Pair(SidesProximity(), 0.234704839054116),
        Pair(VictoryRankProximity(), 0.42976448792861266)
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
