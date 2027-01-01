#!/usr/bin/env python3
"""PORT-FIX: restore the shared helpers the ReChord/Dial port's skin files reference.

The port copied ReChord's skin files (AlternateNowPlaying, AlternateTrackSwipe,
VinylRecord, TapeDeck, SpeakerDriver, PosterExpressiveLyrics, NowPlayingLayoutPicker,
PlayerInk) onto the BitChord v1.12 base, but the base files lack the helper
definitions those skins use. This script restores them, pulling the bigger blocks
verbatim from the pinned ReChord upstream (github.com/dabestakoh/ReChord @
9f867e437995d933cf0aed4cc83610789883eadf, GPL-3.0 -- see NOTICE.md).

Round 2 (from the run #3 build log): the remaining compile errors in
:sharedUi:compileDebugKotlin were missing imports the upstream file has
(onGloballyPositioned, LyricWord, unit.Dp for the footer-padding helper),
file-private declarations the skins reach across files (LYRIC_EASING,
SlidingPlayerDeck), and the posterPlatformTextStyle expect/actual trio the
port dropped from the PlayerPlatformUi files.

Idempotent: every step checks its own marker and is skipped when already applied.
Exits non-zero with a clear message if any step cannot be completed.
"""
import os, sys, urllib.request

RECHORD_SHA = "9f867e437995d933cf0aed4cc83610789883eadf"
RAW_URLS = [
    "https://raw.githubusercontent.com/dabestakoh/ReChord/" + RECHORD_SHA + "/sharedUi/src/jvmSharedMain/kotlin/com/music/bitchord/ui/player/",
    "https://cdn.jsdelivr.net/gh/dabestakoh/ReChord@" + RECHORD_SHA + "/sharedUi/src/jvmSharedMain/kotlin/com/music/bitchord/ui/player/",
]

ROOT = os.path.abspath(sys.argv[1]) if len(sys.argv) > 1 else os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
PLAYER = os.path.join(ROOT, "sharedUi/src/jvmSharedMain/kotlin/com/music/bitchord/ui/player")
LOG = []

def read(path):
    with open(path, encoding="utf-8") as f:
        return f.read()

def write(path, s):
    with open(path, "w", encoding="utf-8") as f:
        f.write(s)

def fetch_rechord(name):
    last = None
    for base in RAW_URLS:
        try:
            req = urllib.request.Request(base + name, headers={"User-Agent": "port-fix"})
            with urllib.request.urlopen(req, timeout=60) as r:
                return r.read().decode("utf-8")
        except Exception as e:
            last = e
    raise RuntimeError("cannot fetch ReChord/%s: %s" % (name, last))

def extract(src, marker, kind="brace"):
    """Extract a top-level declaration starting at `marker` by brace/paren matching."""
    i = src.index(marker)
    open_c, close_c = ("{", "}") if kind == "brace" else ("(", ")")
    depth = 0
    j = i
    started = False
    while j < len(src):
        c = src[j]
        if c == open_c:
            depth += 1
            started = True
        elif c == close_c:
            depth -= 1
            if started and depth == 0:
                return src[i:j + 1]
        j += 1
    raise RuntimeError("unbalanced extraction for marker %r" % marker[:60])

def slice_to(src, start_marker, end_marker):
    """Extract src[start_marker : next occurrence of end_marker]."""
    i = src.index(start_marker)
    j = src.index(end_marker, i + len(start_marker))
    return src[i:j]

def edit(content, old, new, label, path):
    if old in content:
        if content.count(old) != 1:
            raise RuntimeError("%s: anchor not unique (%dx): %r" % (label, content.count(old), old[:80]))
        LOG.append("%s: applied" % label)
        return content.replace(old, new)
    if new in content:
        LOG.append("%s: already applied" % label)
        return content
    raise RuntimeError("%s: anchor missing and fix absent in %s" % (label, path))

def done(content, marker):
    return marker in content

LOG.append("PORT-FIX start")

# ---------------------------------------------------------------- PlayerDock.kt: wholesale ReChord version
p = os.path.join(PLAYER, "PlayerDock.kt")
if done(read(p), "fun artworkInFlight"):
    LOG.append("PlayerDock: already has artwork handoff, skip")
else:
    write(p, fetch_rechord("PlayerDock.kt"))
    LOG.append("PlayerDock: replaced with pinned ReChord version")

