package io.github.amamic1803.breakthrough.scripts

import io.github.amamic1803.breakthrough.agents.Minimax
import io.github.amamic1803.breakthrough.agents.PolicyNetwork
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
import kotlin.system.measureTimeMillis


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

fun main() {
    val minimax = Minimax(depth = 3, heuristic = heuristic)
    val policyNetwork = PolicyNetwork()

    val benchmark = Benchmark(minimax, policyNetwork, n = 100)
    val time = measureTimeMillis {
        benchmark.run()
    }

    print("${benchmark.wins1} / ${benchmark.wins2} (${time} ms)")
}
