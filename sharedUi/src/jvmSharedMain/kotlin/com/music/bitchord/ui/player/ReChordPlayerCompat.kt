/*
 * Compatibility shims allowing ReChord's Now Playing skins (Vinyl, Poster,
 * Tape Deck, Speaker) to compile cleanly on top of BitChord's sharedUi module
 * without pulling in unrelated ReChord subsystems.
 */
package com.music.bitchord.ui.player

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.PlatformContext
import coil3.memory.MemoryCache
import coil3.request.ImageRequest
import com.music.bitchord.data.lyrics.LyricLine
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.settings.SpeakerAppearance
import com.music.bitchord.data.settings.TapeDeckAppearance
import com.music.bitchord.data.settings.VinylAppearance
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Theme accent passed through alternate player skins. */
internal val LocalPlayerAccent = compositionLocalOf { Color.White }

/** Always settled in BitChord's standalone alternate skin host. */
@Composable
internal fun rememberPlayerOpenSettled(dock: PlayerDock? = null): Boolean = true

/** Tracks preloaded cover keys (no-op cache shim). */
internal object PreloadedCoverKeys {
    fun getIfCached(context: PlatformContext, url: String?, artPx: Int): MemoryCache.Key? = null
    fun record(url: String?, artPx: Int, key: MemoryCache.Key?) = Unit
}

/** AutoMix transition flag shim for alternate layouts. */
@Composable
internal fun rememberAutoMixTransitionActive(): Boolean = false

/** Renders metadata directly when AutoMix skin crossfade is not active. */
@Composable
internal fun AutoMixMetadataCrossfade(
    song: Song,
    smooth: Boolean,
    content: @Composable (Song) -> Unit,
) {
    content(song)
}

/** Video stage wrapper shim for Poster/alternate layouts. */
@Composable
internal fun AlternateVideoStage(
    videoAspect: Float,
    videoSquare: Boolean,
    shown: () -> Float,
    durationMs: Long,
    canSeek: Boolean,
    controlsLocked: Boolean,
    onScrub: (Float) -> Unit,
    onScrubFinished: () -> Unit,
    onBlockedControl: () -> Unit,
    video: @Composable () -> Unit,
    videoModifier: Modifier = Modifier,
    swipeOffset: () -> Float = { 0f },
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.then(videoModifier)) {
        video()
    }
}

internal fun landscapeFooterBottomPadding(maxHeight: Dp = 0.dp): Dp = 12.dp
internal fun playerHandleTop(handlePanel: Float = 0f): Dp = 10.dp

internal fun posterPlatformTextStyle(): PlatformTextStyle? = null

@Immutable
internal data class LyricsSubTrack(
    val lines: List<LyricLine> = emptyList(),
    val alpha: Float = 1f,
)

internal fun isArtworkMeshLoading(artworkUrl: String?): Boolean = false

internal fun predecodePlayerCover(context: PlatformContext, artworkUrl: String?, artPx: Int = 0) = Unit

/** Overload accepting ReChord's optional artPx parameter. */
internal fun playerCoverRequest(
    context: PlatformContext,
    artworkUrl: String?,
    artPx: Int,
): ImageRequest.Builder = playerCoverRequest(context, artworkUrl)

// --- PlayerSettingsSource backing flows for alternate skin customization ---
object AlternateSkinState {
    val vinylAppearance = MutableStateFlow(VinylAppearance())
    val vinylLandscapeFullDisc = MutableStateFlow(false)
    val posterVisualizer = MutableStateFlow(false)
    val tapeDeckAppearance = MutableStateFlow(TapeDeckAppearance())
    val tapeDeckWholeReels = MutableStateFlow(false)
    val tapeDeckReelsLevel = MutableStateFlow(false)
    val speakerAppearance = MutableStateFlow(SpeakerAppearance())
}

internal val PlayerSettingsSource.vinylAppearance: StateFlow<VinylAppearance>
    get() = AlternateSkinState.vinylAppearance

internal val PlayerSettingsSource.vinylLandscapeFullDisc: StateFlow<Boolean>
    get() = AlternateSkinState.vinylLandscapeFullDisc

internal val PlayerSettingsSource.posterVisualizer: StateFlow<Boolean>
    get() = AlternateSkinState.posterVisualizer

internal val PlayerSettingsSource.tapeDeckAppearance: StateFlow<TapeDeckAppearance>
    get() = AlternateSkinState.tapeDeckAppearance

internal val PlayerSettingsSource.tapeDeckWholeReels: StateFlow<Boolean>
    get() = AlternateSkinState.tapeDeckWholeReels

internal val PlayerSettingsSource.tapeDeckReelsLevel: StateFlow<Boolean>
    get() = AlternateSkinState.tapeDeckReelsLevel

internal val PlayerSettingsSource.speakerAppearance: StateFlow<SpeakerAppearance>
    get() = AlternateSkinState.speakerAppearance

// --- PlayerHost visualizer shims ---
internal fun PlayerHost.setVisualizerActive(active: Boolean) = Unit
internal fun PlayerHost.readVisualizerSpectrum(out: FloatArray): Boolean = false
internal fun PlayerHost.readVisualizerBass(): Float = 0f

// --- PlayerDock shims ---
internal fun PlayerDock.artworkInFlight(target: Rect, landAt: Float = 1f): Rect? = null
internal fun PlayerDock.miniPainterFor(key: String?): Painter? = null
internal fun PlayerDock.reportFullImage(key: String?, painter: Painter? = null) = Unit
