package com.example.breakthrough

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import breakthrough.composeapp.generated.resources.Res
import breakthrough.composeapp.generated.resources.wood_texture_light
import breakthrough.composeapp.generated.resources.pawn_black
import breakthrough.composeapp.generated.resources.pawn_white
import org.jetbrains.compose.resources.imageResource
import org.jetbrains.compose.resources.vectorResource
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
    boardState: List<String> = listOf("wPawn", "bPawn"),
    pieces: Map<String, ImageVector> = mapOf("bPawn" to vectorResource(Res.drawable.pawn_black), "wPawn" to vectorResource(Res.drawable.pawn_white)),
    paddingValues: PaddingValues = PaddingValues(16.dp)
) {
    // calculate the number of rows and columns based on the total tile count
    val rows = sqrt(tileCount.toDouble()).toInt()
    val cols = rows  // assuming a square board, cols = rows

    // remember the text measurer for measuring coordinate labels
    val textMeasurer = rememberTextMeasurer()

    // remember the painters for the pieces based on the provided ImageVectors
    val piecePainters = pieces.mapValues { rememberVectorPainter(it.value) }

    // main canvas for drawing the chessboard
    Canvas(
        modifier = Modifier
            .aspectRatio(1f, matchHeightConstraintsFirst = true)  // maintain a square aspect ratio
            .padding(paddingValues)
    ) {
        // calculate various dimensions based on the board size and the specified ratios
        val darkBorderThickness = size.width * outerBorderThicknessRatio    // the actual thickness of the outer dark border
        val lightBorderThickness = size.width * innerBorderThicknessRatio   // the actual thickness of the inner light border
        val leftOffset = darkBorderThickness + lightBorderThickness         // the offset from the left edge where the first tile starts (accounts for both borders)
        val topOffset = leftOffset                                          // same as top offset since we want equal borders on all sides
        val innerSize = size.width - 2 * leftOffset                         // the size of the area inside the borders where the tiles will be drawn
        val tileSize = innerSize / cols                                     // the size of each individual tile based on the number of columns/rows and the inner size of the board
        val isWhite = perspective == "white"                                // determine if the perspective is from the white player's side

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

                    if (isWhite) {
                        row = rows - 1 - row  // flip the row index for white perspective
                    } else {
                        col = cols - 1 - col  // flip the column index for white perspective
                    }

                    val tileLeft = leftOffset + col * tileSize
                    val tileTop = topOffset + row * tileSize
                    val iconSize = Size(tileSize * 0.9f, tileSize * 0.9f)

                    translate(left = tileLeft + (tileSize - iconSize.width) / 2f, top = tileTop + (tileSize - iconSize.height) / 2f) {
                        with(piecePainter) {
                            draw(size = iconSize)
                        }
                    }
                }
            }
        }

        // draw coordinate labels along the edges of the board

        // set up font style for the labels
        val fontSize = (darkBorderThickness * 0.3f).sp / density
        val textStyle = TextStyle(color = coordLabelsColor, fontSize = fontSize)

        // construct coordinate lists based on the current perspective (white or black)
        val startLetter = 'A'
        val endLetter = startLetter + cols - 1
        val colCoords = if (isWhite) {
            (startLetter..endLetter).toList()
        } else {
            (endLetter downTo startLetter).toList()
        }
        val rowCoords = if (isWhite) {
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
            val yBottom = size.height - darkBorderThickness + (darkBorderThickness - measured.size.height) / 3f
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
            val xRight = size.width - darkBorderThickness + (darkBorderThickness - measured.size.width) / 3f
            drawText(measured, topLeft = Offset(xRight, y))
        }
    }
}