# ---------------------------------------------------------------- PlayerState.kt
p = os.path.join(PLAYER, "PlayerState.kt")
s = read(p)
if not done(s, "internal object PreloadedCoverKeys"):
    rc = fetch_rechord("PlayerState.kt")
    cover_request = slice_to(rc, "internal fun playerCoverRequest(", "\n/**\n * Tracks Coil [MemoryCache.Key]s")
    keys_predecode = slice_to(rc, "internal object PreloadedCoverKeys", "\n/**\n * The player's cover: the one request every surface draws")
    old_def = """internal fun playerCoverRequest(context: PlatformContext, artworkUrl: String?): ImageRequest.Builder =
    ImageRequest.Builder(context).data(artworkUrl).size(ART_PX)
        .memoryCacheKeyExtra(PLAYER_ART_MEMORY_CACHE_KEY_EXTRA, ART_PX.toString())"""
    s = edit(s, old_def, cover_request, "PlayerState: playerCoverRequest(artPx)", p)
    s = edit(s, "import coil3.request.ImageRequest\n",
             "import coil3.request.ImageRequest\nimport coil3.SingletonImageLoader\nimport coil3.request.SuccessResult\nimport coil3.request.crossfade\n",
             "PlayerState: coil imports", p)
    s += "\n" + keys_predecode + "\n"
    write(p, s)
else:
    LOG.append("PlayerState: already fixed, skip")

# ---------------------------------------------------------------- ArtworkMeshBackdrop.kt
p = os.path.join(PLAYER, "ArtworkMeshBackdrop.kt")
s = read(p)
if not done(s, "internal fun isArtworkMeshLoading"):
    s = edit(s, """    /** What the surface is before any artwork has been read. */
    fallback: Color = FallbackBackdrop,
) {
    ArtworkMeshBackdrop(mesh, modifier, seam, fallback, mix = null)
}""",
"""    /** What the surface is before any artwork has been read. */
    fallback: Color = FallbackBackdrop,
    /** When true, holds the previous mesh while the new one is still loading. */
    hasArtwork: Boolean = mesh != null,
    /** When true, snaps directly to the mesh without crossfading (e.g. after a swipe already blended). */
    snapImmediate: Boolean = false,
) {
    ArtworkMeshBackdrop(mesh, modifier, seam, fallback, mix = null, hasArtwork = hasArtwork, snapImmediate = snapImmediate)
}""", "ArtworkMeshBackdrop: public overload params", p)
    s = edit(s, """    directSelection: Pair<Long, QueueEntryIdentity>? = null, directStill: Boolean = false,
    /**
     * Whether [mesh] is following a playing clip, a new one every few frames:""",
"""    directSelection: Pair<Long, QueueEntryIdentity>? = null, directStill: Boolean = false,
    /** When true, holds the previous mesh while the new one is still loading. */
    hasArtwork: Boolean = mesh != null,
    /** When true, snaps directly to the mesh without crossfading (e.g. after a swipe already blended). */
    snapImmediate: Boolean = false,
    /**
     * Whether [mesh] is following a playing clip, a new one every few frames:""",
     "ArtworkMeshBackdrop: internal overload params", p)
    s = edit(s, """    val immediate = directSelection != null && (appliedDirect != directSelection || directStill)

    LaunchedEffect(mesh, mix, reduceAnimation, directSelection, directStill) {""",
"""    val immediate = (snapImmediate && mesh != null) ||
        (directSelection != null && (appliedDirect != directSelection || directStill))

    LaunchedEffect(mesh, mix, reduceAnimation, directSelection, directStill, snapImmediate) {""",
     "ArtworkMeshBackdrop: immediate/effect keys", p)
    s = edit(s, """        val current = shown
        if (next === current) return@LaunchedEffect

        // Nothing to fade *from* on the first read, and nothing to fade at all
        // when the user has asked for less motion.
        if (current == null || reduceAnimation) {""",
"""        val current = shown
        if (next === current) return@LaunchedEffect
        // Never fade to fallback while a non-null artwork URL is still loading its mesh;
        // hold the previous mesh steady so it crossfades directly old -> new on arrival.
        if (next == null && hasArtwork && current != null) return@LaunchedEffect

        // Nothing to fade *from* on the first read, and nothing to fade at all
        // when the user has asked for less motion.
        if (current == null || reduceAnimation) {""",
     "ArtworkMeshBackdrop: hold-while-loading", p)
    s = edit(s, "private const val MESH_CACHE_ENTRIES = 64\n",
"""private const val MESH_CACHE_ENTRIES = 64

private val unavailableMeshUrls = mutableSetOf<String>()

/** True while the mesh for [imageUrl] is not cached yet, so callers can hold the old mesh. (ReChord, GPL-3.0.) */
internal fun isArtworkMeshLoading(imageUrl: String?): Boolean =
    imageUrl != null && !meshCache.containsKey(imageUrl) && imageUrl !in unavailableMeshUrls
""", "ArtworkMeshBackdrop: isArtworkMeshLoading", p)
    write(p, s)
