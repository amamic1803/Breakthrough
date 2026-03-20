package io.github.amamic1803.breakthrough

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview

@Composable
@Preview
fun App() {
    MaterialTheme {
        val gameState = remember { Game() }

        var boardPerspective by remember { mutableStateOf("white") }

        val boardState = gameState.board.map { piece ->
            when(piece) {
                "white" -> "white-pawn"
                "black" -> "black-pawn"
                else -> ""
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
                Button(onClick = { gameState.reset() }) {
                    Text("Start!")
                }
                Button(onClick = { boardPerspective = if (boardPerspective == "white") "black" else "white" }) {
                    Text("Flip board")
                }
            }

            Chessboard(
                perspective = boardPerspective,
                boardState = boardState,
                turnState = gameState.turn,
                getAvailableMoves = { piece -> gameState.availableMoves(piece) },
                movePiece = { piece, dst -> gameState.move(piece, dst) }
            )
        }
    }
}
