package io.github.amamic1803.breakthrough.pages

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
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
import io.github.amamic1803.breakthrough.agents.Agent
import io.github.amamic1803.breakthrough.agents.AlphaZero
import io.github.amamic1803.breakthrough.agents.Human
import io.github.amamic1803.breakthrough.agents.MCTS
import io.github.amamic1803.breakthrough.agents.Minimax
import io.github.amamic1803.breakthrough.agents.PolicyNetwork
import io.github.amamic1803.breakthrough.agents.Random
import io.github.amamic1803.breakthrough.agents.heuristics.CentreProximity
import io.github.amamic1803.breakthrough.agents.heuristics.Combined
import io.github.amamic1803.breakthrough.agents.heuristics.CornersProximity
import io.github.amamic1803.breakthrough.agents.heuristics.Influence
import io.github.amamic1803.breakthrough.agents.heuristics.Material
import io.github.amamic1803.breakthrough.agents.heuristics.Mobility
import io.github.amamic1803.breakthrough.agents.heuristics.OwnBackRankCount
import io.github.amamic1803.breakthrough.agents.heuristics.SidesProximity
import io.github.amamic1803.breakthrough.agents.heuristics.ValueNetwork
import io.github.amamic1803.breakthrough.agents.heuristics.VictoryRankProximity
import io.github.amamic1803.breakthrough.components.ChangeThemeButton
import org.jetbrains.compose.resources.vectorResource


val heuristic = Combined(
    Pair(CentreProximity(), 0.005205634714036678),
    Pair(CornersProximity(), 0.6987591648396018),
    Pair(Influence(), 0.06463137443062383),
    Pair(Material(), 0.20590523583091758),
    Pair(Mobility(), 0.7885392002893193),
    Pair(OwnBackRankCount(), 0.6435299746151144),
    Pair(SidesProximity(), 0.3030673647661659),
    Pair(VictoryRankProximity(), 0.4761640466298118)
)
val heuristicGrid = Combined(
    Pair(SidesProximity(), 0.2),
    Pair(VictoryRankProximity(), 0.0),
    Pair(Mobility(), 1.0)
)

private val agents = listOf(
    Human(),
    Random(),
    Minimax(5, heuristic = heuristic),
    Minimax(5, heuristic = heuristicGrid),
    PolicyNetwork(),
    Minimax(3, heuristic = ValueNetwork()),
    MCTS(10000),
    AlphaZero()
)


@Composable
@Preview
fun TitlePage(
    page: String = "title",
    setPage: (String) -> Unit = {},
    changeTheme: () -> Unit = {},
    agentWhite: Agent = Human(),
    setAgentWhite: (Agent) -> Unit = {},
    agentBlack: Agent = Human(),
    setAgentBlack: (Agent) -> Unit = {},
    autoRestart: Boolean = false,
    setAutoRestart: (Boolean) -> Unit = {}
) {
    val autoRestartEnabled = agentWhite !is Human && agentBlack !is Human
    LaunchedEffect(autoRestartEnabled) {
        if (!autoRestartEnabled && autoRestart) {
            setAutoRestart(false)
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(color = MaterialTheme.colorScheme.surface)
            .safeContentPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)
        ) {
            ChangeThemeButton(onClick = changeTheme)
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
                onClick = { setPage("game") },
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
                        checked = autoRestart,
                        onCheckedChange = { setAutoRestart(!autoRestart) },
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
                    agents = agents,
                    selectedAgent = agentWhite,
                    onAgentSelected = { agent -> setAgentWhite(agent) }
                )
                AgentSelector(
                    label = {
                        Image(
                            imageVector = vectorResource(Res.drawable.black_pawn),
                            contentDescription = "Player black",
                            modifier = Modifier.width(30.dp).aspectRatio(1f)
                        )
                    },
                    agents = agents,
                    selectedAgent = agentBlack,
                    onAgentSelected = { agent -> setAgentBlack(agent) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgentSelector(
    label: @Composable () -> Unit,
    agents: List<Agent>,
    selectedAgent: Agent,
    onAgentSelected: (Agent) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = Modifier.padding(horizontal = 10.dp)
    ) {
        OutlinedTextField(
            value = selectedAgent.identifier(),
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
            agents.forEach { agent ->
                DropdownMenuItem(
                    text = { Text(agent.identifier()) },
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