else:
    LOG.append("ArtworkMeshBackdrop: already fixed, skip")

# ---------------------------------------------------------------- MusicVideoLayout.kt
p = os.path.join(PLAYER, "MusicVideoLayout.kt")
s = read(p)
if not done(s, "internal fun AlternateVideoStage"):
    rc = fetch_rechord("MusicVideoLayout.kt")
    sizing = slice_to(rc, "/** Safe aspect ratio bounds for Original video mode", "\n/**\n * Shared inline video surface + loading backdrop")
    stage = slice_to(rc, "/**\n * Maximized video container + ReChord-styled compact scrubber", "\n/**\n * The glass boxes in a music video's top-right corner")
    s = edit(s, "import androidx.compose.foundation.layout.size\n",
             "import androidx.compose.foundation.layout.size\nimport androidx.compose.foundation.layout.width\nimport androidx.compose.foundation.layout.offset\nimport androidx.compose.foundation.layout.BoxWithConstraints\n",
             "MusicVideoLayout: layout imports", p)
    s = edit(s, "import androidx.compose.ui.input.pointer.PointerEventPass\n",
             "import androidx.compose.ui.graphics.graphicsLayer\nimport androidx.compose.ui.platform.LocalDensity\nimport androidx.compose.ui.input.pointer.PointerEventPass\n",
             "MusicVideoLayout: ui imports", p)
    s += "\n// ---- Inline video stage for the alternate skins (restored from ReChord, GPL-3.0) ----\n\n" + sizing + "\n\n" + stage + "\n"
    write(p, s)
else:
    LOG.append("MusicVideoLayout: already fixed, skip")

# ---------------------------------------------------------------- LandscapePlayer.kt
p = os.path.join(PLAYER, "LandscapePlayer.kt")
s = read(p)
if not done(s, "internal fun landscapeFooterBottomPadding"):
    s = edit(s, "import androidx.compose.ui.unit.dp\n",
             "import androidx.compose.ui.unit.Dp\nimport androidx.compose.ui.unit.dp\n",
             "LandscapePlayer: Dp import", p)
    s = edit(s, "private val LANDSCAPE_COMPACT_HEIGHT = 440.dp\n",
"""private val LANDSCAPE_COMPACT_HEIGHT = 440.dp

/** Footer bottom padding tightens on short landscape heights. (ReChord, GPL-3.0.) */
internal fun landscapeFooterBottomPadding(safeHeight: Dp): Dp =
    if (safeHeight < LANDSCAPE_COMPACT_HEIGHT) 8.dp else 20.dp
""", "LandscapePlayer: footer padding helper", p)
    write(p, s)
else:
    LOG.append("LandscapePlayer: already fixed, skip")

