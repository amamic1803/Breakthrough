package io.github.amamic1803.breakthrough

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import io.github.amamic1803.breakthrough.pages.GamePage
import io.github.amamic1803.breakthrough.pages.SettingsPage
import io.github.amamic1803.breakthrough.pages.SetupPage
import io.github.amamic1803.breakthrough.pages.TitlePage
import io.github.amamic1803.breakthrough.settings.rememberAppSettings
import io.github.amamic1803.breakthrough.theme.appTypography
import io.github.amamic1803.breakthrough.theme.darkScheme
import io.github.amamic1803.breakthrough.theme.lightScheme


/**
 * The root of the app.
 *
 * @param onDarkThemeChange Called with whether the dark theme is used, at the start and every time that changes.
 * @param onExit Closes the app, or `null` if the platform doesn't allow that (web), in which case there is no exit button.
 */
@Composable
@Preview
fun App(onDarkThemeChange: (Boolean) -> Unit = {}, onExit: (() -> Unit)? = null) {
    val settings = rememberAppSettings()

    val darkTheme = settings.isDarkTheme()
    LaunchedEffect(darkTheme) { onDarkThemeChange(darkTheme) }

    val pageStack = remember { mutableStateListOf("title") }

    // handles the system back button (phone, TV remote) and Escape on desktop and web
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = pageStack.size > 1, // on the first page, let the system exit the app
        onBackCompleted = { if (pageStack.size > 1) pageStack.removeAt(pageStack.size - 1) }
    )

    // kept here rather than in GamePage, so that the game isn't lost when another page is opened on top of it
    val gameState = remember { GameState(settings) }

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
            when (pageStack.last()) {
                "title" -> TitlePage(pageStack, onExit)

                "setup" -> SetupPage(pageStack, settings, gameState)

                "settings" -> SettingsPage(pageStack, settings)

                "game" -> GamePage(pageStack, settings, gameState)
            }
        }
    }
}
