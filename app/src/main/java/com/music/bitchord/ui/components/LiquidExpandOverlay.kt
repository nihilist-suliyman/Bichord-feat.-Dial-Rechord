package com.music.bitchord.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Shape
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.components.backdrop.Backdrop

/**
 * The glass panel the pop-ups that grow out of the ⋯ menu are drawn on: the
 * same still the menu itself frosts with ([SnapshotBackdrop] of the player,
 * or the app's own recorded page from the Settings path). With no backdrop,
 * or where glass is not supported or blur is reduced, it falls back to the
 * theme's own surface.
 */
@Composable
fun LiquidDialogPanel(
    backdrop: Backdrop?,
    shape: Shape,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val useGlass = backdrop != null && isGlassSupported() && !AppSettings.reduceDynamicBlur.value
    Surface(
        modifier = modifier.then(
            if (useGlass && shape is CornerBasedShape) {
                Modifier.liquidGlass(shape, backdrop = backdrop)
            } else {
                Modifier
            },
        ),
        shape = shape,
        color = if (useGlass) Color.Transparent else MaterialTheme.colorScheme.surface,
        contentColor = if (useGlass) Color.White else Color.Unspecified,
    ) {
        content()
    }
}

/**
 * The liquid grow-in the ⋯ menu plays, reused for the surfaces that grow out
 * of it: the menu's own spring (`Spring.DampingRatioNoBouncy`, stiffness 600)
 * carries a small surface up to full size, the way a drop of liquid swells
 * into the panel it becomes. Drawn offscreen so the surface's own blur and
 * translucency scale as one layer instead of re-rendering every frame.
 *
 * A tap on the scrim calls [onDismiss]; taps on the card are held by the card.
 */
@Composable
fun LiquidExpandSurface(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    scrimColor: Color = Color.Black.copy(alpha = 0.45f),
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable () -> Unit,
) {
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val progress by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 600f),
        label = "liquidExpand",
    )
    Box(
        modifier
            .fillMaxSize()
            .background(scrimColor)
            .pointerInput(onDismiss) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    waitForUpOrCancellation()
                    onDismiss()
                }
            },
        contentAlignment = contentAlignment,
    ) {
        Box(
            Modifier
                .graphicsLayer {
                    // The drop swells from just over half size — smaller reads as
                    // a fade, larger as a pop. Alpha follows the same spring so
                    // the surface never appears before the swell has begun.
                    val eased = progress.coerceIn(0f, 1f)
                    val scale = 0.55f + 0.45f * eased
                    scaleX = scale
                    scaleY = scale
                    alpha = (eased * 1.6f).coerceIn(0f, 1f)
                    compositingStrategy = CompositingStrategy.Offscreen
                    transformOrigin = TransformOrigin.Center
                }
                .pointerInput(Unit) {
                    // Swallow taps on the card itself: they must not fall through
                    // to the scrim's dismiss.
                    awaitEachGesture {
                        awaitFirstDown().consume()
                        waitForUpOrCancellation()
                    }
                },
        ) {
            content()
        }
    }
}
