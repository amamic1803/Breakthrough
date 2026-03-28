package io.github.amamic1803.breakthrough.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
 * @param id An optional identifier for the chessboard, can be changed to force resetting internal states (like selected piece).
 * @param perspective Determines which player's perspective the board is rendered from ("white" or "black"). This can be used to flip the board if needed.
 * @param board A list of strings representing the current state of the board, where each string corresponds to a tile (in the order from bottom-left to top-right, row by row, from white's perspective). Each string can be empty for an empty tile or contain a piece identifier. The piece identifier should be in format "color-type" (e.g., "white-pawn", "black-king") and should match the keys in the [pieces] map to render the correct piece icons.
 * @param turn A string indicating which player's turn it is ("white" or "black"). This can be used to determine which pieces are selectable.
 * @param move A function that takes the current position of a piece and a new position, and attempts to move the piece. If the move succeeds, it returns true and the board state should be updated accordingly.
 * @param getMoves A function that takes the position of a piece (row, column) and returns a list of available moves for that piece, where each move is represented as a pair of (row, column) indices. This is used to determine which tiles to highlight when a piece is selected.
 * @param pieces A map of piece identifiers to their corresponding [ImageVector] icons for both white and black pieces. The keys should match the identifiers used in the [board] list.
 * @param paddingValues The padding around the chessboard.
 * @param readonly If true, disables all interactions with the chessboard (clicks and drag-and-drop), making it effectively read-only. This can be used to display a static board state without allowing the user to change it.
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
    id: Int = 0,
    perspective: String = "white",
    board: List<String> = List(tileCount) { "white-pawn" },
    turn: String = "white",
    move: (Pair<Int, Int>, Pair<Int, Int>) -> Boolean = { _, _ -> false },
    getMoves: (Pair<Int, Int>) -> List<Pair<Int, Int>> = { _ -> emptyList() },
    pieces: Map<String, ImageVector> = mapOf(
        "black-pawn" to vectorResource(Res.drawable.black_pawn),
        "white-pawn" to vectorResource(Res.drawable.white_pawn)
    ),
    paddingValues: PaddingValues = PaddingValues(0.dp),
    readonly: Boolean = false
) {
    // calculate the number of rows and columns based on the total tile count
    val rows = sqrt(tileCount.toDouble()).toInt()
    val cols = rows  // assuming a square board, cols = rows

    // get the font family from the Material theme for drawing coordinate labels
    val fontFamily = MaterialTheme.typography.labelMedium.fontFamily

    // remember the text measurer for measuring text size to be drawn on the canvas
    val textMeasurer = rememberTextMeasurer()

    // remember the painters for the pieces based on the provided ImageVectors
    val piecePainters = pieces.mapValues { rememberVectorPainter(it.value) }

    // create separate painters for the dragged piece to allow for visual effects like scaling
    // during drag (android caches painters so reusing piecePainters for both static and dragged
    // pieces can cause issues with the visual effects)
    val draggedPiecePainters = pieces.mapValues { rememberVectorPainter(it.value) }

    // states to hold various calculated dimensions
    var outerBorderThickness by remember { mutableStateOf(0f) }  // the actual thickness of the outer dark border
    var innerBorderThickness by remember { mutableStateOf(0f) }  // the actual thickness of the inner light border
    var leftOffset by remember { mutableStateOf(0f) }            // the offset from the left edge where the first tile starts (accounts for both borders)
    var topOffset by remember { mutableStateOf(0f) }             // same as top offset since we want equal borders on all sides
    var innerSize by remember { mutableStateOf(0f) }             // the size of the area inside the borders where the tiles will be drawn
    var tileSize by remember { mutableStateOf(0f) }              // the size of each individual tile based on the number of columns/rows and the inner size of the board

    // the currently selected piece's position (row, col)
    var currentPiece by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    // list of tiles to highlight based on the currently selected piece
    var highlightTiles by remember { mutableStateOf(emptyList<Pair<Int, Int>>()) }

    // whether a drag gesture is currently in progress
    var dragMotion by remember { mutableStateOf(false) }
    // drag offset for the current drag gesture
    var dragOffset by remember { mutableStateOf(Offset(0f, 0f)) }

    // reset chessboard when the game changes (id changes), clearing selection and highlights
    LaunchedEffect(id, readonly) {
        currentPiece = null
        highlightTiles = emptyList()
        dragMotion = false
    }

    // normalize (row, col) coordinates with respect to the perspective (white or black)
    // so that the rest of the code can work with a consistent coordinate system regardless of the perspective
    // this is invertible, so it can be used both for converting (row, col) to perspective-adjusted coordinates and
    // back from perspective-adjusted coordinates to the actual (row, col) on the board
    val normalizeCoords = { row: Int, col: Int ->
        var nRow = row
        var nCol = col
        if (perspective == "white") {
            nRow = rows - 1 - nRow  // flip the row index for white perspective
        } else {
            nCol = cols - 1 - nCol  // flip the column index for white perspective
        }
        nRow to nCol
    }

    // convert from pixel offset to (row, col) coordinates based on the current dimensions and perspective
    val offsetToCoords = { x: Float, y: Float ->
        val col = floor((x - leftOffset) / tileSize).toInt()
        val row = floor((y - topOffset) / tileSize).toInt()
        normalizeCoords(row, col)
    }

    // main canvas for drawing the chessboard
    Canvas(
        modifier = Modifier
            .aspectRatio(1f, matchHeightConstraintsFirst = true)  // maintain a square aspect ratio
            .padding(paddingValues)
            .onSizeChanged { newSize ->
                // update dimensions when the size of the canvas changes
                outerBorderThickness = newSize.width * outerBorderThicknessRatio
                innerBorderThickness = newSize.width * innerBorderThicknessRatio
                leftOffset = outerBorderThickness + innerBorderThickness
                topOffset = leftOffset
                innerSize = newSize.width - 2 * leftOffset
                tileSize = innerSize / cols
            }
            .pointerInput(perspective, board, turn) {
                // click
                detectTapGestures { offset ->
                    if (readonly) return@detectTapGestures  // do nothing if readonly
                    val (row, col) = offsetToCoords(offset.x, offset.y)
                    // check if the click is within the bounds of the tiles
                    if (col in 0 until cols && row in 0 until rows) {
                        if (currentPiece == null) {
                            // no piece selected currently,
                            // select piece if it's the current player's piece
                            if (board[row * cols + col].startsWith(turn)) {
                                currentPiece = row to col
                                highlightTiles = getMoves(currentPiece!!)
                            }
                        } else if (currentPiece == row to col) {
                            // click on the currently selected piece, so deselect it
                            currentPiece = null
                            highlightTiles = emptyList()
                        } else {
                            // an attempt to move the selected piece
                            if (move(currentPiece!!, row to col)) {
                                // move succeeded, deselect piece and clear highlights
                                currentPiece = null
                                highlightTiles = emptyList()
                            } else {
                                // move failed
                                // if the clicked tile is another piece of the current player, switch selection
                                // otherwise, clear selection and highlights
                                if (board[row * cols + col].startsWith(turn)) {
                                    currentPiece = row to col
                                    highlightTiles = getMoves(currentPiece!!)
                                } else {
                                    currentPiece = null
                                    highlightTiles = emptyList()
                                }
                            }
                        }
                    }
                }
            }
            .pointerInput(perspective, board, turn) {
                // drag and drop
                detectDragGestures(
                    onDragStart = { offset ->
                        dragMotion = true
                        dragOffset = offset
                        if (readonly) return@detectDragGestures  // do nothing if readonly
                        val (row, col) = offsetToCoords(offset.x, offset.y)
                        // check if the drag start is within the bounds of the tiles
                        if (col in 0 until cols && row in 0 until rows) {
                            // if the dragged piece belongs to the current player, select it and show highlights
                            // otherwise, check if there is a selected piece that can move to the clicked location
                            // if there is, treat it as a click (prevents user from accidentally dragging when they actually want to click to move a piece)
                            // otherwise, clear selection and highlights (dragging from an empty tile or opponent's piece deselects eventual previous selection, similar to click behavior)
                            if (board[row * cols + col].startsWith(turn)) {
                                currentPiece = row to col
                                highlightTiles = getMoves(currentPiece!!)
                            } else if (currentPiece != null && highlightTiles.contains(row to col)) {
                                if (move(currentPiece!!, row to col)) {
                                    dragMotion =
                                        false  // end the drag motion immediately since the piece has been moved
                                    currentPiece = null
                                    highlightTiles = emptyList()
                                }
                            } else {
                                currentPiece = null
                                highlightTiles = emptyList()
                            }
                        }
                    },
                    onDrag = { change, _ ->
                        dragOffset = change.position
                        change.consume()
                    },
                    onDragEnd = {
                        dragMotion = false
                        println("Drag ended at offset: $dragOffset")
                        if (readonly) return@detectDragGestures  // do nothing if readonly
                        if (currentPiece != null) {
                            val (row, col) = offsetToCoords(dragOffset.x, dragOffset.y)

                            // dropped on the original tile, so leave the selection and highlight as is
                            // this prevents accidental drags when user actually wants to click
                            if (row to col == currentPiece) {
                                return@detectDragGestures
                            }

                            // check if the drop position is within the bounds of the tiles and
                            // attempt to move the piece there
                            if (col in 0 until cols && row in 0 until rows) {
                                move(currentPiece!!, row to col)
                            }

                            // clear selection and highlights regardless of
                            // whether the move succeeded, since the piece is being dropped
                            currentPiece = null
                            highlightTiles = emptyList()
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
            topLeft = Offset(outerBorderThickness / 2, outerBorderThickness / 2),
            size = Size(size.width - outerBorderThickness, size.height - outerBorderThickness),
            style = Stroke(width = outerBorderThickness),
            blendMode = BlendMode.Multiply
        )

        // draw inner light border
        drawRect(
            color = innerBorderColor,
            topLeft = Offset(
                outerBorderThickness + innerBorderThickness / 2,
                outerBorderThickness + innerBorderThickness / 2
            ),
            size = Size(
                size.width - 2 * outerBorderThickness - innerBorderThickness,
                size.height - 2 * outerBorderThickness - innerBorderThickness
            ),
            style = Stroke(width = innerBorderThickness),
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
        for (index in 0 until board.size.coerceAtMost(tileCount)) {
            val pieceId = board[index]
            if (pieceId.isNotEmpty()) {
                val piecePainter = piecePainters[pieceId]
                if (piecePainter != null) {
                    // calculate the row and column for the current piece based on its index in the boardState list
                    // these are counted from the top-left corner, so we need to adjust for the perspective (white or black)
                    val (row, col) = normalizeCoords(index / cols, index % cols)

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

        // mark highlighted tiles
        // highlight the currently selected piece
        if (currentPiece != null) {
            val (row, col) = normalizeCoords(currentPiece!!.first, currentPiece!!.second)
            val strokeThickness = tileSize * 0.05f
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
        highlightTiles.forEach { (row, col) ->
            val hover = dragMotion && offsetToCoords(dragOffset.x, dragOffset.y) == (row to col)
            val empty = board[row * cols + col].isEmpty()
            val color = if (empty) {
                Color.Green
            } else {
                Color.Red
            }
            val (row, col) = normalizeCoords(row, col)
            if (hover) {
                drawRect(
                    color = color.copy(alpha = 0.75f),
                    topLeft = Offset(
                        leftOffset + col * tileSize,
                        topOffset + row * tileSize
                    ),
                    size = Size(tileSize, tileSize),
                )
            } else if (empty) {
                drawCircle(
                    color = color,
                    center = Offset(
                        leftOffset + col * tileSize + tileSize / 2f,
                        topOffset + row * tileSize + tileSize / 2f
                    ),
                    radius = tileSize * 0.15f,
                )
            } else {
                val strokeThickness = tileSize * 0.05f
                drawRect(
                    color = color,
                    topLeft = Offset(
                        leftOffset + col * tileSize + strokeThickness / 2f,
                        topOffset + row * tileSize + strokeThickness / 2f
                    ),
                    size = Size(tileSize - strokeThickness, tileSize - strokeThickness),
                    style = Stroke(width = strokeThickness)
                )
            }
        }

        // draw coordinate labels along the edges of the board
        // set up font style for the labels
        val fontSize = (outerBorderThickness * 0.3f).sp / density
        val textStyle =
            TextStyle(color = coordLabelsColor, fontSize = fontSize, fontFamily = fontFamily)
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
            val yTop = (outerBorderThickness - measured.size.height) * 2f / 3f
            drawText(measured, topLeft = Offset(x, yTop))
            // bottom
            val yBottom =
                size.height - outerBorderThickness + (outerBorderThickness - measured.size.height) / 3f
            drawText(measured, topLeft = Offset(x, yBottom))
        }
        // add row labels on the left and right sides of the board
        for (row in 0 until rows.coerceAtMost(rowCoords.size)) {
            val coord = rowCoords[row].toString()
            val measured = textMeasurer.measure(coord, textStyle)
            val y = topOffset + row * tileSize + (tileSize - measured.size.height) / 2f
            // left
            val xLeft = (outerBorderThickness - measured.size.width) * 2f / 3f
            drawText(measured, topLeft = Offset(xLeft, y))
            // right
            val xRight =
                size.width - outerBorderThickness + (outerBorderThickness - measured.size.width) / 3f
            drawText(measured, topLeft = Offset(xRight, y))
        }

        // draw the dragged piece on top of everything else so it doesn't get hidden behind other elements
        if (dragMotion && currentPiece != null) {
            // draw at finger position with nice offset so it feels "held"
            val pieceId = board[currentPiece!!.first * cols + currentPiece!!.second]
            if (pieceId.isNotEmpty()) {
                val piecePainter = draggedPiecePainters[pieceId]
                if (piecePainter != null) {
                    val iconSize = Size(tileSize * 1.15f, tileSize * 1.15f)
                    translate(
                        left = dragOffset.x - iconSize.width / 2,
                        top = dragOffset.y - iconSize.height / 2
                    ) {
                        with(piecePainter) {
                            draw(size = iconSize)
                        }
                    }
                }
            }
        }
    }
}
