package io.github.amamic1803.breakthrough.pages

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import breakthrough.composeapp.generated.resources.Res
import breakthrough.composeapp.generated.resources.black_pawn
import breakthrough.composeapp.generated.resources.white_pawn
import io.github.amamic1803.breakthrough.GameState
import io.github.amamic1803.breakthrough.agents.heuristics.heuristics
import io.github.amamic1803.breakthrough.components.BackButton
import io.github.amamic1803.breakthrough.components.LocalFocusVisible
import io.github.amamic1803.breakthrough.components.SettingsButton
import io.github.amamic1803.breakthrough.components.focusHighlight
import io.github.amamic1803.breakthrough.components.initialFocus
import io.github.amamic1803.breakthrough.components.pageFocus
import io.github.amamic1803.breakthrough.settings.AgentSettings
import io.github.amamic1803.breakthrough.settings.AlphaZeroSettings
import io.github.amamic1803.breakthrough.settings.AppSettings
import io.github.amamic1803.breakthrough.settings.MCTSSettings
import io.github.amamic1803.breakthrough.settings.MinimaxSettings
import io.github.amamic1803.breakthrough.settings.rememberAppSettings
import org.jetbrains.compose.resources.vectorResource


@Composable
@Preview
fun SetupPage(
    pageStack: MutableList<String> = remember { mutableStateListOf("title", "setup") },
    settings: AppSettings = rememberAppSettings(),
    gameState: GameState = remember { GameState(settings) }
) {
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
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            BackButton(
                onClick = { if (pageStack.size > 1) pageStack.removeAt(pageStack.size - 1) },
                modifier = Modifier.pageFocus("back")
            )
            SettingsButton(onClick = { pageStack.add("settings") }, modifier = Modifier.pageFocus("settings"))
        }
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            // fill the page if there is enough space, otherwise scroll
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    PlayerCard(
                        isWhite = true,
                        settings = settings.agentWhite,
                        onConfigure = { pageStack.add("agentWhite") }
                    )
                    PlayerCard(
                        isWhite = false,
                        settings = settings.agentBlack,
                        onConfigure = { pageStack.add("agentBlack") }
                    )
                }
                if (autoRestartEnabled) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .padding(vertical = 10.dp)
                            .pageFocus("autoRestart")
                            .focusHighlight()
                            .clip(CircleShape)
                            .pointerHoverIcon(PointerIcon.Hand)
                            .toggleable(value = settings.autoRestart, role = Role.Checkbox) { settings.autoRestart = it }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Checkbox(checked = settings.autoRestart, onCheckedChange = null)
                        Text(
                            text = "Auto restart",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Button(
                    onClick = {
                        gameState.startNew()
                        pageStack.add("game")
                    },
                    modifier = Modifier
                        .padding(vertical = 10.dp)
                        .pageFocus("start", default = true)
                        .focusHighlight()
                        .height(40.dp)
                        .pointerHoverIcon(PointerIcon.Hand)
                ) {
                    Text("Start Game")
                }
            }
        }
    }
}

/**
 * Selects the agent of one player.
 *
 * @param isWhite Whether the player is white.
 * @param settings The settings of the player's agent.
 * @param onConfigure Opens the page for configuring the selected agent.
 */
@Composable
private fun PlayerCard(isWhite: Boolean, settings: AgentSettings, onConfigure: () -> Unit) {
    val player = if (isWhite) "white" else "black"
    Column(
        modifier = Modifier
            .widthIn(max = 360.dp)
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(15.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(
                imageVector = vectorResource(if (isWhite) Res.drawable.white_pawn else Res.drawable.black_pawn),
                contentDescription = "Player $player",
                modifier = Modifier.width(40.dp).aspectRatio(1f)
            )
            AgentSelector(
                selectedAgent = settings.identifier,
                onAgentSelected = { settings.identifier = it },
                modifier = Modifier.weight(1f),
                buttonModifier = Modifier.pageFocus("$player agent")
            )
            if (settings.selectedAgentSettings != null) {
                SettingsButton(
                    onClick = onConfigure,
                    modifier = Modifier.pageFocus("$player configure"),
                    description = "Configure $player"
                )
            }
        }
        Text(
            text = agentSummary(settings),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Describes how the selected agent is configured. */
private fun agentSummary(settings: AgentSettings): String = when (val selected = settings.selectedAgentSettings) {
    is MinimaxSettings -> {
        val used = heuristics.filter { selected.heuristicSettings.getWeight(it.identifier()) != 0.0 }
        "Depth ${selected.depth}\n" + used.joinToString { heuristicName(it) }
    }

    is MCTSSettings -> "${selected.simulations} iterations"
    is AlphaZeroSettings -> "${selected.simulations} iterations"
    else -> if (settings.isHuman) "You make the moves" else "Nothing to configure"
}

/**
 * A button that shows the selected agent and opens a menu with all agents.
 *
 * It isn't a text field with a menu, because those can't be used with a remote.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgentSelector(
    selectedAgent: String,
    onAgentSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    buttonModifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier) {
        val width = maxWidth
        OutlinedButton(
            onClick = { expanded = true },
            modifier = buttonModifier
                .focusHighlight(scale = 1.05f)
                .fillMaxWidth()
                .height(40.dp)
                .pointerHoverIcon(PointerIcon.Hand)
        ) {
            Text(
                text = selectedAgent,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            ExposedDropdownMenuDefaults.TrailingIcon(expanded)
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.width(width)
        ) {
            AgentSettings.AGENT_IDENTIFIERS.forEach { agent ->
                // enlarging the item would clip it at the edges of the menu, so only its color is changed
                var focused by remember { mutableStateOf(false) }
                DropdownMenuItem(
                    text = { Text(agent) },
                    onClick = {
                        onAgentSelected(agent)
                        expanded = false
                    },
                    modifier = Modifier
                        .initialFocus(agent == selectedAgent)
                        .onFocusChanged { focused = it.isFocused }
                        .background(
                            if (focused && LocalFocusVisible.current) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                Color.Transparent
                            }
                        )
                        .pointerHoverIcon(PointerIcon.Hand)
                )
            }
        }
    }
}
