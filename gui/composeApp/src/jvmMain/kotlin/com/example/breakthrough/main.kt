package com.example.breakthrough

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Breakthrough",
    ) {
        App()
    }
}