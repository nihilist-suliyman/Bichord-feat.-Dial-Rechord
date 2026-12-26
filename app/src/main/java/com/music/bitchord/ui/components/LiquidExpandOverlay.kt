package com.music.bitchord.ui.components

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.components.backdrop.Backdrop
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.launch

/**
 * Wraps any popup / dialog content in the same critically-damped liquid expand
 * animation used by [IosMenuPopover] when opening from the 3-dot (`⋮` / `⋯`) menu:
 * - Scales smoothly from [TransformOrigin] using GPU-composited offscreen caching
 *   so corners and text are never re-rasterized on each animation frame.
 * - Uses [iosMenuPanel] for a translucent Liquid Glass / frosted surface that
 *   adapts to dark/light themes and honors `Solid` / `Reduce dynamic blur`.
 * - Honors `Reduce animation` and system animator scale.
 */
@Composable
fun LiquidExpandDialog(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = null,
    hazeState: HazeState? = null,
    maxWidth: Dp = 360.dp,
    origin: TransformOrigin = TransformOrigin(0.5f, 0.72f),
    shape: Shape = IosMenuShape,
    content: @Composable BoxScope.(dismissAnimated: () -> Unit) -> Unit,
) {
    val context = LocalContext.current
    val appReduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val systemAnimationsOff = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }
    val reduceMotion = appReduceAnimation || systemAnimationsOff

    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var dismissing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = if (reduceMotion) {
                tween(durationMillis = 120, easing = LinearEasing)
            } else {
                spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 600f)
            },
        )
    }

    val dismissAnimated: () -> Unit = {
        if (!dismissing) {
            dismissing = true
            scope.launch {
                progress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = if (reduceMotion) 90 else 160,
                        easing = FastOutSlowInEasing,
                    ),
                )
                onDismiss()
            }
        }
    }

    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val scrim = Color.Black.copy(alpha = if (dark) 0.36f else 0.18f)

    Dialog(
        onDismissRequest = dismissAnimated,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = progress.value.coerceIn(0f, 1f) }
                .background(scrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = dismissAnimated,
                ),
            contentAlignment = Alignment.Center,
        ) {
            // Outer shadow plate cached separately from the continuous-corner clip.
            Box(
                modifier = modifier
                    .padding(horizontal = 20.dp, vertical = 28.dp)
                    .fillMaxWidth()
                    .widthIn(max = maxWidth)
                    .graphicsLayer {
                        val p = progress.value
                        alpha = (p * 2.5f).coerceIn(0f, 1f)
                        if (!reduceMotion) {
                            transformOrigin = origin
                            val s = lerp(0.32f, 1f, p)
                            scaleX = s
                            scaleY = s
                        }
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
                    .pointerInput(Unit) {}
                    .iosMenuPanel(
                        translucent = true,
                        backdrop = backdrop,
                        hazeState = hazeState,
                        castsShadow = true,
                    ),
            ) {
                content(dismissAnimated)
            }
        }
    }
}

/**
 * In-place liquid expand overlay (used inside the player sheet or over a Haze page
 * where a platform [Dialog] window cannot blur the live player [backdrop] behind it).
 * Mirrors [IosMenuPopover]'s animation and material exactly.
 */
@Composable
fun LiquidExpandOverlay(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = null,
    hazeState: HazeState? = null,
    maxWidth: Dp = 360.dp,
    origin: TransformOrigin = TransformOrigin(0.5f, 0.72f),
    content: @Composable BoxScope.(dismissAnimated: () -> Unit) -> Unit,
) {
    val context = LocalContext.current
    val appReduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val systemAnimationsOff = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }
    val reduceMotion = appReduceAnimation || systemAnimationsOff

    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var dismissing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = if (reduceMotion) {
                tween(durationMillis = 120, easing = LinearEasing)
            } else {
                spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 600f)
            },
        )
    }

    val dismissAnimated: () -> Unit = {
        if (!dismissing) {
            dismissing = true
            scope.launch {
                progress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = if (reduceMotion) 90 else 160,
                        easing = FastOutSlowInEasing,
                    ),
                )
                onDismiss()
            }
        }
    }

    com.music.bitchord.ui.player.PlayerBackHandler(enabled = !dismissing, onBack = dismissAnimated)

    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val scrim = Color.Black.copy(alpha = if (dark) 0.34f else 0.16f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = progress.value.coerceIn(0f, 1f) }
            .background(scrim)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = dismissAnimated,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = modifier
                .padding(horizontal = 20.dp, vertical = 28.dp)
                .fillMaxWidth()
                .widthIn(max = maxWidth)
                .graphicsLayer {
                    val p = progress.value
                    alpha = (p * 2.5f).coerceIn(0f, 1f)
                    if (!reduceMotion) {
                        transformOrigin = origin
                        val s = lerp(0.32f, 1f, p)
                        scaleX = s
                        scaleY = s
                    }
                    compositingStrategy = CompositingStrategy.Offscreen
                }
                .pointerInput(Unit) {}
                .iosMenuPanel(
                    translucent = true,
                    backdrop = backdrop,
                    hazeState = hazeState,
                    castsShadow = true,
                ),
        ) {
            content(dismissAnimated)
        }
    }
}
