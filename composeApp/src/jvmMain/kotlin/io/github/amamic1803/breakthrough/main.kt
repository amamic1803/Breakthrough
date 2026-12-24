package io.github.amamic1803.breakthrough

import org.jetbrains.compose.resources.painterResource
import breakthrough.composeapp.generated.resources.Res
import breakthrough.composeapp.generated.resources.white_pawn
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Breakthrough",
        icon = painterResource(Res.drawable.white_pawn)
    ) {
        App(onExit = ::exitApplication)
    }
}