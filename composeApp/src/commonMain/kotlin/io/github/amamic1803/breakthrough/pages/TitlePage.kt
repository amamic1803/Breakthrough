package io.github.amamic1803.breakthrough.pages

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import breakthrough.composeapp.generated.resources.Res
import breakthrough.composeapp.generated.resources.black_pawn
import breakthrough.composeapp.generated.resources.white_pawn
import io.github.amamic1803.breakthrough.GameState
import io.github.amamic1803.breakthrough.components.ChangeThemeButton
import io.github.amamic1803.breakthrough.settings.AgentSettings
import io.github.amamic1803.breakthrough.settings.AppSettings
import io.github.amamic1803.breakthrough.settings.rememberAppSettings
import org.jetbrains.compose.resources.vectorResource


@Composable
@Preview
fun TitlePage(
    pageStack: MutableList<String> = remember { mutableStateListOf("title") },
    settings: AppSettings = rememberAppSettings(),
    gameState: GameState = remember { GameState(settings) }
) {
    val darkTheme = settings.isDarkTheme()
    val autoRestartEnabled = !settings.agentWhite.isHuman && !settings.agentBlack.isHuman
    LaunchedEffect(autoRestartEnabled) {
        if (!autoRestartEnabled && settings.autoRestart) {
            settings.autoRestart = false
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)
        ) {
            ChangeThemeButton(onClick = { settings.darkTheme = !darkTheme })
        }
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            Image(
                imageVector = vectorResource(Res.drawable.white_pawn),
                contentDescription = "Title Logo",
                modifier = Modifier.fillMaxHeight(0.35f).aspectRatio(1f)
            )
            Button(
                onClick = {
                    gameState.startNew()
                    pageStack.add("game")
                },
                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                    .padding(0.dp, 10.dp, 0.dp, 15.dp)
            ) {
                Text("Start Game")
            }
            if (autoRestartEnabled) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    Checkbox(
                        checked = settings.autoRestart,
                        onCheckedChange = { settings.autoRestart = it },
                        modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                    )
                    Text(
                        text = "Auto restart",
                        fontFamily = MaterialTheme.typography.titleSmall.fontFamily,
                        fontSize = MaterialTheme.typography.titleSmall.fontSize,
                        fontWeight = MaterialTheme.typography.titleSmall.fontWeight,
                        lineHeight = MaterialTheme.typography.titleSmall.lineHeight,
                        letterSpacing = MaterialTheme.typography.titleSmall.letterSpacing,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(0.dp, 5.dp, 0.dp, 5.dp)
                    )
                }
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                AgentSelector(
                    label = {
                        Image(
                            imageVector = vectorResource(Res.drawable.white_pawn),
                            contentDescription = "Player white",
                            modifier = Modifier.width(30.dp).aspectRatio(1f)
                        )
                    },
                    selectedAgent = settings.agentWhite.identifier,
                    onAgentSelected = { settings.agentWhite.identifier = it }
                )
                AgentSelector(
                    label = {
                        Image(
                            imageVector = vectorResource(Res.drawable.black_pawn),
                            contentDescription = "Player black",
                            modifier = Modifier.width(30.dp).aspectRatio(1f)
                        )
                    },
                    selectedAgent = settings.agentBlack.identifier,
                    onAgentSelected = { settings.agentBlack.identifier = it }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgentSelector(
    label: @Composable () -> Unit,
    selectedAgent: String,
    onAgentSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = Modifier.padding(horizontal = 10.dp)
    ) {
        OutlinedTextField(
            value = selectedAgent,
            onValueChange = {},
            readOnly = true,
            label = label,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            enabled = false,
            colors = OutlinedTextFieldDefaults.colors(
                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                disabledBorderColor = MaterialTheme.colorScheme.outline,
                disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            modifier = Modifier.menuAnchor(type = ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .pointerHoverIcon(PointerIcon.Hand, overrideDescendants = true)
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            AgentSettings.AGENT_IDENTIFIERS.forEach { agent ->
                DropdownMenuItem(
                    text = { Text(agent) },
                    onClick = {
                        onAgentSelected(agent)
                        expanded = false
                    },
                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                )
            }
        }
    }
}
