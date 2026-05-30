package io.github.amamic1803.breakthrough.scripts.benchmark

import io.github.amamic1803.breakthrough.agents.Agent
import io.github.amamic1803.breakthrough.core.Player

internal class SimulatedGameResult {
    val winner: Player
    val movesWhite: Int
    val movesBlack: Int
    val agentWhite: Agent
    val agentBlack: Agent
    val timeWhite: Long
    val timeBlack: Long

    constructor(
        winner: Player,
        movesWhite: Int,
        movesBlack: Int,
        timeWhite: Long,
        timeBlack: Long,
        agentWhite: Agent,
        agentBlack: Agent
    ) {
        this.winner = winner
        this.movesWhite = movesWhite
        this.movesBlack = movesBlack
        this.agentWhite = agentWhite
        this.agentBlack = agentBlack
        this.timeWhite = timeWhite
        this.timeBlack = timeBlack
    }
}