# ---------------------------------------------------------------- NowPlayingScreen.kt
p = os.path.join(PLAYER, "NowPlayingScreen.kt")
s = read(p)
if not done(s, "internal fun playerHandleTop"):
    s = edit(s, "private val DISMISS_STRIP_HEIGHT = 32.dp\n",
"""private val DISMISS_STRIP_HEIGHT = 32.dp

/** Where the drag handle sits as the panel opens. (ReChord, GPL-3.0.) */
internal fun playerHandleTop(panelFraction: Float) =
    lerp(6.dp, (DISMISS_STRIP_HEIGHT - 5.dp) / 2, panelFraction)
""", "NowPlayingScreen: playerHandleTop", p)
    s = edit(s, """private fun SlidingPlayerDeck(
    visible: Boolean,
    reveal: Animatable<Float, AnimationVector1D>,
    modifier: Modifier = Modifier,
    fadeIn: () -> Boolean = { false },
    content: @Composable () -> Unit,
) {""",
"""private fun SlidingPlayerDeck(
    visible: Boolean,
    reveal: Animatable<Float, AnimationVector1D>,
    modifier: Modifier = Modifier,
    fadeIn: () -> Boolean = { false },
    reduced: Boolean = false,
    blockBehindTouches: Boolean = true,
    content: @Composable () -> Unit,
) {""", "NowPlayingScreen: SlidingPlayerDeck params", p)
    s = edit(s, """    LaunchedEffect(visible) {
        if (visible) {""",
"""    LaunchedEffect(visible, reduced) {
        if (reduced) {
            alpha.snapTo(1f)
            reveal.snapTo(if (visible) 1f else 0f)
            mounted = visible
            return@LaunchedEffect
        }
        if (visible) {""", "NowPlayingScreen: reduced-motion snap", p)
    s = edit(s, """                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) awaitPointerEvent()
                    }
                },
        ) {
            content()
        }""",
"""                .then(
                    if (blockBehindTouches) {
                        Modifier.pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) awaitPointerEvent()
                            }
                        }
                    } else {
                        Modifier
                    },
                ),
        ) {
            content()
        }""", "NowPlayingScreen: conditional touch blocking", p)
    s = edit(s, "                                translationProgress = 1f,",
             "                                translationProgress = remember { mutableStateOf(1f) },",
             "NowPlayingScreen: translationProgress State", p)
    s = edit(s, "private fun SlidingPlayerDeck(",
             "internal fun SlidingPlayerDeck(",
             "NowPlayingScreen: SlidingPlayerDeck internal", p)
    write(p, s)
else:
    LOG.append("NowPlayingScreen: already fixed, skip")

# ---------------------------------------------------------------- SongInfoTransition.kt
p = os.path.join(PLAYER, "SongInfoTransition.kt")
s = read(p)
if not done(s, "internal fun AutoMixMetadataCrossfade"):
    rc = fetch_rechord("SongInfoTransition.kt")
    crossfade = slice_to(rc, "internal fun AutoMixMetadataCrossfade(", "\n/**\n * Only the info column occupies this viewport")
    crossfade = crossfade.replace("song.infoKey()", "(song.videoId to song.queueEntryId)")
    s = edit(s, "import androidx.compose.foundation.layout.Box\n",
             "import androidx.compose.animation.AnimatedContent\nimport androidx.compose.animation.SizeTransform\nimport androidx.compose.animation.core.FastOutSlowInEasing\nimport androidx.compose.animation.core.snap\nimport androidx.compose.animation.fadeIn\nimport androidx.compose.animation.fadeOut\nimport androidx.compose.animation.slideInVertically\nimport androidx.compose.animation.slideOutVertically\nimport androidx.compose.animation.togetherWith\nimport androidx.compose.foundation.layout.Box\n",
             "SongInfoTransition: animation imports", p)
    s = edit(s, "import androidx.compose.runtime.mutableStateOf\n",
             "import androidx.compose.runtime.mutableStateOf\nimport androidx.compose.runtime.remember\n",
             "SongInfoTransition: remember import", p)
    if "import androidx.lifecycle.compose.collectAsStateWithLifecycle" not in s:
        s = edit(s, "import com.music.bitchord.data.model.Song\n",
                 "import androidx.lifecycle.compose.collectAsStateWithLifecycle\nimport com.music.bitchord.data.model.Song\n",
                 "SongInfoTransition: lifecycle import", p)
    s = edit(s, "import kotlinx.coroutines.delay\n",
             "import kotlinx.coroutines.delay\nimport kotlinx.coroutines.flow.distinctUntilChanged\nimport kotlinx.coroutines.flow.map\n",
             "SongInfoTransition: flow imports", p)
    helpers = """internal fun shouldCrossfadeAutoMixSongInfo(
    mixing: Boolean,
    visualActive: Boolean,
    reduceAnimation: Boolean,
    dragLayersCount: Int,
): Boolean = (mixing || visualActive) && !reduceAnimation && dragLayersCount <= 1

@Composable
internal fun rememberAutoMixTransitionActive(): Boolean {
    val mixing by PlayerSettings.smartMixInProgress.collectAsStateWithLifecycle()
    val visualFlow = PlayerPlatform.host.autoMixVisualState
    val visualActiveFlow = remember(visualFlow) {
        visualFlow?.map { it?.mixActive == true }?.distinctUntilChanged()
    }
    val visualActive = visualActiveFlow?.collectAsStateWithLifecycle(
        initialValue = visualFlow?.value?.mixActive == true,
    )?.value == true
    return mixing || visualActive
}

/** Crossfades the info column only while an AutoMix transition is active. (ReChord, GPL-3.0.) */
@Composable
""" + crossfade
    s = edit(s, "@Composable\ninternal fun SlidingSongInfo(",
             helpers + "\n\n@Composable\ninternal fun SlidingSongInfo(",
             "SongInfoTransition: autoMix helpers", p)
    write(p, s)
