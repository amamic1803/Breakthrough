package io.github.amamic1803.breakthrough

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.tooling.preview.Preview
import io.github.amamic1803.breakthrough.pages.GamePage
import io.github.amamic1803.breakthrough.pages.TitlePage


@Composable
@Preview
fun App() {
    var page by remember { mutableStateOf("title") }
    val setPage = { newPage: String -> page = newPage }

    MaterialTheme {
        when (page) {
            "title" -> TitlePage(page, setPage)
            "game" -> GamePage(page, setPage)
        }
    }
}
