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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.InvertColors
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.R
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.data.settings.CustomizationSettings
import com.music.bitchord.ui.components.backdrop.Backdrop
import kotlin.math.roundToInt

/**
 * "Adjust Glass Effect": how see-through the glass is, the colour washed into
 * it and how dark that is, how much it saturates and how far it blurs — for
 * the Classic frosted style and the New clear one, with a set of options each
 * for the dark and the light theme. Drawn on the glass it sets, so every
 * change shows on the panel as it is made.
 */
@Composable
fun GlassOptionsDialog(
    onDismiss: () -> Unit,
    backdrop: Backdrop? = null,
) {
    val ink = if (backdrop != null && isGlassSupported() && !AppSettings.reduceDynamicBlur.value) {
        Color.White
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    LiquidExpandSurface(onDismiss = onDismiss) {
        LiquidDialogPanel(
            backdrop = backdrop,
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 24.dp),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .width(360.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp),
            ) {
                LiquidGlassOptions(ink)
                Spacer(Modifier.size(4.dp))
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                    Text(stringResource(R.string.done))
                }
            }
        }
    }
}

/** The options themselves, shared by the standalone dialog host. */
@Composable
private fun LiquidGlassOptions(ink: Color) {
    val haptics = LocalHapticFeedback.current
    val clearStyle by CustomizationSettings.clearGlassStyle.collectAsStateWithLifecycle()
    // Each theme keeps a set of options of its own. The panel opens on the
    // theme in use, whose changes show on the panel as they are made; the
    // other theme's can be set from here too, to be seen once it is switched to.
    val darkTheme = MaterialTheme.colorScheme.surface.luminance() <= 0.5f
    var editDark by rememberSaveable { mutableStateOf(darkTheme) }
    val options = CustomizationSettings.glassOptions(clear = clearStyle, dark = editDark)
    val tint by options.tint.collectAsStateWithLifecycle()
    val transparency by options.transparency.collectAsStateWithLifecycle()
    val darkness by options.darkness.collectAsStateWithLifecycle()
    val blur by options.blur.collectAsStateWithLifecycle()
    val saturation by options.saturation.collectAsStateWithLifecycle()
    val setTint: (GlassTint) -> Unit = {
        if (clearStyle) CustomizationSettings.setClearGlassTint(it, editDark) else CustomizationSettings.setGlassTint(it, editDark)
    }
    val setTransparency: (Float) -> Unit = {
        if (clearStyle) {
            CustomizationSettings.setClearGlassTransparency(it, editDark)
        } else {
            CustomizationSettings.setGlassTransparency(it, editDark)
        }
    }
    val setDarkness: (Float) -> Unit = {
        if (clearStyle) {
            CustomizationSettings.setClearGlassTintDarkness(it, editDark)
        } else {
            CustomizationSettings.setGlassTintDarkness(it, editDark)
        }
    }
    val setBlur: (Float) -> Unit = {
        if (clearStyle) CustomizationSettings.setClearGlassBlur(it, editDark) else CustomizationSettings.setGlassBlur(it, editDark)
    }
    val setSaturation: (Float) -> Unit = {
        if (clearStyle) {
            CustomizationSettings.setClearGlassSaturation(it, editDark)
        } else {
            CustomizationSettings.setGlassSaturation(it, editDark)
        }
    }
    val isDefault = if (clearStyle) {
        tint == (if (editDark) CustomizationSettings.DEFAULT_CLEAR_GLASS_TINT else CustomizationSettings.DEFAULT_CLEAR_GLASS_TINT_LIGHT) &&
            darkness == (
                if (editDark) {
                    CustomizationSettings.DEFAULT_CLEAR_GLASS_TINT_DARKNESS
                } else {
                    CustomizationSettings.DEFAULT_CLEAR_GLASS_TINT_DARKNESS_LIGHT
                }
                ) &&
            transparency == CustomizationSettings.DEFAULT_CLEAR_GLASS_TRANSPARENCY &&
            saturation == CustomizationSettings.DEFAULT_CLEAR_GLASS_SATURATION &&
            blur == CustomizationSettings.DEFAULT_CLEAR_GLASS_BLUR
    } else {
        tint == GlassTint.themeNeutral(editDark) &&
            darkness == (
                if (editDark) {
                    CustomizationSettings.DEFAULT_GLASS_TINT_DARKNESS
                } else {
                    CustomizationSettings.DEFAULT_GLASS_TINT_DARKNESS_LIGHT
                }
                ) &&
            transparency == CustomizationSettings.DEFAULT_GLASS_TRANSPARENCY &&
            saturation == CustomizationSettings.DEFAULT_GLASS_SATURATION &&
            blur == CustomizationSettings.DEFAULT_GLASS_BLUR
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Classic is the frosted glass; New is the clear style in ClearLiquidGlass.kt.
        OptionHeader(icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ink) }, title = stringResource(R.string.liquid_glass), ink = ink)
        SegmentedRow(
            options = listOf(
                stringResource(R.string.glass_style_classic),
                stringResource(R.string.glass_style_new),
            ),
            selectedIndex = if (clearStyle) 1 else 0,
            onSelect = { CustomizationSettings.setClearGlassStyle(it == 1) },
        )
        OptionHeader(icon = { Icon(Icons.Rounded.Contrast, contentDescription = null, tint = ink) }, title = stringResource(R.string.glass_options_theme), ink = ink) {
            if (editDark != darkTheme) {
                Text(
                    text = stringResource(
                        if (editDark) R.string.glass_options_theme_dark_note else R.string.glass_options_theme_light_note,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = ink.copy(alpha = 0.6f),
                )
            }
        }
        SegmentedRow(
            options = listOf(
                stringResource(R.string.glass_options_theme_dark),
                stringResource(R.string.glass_options_theme_light),
            ),
            selectedIndex = if (editDark) 0 else 1,
            onSelect = { editDark = it == 0 },
        )
        SliderRow(
            icon = { Icon(Icons.Rounded.Opacity, contentDescription = null, tint = ink) },
            title = stringResource(R.string.glass_transparency),
            value = "${(transparency * 100).roundToInt()}%",
            sliderValue = transparency,
            onSliderValue = { setTransparency((it * 20).roundToInt() / 20f) },
            valueRange = 0f..1f,
            steps = 19,
            ink = ink,
        )
        SliderRow(
            icon = { Icon(Icons.Rounded.BlurOn, contentDescription = null, tint = ink) },
            title = stringResource(R.string.glass_blur),
            value = if (blur == 0f) stringResource(R.string.off) else "${blur.roundToInt()} dp",
            sliderValue = blur,
            onSliderValue = { setBlur(it.roundToInt().toFloat()) },
            valueRange = 0f..CustomizationSettings.MAX_GLASS_BLUR,
            steps = CustomizationSettings.MAX_GLASS_BLUR.toInt() - 1,
            ink = ink,
        )
        SliderRow(
            icon = { Icon(Icons.Rounded.InvertColors, contentDescription = null, tint = ink) },
            title = stringResource(R.string.glass_saturation),
            value = "${(saturation * 100).roundToInt()}%",
            sliderValue = saturation,
            onSliderValue = { setSaturation((it * 10).roundToInt() / 10f) },
            valueRange = 0f..CustomizationSettings.MAX_GLASS_SATURATION,
            steps = (CustomizationSettings.MAX_GLASS_SATURATION * 10).toInt() - 1,
            ink = ink,
        )
        OptionHeader(icon = { Icon(Icons.Rounded.Palette, contentDescription = null, tint = ink) }, title = stringResource(R.string.glass_tint), ink = ink)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GlassTint.entries.forEach { option ->
                val chosen = option == tint
                val label = option.label()
                // The playing song's swatch is first, a rainbow with a note in
                // it: its colour changes from one song to the next.
                val song = option == GlassTint.SONG
                val swatch = option.color() ?: MaterialTheme.colorScheme.surfaceVariant
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .then(if (song) Modifier.background(SONG_TINT_SWATCH, CircleShape) else Modifier.background(swatch, CircleShape))
                        .border(
                            width = if (chosen) 2.dp else 0.5.dp,
                            color = if (chosen) ink else ink.copy(alpha = 0.3f),
                            shape = CircleShape,
                        )
                        .clickable(onClickLabel = label) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            setTint(option)
                        }
                        .semantics { contentDescription = label },
                    contentAlignment = Alignment.Center,
                ) {
                    if (song) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    } else if (chosen) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = null,
                            tint = if (swatch.luminance() > 0.5f) Color.Black else Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
        SliderRow(
            icon = { Icon(Icons.Rounded.Contrast, contentDescription = null, tint = ink) },
            title = stringResource(R.string.glass_tint_darkness),
            value = "${(darkness * 100).roundToInt()}%",
            sliderValue = darkness,
            onSliderValue = { setDarkness((it * 20).roundToInt() / 20f) },
            valueRange = 0f..1f,
            steps = 19,
            ink = ink,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (clearStyle) CustomizationSettings.resetClearGlassOptions(editDark) else CustomizationSettings.resetGlassOptions(editDark)
                },
                enabled = !isDefault,
            ) {
                Text(stringResource(R.string.reset_to_default))
            }
        }
    }
}

