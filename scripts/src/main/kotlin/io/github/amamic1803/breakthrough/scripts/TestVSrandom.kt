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

val heuristicRandom = Combined(
    Pair(CentreProximity(), 0.005205634714036678),
    Pair(CornersProximity(), 0.6987591648396018),
    Pair(Influence(), 0.06463137443062383),
    Pair(Material(), 0.20590523583091758),
    Pair(Mobility(), 0.7885392002893193),
    Pair(OwnBackRankCount(), 0.6435299746151144),
    Pair(SidesProximity(), 0.3030673647661659),
    Pair(VictoryRankProximity(), 0.4761640466298118)
)
val heuristicGrid = Combined(
    Pair(SidesProximity(), 0.2),
    Pair(VictoryRankProximity(), 0.0),
    Pair(Mobility(), 1.0)
)

fun main() {
    val games = 100
    val agent = Minimax(depth = 3, heuristic = heuristicGrid)
    val opponent = Minimax(depth = 3, heuristic = heuristicRandom)

    val benchmark = Benchmark(agent, opponent, n = games)
    benchmark.runSequential()

    println("Wins: ${benchmark.wins1}")
    println("Moves: ${benchmark.moves1}")
    println("Time: ${benchmark.time1} ns")

    println("Wins: ${benchmark.wins2}")
    println("Moves: ${benchmark.moves2}")
    println("Time: ${benchmark.time2} ns")
}
