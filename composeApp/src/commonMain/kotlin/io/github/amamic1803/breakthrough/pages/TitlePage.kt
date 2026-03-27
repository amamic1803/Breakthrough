package io.github.amamic1803.breakthrough.pages

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview


@Composable
@Preview
fun TitlePage(page: String = "title", setPage: (String) -> Unit = {}) {
    Button(onClick = { setPage("game") }) {
        Text("Start Game")
    }
}
