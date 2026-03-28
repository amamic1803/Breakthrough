package io.github.amamic1803.breakthrough.pages

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import breakthrough.composeapp.generated.resources.Res
import breakthrough.composeapp.generated.resources.white_pawn
import io.github.amamic1803.breakthrough.components.ChangeThemeButton
import org.jetbrains.compose.resources.vectorResource


@Composable
@Preview
fun TitlePage(
    page: String = "title",
    setPage: (String) -> Unit = {},
    changeTheme: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeContentPadding()
            .background(color = MaterialTheme.colorScheme.surface),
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
                modifier = Modifier.fillMaxHeight(0.5f).aspectRatio(1f)
            )
            Button(
                onClick = { setPage("game") },
                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
            ) {
                Text("Start Game")
            }
        }
    }
}
