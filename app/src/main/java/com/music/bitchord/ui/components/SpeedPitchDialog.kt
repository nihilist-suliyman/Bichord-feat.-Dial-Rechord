/*
 * Speed & Pitch control logic ported from ReChord by @dabestakoh
 * (https://github.com/dabestakoh/ReChord, GPL-3.0).
 * Redesigned with BitChord's Liquid Glass material and liquid expand transition.
 */
package com.music.bitchord.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.R
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.playback.ConcertTuning
import com.music.bitchord.playback.PlaybackTuning
import com.music.bitchord.playback.audio.bitperfect.BitPerfectOutput
import com.music.bitchord.ui.components.backdrop.Backdrop
import dev.chrisbanes.haze.HazeState
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Translucent Liquid Glass dialog for independent playback speed (tempo),
 * pitch shift (semitones), and concert-pitch tuning (440 Hz / A4=432 Hz / C5=528 Hz).
 * Opens with the same liquid expand spring animation as [IosMenuPopover].
 *
 * Automatically bypassed in Direct USB Bit-Perfect mode.
 */
@Composable
fun SpeedPitchDialog(
    onDismiss: () -> Unit,
    backdrop: Backdrop? = null,
    hazeState: HazeState? = null,
    useOverlay: Boolean = false,
    origin: TransformOrigin = TransformOrigin(0.5f, 0.72f),
) {
    val content: @Composable (dismissAnimated: () -> Unit) -> Unit = { dismissAnimated ->
        SpeedPitchContent(onDone = dismissAnimated)
    }
    if (useOverlay) {
        LiquidExpandOverlay(
            onDismiss = onDismiss,
            backdrop = backdrop,
            hazeState = hazeState,
            origin = origin,
            maxWidth = 360.dp,
        ) { dismissAnimated -> content(dismissAnimated) }
    } else {
        LiquidExpandDialog(
            onDismiss = onDismiss,
            backdrop = backdrop,
            hazeState = hazeState,
            origin = origin,
            maxWidth = 360.dp,
        ) { dismissAnimated -> content(dismissAnimated) }
    }
}