else:
    LOG.append("SongInfoTransition: already fixed, skip")

# ---------------------------------------------------------------- PlayerControls.kt
p = os.path.join(PLAYER, "PlayerControls.kt")
s = read(p)
if not done(s, "internal fun formatTime"):
    s = edit(s, "private fun MixingLabel(pulse: MixPulse, modifier: Modifier = Modifier) {",
             "internal fun MixingLabel(pulse: MixPulse, modifier: Modifier = Modifier) {",
             "PlayerControls: MixingLabel internal", p)
    s = edit(s, "private fun formatTime(ms: Long): String {",
             "internal fun formatTime(ms: Long): String {",
             "PlayerControls: formatTime internal", p)
    s = edit(s, """internal fun SleeveNerdStats(
    song: Song,
    modifier: Modifier = Modifier,
    /** The button under the stats; nothing where the player offers none. */
    bestPart: @Composable () -> Unit = {},
) {""",
"""internal fun SleeveNerdStats(
    song: Song,
    modifier: Modifier = Modifier,
    /** Kept for the ReChord skins' call sites; stats visibility follows the user setting. */
    reserveSpace: Boolean = false,
    /** The button under the stats; nothing where the player offers none. */
    bestPart: @Composable () -> Unit = {},
) {""", "PlayerControls: SleeveNerdStats reserveSpace", p)
    write(p, s)
else:
    LOG.append("PlayerControls: already fixed, skip")

