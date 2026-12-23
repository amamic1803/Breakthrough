package io.github.amamic1803.breakthrough

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import io.github.amamic1803.breakthrough.pages.GamePage
import io.github.amamic1803.breakthrough.pages.TitlePage
import io.github.amamic1803.breakthrough.settings.rememberAppSettings
import io.github.amamic1803.breakthrough.theme.appTypography
import io.github.amamic1803.breakthrough.theme.darkScheme
import io.github.amamic1803.breakthrough.theme.lightScheme


@Composable
@Preview
fun App(onDarkThemeChange: (Boolean) -> Unit = {}) {
    val settings = rememberAppSettings()

    val darkTheme = settings.darkTheme ?: isSystemInDarkTheme()
    val changeTheme = { settings.darkTheme = !darkTheme }
    LaunchedEffect(darkTheme) { onDarkThemeChange(darkTheme) }

    var page by remember { mutableStateOf("title") }
    val setPage = { newPage: String -> page = newPage }

    // agents are kept here rather than in GamePage, so that they (and the models they load) are reused between games
    val agentWhite by remember { derivedStateOf { settings.agentWhite.createAgent() } }
    val agentBlack by remember { derivedStateOf { settings.agentBlack.createAgent() } }

    MaterialTheme(
        colorScheme = if (darkTheme) darkScheme else lightScheme,
        typography = appTypography()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(color = MaterialTheme.colorScheme.surface)
                .safeContentPadding()
        ) {
            when (page) {
                "title" -> TitlePage(
                    page,
                    setPage,
                    changeTheme,
                    settings
                )

                "game" -> GamePage(
                    page,
                    setPage,
                    changeTheme,
                    settings,
                    agentWhite,
                    agentBlack
                )
            }
        }
    }
}