@Composable
private fun OptionHeader(
    icon: @Composable () -> Unit,
    title: String,
    ink: Color,
    subtitle: @Composable () -> Unit = {},
) {
    Row(
        modifier = Modifier.padding(top = 10.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon()
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, color = ink)
            subtitle()
        }
    }
}

@Composable
private fun SegmentedRow(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    ink: Color = Color.Unspecified,
) {
    com.music.bitchord.ui.screens.SegmentedControl(
        options = options,
        selectedIndex = selectedIndex,
        onSelect = onSelect,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun SliderRow(
    icon: @Composable () -> Unit,
    title: String,
    value: String,
    sliderValue: Float,
    onSliderValue: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    ink: Color,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        icon()
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(title, style = MaterialTheme.typography.bodyMedium, color = ink)
                Text(value, style = MaterialTheme.typography.bodyMedium, color = ink.copy(alpha = 0.7f))
            }
            Slider(
                value = sliderValue.coerceIn(valueRange.start, valueRange.endInclusive),
                onValueChange = onSliderValue,
                valueRange = valueRange,
                steps = steps,
            )
        }
    }
}

/** The playing song's swatch: a rainbow with a note over it. */
private val SONG_TINT_SWATCH = Brush.radialGradient(
    listOf(
        Color(0xFFFF5F6D),
        Color(0xFFFFC371),
        Color(0xFF7BE495),
        Color(0xFF4FA1FF),
        Color(0xFF9B5CFF),
    ),
)

@Composable
private fun GlassTint.label(): String = when (this) {
    GlassTint.WHITE -> stringResource(R.string.glass_tint_white)
    GlassTint.SONG -> stringResource(R.string.glass_tint_song)
    GlassTint.BLUE -> stringResource(R.string.glass_tint_blue)
    GlassTint.PURPLE -> stringResource(R.string.glass_tint_purple)
    GlassTint.PINK -> stringResource(R.string.glass_tint_pink)
    GlassTint.ORANGE -> stringResource(R.string.glass_tint_orange)
    GlassTint.GREEN -> stringResource(R.string.glass_tint_green)
    GlassTint.BLACK -> stringResource(R.string.glass_tint_black)
}