# ---------------------------------------------------------------- PlayerLyrics.kt
p = os.path.join(PLAYER, "PlayerLyrics.kt")
s = read(p)
if not done(s, "data class LyricsSubTrack"):
    rc = fetch_rechord("PlayerLyrics.kt")
    subtrack = slice_to(rc, "@Immutable\ndata class LyricsSubTrack(", "\nprivate const val TRANSLATION_MOTION_MS")
    spec = slice_to(rc, "internal data class LyricsStyleVisualSpec(", "\n@Composable\nprivate fun SweptLyricLine(")
    maxsp = slice_to(rc, "internal fun posterMaxBaseSp(", "\n@Composable\ninternal fun PosterLyricSpotlight(")
    preset = """/** One lyric line for the style preview sample. (Restored from ReChord, GPL-3.0.) */
@Composable
private fun PresetLyricLine(
    line: LyricLine,
    clock: MutableLongState,
    style: LyricsStyle,
    type: TextStyle,
    maxLines: Int,
    styled: AnnotatedString?,
    color: Color,
    effects: Boolean,
    blur: Boolean,
    liftWords: Boolean = true,
) {
    val spec = lyricsStyleVisualSpec(
        style = style,
        subtle = false,
        effects = effects,
        blur = blur && renderEffectBlurSupported,
        legacyBlurGlow = true,
    )
    SweptLyricLine(
        line = line,
        clock = clock,
        style = voiceStyle(type, line.text, false, false),
        dimAlpha = if (style == LyricsStyle.DEFAULT) 0.46f else 0.34f,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        color = color,
        rise = liftWords && spec.rise,
        feather = spec.feather,
        glowAlpha = spec.heldGlowAlpha,
        glowRadius = spec.glowRadiusDp.dp,
        glowRoom = if (spec.continuousGlowAlpha > 0.01f || spec.heldGlowAlpha > 0.01f) GLOW_ROOM else 0.dp,
        glowLayerOutset = GLOW_ROOM,
    )
}"""
    s = edit(s, "import androidx.compose.foundation.layout.fillMaxWidth\n",
             "import androidx.compose.foundation.layout.fillMaxWidth\nimport androidx.compose.foundation.layout.fillMaxSize\n",
             "PlayerLyrics: fillMaxSize import", p)
    s = edit(s, "import androidx.compose.ui.graphics.CompositingStrategy\n",
             "import androidx.compose.ui.graphics.CompositingStrategy\nimport androidx.compose.ui.graphics.lerp\n",
             "PlayerLyrics: lerp import", p)
    s = edit(s, "import androidx.compose.ui.text.style.TextOverflow\n",
             "import androidx.compose.ui.text.AnnotatedString\nimport androidx.compose.ui.text.style.TextOverflow\nimport androidx.compose.runtime.Immutable\nimport com.music.bitchord.data.settings.LyricsStyle\n",
             "PlayerLyrics: misc imports", p)
    s = edit(s, "import androidx.compose.ui.layout.layout\n",
             "import androidx.compose.ui.layout.layout\nimport androidx.compose.ui.layout.onGloballyPositioned\n",
             "PlayerLyrics: onGloballyPositioned import", p)
    s = edit(s, "import com.music.bitchord.data.lyrics.LyricLine\n",
             "import com.music.bitchord.data.lyrics.LyricLine\nimport com.music.bitchord.data.lyrics.LyricWord\n",
             "PlayerLyrics: LyricWord import", p)
    s = edit(s, "private val LYRIC_EASING = CubicBezierEasing(0.41f, 0f, 0.12f, 0.99f)",
             "internal val LYRIC_EASING = CubicBezierEasing(0.41f, 0f, 0.12f, 0.99f)",
             "PlayerLyrics: LYRIC_EASING internal", p)
    s = edit(s, """// ---- Poster layout lyric slots (ported from ReChord, GPL-3.0) ----

internal fun PosterLyricSpotlight(""",
"""// ---- Poster layout lyric slots (ported from ReChord, GPL-3.0) ----

@Composable
internal fun PosterLyricSpotlight(""", "PlayerLyrics: @Composable PosterLyricSpotlight", p)
    s = edit(s, "internal fun PosterPlainLyricsPreview(",
             "@Composable\ninternal fun PosterPlainLyricsPreview(",
             "PlayerLyrics: @Composable PosterPlainLyricsPreview", p)
    s = edit(s, """internal fun CurrentLyricStrip(
    lines: List<LyricLine>,
    trackKey: String,
    playhead: LyricPlayhead,
    isPlaying: Boolean,
    durationMs: Long,
    lyricsUnavailable: Boolean,
    loadingText: String,
    onClick: () -> Unit,
) {""",
"""internal fun CurrentLyricStrip(
    lines: List<LyricLine>,
    trackKey: String,
    playhead: LyricPlayhead,
    isPlaying: Boolean,
    durationMs: Long = 0L,
    lyricsUnavailable: Boolean,
    loadingText: String,
    onClick: () -> Unit,
    verticalNudge: Dp = 6.dp,
) {""", "PlayerLyrics: CurrentLyricStrip params", p)
    s = edit(s, "                .offset(y = 6.dp),",
             "                .offset(y = verticalNudge),",
             "PlayerLyrics: verticalNudge wiring", p)
    # drop the duplicated (non-composable) LyricsStyleSample the port append created
    dup_start = "fun LyricsStyleSample(style: LyricsStyle, modifier: Modifier = Modifier) {"
    first = s.find(dup_start)
    if first == -1:
        raise RuntimeError("PlayerLyrics: LyricsStyleSample not found at all")
    second = s.find(dup_start, first + 1)
    if second != -1:
        end = s.find("\n@Composable\nfun LyricsStyleSample", first)
        if end == -1:
            raise RuntimeError("PlayerLyrics: cannot locate end of duplicate LyricsStyleSample")
        s = s[:first] + s[end + 1:]
        LOG.append("PlayerLyrics: removed duplicate LyricsStyleSample")
    else:
        LOG.append("PlayerLyrics: single LyricsStyleSample, nothing to dedupe")
    s += "\n// ---- Lyrics style / sub-track helpers (restored from ReChord, GPL-3.0) ----\n\n" \
         + subtrack + "\n\n" + spec + "\n\n" + maxsp + "\n\n" + preset + "\n"
    write(p, s)
