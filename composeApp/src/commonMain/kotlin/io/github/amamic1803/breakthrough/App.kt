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
import io.github.amamic1803.breakthrough.agents.Agent
import io.github.amamic1803.breakthrough.agents.Human
import io.github.amamic1803.breakthrough.pages.GamePage
import io.github.amamic1803.breakthrough.pages.TitlePage
import io.github.amamic1803.breakthrough.pages.findAgent
import io.github.amamic1803.breakthrough.settings.AppSettings
import io.github.amamic1803.breakthrough.theme.appTypography
import io.github.amamic1803.breakthrough.theme.darkScheme
import io.github.amamic1803.breakthrough.theme.lightScheme


@Composable
@Preview
fun App(onDarkThemeChange: (Boolean) -> Unit = {}) {
    val settings = remember { AppSettings() }

    var themeOverride by remember { mutableStateOf(settings.darkTheme) }
    val darkTheme = themeOverride ?: isSystemInDarkTheme()
    val changeTheme = {
        val newDarkTheme = !darkTheme
        themeOverride = newDarkTheme
        settings.darkTheme = newDarkTheme
    }
    LaunchedEffect(darkTheme) { onDarkThemeChange(darkTheme) }

    var page by remember { mutableStateOf("title") }
    val setPage = { newPage: String -> page = newPage }

    var agentWhite: Agent by remember { mutableStateOf(findAgent(settings.agentWhite)) }
    val setAgentWhite = { agent: Agent ->
        agentWhite = agent
        settings.agentWhite = agent.identifier()
    }
    var agentBlack: Agent by remember { mutableStateOf(Human()) }
    val setAgentBlack = { agent: Agent -> agentBlack = agent }

    var autoRestart by remember { mutableStateOf(false) }
    val setAutoRestart = { newAutoRestart: Boolean -> autoRestart = newAutoRestart }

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

                "game" -> GamePage(page, setPage, changeTheme, settings)
            }
        }
    }
}
