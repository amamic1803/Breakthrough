package io.github.amamic1803.breakthrough

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import breakthrough.composeapp.generated.resources.Res
import breakthrough.composeapp.generated.resources.black_pawn
import breakthrough.composeapp.generated.resources.wood_texture_light
import breakthrough.composeapp.generated.resources.white_pawn
import org.jetbrains.compose.resources.imageResource
import org.jetbrains.compose.resources.vectorResource
import kotlin.math.floor
import kotlin.math.sqrt


/**
 * Renders a chessboard.
 *
 * @param tileCount Total number of tiles on the board (must be a perfect square).
 * @param texture The image texture to use for the board background, should be of light colors.
 * @param darkColor The color to use for the dark squares and the outer border (overlay with Multiply blend mode on the texture).
 * @param outerBorderThicknessRatio The thickness of the outer border as a ratio of the board size.
 * @param innerBorderThicknessRatio The thickness of the inner border as a ratio of the board size.
 * @param innerBorderColor The color of the inner border (overlay with Screen blend mode on the texture).
 * @param coordLabelsColor The color of the coordinate labels along the edges of the board.
 * @param perspective Determines which player's perspective the board is rendered from ("white" or "black"). This can be used to flip the board if needed.
 * @param boardState A list of strings representing the current state of the board, where each string corresponds to a tile (in the order from bottom-left to top-right, row by row, from white's perspective). Each string can be empty for an empty tile or contain a piece identifier.
 * @param turnState A string indicating which player's turn it is ("white" or "black"). This can be used to determine which pieces are selectable.
 * @param getAvailableMoves A function that takes the position of a piece (row, column) and returns a list of available moves for that piece, where each move is represented as a pair of (row, column) indices. This is used to determine which tiles to highlight when a piece is selected.
 * @param movePiece A function that takes the current position of a piece and a new position, and attempts to move the piece. If the move succeeds, it returns true and the board state should be updated accordingly.
 * @param pieces A map of piece identifiers to their corresponding ImageVector icons for both white and black pieces. The keys should match the identifiers used in the [boardState] list.
 * @param paddingValues The padding around the chessboard.
 */
