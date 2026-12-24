package io.github.amamic1803.breakthrough.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import breakthrough.composeapp.generated.resources.Res
import breakthrough.composeapp.generated.resources.minus
import breakthrough.composeapp.generated.resources.plus
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.vectorResource

/**
 * Selects a number with a minus and a plus button. Holding a button keeps changing the number.
 *
 * Unlike a slider, it doesn't need the arrow keys, so they can still be used to move the focus.
 *
 * @param name The name of the number, used by screen readers and to identify the buttons, so it must be unique within the page.
 * @param value The current number. It doesn't have to be one of the [values].
 * @param values The numbers that can be selected, in ascending order.
 * @param onValueChange Called with the newly selected number.
 * @param initialFocus Whether the plus button is focused when the page is opened.
 */
@Composable
fun <T : Comparable<T>> Stepper(
    name: String,
    value: T,
    values: List<T>,
    onValueChange: (T) -> Unit,
    modifier: Modifier = Modifier,
    initialFocus: Boolean = false
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        StepButton(
            icon = Res.drawable.minus,
            description = "Decrease $name",
            target = values.lastOrNull { it < value },
            onStep = onValueChange
        )
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.width(70.dp)
        )
        StepButton(
            icon = Res.drawable.plus,
            description = "Increase $name",
            target = values.firstOrNull { it > value },
            onStep = onValueChange,
            initialFocus = initialFocus
        )
    }
}

/** Calls [onStep] with the [target] when clicked, or repeatedly while held. A `null` target means the end is reached. */
@Composable
private fun <T : Any> StepButton(
    icon: DrawableResource,
    description: String,
    target: T?,
    onStep: (T) -> Unit,
    initialFocus: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    var held by remember { mutableStateOf(false) }
    val step by rememberUpdatedState { if (target != null) onStep(target) }

    LaunchedEffect(pressed) {
        if (pressed) {
            held = false
            delay(500)
            held = true
            while (true) {
                step()
                delay(100)
            }
        }
    }

    // it isn't disabled at the end of the range, because it would lose the focus
    FilledTonalIconButton(
        onClick = { if (!held) step() }, // when released after being held, the value was already changed
        interactionSource = interactionSource,
        modifier = Modifier
            .pageFocus(description, initialFocus)
            .focusHighlight()
            .size(40.dp)
            .alpha(if (target == null) 0.4f else 1f)
            .pointerHoverIcon(PointerIcon.Hand)
    ) {
        Icon(
            imageVector = vectorResource(icon),
            modifier = Modifier.padding(8.dp),
            contentDescription = description
        )
    }
}

@Composable
@Preview
private fun StepperPreview() {
    Stepper("depth", 5, (1..8).toList(), onValueChange = {})
}
