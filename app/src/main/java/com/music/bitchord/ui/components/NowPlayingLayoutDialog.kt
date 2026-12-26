/*
 * Now Playing layout picker ported from ReChord by @dabestakoh
 * (https://github.com/dabestakoh/ReChord, GPL-3.0).
 * Optimized to eliminate switching jitter using settledPage, GPU graphicsLayer
 * scaling, and offscreen-composited Liquid Glass transitions.
 */
package com.music.bitchord.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.settings.NowPlayingLayout
import com.music.bitchord.data.settings.NowPlayingLayoutSettings
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.launch
import kotlin.math.abs

private data class LayoutMeta(
    val layout: NowPlayingLayout,
    val title: String,
    val subtitle: String,
    val accentA: Color,
    val accentB: Color,
)

private val LAYOUT_OPTIONS = listOf(
    LayoutMeta(
        NowPlayingLayout.DEFAULT,
        "Default",
        "Classic full-artwork BitChord player",
        Color(0xFF2B2D42),
        Color(0xFF141522),
    ),
    LayoutMeta(
        NowPlayingLayout.VINYL,
        "Vinyl",
        "Spinning record platter & grooves",
        Color(0xFF3A3A3C),
        Color(0xFF111113),
    ),
    LayoutMeta(
        NowPlayingLayout.POSTER,
        "Poster",
        "Full-bleed art & expressive lyrics",
        Color(0xFF4A2545),
        Color(0xFF1A1025),
    ),
    LayoutMeta(
        NowPlayingLayout.TAPE_DECK,
        "Tape Deck",
        "Dual animated reel-to-reel cassette",
        Color(0xFF3C4F5C),
        Color(0xFF172128),
    ),
    LayoutMeta(
        NowPlayingLayout.SPEAKER,
        "Speaker",
        "Dynamic bass-reactive woofer cone",
        Color(0xFF36394A),
        Color(0xFF13151F),
    ),
)

@Composable
fun NowPlayingLayoutDialog(
    onDismiss: () -> Unit,
    hazeState: HazeState? = null,
) {
    LiquidExpandDialog(
        onDismiss = onDismiss,
        hazeState = hazeState,
        maxWidth = 390.dp,
    ) { dismissAnimated ->
        NowPlayingLayoutPickerContent(onDone = dismissAnimated)
    }
}

@Composable
private fun NowPlayingLayoutPickerContent(
    onDone: () -> Unit,
) {
    val current by NowPlayingLayoutSettings.layout.collectAsStateWithLifecycle()
    val initialIndex = remember { LAYOUT_OPTIONS.indexOfFirst { it.layout == current }.coerceAtLeast(0) }
    val pagerState = rememberPagerState(initialPage = initialIndex, pageCount = { LAYOUT_OPTIONS.size })
    val settledIndex by remember { derivedStateOf { pagerState.settledPage } }
    val activeMeta by remember { derivedStateOf { LAYOUT_OPTIONS[settledIndex] } }
    val scope = rememberCoroutineScope()
    val menuColors = iosMenuColors()
    val accent = MaterialTheme.colorScheme.primary

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Now Playing Layout",
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.3).sp,
            ),
            color = menuColors.label,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        Spacer(Modifier.height(14.dp))

        // GPU-only graphicsLayer scaling avoids layout thrashing & jitter while swiping
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 56.dp),
            pageSpacing = 14.dp,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxWidth(),
        ) { page ->
            val meta = LAYOUT_OPTIONS[page]
            val isCurrent = meta.layout == current
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.76f)
                    .graphicsLayer {
                        val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                        val distance = abs(pageOffset).coerceIn(0f, 1f)
                        val scale = 1f - 0.10f * distance
                        scaleX = scale
                        scaleY = scale
                        alpha = 1f - 0.38f * distance
                    }
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.verticalGradient(listOf(meta.accentA, meta.accentB)))
                    .border(
                        width = if (isCurrent) 2.dp else 1.dp,
                        color = if (isCurrent) accent else menuColors.rim,
                        shape = RoundedCornerShape(22.dp),
                    )
                    .clickable {
                        NowPlayingLayoutSettings.setLayout(meta.layout)
                        scope.launch { pagerState.animateScrollToPage(page) }
                    }
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                LayoutMiniDiagram(meta.layout, isCurrent, accent)
                if (isCurrent) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .clip(RoundedCornerShape(10.dp))
                            .background(accent)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = "Active",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Only updates when the pager settles, eliminating mid-swipe text recomposition jitter
        AnimatedContent(
            targetState = activeMeta,
            transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(100)) },
            label = "layout_meta_fade",
        ) { meta ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 24.dp),
            ) {
                Text(
                    text = meta.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = menuColors.label,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = meta.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = menuColors.secondaryLabel,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Indicator dots
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LAYOUT_OPTIONS.forEachIndexed { index, _ ->
                val selected = index == settledIndex
                Box(
                    modifier = Modifier
                        .size(if (selected) 8.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (selected) accent else menuColors.separator)
                        .clickable { scope.launch { pagerState.animateScrollToPage(index) } },
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onDone) {
                Text("Close", color = menuColors.secondaryLabel)
            }
            val selected = activeMeta.layout == current
            Button(
                onClick = {
                    NowPlayingLayoutSettings.setLayout(activeMeta.layout)
                    onDone()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (selected) menuColors.separator else accent,
                    contentColor = if (selected) menuColors.label else Color.White,
                ),
            ) {
                Text(if (selected) "Done" else "Apply ${activeMeta.title}")
            }
        }
    }
}

@Composable
private fun LayoutMiniDiagram(
    layout: NowPlayingLayout,
    active: Boolean,
    accent: Color,
) {
    val stroke = if (active) accent.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.35f)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when (layout) {
            NowPlayingLayout.DEFAULT -> {
                Box(
                    Modifier
                        .size(86.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(1.dp, stroke, RoundedCornerShape(14.dp)),
                )
            }
            NowPlayingLayout.VINYL -> {
                Box(
                    Modifier
                        .size(90.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .border(1.5.dp, stroke, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.25f)),
                    )
                }
            }
            NowPlayingLayout.POSTER -> {
                Box(
                    Modifier
                        .size(width = 76.dp, height = 96.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(1.dp, stroke, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.BottomStart,
                ) {
                    Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Box(Modifier.size(width = 44.dp, height = 5.dp).clip(CircleShape).background(Color.White.copy(0.65f)))
                        Box(Modifier.size(width = 30.dp, height = 4.dp).clip(CircleShape).background(Color.White.copy(0.35f)))
                    }
                }
            }
            NowPlayingLayout.TAPE_DECK -> {
                Row(
                    modifier = Modifier
                        .size(width = 96.dp, height = 62.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.35f))
                        .border(1.dp, stroke, RoundedCornerShape(10.dp)),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(28.dp).clip(CircleShape).border(2.dp, Color.White.copy(0.55f), CircleShape))
                    Box(Modifier.size(28.dp).clip(CircleShape).border(2.dp, Color.White.copy(0.55f), CircleShape))
                }
            }
            NowPlayingLayout.SPEAKER -> {
                Box(
                    Modifier
                        .size(90.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .border(3.dp, Color.White.copy(0.22f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, stroke, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(Modifier.size(22.dp).clip(CircleShape).background(Color.White.copy(0.25f)))
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(16.dp).clip(CircleShape).background(Color.White.copy(0.25f)))
            Box(Modifier.size(24.dp).clip(CircleShape).background(Color.White.copy(0.55f)))
            Box(Modifier.size(16.dp).clip(CircleShape).background(Color.White.copy(0.25f)))
        }
    }
}
