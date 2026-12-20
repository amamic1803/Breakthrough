package io.github.amamic1803.breakthrough

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.tooling.preview.Preview
import io.github.amamic1803.breakthrough.agents.Agent
import io.github.amamic1803.breakthrough.agents.Human
import io.github.amamic1803.breakthrough.pages.GamePage
import io.github.amamic1803.breakthrough.pages.TitlePage
import io.github.amamic1803.breakthrough.theme.appTypography
import io.github.amamic1803.breakthrough.theme.darkScheme
import io.github.amamic1803.breakthrough.theme.lightScheme


@Composable
@Preview
fun App(onDarkThemeChange: (Boolean) -> Unit = {}) {
    val isSystemDark = isSystemInDarkTheme()
    var darkTheme by remember { mutableStateOf(isSystemDark) }
    val changeTheme = { darkTheme = !darkTheme }
    LaunchedEffect(darkTheme) { onDarkThemeChange(darkTheme) }

    var page by remember { mutableStateOf("title") }
    val setPage = { newPage: String -> page = newPage }

    var agentWhite: Agent by remember { mutableStateOf(Human()) }
    val setAgentWhite = { agent: Agent -> agentWhite = agent }
    var agentBlack: Agent by remember { mutableStateOf(Human()) }
    val setAgentBlack = { agent: Agent -> agentBlack = agent }

    var autoRestart by remember { mutableStateOf(false) }
    val setAutoRestart = { newAutoRestart: Boolean -> autoRestart = newAutoRestart }

    MaterialTheme(
        colorScheme = if (darkTheme) darkScheme else lightScheme,
        typography = appTypography()
    ) {
        when (page) {
            "title" -> TitlePage(
                page,
                setPage,
                changeTheme,
                agentWhite,
                setAgentWhite,
                agentBlack,
                setAgentBlack,
                autoRestart,
                setAutoRestart
            )

            "game" -> GamePage(page, setPage, changeTheme, agentWhite, agentBlack, autoRestart)
        }
    }
}
