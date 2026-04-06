package io.github.amamic1803.breakthrough.scripts

import io.github.amamic1803.breakthrough.agents.Minimax
import io.github.amamic1803.breakthrough.agents.heuristics.SidesProximity
import io.github.amamic1803.breakthrough.agents.heuristics.VictoryRankProximity
import io.github.amamic1803.breakthrough.scripts.benchmark.Benchmark
import kotlin.system.measureTimeMillis


fun main() {
    val agent1 = Minimax(depth = 4, heuristic = SidesProximity())
    val agent2 = Minimax(depth = 4, heuristic = VictoryRankProximity())
    val benchmark = Benchmark(agent1, agent2, n = 100)
    val time = measureTimeMillis {
        benchmark.run()
    }
    println("Time taken: ${time}ms")
    println("Agent 1 wins: ${benchmark.wins1}")
    println("Agent 2 wins: ${benchmark.wins2}")
}
