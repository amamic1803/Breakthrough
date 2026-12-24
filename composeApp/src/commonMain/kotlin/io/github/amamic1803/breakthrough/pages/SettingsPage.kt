package io.github.amamic1803.breakthrough.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.amamic1803.breakthrough.components.BackButton
import io.github.amamic1803.breakthrough.components.arrowKeyNavigation
import io.github.amamic1803.breakthrough.components.focusHighlight
import io.github.amamic1803.breakthrough.components.initialFocus
import io.github.amamic1803.breakthrough.components.pageFocus
import io.github.amamic1803.breakthrough.settings.AppSettings
import io.github.amamic1803.breakthrough.settings.rememberAppSettings

/** The selectable themes, with the value of [AppSettings.darkTheme] that each one stands for. */
private val THEMES: List<Pair<String, Boolean?>> = listOf("System" to null, "Light" to false, "Dark" to true)

@Composable
@Preview
fun SettingsPage(
    pageStack: MutableList<String> = remember { mutableStateListOf("title", "settings") },
    settings: AppSettings = rememberAppSettings()
) {
    var confirmClear by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            horizontalArrangement = Arrangement.Start
        ) {
            BackButton(
                onClick = { if (pageStack.size > 1) pageStack.removeAt(pageStack.size - 1) },
                modifier = Modifier.pageFocus("back")
            )
        }
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Theme",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.widthIn(max = 400.dp).fillMaxWidth()) {
                THEMES.forEachIndexed { index, (name, darkTheme) ->
                    SegmentedButton(
                        selected = settings.darkTheme == darkTheme,
                        onClick = { settings.darkTheme = darkTheme },
                        shape = SegmentedButtonDefaults.itemShape(index, THEMES.size),
                        modifier = Modifier
                            .pageFocus(name, default = settings.darkTheme == darkTheme)
                            .focusHighlight(SegmentedButtonDefaults.itemShape(index, THEMES.size), scale = 1.05f)
                            .height(40.dp)
                            .pointerHoverIcon(PointerIcon.Hand)
                    ) {
                        Text(name)
                    }
                }
            }
            // clearing also resets the agents, so it isn't offered while a game is being played
            if ("game" !in pageStack) {
                OutlinedButton(
                    onClick = { confirmClear = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .padding(top = 30.dp)
                        .pageFocus("clear")
                        .focusHighlight()
                        .height(40.dp)
                        .pointerHoverIcon(PointerIcon.Hand)
                ) {
                    Text("Clear saved data")
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            modifier = Modifier.arrowKeyNavigation(),
            title = { Text("Clear saved data?") },
            text = { Text("This resets the theme, the selected players and all of their settings to the defaults.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        settings.clear()
                        confirmClear = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.focusHighlight().height(40.dp).pointerHoverIcon(PointerIcon.Hand)
                ) {
                    Text("Clear")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmClear = false },
                    modifier = Modifier
                        .initialFocus()
                        .focusHighlight()
                        .height(40.dp)
                        .pointerHoverIcon(PointerIcon.Hand)
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}
