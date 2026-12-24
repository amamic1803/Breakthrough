package io.github.amamic1803.breakthrough.pages

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import breakthrough.composeapp.generated.resources.Res
import breakthrough.composeapp.generated.resources.black_pawn
import breakthrough.composeapp.generated.resources.white_pawn
import io.github.amamic1803.breakthrough.agents.Minimax
import io.github.amamic1803.breakthrough.agents.heuristics.Heuristic
import io.github.amamic1803.breakthrough.agents.heuristics.heuristics
import io.github.amamic1803.breakthrough.components.BackButton
import io.github.amamic1803.breakthrough.components.SettingsButton
import io.github.amamic1803.breakthrough.components.Stepper
import io.github.amamic1803.breakthrough.components.focusHighlight
import io.github.amamic1803.breakthrough.components.pageFocus
import io.github.amamic1803.breakthrough.settings.AgentSettings
import io.github.amamic1803.breakthrough.settings.AlphaZeroSettings
import io.github.amamic1803.breakthrough.settings.HeuristicSettings
import io.github.amamic1803.breakthrough.settings.MCTSSettings
import io.github.amamic1803.breakthrough.settings.MinimaxSettings
import io.github.amamic1803.breakthrough.settings.rememberAppSettings
import org.jetbrains.compose.resources.vectorResource

// every level takes several times longer than the previous one, so more than this isn't playable
private val DEPTHS = (1..8).toList()
private val MCTS_ITERATIONS =
    listOf(100, 200, 500, 1000, 2000, 3000, 4000, 5000, 7500, 10_000, 15_000, 20_000, 30_000, 50_000, 75_000, 100_000)
private val ALPHA_ZERO_ITERATIONS =
    listOf(10, 25, 50, 100, 200, 300, 400, 500, 750, 1000, 1500, 2000, 3000, 4000, 5000, 7500, 10_000)
// only the ratio between the weights matters, so there is no need for large ones
private val WEIGHTS = (1..10).map { it / 10.0 } + listOf(1.5, 2.0, 2.5, 3.0, 4.0, 5.0, 6.0, 7.0, 8.0, 9.0, 10.0)

/** The name of the heuristic as shown to the user, e.g. "Sides proximity" for the identifier "SidesProximity". */
internal fun heuristicName(heuristic: Heuristic): String = heuristic.identifier()
    .replace(Regex("(?<=[a-z])[A-Z]")) { " " + it.value.lowercase() }

/**
 * The page for configuring the selected agent of one player.
 *
 * @param pageStack The stack of open pages.
 * @param agentSettings The settings of the player's agent.
 * @param isWhite Whether the player is white.
 */
@Composable
@Preview
fun AgentPage(
    pageStack: MutableList<String> = remember { mutableStateListOf("title", "setup", "agentWhite") },
    agentSettings: AgentSettings = rememberAppSettings().agentWhite.apply { identifier = Minimax().identifier() },
    isWhite: Boolean = true
) {
    val settings = agentSettings.selectedAgentSettings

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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        imageVector = vectorResource(if (isWhite) Res.drawable.white_pawn else Res.drawable.black_pawn),
                        contentDescription = if (isWhite) "Player white" else "Player black",
                        modifier = Modifier.width(40.dp).aspectRatio(1f)
                    )
                    Text(
                        text = agentSettings.identifier,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                when (settings) {
                    is MinimaxSettings -> {
                        NumberSetting(
                            name = "Depth",
                            description = "How many moves ahead the agent looks. Every step up takes several times longer.",
                            value = settings.depth,
                            values = DEPTHS,
                            onValueChange = { settings.depth = it }
                        )
                        HeuristicsSetting(settings.heuristicSettings)
                    }

                    is MCTSSettings -> NumberSetting(
                        name = "Iterations",
                        description = "How many games the agent simulates for each move. More is stronger, but slower.",
                        value = settings.simulations,
                        values = MCTS_ITERATIONS,
                        onValueChange = { settings.simulations = it }
                    )

                    is AlphaZeroSettings -> NumberSetting(
                        name = "Iterations",
                        description = "How many positions the agent explores for each move. More is stronger, but slower.",
                        value = settings.simulations,
                        values = ALPHA_ZERO_ITERATIONS,
                        onValueChange = { settings.simulations = it }
                    )
                }

                if (settings != null) {
                    OutlinedButton(
                        onClick = { settings.clear() },
                        modifier = Modifier
                            .pageFocus("reset")
                            .focusHighlight()
                            .height(40.dp)
                            .pointerHoverIcon(PointerIcon.Hand)
                    ) {
                        Text("Reset to defaults")
                    }
                }
            }
        }
    }
}

/** The main number that an agent is configured with. */
@Composable
private fun NumberSetting(
    name: String,
    description: String,
    value: Int,
    values: List<Int>,
    onValueChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        NameAndDescription(name, description, Modifier.weight(1f))
        Stepper(name.lowercase(), value, values, onValueChange, initialFocus = true)
    }
}

/** Selects which heuristics are used, and their weights. */
@Composable
private fun HeuristicsSetting(settings: HeuristicSettings) {
    val usedCount = heuristics.count { settings.getWeight(it.identifier()) != 0.0 }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        NameAndDescription(
            name = "Heuristics",
            description = "How the agent judges a position. " +
                    "A heuristic with a higher weight matters more. At least one has to be used."
        )
        for (heuristic in heuristics) {
            val id = heuristic.identifier()
            val name = heuristicName(heuristic)
            val weight = settings.getWeight(id)
            val used = weight != 0.0
            val shape = RoundedCornerShape(12.dp)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .pageFocus(id)
                    .focusHighlight(shape, scale = 1.02f)
                    .clip(shape)
                    .pointerHoverIcon(PointerIcon.Hand)
                    .toggleable(value = used, role = Role.Checkbox) { use ->
                        if (use) {
                            settings.setWeight(id, 1.0)
                        } else if (usedCount > 1) {
                            settings.setWeight(id, 0.0)
                        }
                    }
                    .padding(8.dp)
            ) {
                Checkbox(checked = used, onCheckedChange = null, enabled = !used || usedCount > 1)
                NameAndDescription(name, heuristic.description())
            }
            if (used) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 42.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Weight",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Stepper("$name weight", weight, WEIGHTS, onValueChange = { settings.setWeight(id, it) })
                }
            }
        }
    }
}

@Composable
private fun NameAndDescription(name: String, description: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(
            text = name,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
