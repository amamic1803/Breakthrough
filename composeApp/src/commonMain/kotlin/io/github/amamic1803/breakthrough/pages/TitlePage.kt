package io.github.amamic1803.breakthrough.pages

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import breakthrough.composeapp.generated.resources.Res
import breakthrough.composeapp.generated.resources.white_pawn
import io.github.amamic1803.breakthrough.components.SettingsButton
import io.github.amamic1803.breakthrough.components.focusHighlight
import io.github.amamic1803.breakthrough.components.pageFocus
import org.jetbrains.compose.resources.vectorResource


/**
 * The first page of the app.
 *
 * @param pageStack The stack of open pages.
 * @param onExit Closes the app, or `null` if the platform doesn't allow that, in which case the exit button is hidden.
 */
@Composable
@Preview
fun TitlePage(
    pageStack: MutableList<String> = remember { mutableStateListOf("title") },
    onExit: (() -> Unit)? = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            horizontalArrangement = Arrangement.End
        ) {
            SettingsButton(onClick = { pageStack.add("settings") }, modifier = Modifier.pageFocus("settings"))
        }
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            Image(
                imageVector = vectorResource(Res.drawable.white_pawn),
                contentDescription = "Title Logo",
                modifier = Modifier.fillMaxHeight(0.5f).aspectRatio(1f)
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Button(
                    onClick = { pageStack.add("setup") },
                    modifier = Modifier
                        .pageFocus("play", default = true)
                        .focusHighlight()
                        .width(160.dp)
                        .height(40.dp)
                        .pointerHoverIcon(PointerIcon.Hand)
                ) {
                    Text("Play")
                }
                if (onExit != null) {
                    OutlinedButton(
                        onClick = onExit,
                        modifier = Modifier
                            .pageFocus("exit")
                            .focusHighlight()
                            .width(160.dp)
                            .height(40.dp)
                            .pointerHoverIcon(PointerIcon.Hand)
                    ) {
                        Text("Exit")
                    }
                }
            }
        }
    }
}
