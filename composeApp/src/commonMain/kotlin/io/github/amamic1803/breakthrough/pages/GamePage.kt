package io.github.amamic1803.breakthrough.pages

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import breakthrough.composeapp.generated.resources.Res
import breakthrough.composeapp.generated.resources.black_pawn
import breakthrough.composeapp.generated.resources.robot
import breakthrough.composeapp.generated.resources.white_pawn
import io.github.amamic1803.breakthrough.GameState
import io.github.amamic1803.breakthrough.components.BackButton
import io.github.amamic1803.breakthrough.components.Chessboard
import io.github.amamic1803.breakthrough.components.RestartButton
import io.github.amamic1803.breakthrough.components.ReverseButton
import io.github.amamic1803.breakthrough.components.SettingsButton
import io.github.amamic1803.breakthrough.components.pageFocus
import io.github.amamic1803.breakthrough.core.Player
import io.github.amamic1803.breakthrough.settings.AppSettings
import io.github.amamic1803.breakthrough.settings.rememberAppSettings
import org.jetbrains.compose.resources.vectorResource


@Composable
@Preview
fun GamePage(
    pageStack: MutableList<String> = remember { mutableStateListOf("title", "game") },
    settings: AppSettings = rememberAppSettings(),
    gameState: GameState = remember { GameState(settings) }
) {
    // the agent only thinks while this page is open, if it's left mid-move the agent starts over when the page is reopened
    LaunchedEffect(gameState.gameId, gameState.turn, gameState.gameOver, gameState.currentAgent) {
        gameState.playAiMove()
    }

    // calculate the width of the score text
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val titleMedium = MaterialTheme.typography.titleMedium
    val scoreText = "${gameState.whiteWins} - ${gameState.blackWins}"
    val scoreWidth = remember(textMeasurer, density, scoreText, titleMedium) {
        with(density) {
            textMeasurer.measure(
                text = scoreText,
                style = TextStyle(
                    fontFamily = titleMedium.fontFamily,
                    fontSize = titleMedium.fontSize,
                    fontWeight = titleMedium.fontWeight,
                    lineHeight = titleMedium.lineHeight,
                    letterSpacing = titleMedium.letterSpacing
                )
            ).size.width.toDp()
        }
    }
    var scoreParentWidth by remember { mutableStateOf(0.dp) }

    val whiteRobot = !settings.agentWhite.isHuman
    val blackRobot = !settings.agentBlack.isHuman
    val robotWidth = (if (whiteRobot) 25.dp else 0.dp) + (if (blackRobot) 25.dp else 0.dp)
    val statusWidth = 60.dp + 60.dp + robotWidth + 10.dp + 10.dp + scoreWidth

    val turnText = if (gameState.gameOver) {
        "Winner"
    } else {
        "Turn"
    }
    val turnTextWidth = remember(textMeasurer, density, turnText, titleMedium) {
        with(density) {
            textMeasurer.measure(
                text = turnText,
                style = TextStyle(
                    fontFamily = titleMedium.fontFamily,
                    fontSize = titleMedium.fontSize,
                    fontWeight = titleMedium.fontWeight,
                    lineHeight = titleMedium.lineHeight,
                    letterSpacing = titleMedium.letterSpacing
                )
            ).size.width.toDp()
        }
    }
    val turnWidth = 10.dp + 10.dp + 60.dp + turnTextWidth

    Column(
        modifier = Modifier
            .fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            BackButton(
                onClick = { if (pageStack.size > 1) pageStack.removeAt(pageStack.size - 1) },
                modifier = Modifier.pageFocus("back")
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)
            ) {
                RestartButton(onClick = gameState::reset, modifier = Modifier.pageFocus("restart"))
                // focused first because pressing it by accident does no harm
                ReverseButton(
                    onClick = gameState::changePerspective,
                    modifier = Modifier.pageFocus("reverse", default = true)
                )
                SettingsButton(onClick = { pageStack.add("settings") }, modifier = Modifier.pageFocus("settings"))
            }
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp)
                    .onSizeChanged { size ->
                        scoreParentWidth = with(density) {
                            size.width.toDp()
                        }
                    },
                horizontalArrangement = Arrangement.spacedBy(
                    10.dp,
                    Alignment.CenterHorizontally
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
                maxItemsInEachRow = if (turnWidth + statusWidth > scoreParentWidth) {
                    1
                } else {
                    2
                },
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.background(
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        shape = RoundedCornerShape(12.dp)
                    ).padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = turnText,
                        fontSize = MaterialTheme.typography.titleMedium.fontSize,
                        fontWeight = MaterialTheme.typography.titleMedium.fontWeight,
                        lineHeight = MaterialTheme.typography.titleMedium.lineHeight,
                        letterSpacing = MaterialTheme.typography.titleMedium.letterSpacing,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(start = 5.dp)
                    )
                    val whiteShown = when (gameState.winner) {
                        Player.WHITE -> true
                        Player.BLACK -> false
                        null -> gameState.turn == "white"
                    }
                    Image(
                        imageVector = vectorResource(if (whiteShown) Res.drawable.white_pawn else Res.drawable.black_pawn),
                        contentDescription = if (whiteShown) "Player white" else "Player black",
                        modifier = Modifier.width(60.dp).aspectRatio(1f)
                    )
                }

                FlowRow(
                    modifier = Modifier.background(
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        shape = RoundedCornerShape(12.dp)
                    ).padding(10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalArrangement = Arrangement.spacedBy(
                        10.dp,
                        Alignment.CenterVertically
                    ),
                    itemVerticalAlignment = Alignment.CenterVertically,
                    maxItemsInEachRow = if (statusWidth > scoreParentWidth) {
                        1
                    } else {
                        3 + (if (whiteRobot) 1 else 0) + (if (blackRobot) 1 else 0)
                    }
                ) {
                    if (whiteRobot) {
                        Icon(
                            imageVector = vectorResource(Res.drawable.robot),
                            modifier = Modifier.width(25.dp),
                            contentDescription = "Robot Icon",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Image(
                        imageVector = vectorResource(Res.drawable.white_pawn),
                        contentDescription = "Player white",
                        modifier = Modifier.width(60.dp).aspectRatio(1f)
                    )
                    Text(
                        text = scoreText,
                        fontFamily = MaterialTheme.typography.titleMedium.fontFamily,
                        fontSize = MaterialTheme.typography.titleMedium.fontSize,
                        fontWeight = MaterialTheme.typography.titleMedium.fontWeight,
                        lineHeight = MaterialTheme.typography.titleMedium.lineHeight,
                        letterSpacing = MaterialTheme.typography.titleMedium.letterSpacing,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Image(
                        imageVector = vectorResource(Res.drawable.black_pawn),
                        contentDescription = "Player black",
                        modifier = Modifier.width(60.dp).aspectRatio(1f)
                    )
                    if (blackRobot) {
                        Icon(
                            imageVector = vectorResource(Res.drawable.robot),
                            modifier = Modifier.width(25.dp),
                            contentDescription = "Robot Icon",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Chessboard(
                id = gameState.gameId,
                perspective = gameState.perspective,
                board = gameState.board,
                turn = gameState.turn,
                move = gameState::move,
                getMoves = gameState::getMoves,
                readonly = gameState.gameOver || gameState.aiTurn
            )
        }
    }
}
