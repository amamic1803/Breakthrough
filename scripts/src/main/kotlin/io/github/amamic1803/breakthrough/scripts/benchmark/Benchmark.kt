package io.github.amamic1803.breakthrough.scripts.benchmark

import io.github.amamic1803.breakthrough.agents.Agent
import io.github.amamic1803.breakthrough.core.Game
import io.github.amamic1803.breakthrough.core.Player
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext


/**
 * A class to benchmark the performance of two agents by having them play a series of games against each other.
 *
 * @property agent1 The first agent to be benchmarked.
 * @property agent2 The second agent to be benchmarked.
 * @property nWhite The number of games where agent1 plays as White.
 * @property nBlack The number of games where agent1 plays as Black.
 * @property wins1 The number of wins for agent1.
 * @property wins2 The number of wins for agent2.
 * @property moves1 The total number of moves made by agent1 across all games.
 * @property moves2 The total number of moves made by agent2 across all games.
 * @property time1 The total time taken by agent1 to make moves across all games, in milliseconds.
 * @property time2 The total time taken by agent2 to make moves across all games, in milliseconds.
 */
class Benchmark {
    val agent1: Agent
    val agent2: Agent
    val nWhite: Int
    val nBlack: Int

    var wins1: Int = 0
    var wins2: Int = 0

    var moves1: Int = 0
    var moves2: Int = 0

    var time1: Long = 0
    var time2: Long = 0

    /**
     * Constructs a Benchmark instance with the specified agents and total number of games.
     * The total number of games will be split evenly between the two agents playing as White and Black.
     * @param agent1 The first agent to be benchmarked.
     * @param agent2 The second agent to be benchmarked.
     * @param n The total number of games to be played between the two agents. Preferably an even number to ensure an equal number of games for each agent as White and Black.
     */
    constructor(agent1: Agent, agent2: Agent, n: Int) {
        this.agent1 = agent1
        this.agent2 = agent2
        this.nBlack = n / 2
        this.nWhite = n - this.nBlack
    }

    /**
     * Constructs a Benchmark instance with the specified agents and number of games for each color.
     * @param agent1 The first agent to be benchmarked.
     * @param agent2 The second agent to be benchmarked.
     * @param nWhite The number of games where agent1 plays as White.
     * @param nBlack The number of games where agent1 plays as Black.
     */
    constructor(agent1: Agent, agent2: Agent, nWhite: Int, nBlack: Int) {
        this.agent1 = agent1
        this.agent2 = agent2
        this.nWhite = nWhite
        this.nBlack = nBlack
    }

    /**
     * Runs the benchmark by having the two agents play the specified number of games against each other.
     * The results of the games are collected and stored in the instance variables for wins, moves, and time taken for each agent.
     */
    fun run() {
        reset()
        runBlocking {
            withContext(Dispatchers.Default) {
                val channel = Channel<SimulatedGameResult>()
                repeat(nWhite) {
                    launch {
                        channel.send(simulateGame(agent1, agent2))
                    }
                }
                repeat(nBlack) {
                    launch {
                        channel.send(simulateGame(agent2, agent1))
                    }
                }
                repeat(nWhite + nBlack) {
                    val result = channel.receive()
                    if (result.agentWhite == agent1) {
                        when (result.winner) {
                            Player.WHITE -> wins1 += 1
                            Player.BLACK -> wins2 += 1
                        }
                        moves1 += result.movesWhite
                        moves2 += result.movesBlack
                        time1 += result.timeWhite
                        time2 += result.timeBlack
                    } else {
                        when (result.winner) {
                            Player.WHITE -> wins2 += 1
                            Player.BLACK -> wins1 += 1
                        }
                        moves1 += result.movesBlack
                        moves2 += result.movesWhite
                        time1 += result.timeBlack
                        time2 += result.timeWhite
                    }
                }
            }
        }
    }

    /**
     * The same as [run], but runs the games sequentially instead of in parallel. This can provide more accurate timing results for the agents.
     */
    fun runSequential() {
        reset()
        repeat(nWhite) {
            val result = runBlocking { simulateGame(agent1, agent2) }
            when (result.winner) {
                Player.WHITE -> wins1 += 1
                Player.BLACK -> wins2 += 1
            }
            moves1 += result.movesWhite
            moves2 += result.movesBlack
            time1 += result.timeWhite
            time2 += result.timeBlack
        }
        repeat(nBlack) {
            val result = runBlocking { simulateGame(agent2, agent1) }
            when (result.winner) {
                Player.WHITE -> wins2 += 1
                Player.BLACK -> wins1 += 1
            }
            moves1 += result.movesBlack
            moves2 += result.movesWhite
            time1 += result.timeBlack
            time2 += result.timeWhite
        }
    }

    /**
     * Resets the benchmark results by setting the wins, moves, and time taken for both agents back to zero.
     * This allows for a fresh start when running the benchmark again without needing to create a new instance.
     */
    fun reset() {
        wins1 = 0
        wins2 = 0
        moves1 = 0
        moves2 = 0
        time1 = 0
        time2 = 0
    }

    /**
     * Simulates a single game between two agents and returns the result, including the winner, number of moves, and time taken for each agent.
     * @param agentWhite The agent playing as White in the simulated game.
     * @param agentBlack The agent playing as Black in the simulated game.
     * @return A [SimulatedGameResult] object containing the outcome of the game.
     */
    private suspend fun simulateGame(agentWhite: Agent, agentBlack: Agent): SimulatedGameResult {
        val game = Game()
        var movesWhite = 0
        var movesBlack = 0
        var timeWhite = 0L
        var timeBlack = 0L

        var winner = game.winner()
        while (winner == null) {
            when (game.turn) {
                Player.WHITE -> {
                    movesWhite += 1
                    val startTime = System.nanoTime()
                    game.move(agentWhite.selectMove(game))
                    timeWhite += System.nanoTime() - startTime
                }

                Player.BLACK -> {
                    movesBlack += 1
                    val startTime = System.nanoTime()
                    game.move(agentBlack.selectMove(game))
                    timeBlack += System.nanoTime() - startTime
                }
            }
            winner = game.winner()
        }

        return SimulatedGameResult(
            winner = winner,
            movesWhite = movesWhite,
            movesBlack = movesBlack,
            agentWhite = agentWhite,
            agentBlack = agentBlack,
            timeWhite = timeWhite,
            timeBlack = timeBlack
        )
    }
}