else:
    LOG.append("PlayerLyrics: already fixed, skip")

# ---------------------------------------------------------------- AlternateNowPlaying.kt
p = os.path.join(PLAYER, "AlternateNowPlaying.kt")
s = read(p)
if "rememberArtworkMesh(artworkUrl, null, artPx, skinBinding?.ambientSeed)" in s:
    s = edit(s, "rememberArtworkMesh(artworkUrl, null, artPx, skinBinding?.ambientSeed)",
             "rememberArtworkMesh(artworkUrl, { null }, artPx, skinBinding?.ambientSeed)",
             "AlternateNowPlaying: rememberArtworkMesh flow arg", p)
    write(p, s)
else:
    LOG.append("AlternateNowPlaying: already fixed, skip")

# ---------------------------------------------------------------- PlayerPlatformUi.kt: poster text style expect (round 2)
p = os.path.join(PLAYER, "PlayerPlatformUi.kt")
s = read(p)
if not done(s, "internal expect fun posterPlatformTextStyle"):
    s = edit(s, "import androidx.compose.ui.graphics.drawscope.DrawScope\n",
             "import androidx.compose.ui.graphics.drawscope.DrawScope\nimport androidx.compose.ui.text.PlatformTextStyle\n",
             "PlayerPlatformUi: PlatformTextStyle import", p)
    s = edit(s, "/** The playback-synced marquee is only used in the Android player strip. */\ninternal expect val supportsLyricStripMarquee: Boolean\n",
             "/** The playback-synced marquee is only used in the Android player strip. */\ninternal expect val supportsLyricStripMarquee: Boolean\n\n/** Platform text style removing extra vertical font padding for tight poster lyrics on Android. */\ninternal expect fun posterPlatformTextStyle(): PlatformTextStyle?\n",
             "PlayerPlatformUi: posterPlatformTextStyle expect", p)
    write(p, s)
else:
    LOG.append("PlayerPlatformUi: already has posterPlatformTextStyle, skip")

# ---------------------------------------------------------------- PlayerPlatformUi.android.kt: poster text style actual (round 2)
p = os.path.join(ROOT, "sharedUi/src/androidMain/kotlin/com/music/bitchord/ui/player/PlayerPlatformUi.android.kt")
s = read(p)
if not done(s, "internal actual fun posterPlatformTextStyle"):
    s = edit(s, "import androidx.appcompat.app.AppCompatDelegate\n",
             "import androidx.appcompat.app.AppCompatDelegate\nimport androidx.compose.ui.text.PlatformTextStyle\n",
             "PlayerPlatformUi.android: PlatformTextStyle import", p)
    s = edit(s, "internal actual val supportsLyricStripMarquee: Boolean = true\n",
             "internal actual val supportsLyricStripMarquee: Boolean = true\n\ninternal actual fun posterPlatformTextStyle(): PlatformTextStyle? =\n    PlatformTextStyle(includeFontPadding = false)\n",
             "PlayerPlatformUi.android: posterPlatformTextStyle actual", p)
    write(p, s)
else:
    LOG.append("PlayerPlatformUi.android: already has actual, skip")

# ---------------------------------------------------------------- PlayerPlatformUi.jvm.kt: poster text style actual (round 2)
p = os.path.join(ROOT, "sharedUi/src/jvmMain/kotlin/com/music/bitchord/ui/player/PlayerPlatformUi.jvm.kt")
s = read(p)
if not done(s, "internal actual fun posterPlatformTextStyle"):
    s = edit(s, "import androidx.compose.ui.graphics.nativeCanvas\n",
             "import androidx.compose.ui.graphics.nativeCanvas\nimport androidx.compose.ui.text.PlatformTextStyle\n",
             "PlayerPlatformUi.jvm: PlatformTextStyle import", p)
    s = edit(s, "internal actual val supportsLyricStripMarquee: Boolean = false\n",
             "internal actual val supportsLyricStripMarquee: Boolean = false\n\ninternal actual fun posterPlatformTextStyle(): PlatformTextStyle? = null\n",
             "PlayerPlatformUi.jvm: posterPlatformTextStyle actual", p)
    write(p, s)
else:
    LOG.append("PlayerPlatformUi.jvm: already has actual, skip")

LOG.append("PORT-FIX done")
print("\n".join(LOG))