@Composable
private fun SpeedPitchContent(
    onDone: () -> Unit,
) {
    val speed by AppSettings.playbackSpeed.collectAsStateWithLifecycle()
    val pitchSemitones by AppSettings.playbackPitchSemitones.collectAsStateWithLifecycle()
    val concertTuning by AppSettings.concertTuning.collectAsStateWithLifecycle()
    val bitPerfect by BitPerfectOutput.status.collectAsStateWithLifecycle()
    val isDefault = PlaybackTuning.isDefault(speed, pitchSemitones, concertTuning)
    val menuColors = iosMenuColors()
    val accent = MaterialTheme.colorScheme.primary
    val chipShape = RoundedCornerShape(12.dp)
    val chipBgUnselected = if (menuColors.dark) {
        Color.White.copy(alpha = 0.08f)
    } else {
        Color.Black.copy(alpha = 0.05f)
    }
    val chipBorderUnselected = menuColors.separator

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.speed_pitch_title),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.3).sp,
                ),
                color = menuColors.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val summary = PlaybackTuning.formatSummary(speed, pitchSemitones, concertTuning)
            Text(
                text = summary,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                color = if (isDefault) menuColors.secondaryLabel else accent,
                maxLines = 1,
            )
        }

        if (bitPerfect.active) {
            Text(
                text = stringResource(R.string.speed_pitch_bit_perfect_bypassed),
                style = MaterialTheme.typography.bodySmall,
                color = menuColors.secondaryLabel,
            )
        }

        // Speed (Tempo)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.playback_speed),
                    style = MaterialTheme.typography.labelLarge,
                    color = menuColors.label,
                )
                Text(
                    text = PlaybackTuning.formatSpeed(speed),
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                    fontWeight = FontWeight.SemiBold,
                    color = menuColors.label,
                )
            }
            Slider(
                value = speed.coerceIn(PlaybackTuning.SPEED_MIN, PlaybackTuning.SPEED_MAX),
                onValueChange = { raw ->
                    val snapped = (raw * 20f).roundToInt() / 20f
                    AppSettings.setPlaybackSpeed(snapped)
                },
                valueRange = PlaybackTuning.SPEED_MIN..PlaybackTuning.SPEED_MAX,
                steps = 29,
                colors = SliderDefaults.colors(
                    thumbColor = if (menuColors.dark) Color.White else accent,
                    activeTrackColor = accent,
                    inactiveTrackColor = menuColors.separator,
                ),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PlaybackTuning.SPEED_PRESETS.forEach { preset ->
                    val selected = abs(speed - preset) < 0.01f
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(chipShape)
                            .background(
                                if (selected) accent.copy(alpha = 0.22f) else chipBgUnselected,
                            )
                            .border(
                                width = 1.dp,
                                color = if (selected) accent.copy(alpha = 0.85f) else chipBorderUnselected,
                                shape = chipShape,
                            )
                            .clickable { AppSettings.setPlaybackSpeed(preset) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = PlaybackTuning.formatSpeed(preset),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) accent else menuColors.label,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = menuColors.separator)

        // Pitch (Semitones)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.playback_pitch),
                    style = MaterialTheme.typography.labelLarge,
                    color = menuColors.label,
                )
                Text(
                    text = PlaybackTuning.formatSemitones(pitchSemitones),
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                    fontWeight = FontWeight.SemiBold,
                    color = menuColors.label,
                )
            }
            Slider(
                value = pitchSemitones.coerceIn(
                    PlaybackTuning.PITCH_SEMITONES_MIN,
                    PlaybackTuning.PITCH_SEMITONES_MAX,
                ),
                onValueChange = { raw ->
                    val snapped = (raw * 2f).roundToInt() / 2f
                    AppSettings.setPlaybackPitchSemitones(snapped)
                },
                valueRange = PlaybackTuning.PITCH_SEMITONES_MIN..PlaybackTuning.PITCH_SEMITONES_MAX,
                steps = 47,
                colors = SliderDefaults.colors(
                    thumbColor = if (menuColors.dark) Color.White else accent,
                    activeTrackColor = accent,
                    inactiveTrackColor = menuColors.separator,
                ),
            )
        }

        HorizontalDivider(color = menuColors.separator)

        // Concert pitch tuning selector (440 Hz / A4 432 Hz / C5 528 Hz)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.concert_tuning_title),
                style = MaterialTheme.typography.labelLarge,
                color = menuColors.label,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val options = listOf(
                    ConcertTuning.STANDARD_440 to stringResource(R.string.concert_tuning_440),
                    ConcertTuning.A4_432 to stringResource(R.string.concert_tuning_432),
                    ConcertTuning.C5_528 to stringResource(R.string.concert_tuning_528),
                )
                options.forEach { (option, label) ->
                    val selected = concertTuning == option
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(chipShape)
                            .background(
                                if (selected) accent.copy(alpha = 0.22f) else chipBgUnselected,
                            )
                            .border(
                                width = 1.dp,
                                color = if (selected) accent.copy(alpha = 0.85f) else chipBorderUnselected,
                                shape = chipShape,
                            )
                            .clickable { AppSettings.setConcertTuning(option) }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) accent else menuColors.label,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
            Text(
                text = stringResource(
                    when (concertTuning) {
                        ConcertTuning.STANDARD_440 -> R.string.concert_tuning_440_subtitle
                        ConcertTuning.A4_432 -> R.string.tuning_432hz_subtitle
                        ConcertTuning.C5_528 -> R.string.concert_tuning_528_subtitle
                    },
                ),
                style = MaterialTheme.typography.bodySmall,
                color = menuColors.secondaryLabel,
            )
        }

        Spacer(Modifier.height(2.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (isDefault) Arrangement.End else Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!isDefault) {
                TextButton(onClick = { AppSettings.resetPlaybackTuning() }) {
                    Text(
                        text = stringResource(R.string.speed_pitch_reset),
                        color = menuColors.secondaryLabel,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            TextButton(onClick = onDone) {
                Text(
                    text = stringResource(R.string.done),
                    color = accent,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}
