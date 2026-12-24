package io.github.amamic1803.breakthrough.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import breakthrough.composeapp.generated.resources.Res
import breakthrough.composeapp.generated.resources.back
import org.jetbrains.compose.resources.vectorResource

@Composable
@Preview
fun BackButton(onClick: () -> Unit = {}, modifier: Modifier = Modifier) {
    FilledIconButton(
        onClick = onClick,
        modifier = modifier.focusHighlight().size(40.dp).pointerHoverIcon(PointerIcon.Hand)
    ) {
        Icon(
            imageVector = vectorResource(Res.drawable.back),
            modifier = Modifier.padding(5.dp),
            contentDescription = "Back"
        )
    }
}
