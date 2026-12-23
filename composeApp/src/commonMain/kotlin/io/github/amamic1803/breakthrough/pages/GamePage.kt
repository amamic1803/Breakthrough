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
import io.github.amamic1803.breakthrough.agents.Agent
import io.github.amamic1803.breakthrough.agents.Human
import io.github.amamic1803.breakthrough.components.BackButton
import io.github.amamic1803.breakthrough.components.ChangeThemeButton
import io.github.amamic1803.breakthrough.components.Chessboard
import io.github.amamic1803.breakthrough.components.RestartButton
import io.github.amamic1803.breakthrough.components.ReverseButton
import io.github.amamic1803.breakthrough.core.Game
import io.github.amamic1803.breakthrough.core.Move
import io.github.amamic1803.breakthrough.core.Player
import io.github.amamic1803.breakthrough.settings.AppSettings
import io.github.amamic1803.breakthrough.settings.rememberAppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.vectorResource


@Composable
@Preview
fun GamePage(
    page: String = "game",
    setPage: (String) -> Unit = {},
    changeTheme: () -> Unit = {},
    settings: AppSettings = rememberAppSettings(),
    agentWhite: Agent = Human(),
    agentBlack: Agent = Human()
) {
    var perspective by remember { mutableStateOf("white") }
    var gameId by remember { mutableStateOf(0) }
    var game by remember { mutableStateOf(Game()) }
    var board by remember { mutableStateOf<List<String>>(emptyList()) }
    var turn by remember { mutableStateOf("white") }
    var aiTurn by remember { mutableStateOf(false) }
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
        when (game.turn) {
            Player.WHITE -> {
                turn = "white"
                aiTurn = agentWhite !is Human
            }

            Player.BLACK -> {
                turn = "black"
                aiTurn = agentBlack !is Human
            }
        }
    }
    val reset = {
        game.reset()
        gameId++
        gameOver = false
        updateBoard()
        updateTurn()
    }
    val move = move@{ piece: Pair<Int, Int>, dst: Pair<Int, Int> ->
        val move: Move
        try {
            move = Move(piece, dst)
        } catch (e: IllegalArgumentException) {
            return@move false
        }
        val result = game.move(move)
        if (result) {
            updateBoard()
            updateTurn()
            when (game.winner()) {
                Player.WHITE -> {
                    gameOver = true
                    whiteWins++
                    if (settings.autoRestart) {
                        reset()
                    }
                }

                Player.BLACK -> {
                    gameOver = true
                    blackWins++
                    if (settings.autoRestart) {
                        reset()
                    }
                }

                else -> {}
            }
        }
        result
    }
    val getMoves = { piece: Pair<Int, Int> -> game.moves(piece).asSequence().toList() }

    LaunchedEffect(page) {
        if (page == "game") {
            reset()
            whiteWins = 0
            blackWins = 0
        }
    }

    LaunchedEffect(page, gameId, turn, aiTurn, gameOver, agentWhite, agentBlack) {
        if (page != "game" || gameOver || !aiTurn) return@LaunchedEffect

        val turnAtStart = game.turn
        val gameIdAtStart = gameId
        val agent = when (turnAtStart) {
            Player.WHITE -> agentWhite
            Player.BLACK -> agentBlack
        }

        val selectedMove = withContext(Dispatchers.Default) {
            agent.selectMove(game)
        }

        if (page != "game" || gameOver || gameId != gameIdAtStart || game.turn != turnAtStart) {
            return@LaunchedEffect
        }

        move(selectedMove.src, selectedMove.dst)
    }

    // calculate the width of the score text
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val titleMedium = MaterialTheme.typography.titleMedium
    val scoreText = "$whiteWins - $blackWins"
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

    val whiteRobot = remember(agentWhite) { agentWhite != Human() }
    val blackRobot = remember(agentBlack) { agentBlack != Human() }
    val robotWidth = (if (whiteRobot) 25.dp else 0.dp) + (if (blackRobot) 25.dp else 0.dp)
    val statusWidth = 60.dp + 60.dp + robotWidth + 10.dp + 10.dp + scoreWidth

    val turnText = if (gameOver) {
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
        // prevent rendering before the game is initialized
        if (board.size != Game.ROWS * Game.COLS) {
            Text(
                text = "Loading...",
                fontFamily = MaterialTheme.typography.titleMedium.fontFamily,
                fontSize = MaterialTheme.typography.titleMedium.fontSize,
                fontWeight = MaterialTheme.typography.titleMedium.fontWeight,
                lineHeight = MaterialTheme.typography.titleMedium.lineHeight,
                letterSpacing = MaterialTheme.typography.titleMedium.letterSpacing,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(20.dp)
            )
        } else {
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
                        Image(
                            imageVector = if (gameOver) {
                                when (game.winner()) {
                                    Player.WHITE -> vectorResource(Res.drawable.white_pawn)
                                    Player.BLACK -> vectorResource(Res.drawable.black_pawn)
                                    else -> throw IllegalStateException("Invalid game status")
                                }
                            } else if (turn == "white") {
                                vectorResource(Res.drawable.white_pawn)
                            } else {
                                vectorResource(Res.drawable.black_pawn)
                            },
                            contentDescription = "Title Logo",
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
                            contentDescription = "Title Logo",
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
                            contentDescription = "Title Logo",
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
                    id = gameId,
                    perspective = perspective,
                    board = board,
                    turn = turn,
                    move = move,
                    getMoves = getMoves,
                    readonly = gameOver || aiTurn
                )
            }
        }
    }
}
