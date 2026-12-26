/*
 * Adjust Glass Effect dialog ported from Dial by @shteeeb
 * (https://github.com/shteeeb/Dial, GPL-3.0).
 * Wrapped in BitChord's LiquidExpandDialog so changes preview live on the panel.
 */
package com.music.bitchord.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.R
import com.music.bitchord.data.settings.GlassSettings
import com.music.bitchord.data.settings.GlassTint
import dev.chrisbanes.haze.HazeState
import kotlin.math.roundToInt

@Composable
fun GlassOptionsDialog(
    onDismiss: () -> Unit,
    hazeState: HazeState? = null,
) {
    LiquidExpandDialog(
        onDismiss = onDismiss,
        hazeState = hazeState,
        maxWidth = 380.dp,
    ) { dismissAnimated ->
        GlassOptionsContent(onDone = dismissAnimated)
    }
}

@Composable
private fun GlassOptionsContent(
    onDone: () -> Unit,
) {
    val menuColors = iosMenuColors()
    val accent = MaterialTheme.colorScheme.primary
    val darkTheme = MaterialTheme.colorScheme.surface.luminance() <= 0.5f
    var editDark by rememberSaveable { mutableStateOf(darkTheme) }
    val clearStyle by GlassSettings.clearGlassStyle.collectAsStateWithLifecycle()
    val opts = GlassSettings.options(clear = clearStyle, dark = editDark)
    val tint by opts.tint.collectAsStateWithLifecycle()
    val transparency by opts.transparency.collectAsStateWithLifecycle()
    val blur by opts.blur.collectAsStateWithLifecycle()
    val saturation by opts.saturation.collectAsStateWithLifecycle()
    val darkness by opts.darkness.collectAsStateWithLifecycle()
    val isDefault = GlassSettings.isDefault(clear = clearStyle, dark = editDark)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.glass_settings_title),
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.3).sp,
            ),
            color = menuColors.label,
        )

        // Glass Style: Classic vs New (Clear AGSL)
        Text(
            text = stringResource(R.string.glass_style),
            style = MaterialTheme.typography.labelLarge,
            color = menuColors.label,
        )
        GlassSegmentedRow(
            options = listOf(
                stringResource(R.string.glass_style_classic),
                stringResource(R.string.glass_style_new),
            ),
            selectedIndex = if (clearStyle) 1 else 0,
            onSelect = { GlassSettings.setClearGlassStyle(it == 1) },
            menuColors = menuColors,
            accent = accent,
        )

        HorizontalDivider(color = menuColors.separator)

        // Theme being edited: Dark / Light
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(R.string.glass_options_theme),
                style = MaterialTheme.typography.labelLarge,
                color = menuColors.label,
            )
            GlassSegmentedRow(
                options = listOf(
                    stringResource(R.string.glass_options_theme_dark),
                    stringResource(R.string.glass_options_theme_light),
                ),
                selectedIndex = if (editDark) 0 else 1,
                onSelect = { editDark = it == 0 },
                menuColors = menuColors,
                accent = accent,
            )
            if (editDark != darkTheme) {
                Text(
                    text = stringResource(
                        if (editDark) R.string.glass_options_theme_dark_note
                        else R.string.glass_options_theme_light_note,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = menuColors.secondaryLabel,
                )
            }
        }

        HorizontalDivider(color = menuColors.separator)

        // Transparency
        GlassSliderRow(
            label = stringResource(R.string.glass_transparency),
            valueText = "${(transparency * 100f).roundToInt()}%",
            value = transparency,
            valueRange = 0f..1f,
            onValueChange = { GlassSettings.setTransparency(clearStyle, editDark, it) },
            menuColors = menuColors,
            accent = accent,
        )

        // Blur
        GlassSliderRow(
            label = stringResource(R.string.glass_blur),
            valueText = "${blur.roundToInt()} dp",
            value = blur,
            valueRange = 0f..32f,
            onValueChange = { GlassSettings.setBlur(clearStyle, editDark, it) },
            menuColors = menuColors,
            accent = accent,
        )

        // Saturation
        GlassSliderRow(
            label = stringResource(R.string.glass_saturation),
            valueText = "${(saturation * 100f).roundToInt()}%",
            value = saturation,
            valueRange = 0f..3f,
            onValueChange = { GlassSettings.setSaturation(clearStyle, editDark, it) },
            menuColors = menuColors,
            accent = accent,
        )

        // Tint Color selector
        Text(
            text = stringResource(R.string.glass_tint),
            style = MaterialTheme.typography.labelLarge,
            color = menuColors.label,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val tintItems = listOf(
                GlassTint.DEFAULT to stringResource(R.string.glass_tint_default),
                GlassTint.NONE to stringResource(R.string.glass_tint_none),
                GlassTint.WHITE to stringResource(R.string.glass_tint_white),
                GlassTint.BLACK to stringResource(R.string.glass_tint_black),
                GlassTint.ACCENT to stringResource(R.string.glass_tint_accent),
                GlassTint.SONG to stringResource(R.string.glass_tint_song),
                GlassTint.BLUE to stringResource(R.string.glass_tint_blue),
                GlassTint.PURPLE to stringResource(R.string.glass_tint_purple),
                GlassTint.PINK to stringResource(R.string.glass_tint_pink),
                GlassTint.ORANGE to stringResource(R.string.glass_tint_orange),
                GlassTint.GREEN to stringResource(R.string.glass_tint_green),
            )
            tintItems.forEach { (item, label) ->
                val selected = tint == item
                val swatch = item.resolveColor(dark = editDark, accent = accent, songAccent = accent)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (selected) accent.copy(alpha = 0.22f)
                            else if (menuColors.dark) Color.White.copy(alpha = 0.08f)
                            else Color.Black.copy(alpha = 0.05f),
                        )
                        .border(
                            width = 1.dp,
                            color = if (selected) accent else menuColors.separator,
                            shape = RoundedCornerShape(12.dp),
                        )
                        .clickable { GlassSettings.setTint(clearStyle, editDark, item) }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (item != GlassTint.NONE) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(swatch)
                                .border(0.5.dp, menuColors.rim, CircleShape),
                        )
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) accent else menuColors.label,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }

        // Tint Darkness
        if (tint != GlassTint.NONE) {
            GlassSliderRow(
                label = stringResource(R.string.glass_tint_darkness),
                valueText = "${(darkness * 100f).roundToInt()}%",
                value = darkness,
                valueRange = 0f..1f,
                onValueChange = { GlassSettings.setDarkness(clearStyle, editDark, it) },
                menuColors = menuColors,
                accent = accent,
            )
        }

        Spacer(Modifier.height(2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (isDefault) Arrangement.End else Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!isDefault) {
                TextButton(onClick = { GlassSettings.reset(clearStyle, editDark) }) {
                    Text(
                        text = stringResource(R.string.glass_reset),
                        color = menuColors.secondaryLabel,
                        maxLines = 1,
                    )
                }
            }
            TextButton(onClick = onDone) {
                Text(
                    text = stringResource(R.string.done),
                    color = accent,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun GlassSegmentedRow(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    menuColors: IosMenuColors,
    accent: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (selected) accent.copy(alpha = 0.22f)
                        else if (menuColors.dark) Color.White.copy(alpha = 0.08f)
                        else Color.Black.copy(alpha = 0.05f),
                    )
                    .border(
                        width = 1.dp,
                        color = if (selected) accent else menuColors.separator,
                        shape = RoundedCornerShape(12.dp),
                    )
                    .clickable { onSelect(index) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (selected) accent else menuColors.label,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun GlassSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    menuColors: IosMenuColors,
    accent: Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = menuColors.label,
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                color = menuColors.secondaryLabel,
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = if (menuColors.dark) Color.White else accent,
                activeTrackColor = accent,
                inactiveTrackColor = menuColors.separator,
            ),
        )
    }
}
