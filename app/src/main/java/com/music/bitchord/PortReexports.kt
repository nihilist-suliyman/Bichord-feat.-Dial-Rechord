package com.music.bitchord

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import com.music.bitchord.ui.components.backdrop.Backdrop

/**
 * Same-package re-exports of the ported ReChord / Dial surfaces.
 *
 * MainActivity lives in this package and reaches these by their bare names,
 * so the ported dialogs and composition locals are mirrored here rather than
 * added as imports there. Each forwarder is the real declaration itself; the
 * pass-throughs below are thin @Composable delegates with the ported
 * signatures, so call sites keep their named arguments and defaults.
 */

/** Whether the glass options in force take the dark theme's palette. */
val LocalAppThemeDark get() = com.music.bitchord.ui.components.LocalAppThemeDark

/** Now Playing layout and per-skin appearance settings (ReChord port). */
val NowPlayingLayoutSettings get() = com.music.bitchord.data.settings.NowPlayingLayoutSettings

/** Speed & Pitch dialog (ReChord port): tempo, semitone pitch, concert tuning. */
@Composable
fun SpeedPitchDialog(
    onDismiss: () -> Unit,
    backdrop: Backdrop? = null,
) = com.music.bitchord.ui.components.SpeedPitchDialog(
    onDismiss = onDismiss,
    backdrop = backdrop,
)

/** Now Playing layout picker (ReChord port): the five player skins. */
@Composable
fun PlayerLayoutPickerDialog(
    windowWidth: Dp,
    windowHeight: Dp,
    artwork: String?,
    onDismiss: () -> Unit,
    backdrop: Backdrop? = null,
) = com.music.bitchord.ui.components.PlayerLayoutPickerDialog(
    windowWidth = windowWidth,
    windowHeight = windowHeight,
    artwork = artwork,
    onDismiss = onDismiss,
    backdrop = backdrop,
)

/** Adjust Glass Effect dialog (Dial port): Classic/New style, transparency, blur, saturation, tint. */
@Composable
fun GlassOptionsDialog(
    onDismiss: () -> Unit,
    backdrop: Backdrop? = null,
) = com.music.bitchord.ui.components.GlassOptionsDialog(
    onDismiss = onDismiss,
    backdrop = backdrop,
)
