package io.github.amamic1803.breakthrough.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import io.github.amamic1803.breakthrough.components.Chessboard
import io.github.amamic1803.breakthrough.core.Game
import io.github.amamic1803.breakthrough.core.Move
import io.github.amamic1803.breakthrough.core.Player


@Composable
@Preview
fun GamePage(page: String = "game", setPage: (String) -> Unit = {}) {
    var perspective by remember { mutableStateOf("white") }
    var gameId by remember { mutableStateOf(0) }
    var game by remember { mutableStateOf(Game()) }
    var board by remember { mutableStateOf<List<String>>(emptyList()) }
    var turn by remember { mutableStateOf("white") }

    val changePerspective = {
        perspective = if (perspective == "white") "black" else "white"
    }
    val updateBoard = {
        val boardArray = game.board()
        val newBoard = MutableList(Game.ROWS * Game.COLS) { "" }
        for (row in 0 until Game.ROWS) {
            for (col in 0 until Game.COLS) {
                newBoard[row * Game.COLS + col] = when (boardArray[row][col]) {
                    Player.WHITE -> "white-pawn"
                    Player.BLACK -> "black-pawn"
                    else -> ""
                }
            }
        }
        board = newBoard
    }
    val updateTurn = {
        turn = when (game.turn) {
            Player.WHITE -> "white"
            Player.BLACK -> "black"
            else -> ""
        }
    }
    val reset = {
        game.reset()
        updateTurn()
        gameId++
        updateBoard()
    }
    val move = { piece: Pair<Int, Int>, dst: Pair<Int, Int> ->
        val result = game.move(Move(piece, dst))
        if (result) {
            updateBoard()
            updateTurn()
        }
        result
    }

    LaunchedEffect(page) {
        if (page == "game") {
            reset()
        }
    }

    Column(
        modifier = Modifier
            .background(MaterialTheme.colorScheme.primaryContainer)
            .safeContentPadding()
            .fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row {
            Button(onClick = { setPage("title") }) {
                Text("Back to title")
            }
            Button(onClick = { reset() }) {
                Text("Restart!")
            }
            Button(onClick = { changePerspective() }) {
                Text("Flip board")
            }
        }

        // prevent chessboard from rendering before the game is initialized
        if (board.size == Game.ROWS * Game.COLS) {
            Chessboard(
                id = gameId,
                perspective = perspective,
                board = board,
                turn = turn,
                move = move,
                getMoves = { piece ->
                    game.moves(piece)?.asSequence()?.map { move -> move.dst }?.toList()
                        ?: emptyList()
                }
            )
        }
    }
}
