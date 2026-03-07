package com.example.breakthrough

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import org.jetbrains.compose.resources.painterResource
import breakthrough.composeapp.generated.resources.Res
import breakthrough.composeapp.generated.resources.compose_multiplatform

@Composable
@Preview
fun App() {
    MaterialTheme {
        var showContent by remember { mutableStateOf(false) }
        Column(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.primaryContainer)
                .safeContentPadding()
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Button(onClick = { showContent = !showContent }) {
                Text("Click me!")
            }
            AnimatedVisibility(showContent) {
                val greeting = remember { Greeting().greet() }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Image(painterResource(Res.drawable.compose_multiplatform), null)
                    Text("Compose: $greeting")
                }
            }

//            Column(
//                modifier = Modifier
//                    .aspectRatio(1f, matchHeightConstraintsFirst = true)
//                    .padding(16.dp)
//                    .paint(lightTileTexture, contentScale = ContentScale.FillBounds)
//                    .paint(
//                        darkTileTexture,
//                        contentScale = ContentScale.FillBounds,
//                    )
//                    .border(25.dp, Color.Transparent, shape = RoundedCornerShape(5.dp))
//                    .padding(25.dp)
//            ) {
//                repeat(8) { row ->
//                    Row(
//                        modifier = Modifier
//                            .fillMaxWidth()
//                            .weight(1f),
//                    ) {
//                        repeat(8) { col ->
//                            val isLight = (row + col) % 2 == 0
//                            val backgroundTexture = if (isLight) woodTexture else darkTileTexture
//
//                            Box(
//                                modifier = Modifier
//                                    .weight(1f)
//                                    .aspectRatio(1f)
//                                    .paint(backgroundTexture, contentScale = ContentScale.FillBounds),
//                                contentAlignment = Alignment.Center,
//                            ) {
//                                Text("$row,$col", color = if (isLight) Color.Black else Color.White)
//                            }
//                        }
//                    }
//                }
//            }

            Chessboard()
        }
    }
}
