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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import breakthrough.composeapp.generated.resources.Res
import breakthrough.composeapp.generated.resources.light_wood_texture
import org.jetbrains.compose.resources.imageResource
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
 * @param paddingValues The padding around the chessboard.
 * @param perspective Determines which player's perspective the board is rendered from ("white" or "black"). This can be used to flip the board if needed.
 */
@Composable
@Preview
fun Chessboard(
    tileCount: Int = 64,
    texture: ImageBitmap = imageResource(Res.drawable.light_wood_texture),
    darkColor: Color = Color(128, 86, 50),
    outerBorderThicknessRatio: Float = 0.08f,
    innerBorderThicknessRatio: Float = 0.0125f,
    innerBorderColor: Color = Color(255, 255, 255, 102),
    paddingValues: PaddingValues = PaddingValues(16.dp),
    perspective: String = "black"
) {
    // calculate the number of rows and columns based on the total tile count
    val rows = sqrt(tileCount.toDouble()).toInt()
    val cols = rows  // assuming a square board, cols = rows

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
                        blendMode = BlendMode.Multiply   // this is the magic
                    )
                }
            }
        }
    }
}