@Composable
@Preview
fun Chessboard(
    tileCount: Int = 64,
    texture: ImageBitmap = imageResource(Res.drawable.wood_texture_light),
    darkColor: Color = Color(128, 86, 50),
    outerBorderThicknessRatio: Float = 0.08f,
    innerBorderThicknessRatio: Float = 0.0125f,
    innerBorderColor: Color = Color(255, 255, 255, 102),
    coordLabelsColor: Color = innerBorderColor,
    perspective: String = "white",
    boardState: List<String> = listOf("white-pawn", "black-pawn"),
    turnState: String = "white",
    pieces: Map<String, ImageVector> = mapOf(
        "black-pawn" to vectorResource(Res.drawable.black_pawn),
        "white-pawn" to vectorResource(Res.drawable.white_pawn)
    ),
    getAvailableMoves: (Pair<Int, Int>) -> List<Pair<Int, Int>>? = { _ -> null },
    movePiece: (Pair<Int, Int>, Pair<Int, Int>) -> Boolean = { _, _ -> false },
    paddingValues: PaddingValues = PaddingValues(20.dp)
) {
    // calculate the number of rows and columns based on the total tile count
    val rows = sqrt(tileCount.toDouble()).toInt()
    val cols = rows  // assuming a square board, cols = rows

    // remember the text measurer for measuring text size to be drawn on the canvas
    val textMeasurer = rememberTextMeasurer()

    // remember the painters for the pieces based on the provided ImageVectors
    val piecePainters = pieces.mapValues { rememberVectorPainter(it.value) }

    // create separate painters for the dragged piece to allow for visual effects like scaling
    // during drag (android caches painters so reusing piecePainters for both static and dragged
    // pieces can cause issues with the visual effects)
    val draggedPiecePainters = pieces.mapValues { rememberVectorPainter(it.value) }

    // states to hold various calculated dimensions
    var darkBorderThickness by remember { mutableStateOf(0f) }   // the actual thickness of the outer dark border
    var lightBorderThickness by remember { mutableStateOf(0f) }  // the actual thickness of the inner light border
    var leftOffset by remember { mutableStateOf(0f) }            // the offset from the left edge where the first tile starts (accounts for both borders)
    var topOffset by remember { mutableStateOf(0f) }             // same as top offset since we want equal borders on all sides
    var innerSize by remember { mutableStateOf(0f) }             // the size of the area inside the borders where the tiles will be drawn
    var tileSize by remember { mutableStateOf(0f) }              // the size of each individual tile based on the number of columns/rows and the inner size of the board

    // the currently selected piece's position (row, col)
    var selectedPiece by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    // list of tiles to highlight based on the currently selected piece
    var highlightedTiles by remember { mutableStateOf(emptyList<Pair<Int, Int>>()) }

    // dragged piece position (row, col)
    var draggedPiece by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    // drag offset for the current drag gesture,
    // used to position the dragged piece following the cursor/finger
    var draggedOffset by remember { mutableStateOf(Offset(0f, 0f)) }

    // main canvas for drawing the chessboard
    Canvas(
        modifier = Modifier
            .aspectRatio(1f, matchHeightConstraintsFirst = true)  // maintain a square aspect ratio
            .padding(paddingValues)
            .onSizeChanged{ newSize ->
                // update dimensions when the size of the canvas changes
                darkBorderThickness = newSize.width * outerBorderThicknessRatio
                lightBorderThickness = newSize.width * innerBorderThicknessRatio
                leftOffset = darkBorderThickness + lightBorderThickness
                topOffset = leftOffset
                innerSize = newSize.width - 2 * leftOffset
                tileSize = innerSize / cols
            }
            .pointerInput(turnState, perspective) {
                // click
                detectTapGestures { offset ->
                    var col = floor((offset.x - leftOffset) / tileSize).toInt()
                    var row = floor((offset.y - topOffset) / tileSize).toInt()
                    if (perspective == "white") {
                        row = rows - 1 - row  // flip the row index for white perspective
                    } else {
                        col = cols - 1 - col  // flip the column index for white perspective
                    }
                    if (col in 0 until cols && row in 0 until rows) {
                        if (selectedPiece == null) {
                            // select piece if it's the current player's piece
                            if (boardState[row * cols + col].startsWith(turnState)) {
                                selectedPiece = row to col
                                highlightedTiles = getAvailableMoves(selectedPiece!!) ?: emptyList()
                            }
                        } else if (selectedPiece == row to col) {
                            // deselect if the same piece is clicked again
                            selectedPiece = null
                            highlightedTiles = emptyList()
                        } else {
                            // an attempt to move selected piece
                            if (movePiece(selectedPiece!!, row to col)) {
                                // move succeeded, update the board state and clear selection
                                selectedPiece = null
                                highlightedTiles = emptyList()
                            } else {
                                // move failed, check if the clicked tile is another piece of the current player to switch selection
                                if (boardState[row * cols + col].startsWith(turnState)) {
                                    selectedPiece = row to col
                                    highlightedTiles =
                                        getAvailableMoves(selectedPiece!!) ?: emptyList()
                                } else {
                                    // clicked on an invalid tile, clear selection
                                    selectedPiece = null
                                    highlightedTiles = emptyList()
                                }
                            }
                        }
                    }
                }
            }
            .pointerInput(turnState, perspective) {
                // drag and drop
                detectDragGestures(
                    onDragStart = { offset ->
                        draggedOffset = offset
                        var col = floor((offset.x - leftOffset) / tileSize).toInt()
                        var row = floor((offset.y - topOffset) / tileSize).toInt()
                        if (perspective == "white") {
                            row = rows - 1 - row  // flip the row index for white perspective
                        } else {
                            col = cols - 1 - col  // flip the column index for white perspective
                        }
                        if (col in 0 until cols && row in 0 until rows) {
                            if (boardState[row * cols + col].startsWith(turnState)) {
                                selectedPiece = row to col
                                draggedPiece = row to col
                                highlightedTiles = getAvailableMoves(selectedPiece!!) ?: emptyList()
                            } else {
                                draggedPiece = null
                            }
                        }
                    },
                    onDrag = { change, _ ->
                        draggedOffset = change.position
                        change.consume()
                    },
                    onDragEnd = {
                        if (draggedPiece != null) {
                            var dropCol = floor((draggedOffset.x - leftOffset) / tileSize).toInt()
                            var dropRow = floor((draggedOffset.y - topOffset) / tileSize).toInt()
                            if (perspective == "white") {
                                dropRow =
                                    rows - 1 - dropRow  // flip the row index for white perspective
                            } else {
                                dropCol =
                                    cols - 1 - dropCol  // flip the column index for white perspective
                            }

                            // an attempt to move selected piece
                            movePiece(selectedPiece!!, dropRow to dropCol)

                            // clear selection and highlights regardless of
                            // whether the move succeeded, since the piece is being dropped
                            selectedPiece = null
                            draggedPiece = null
                            highlightedTiles = emptyList()
                        }
                    }
                )
            }
    ) {
        // draw light wood background texture
        drawImage(
            image = texture,
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(
                width = size.width.toInt(),
                height = size.height.toInt()
            )
        )

        // draw outer dark border
        drawRect(
            color = darkColor,
            topLeft = Offset(darkBorderThickness / 2, darkBorderThickness / 2),
            size = Size(size.width - darkBorderThickness, size.height - darkBorderThickness),
            style = Stroke(width = darkBorderThickness),
            blendMode = BlendMode.Multiply
        )

        // draw inner light border
        drawRect(
            color = innerBorderColor,
            topLeft = Offset(
                darkBorderThickness + lightBorderThickness / 2,
                darkBorderThickness + lightBorderThickness / 2
            ),
            size = Size(
                size.width - 2 * darkBorderThickness - lightBorderThickness,
                size.height - 2 * darkBorderThickness - lightBorderThickness
            ),
            style = Stroke(width = lightBorderThickness),
            blendMode = BlendMode.Screen
        )

        // draw checkered pattern of the tiles
        for (row in 0 until rows) {
            for (col in 0 until cols) {
                if ((row + col) % 2 == 1) {
                    val tileLeft = leftOffset + col * tileSize
                    val tileTop = topOffset + row * tileSize

                    drawRect(
                        color = darkColor,
                        topLeft = Offset(tileLeft, tileTop),
                        size = Size(tileSize, tileSize),
                        blendMode = BlendMode.Multiply
                    )
                }
            }
        }

        // draw pieces on the board based on the current board state
        for (index in 0 until boardState.size.coerceAtMost(tileCount)) {
            val pieceId = boardState[index]
            if (pieceId.isNotEmpty()) {
                val piecePainter = piecePainters[pieceId]
                if (piecePainter != null) {
                    // calculate the row and column for the current piece based on its index in the boardState list
                    // these are counted from the top-left corner, so we need to adjust for the perspective (white or black)
                    var row = index / cols
                    var col = index % cols

                    if (perspective == "white") {
                        row = rows - 1 - row  // flip the row index for white perspective
                    } else {
                        col = cols - 1 - col  // flip the column index for white perspective
                    }

                    val tileLeft = leftOffset + col * tileSize
                    val tileTop = topOffset + row * tileSize
                    val iconSize = Size(tileSize * 0.9f, tileSize * 0.9f)

                    translate(
                        left = tileLeft + (tileSize - iconSize.width) / 2f,
                        top = tileTop + (tileSize - iconSize.height) / 2f
                    ) {
                        with(piecePainter) {
                            draw(size = iconSize)
                        }
                    }
                }
            }
        }

        if (draggedPiece != null) {
            // draw at finger position with nice offset so it feels "held"
            val pieceId = boardState[draggedPiece!!.first * cols + draggedPiece!!.second]
            if (pieceId.isNotEmpty()) {
                val piecePainter = draggedPiecePainters[pieceId]
                if (piecePainter != null) {
                    val iconSize = Size(tileSize * 1.15f, tileSize * 1.15f)
                    translate(
                        left = draggedOffset.x - iconSize.width / 2,
                        top = draggedOffset.y - iconSize.height / 2
                    ) {
                        with(piecePainter) {
                            draw(size = iconSize)
                        }
                    }
                }
            }
        }

        // draw highlights

        // highlight the currently selected piece
        if (selectedPiece != null) {
            var row = selectedPiece!!.first
            var col = selectedPiece!!.second
            if (perspective == "white") {
                // flip the row index for white perspective
                row = rows - 1 - row
            } else {
                // flip the column index for black perspective
                col = cols - 1 - col
            }
            val strokeThickness = tileSize * 0.035f
            drawRect(
                color = Color(255, 255, 255, 255),
                topLeft = Offset(
                    leftOffset + col * tileSize + strokeThickness / 2f,
                    topOffset + row * tileSize + strokeThickness / 2f
                ),
                size = Size(tileSize - strokeThickness, tileSize - strokeThickness),
                style = Stroke(width = strokeThickness)
            )
        }

        // highlight available moves to empty tiles
        highlightedTiles.filter { (row, col) -> boardState[row * cols + col].isEmpty() }
            .forEach { (row, col) ->
                var row = row
                var col = col
                if (perspective == "white") {
                    // flip the row index for white perspective
                    row = rows - 1 - row
                } else {
                    // flip the column index for black perspective
                    col = cols - 1 - col
                }
                drawRect(
                    color = Color.Green.copy(alpha = 0.25f),
                    topLeft = Offset(col * tileSize + leftOffset, row * tileSize + topOffset),
                    size = Size(tileSize, tileSize)
                )
            }

        // highlight available moves to occupied tiles (captures)
        highlightedTiles.filter { (row, col) -> boardState[row * cols + col].isNotEmpty() }
            .forEach { (row, col) ->
                var row = row
                var col = col
                if (perspective == "white") {
                    // flip the row index for white perspective
                    row = rows - 1 - row
                } else {
                    // flip the column index for black perspective
                    col = cols - 1 - col
                }
                drawRect(
                    color = Color.Red.copy(alpha = 0.25f),
                    topLeft = Offset(col * tileSize + leftOffset, row * tileSize + topOffset),
                    size = Size(tileSize, tileSize)
                )
            }

        // draw coordinate labels along the edges of the board

        // set up font style for the labels
        val fontSize = (darkBorderThickness * 0.3f).sp / density
        val textStyle = TextStyle(color = coordLabelsColor, fontSize = fontSize)

        // construct coordinate lists based on the current perspective (white or black)
        val startLetter = 'A'
        val endLetter = startLetter + cols - 1
        val colCoords = if (perspective == "white") {
            (startLetter..endLetter).toList()
        } else {
            (endLetter downTo startLetter).toList()
        }
        val rowCoords = if (perspective == "white") {
            (rows downTo 1).toList()
        } else {
            (1..rows).toList()
        }

        // add column labels at the top and bottom of the board
        for (col in 0 until cols.coerceAtMost(colCoords.size)) {
            val coord = colCoords[col].toString()
            val measured = textMeasurer.measure(coord, textStyle)
            val x = leftOffset + col * tileSize + (tileSize - measured.size.width) / 2f
            // top
            val yTop = (darkBorderThickness - measured.size.height) * 2f / 3f
            drawText(measured, topLeft = Offset(x, yTop))
            // bottom
            val yBottom =
                size.height - darkBorderThickness + (darkBorderThickness - measured.size.height) / 3f
            drawText(measured, topLeft = Offset(x, yBottom))
        }

        // add row labels on the left and right sides of the board
        for (row in 0 until rows.coerceAtMost(rowCoords.size)) {
            val coord = rowCoords[row].toString()
            val measured = textMeasurer.measure(coord, textStyle)
            val y = topOffset + row * tileSize + (tileSize - measured.size.height) / 2f
            // left
            val xLeft = (darkBorderThickness - measured.size.width) * 2f / 3f
            drawText(measured, topLeft = Offset(xLeft, y))
            // right
            val xRight =
                size.width - darkBorderThickness + (darkBorderThickness - measured.size.width) / 3f
            drawText(measured, topLeft = Offset(xRight, y))
        }
    }
}
