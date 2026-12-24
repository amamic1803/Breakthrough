package io.github.amamic1803.breakthrough.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

/** Whether the focused element should stand out, which is only useful while navigating with a remote or a keyboard. */
val LocalFocusVisible = compositionLocalOf { true }

/** The [PageFocus] of the page that is currently shown. */
val LocalPageFocus = compositionLocalOf { PageFocus() }

/** Remembers which element of a page was focused last, so that it can be focused again when returning to the page. */
class PageFocus {
    var focused: String? = null
}

/** Scrolls so that the focused element is never at the very edge, which also shows what comes after it. */
@OptIn(ExperimentalFoundationApi::class)
private val focusScroll = object : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
        val margin = (containerSize * 0.2f).coerceAtMost((containerSize - size) / 2).coerceAtLeast(0f)
        return when {
            offset < margin -> offset - margin
            offset + size > containerSize - margin -> offset + size - (containerSize - margin)
            else -> 0f
        }
    }
}

/**
 * Provides [LocalFocusVisible] to the [content]: a key press makes the focus visible, touch or mouse input hides it.
 * Also lets the focus be moved with the arrow keys.
 *
 * @param initiallyVisible Whether the focus is visible before the first input. Should be true on devices with a remote.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FocusVisibility(initiallyVisible: Boolean, content: @Composable () -> Unit) {
    var visible by remember { mutableStateOf(initiallyVisible) }
    Box(
        modifier = Modifier
            .onPreviewKeyEvent {
                visible = true
                false
            }
            .arrowKeyNavigation()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    var lastPosition: Offset? = null
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val position = event.changes.first().position
                        // when the layout changes, an event is sent even if the mouse didn't move, so compare positions
                        if (event.type == PointerEventType.Press || (lastPosition != null && lastPosition != position)) {
                            visible = false
                        }
                        lastPosition = position
                    }
                }
            }
    ) {
        CompositionLocalProvider(
            LocalFocusVisible provides visible,
            LocalBringIntoViewSpec provides focusScroll,
            content = content
        )
    }
}

/** Moves the focus with the arrow keys. Android does that by default, but on desktop and web only Tab moves the focus. */
@Composable
fun Modifier.arrowKeyNavigation(): Modifier {
    val focusManager = LocalFocusManager.current
    return this.onKeyEvent { event ->
        val direction = when (event.key) {
            Key.DirectionUp -> FocusDirection.Up
            Key.DirectionDown -> FocusDirection.Down
            Key.DirectionLeft -> FocusDirection.Left
            Key.DirectionRight -> FocusDirection.Right
            else -> null
        }
        direction != null && event.type == KeyEventType.KeyDown && focusManager.moveFocus(direction)
    }
}

/**
 * Enlarges the element and draws a ring around it while it is focused.
 *
 * @param shape The shape of the element.
 * @param scale How much the element is enlarged. Should be lower for wide elements, so that they stay on the screen.
 */
@Composable
fun Modifier.focusHighlight(shape: Shape = CircleShape, scale: Float = 1.1f): Modifier {
    var focused by remember { mutableStateOf(false) }
    val highlighted = focused && LocalFocusVisible.current
    val currentScale by animateFloatAsState(if (highlighted) scale else 1f)
    val color = MaterialTheme.colorScheme.onSurface
    return this
        .zIndex(if (highlighted) 1f else 0f) // draw over the neighbouring elements
        .onFocusChanged { focused = it.isFocused }
        .graphicsLayer {
            scaleX = currentScale
            scaleY = currentScale
        }
        .drawWithContent {
            drawContent()
            if (highlighted) {
                val gap = 3.dp.toPx()
                val ringSize = Size(size.width + 2 * gap, size.height + 2 * gap)
                translate(-gap, -gap) {
                    drawOutline(shape.createOutline(ringSize, layoutDirection, this), color, style = Stroke(2.dp.toPx()))
                }
            }
        }
}

/** Focuses the element when it is first shown. Does nothing while the device is used by touch. */
@Composable
fun Modifier.initialFocus(enabled: Boolean = true): Modifier {
    val requester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        if (enabled) requester.requestFocus()
    }
    return this.focusRequester(requester)
}

/**
 * Focuses the element when its page is opened, if it was the last focused element of that page.
 *
 * @param key Identifies the element. It must be unique within the page.
 * @param default Whether this element is focused when the page is opened for the first time.
 */
@Composable
fun Modifier.pageFocus(key: String, default: Boolean = false): Modifier {
    val pageFocus = LocalPageFocus.current
    val lastFocused = remember { pageFocus.focused }
    return this
        .initialFocus(if (lastFocused == null) default else lastFocused == key)
        .onFocusChanged { if (it.isFocused) pageFocus.focused = key }
}
