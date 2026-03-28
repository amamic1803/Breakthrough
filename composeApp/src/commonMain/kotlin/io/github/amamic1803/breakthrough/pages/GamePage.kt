package io.github.amamic1803.breakthrough.pages

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.unit.dp
import breakthrough.composeapp.generated.resources.Res
import breakthrough.composeapp.generated.resources.black_pawn
import breakthrough.composeapp.generated.resources.white_pawn
import io.github.amamic1803.breakthrough.components.BackButton
import io.github.amamic1803.breakthrough.components.ChangeThemeButton
import io.github.amamic1803.breakthrough.components.Chessboard
import io.github.amamic1803.breakthrough.components.RestartButton
import io.github.amamic1803.breakthrough.components.ReverseButton
import io.github.amamic1803.breakthrough.core.Game
import io.github.amamic1803.breakthrough.core.Move
import io.github.amamic1803.breakthrough.core.Player
import io.github.amamic1803.breakthrough.core.Status
import org.jetbrains.compose.resources.vectorResource


@Composable
@Preview
fun GamePage(page: String = "game", setPage: (String) -> Unit = {}, changeTheme: () -> Unit = {}) {
    var perspective by remember { mutableStateOf("white") }
    var gameId by remember { mutableStateOf(0) }
    var game by remember { mutableStateOf(Game()) }
    var board by remember { mutableStateOf<List<String>>(emptyList()) }
    var turn by remember { mutableStateOf("white") }
    var gameOver by remember { mutableStateOf(false) }
    var whiteWins by remember { mutableStateOf(0) }
    var blackWins by remember { mutableStateOf(0) }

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
        gameId++
        gameOver = false
        updateTurn()
        updateBoard()
    }
    val move = { piece: Pair<Int, Int>, dst: Pair<Int, Int> ->
        val result = game.move(Move(piece, dst))
        if (result) {
            updateBoard()
            updateTurn()
            when (game.status()) {
                Status.WHITE_WINS -> {
                    gameOver = true
                    whiteWins++
                }

                Status.BLACK_WINS -> {
                    gameOver = true
                    blackWins++
                }

                else -> {}
            }
        }
        result
    }
    val getMoves = { piece: Pair<Int, Int> ->
        game.moves(piece)?.asSequence()?.map { move -> move.dst }?.toList() ?: emptyList()
    }

    LaunchedEffect(page) {
        if (page == "game") {
            reset()
            whiteWins = 0
            blackWins = 0
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeContentPadding()
            .background(MaterialTheme.colorScheme.surface),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            BackButton(onClick = { setPage("title") })
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)
            ) {
                RestartButton(onClick = reset)
                ReverseButton(onClick = changePerspective)
                ChangeThemeButton(onClick = changeTheme)
            }
        }
        Row() {
            Image(
                imageVector = vectorResource(Res.drawable.white_pawn),
                contentDescription = "Title Logo",
                modifier = Modifier.width(60.dp).aspectRatio(1f)
            )
            Text("$whiteWins : $blackWins")
            Image(
                imageVector = vectorResource(Res.drawable.black_pawn),
                contentDescription = "Title Logo",
                modifier = Modifier.width(60.dp).aspectRatio(1f)
            )
        }
        Column(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.surface)
                .safeContentPadding()
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // prevent chessboard from rendering before the game is initialized
            if (board.size == Game.ROWS * Game.COLS) {
                Chessboard(
                    id = gameId,
                    perspective = perspective,
                    board = board,
                    turn = turn,
                    move = move,
                    getMoves = getMoves,
                    readonly = gameOver
                )
            } else {
                Text("Loading...")
            }
        }
    }
}
