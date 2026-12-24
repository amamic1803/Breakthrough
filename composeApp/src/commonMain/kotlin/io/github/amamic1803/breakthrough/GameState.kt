package io.github.amamic1803.breakthrough

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.amamic1803.breakthrough.agents.Agent
import io.github.amamic1803.breakthrough.agents.Human
import io.github.amamic1803.breakthrough.core.Game
import io.github.amamic1803.breakthrough.core.Move
import io.github.amamic1803.breakthrough.core.Player
import io.github.amamic1803.breakthrough.settings.AppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The current game and the score.
 *
 * It is kept in [App] rather than in the game page, so that the game isn't lost when another page is opened on top of it.
 * Unlike [AppSettings], it is not stored when the app is closed.
 *
 * @param settings The settings of the app, which determine the agents that play the game.
 */
class GameState(private val settings: AppSettings) {
    private val game = Game()

    /** Changes every time the game is reset. */
    var gameId by mutableStateOf(0)
        private set

    /** The pieces on the board, in the format used by [io.github.amamic1803.breakthrough.components.Chessboard]. */
    var board by mutableStateOf(readBoard())
        private set

    /** The player whose turn it is, "white" or "black". */
    var turn by mutableStateOf(readTurn())
        private set

    /** The player that won, or `null` if the game is still ongoing. */
    var winner by mutableStateOf<Player?>(null)
        private set

    /** Whether the game has ended. */
    val gameOver: Boolean
        get() = winner != null

    /** The number of games won by white since [startNew]. */
    var whiteWins by mutableStateOf(0)
        private set

    /** The number of games won by black since [startNew]. */
    var blackWins by mutableStateOf(0)
        private set

    /** The player from whose side the board is shown, "white" or "black". */
    var perspective by mutableStateOf("white")
        private set

    /** The agent whose turn it is. It follows the settings, so an agent changed mid-game takes over the current game. */
    val currentAgent: Agent
        get() = if (turn == "white") settings.agentWhite.agent else settings.agentBlack.agent

    /** Whether the player whose turn it is isn't controlled by the user. */
    val aiTurn: Boolean
        get() = currentAgent !is Human

    /** Starts a new game and clears the score. */
    fun startNew() {
        reset()
        whiteWins = 0
        blackWins = 0
        perspective = "white"
    }

    /** Starts a new game, but keeps the score. */
    fun reset() {
        game.reset()
        gameId++
        update()
    }

    /** Shows the board from the other player's side. */
    fun changePerspective() {
        perspective = if (perspective == "white") "black" else "white"
    }

    /** Returns the tiles to which the given piece can be moved. */
    fun getMoves(piece: Pair<Int, Int>): List<Pair<Int, Int>> = game.moves(piece).asSequence().toList()

    /**
     * Moves a piece. If that ends the game, the score is updated, and a new game is started if auto restart is enabled.
     *
     * @return Whether the move was valid. If not, nothing changes.
     */
    fun move(piece: Pair<Int, Int>, dst: Pair<Int, Int>): Boolean {
        val move = try {
            Move(piece, dst)
        } catch (_: IllegalArgumentException) {
            return false
        }
        if (!game.move(move)) return false

        update()
        when (winner) {
            Player.WHITE -> whiteWins++
            Player.BLACK -> blackWins++
            null -> {}
        }
        if (gameOver && settings.autoRestart) {
            reset()
        }
        return true
    }

    /** Lets the [currentAgent] select and make a move. Does nothing if it's the user's turn or if the game is over. */
    suspend fun playAiMove() {
        if (gameOver || !aiTurn) return

        val agent = currentAgent
        val gameIdAtStart = gameId
        val turnAtStart = turn
        val gameCopy = game.copy() // the game can be reset while the agent is thinking

        val selectedMove = withContext(Dispatchers.Default) {
            agent.selectMove(gameCopy)
        }

        if (gameOver || gameId != gameIdAtStart || turn != turnAtStart) return
        move(selectedMove.src, selectedMove.dst)
    }

    /** Updates the observable state to match the [game]. */
    private fun update() {
        board = readBoard()
        turn = readTurn()
        winner = game.winner()
    }

    private fun readBoard(): List<String> = game.board().flatMap { row ->
        row.map { player ->
            when (player) {
                Player.WHITE -> "white-pawn"
                Player.BLACK -> "black-pawn"
                null -> ""
            }
        }
    }

    private fun readTurn(): String = when (game.turn) {
        Player.WHITE -> "white"
        Player.BLACK -> "black"
    }
}
