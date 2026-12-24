package io.github.amamic1803.breakthrough.pages

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import io.github.amamic1803.breakthrough.settings.AppSettings
import io.github.amamic1803.breakthrough.settings.rememberAppSettings

@Composable
@Preview
fun SettingsPage(
    pageStack: MutableList<String> = remember { mutableStateListOf("title", "settings") },
    settings: AppSettings = rememberAppSettings()
) {

}
