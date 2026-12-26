/*
 * App Style & Liquid Glass customization options ported from Dial by @shteeeb
 * (https://github.com/shteeeb/Dial, GPL-3.0).
 */
package com.music.bitchord.data.settings

import android.content.SharedPreferences
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class GlassTint {
    DEFAULT,
    NONE,
    WHITE,
    BLACK,
    ACCENT,
    SONG,
    BLUE,
    PURPLE,
    PINK,
    ORANGE,
    GREEN,
    ;

    fun resolveColor(dark: Boolean, accent: Color, songAccent: Color?): Color = when (this) {
        DEFAULT -> if (dark) Color(0xFF121212) else Color(0xFFFAFAFA)
        NONE -> Color.Transparent
        WHITE -> Color.White
        BLACK -> Color.Black
        ACCENT -> accent
        SONG -> songAccent ?: accent
        BLUE -> Color(0xFF2196F3)
        PURPLE -> Color(0xFF9C27B0)
        PINK -> Color(0xFFE91E63)
        ORANGE -> Color(0xFFFF9800)
        GREEN -> Color(0xFF4CAF50)
    }

    companion object {
        fun themeNeutral(dark: Boolean): GlassTint = if (dark) BLACK else WHITE
    }
}

data class GlassOptionSet(
    val tint: StateFlow<GlassTint>,
    val transparency: StateFlow<Float>,
    val darkness: StateFlow<Float>,
    val blur: StateFlow<Float>,
    val saturation: StateFlow<Float>,
)

/**
 * Persistent settings for Dial's "Adjust Glass Effect" panel:
 * separate Classic (frosted lens) and New (clear AGSL) styles, each with
 * independent Dark and Light theme parameter sets.
 */
object GlassSettings {
    private var prefs: SharedPreferences? = null

    const val DEFAULT_GLASS_TRANSPARENCY = 0.40f
    const val DEFAULT_GLASS_BLUR = 8f
    const val DEFAULT_GLASS_SATURATION = 1.50f
    const val DEFAULT_GLASS_TINT_DARKNESS = 0.25f
    const val DEFAULT_GLASS_TINT_DARKNESS_LIGHT = 0.12f

    const val DEFAULT_CLEAR_GLASS_TRANSPARENCY = 0.10f
    const val DEFAULT_CLEAR_GLASS_BLUR = 1.5f
    const val DEFAULT_CLEAR_GLASS_SATURATION = 1.15f
    const val DEFAULT_CLEAR_GLASS_TINT_DARKNESS = 0.14f
    const val DEFAULT_CLEAR_GLASS_TINT_DARKNESS_LIGHT = 0.06f

    val clearGlassStyle = MutableStateFlow(false)

    // Classic - Dark
    val classicDarkTint = MutableStateFlow(GlassTint.DEFAULT)
    val classicDarkTransparency = MutableStateFlow(DEFAULT_GLASS_TRANSPARENCY)
    val classicDarkDarkness = MutableStateFlow(DEFAULT_GLASS_TINT_DARKNESS)
    val classicDarkBlur = MutableStateFlow(DEFAULT_GLASS_BLUR)
    val classicDarkSaturation = MutableStateFlow(DEFAULT_GLASS_SATURATION)

    // Classic - Light
    val classicLightTint = MutableStateFlow(GlassTint.DEFAULT)
    val classicLightTransparency = MutableStateFlow(DEFAULT_GLASS_TRANSPARENCY)
    val classicLightDarkness = MutableStateFlow(DEFAULT_GLASS_TINT_DARKNESS_LIGHT)
    val classicLightBlur = MutableStateFlow(DEFAULT_GLASS_BLUR)
    val classicLightSaturation = MutableStateFlow(DEFAULT_GLASS_SATURATION)

    // Clear (New) - Dark
    val clearDarkTint = MutableStateFlow(GlassTint.NONE)
    val clearDarkTransparency = MutableStateFlow(DEFAULT_CLEAR_GLASS_TRANSPARENCY)
    val clearDarkDarkness = MutableStateFlow(DEFAULT_CLEAR_GLASS_TINT_DARKNESS)
    val clearDarkBlur = MutableStateFlow(DEFAULT_CLEAR_GLASS_BLUR)
    val clearDarkSaturation = MutableStateFlow(DEFAULT_CLEAR_GLASS_SATURATION)

    // Clear (New) - Light
    val clearLightTint = MutableStateFlow(GlassTint.NONE)
    val clearLightTransparency = MutableStateFlow(DEFAULT_CLEAR_GLASS_TRANSPARENCY)
    val clearLightDarkness = MutableStateFlow(DEFAULT_CLEAR_GLASS_TINT_DARKNESS_LIGHT)
    val clearLightBlur = MutableStateFlow(DEFAULT_CLEAR_GLASS_BLUR)
    val clearLightSaturation = MutableStateFlow(DEFAULT_CLEAR_GLASS_SATURATION)

    fun init(sharedPreferences: SharedPreferences) {
        prefs = sharedPreferences
        clearGlassStyle.value = sharedPreferences.getBoolean(KEY_CLEAR_STYLE, false)

        classicDarkTint.value = readTint(sharedPreferences, KEY_CLASSIC_DARK_TINT, GlassTint.DEFAULT)
        classicDarkTransparency.value = sharedPreferences.getFloat(KEY_CLASSIC_DARK_TRANSP, DEFAULT_GLASS_TRANSPARENCY).coerceIn(0f, 1f)
        classicDarkDarkness.value = sharedPreferences.getFloat(KEY_CLASSIC_DARK_DARKNESS, DEFAULT_GLASS_TINT_DARKNESS).coerceIn(0f, 1f)
        classicDarkBlur.value = sharedPreferences.getFloat(KEY_CLASSIC_DARK_BLUR, DEFAULT_GLASS_BLUR).coerceIn(0f, 32f)
        classicDarkSaturation.value = sharedPreferences.getFloat(KEY_CLASSIC_DARK_SAT, DEFAULT_GLASS_SATURATION).coerceIn(0f, 3f)

        classicLightTint.value = readTint(sharedPreferences, KEY_CLASSIC_LIGHT_TINT, GlassTint.DEFAULT)
        classicLightTransparency.value = sharedPreferences.getFloat(KEY_CLASSIC_LIGHT_TRANSP, DEFAULT_GLASS_TRANSPARENCY).coerceIn(0f, 1f)
        classicLightDarkness.value = sharedPreferences.getFloat(KEY_CLASSIC_LIGHT_DARKNESS, DEFAULT_GLASS_TINT_DARKNESS_LIGHT).coerceIn(0f, 1f)
        classicLightBlur.value = sharedPreferences.getFloat(KEY_CLASSIC_LIGHT_BLUR, DEFAULT_GLASS_BLUR).coerceIn(0f, 32f)
        classicLightSaturation.value = sharedPreferences.getFloat(KEY_CLASSIC_LIGHT_SAT, DEFAULT_GLASS_SATURATION).coerceIn(0f, 3f)

        clearDarkTint.value = readTint(sharedPreferences, KEY_CLEAR_DARK_TINT, GlassTint.NONE)
        clearDarkTransparency.value = sharedPreferences.getFloat(KEY_CLEAR_DARK_TRANSP, DEFAULT_CLEAR_GLASS_TRANSPARENCY).coerceIn(0f, 1f)
        clearDarkDarkness.value = sharedPreferences.getFloat(KEY_CLEAR_DARK_DARKNESS, DEFAULT_CLEAR_GLASS_TINT_DARKNESS).coerceIn(0f, 1f)
        clearDarkBlur.value = sharedPreferences.getFloat(KEY_CLEAR_DARK_BLUR, DEFAULT_CLEAR_GLASS_BLUR).coerceIn(0f, 32f)
        clearDarkSaturation.value = sharedPreferences.getFloat(KEY_CLEAR_DARK_SAT, DEFAULT_CLEAR_GLASS_SATURATION).coerceIn(0f, 3f)

        clearLightTint.value = readTint(sharedPreferences, KEY_CLEAR_LIGHT_TINT, GlassTint.NONE)
        clearLightTransparency.value = sharedPreferences.getFloat(KEY_CLEAR_LIGHT_TRANSP, DEFAULT_CLEAR_GLASS_TRANSPARENCY).coerceIn(0f, 1f)
        clearLightDarkness.value = sharedPreferences.getFloat(KEY_CLEAR_LIGHT_DARKNESS, DEFAULT_CLEAR_GLASS_TINT_DARKNESS_LIGHT).coerceIn(0f, 1f)
        clearLightBlur.value = sharedPreferences.getFloat(KEY_CLEAR_LIGHT_BLUR, DEFAULT_CLEAR_GLASS_BLUR).coerceIn(0f, 32f)
        clearLightSaturation.value = sharedPreferences.getFloat(KEY_CLEAR_LIGHT_SAT, DEFAULT_CLEAR_GLASS_SATURATION).coerceIn(0f, 3f)
    }

    fun options(clear: Boolean, dark: Boolean): GlassOptionSet = when {
        clear && dark -> GlassOptionSet(clearDarkTint, clearDarkTransparency, clearDarkDarkness, clearDarkBlur, clearDarkSaturation)
        clear -> GlassOptionSet(clearLightTint, clearLightTransparency, clearLightDarkness, clearLightBlur, clearLightSaturation)
        dark -> GlassOptionSet(classicDarkTint, classicDarkTransparency, classicDarkDarkness, classicDarkBlur, classicDarkSaturation)
        else -> GlassOptionSet(classicLightTint, classicLightTransparency, classicLightDarkness, classicLightBlur, classicLightSaturation)
    }

    fun setClearGlassStyle(value: Boolean) {
        clearGlassStyle.value = value
        prefs?.edit()?.putBoolean(KEY_CLEAR_STYLE, value)?.apply()
    }

    fun setTint(clear: Boolean, dark: Boolean, value: GlassTint) {
        val (flow, key) = when {
            clear && dark -> clearDarkTint to KEY_CLEAR_DARK_TINT
            clear -> clearLightTint to KEY_CLEAR_LIGHT_TINT
            dark -> classicDarkTint to KEY_CLASSIC_DARK_TINT
            else -> classicLightTint to KEY_CLASSIC_LIGHT_TINT
        }
        flow.value = value
        prefs?.edit()?.putString(key, value.name)?.apply()
    }

    fun setTransparency(clear: Boolean, dark: Boolean, value: Float) {
        val clamped = value.coerceIn(0f, 1f)
        val (flow, key) = when {
            clear && dark -> clearDarkTransparency to KEY_CLEAR_DARK_TRANSP
            clear -> clearLightTransparency to KEY_CLEAR_LIGHT_TRANSP
            dark -> classicDarkTransparency to KEY_CLASSIC_DARK_TRANSP
            else -> classicLightTransparency to KEY_CLASSIC_LIGHT_TRANSP
        }
        flow.value = clamped
        prefs?.edit()?.putFloat(key, clamped)?.apply()
    }

    fun setDarkness(clear: Boolean, dark: Boolean, value: Float) {
        val clamped = value.coerceIn(0f, 1f)
        val (flow, key) = when {
            clear && dark -> clearDarkDarkness to KEY_CLEAR_DARK_DARKNESS
            clear -> clearLightDarkness to KEY_CLEAR_LIGHT_DARKNESS
            dark -> classicDarkDarkness to KEY_CLASSIC_DARK_DARKNESS
            else -> classicLightDarkness to KEY_CLASSIC_LIGHT_DARKNESS
        }
        flow.value = clamped
        prefs?.edit()?.putFloat(key, clamped)?.apply()
    }

    fun setBlur(clear: Boolean, dark: Boolean, value: Float) {
        val clamped = value.coerceIn(0f, 32f)
        val (flow, key) = when {
            clear && dark -> clearDarkBlur to KEY_CLEAR_DARK_BLUR
            clear -> clearLightBlur to KEY_CLEAR_LIGHT_BLUR
            dark -> classicDarkBlur to KEY_CLASSIC_DARK_BLUR
            else -> classicLightBlur to KEY_CLASSIC_LIGHT_BLUR
        }
        flow.value = clamped
        prefs?.edit()?.putFloat(key, clamped)?.apply()
    }

    fun setSaturation(clear: Boolean, dark: Boolean, value: Float) {
        val clamped = value.coerceIn(0f, 3f)
        val (flow, key) = when {
            clear && dark -> clearDarkSaturation to KEY_CLEAR_DARK_SAT
            clear -> clearLightSaturation to KEY_CLEAR_LIGHT_SAT
            dark -> classicDarkSaturation to KEY_CLASSIC_DARK_SAT
            else -> classicLightSaturation to KEY_CLASSIC_LIGHT_SAT
        }
        flow.value = clamped
        prefs?.edit()?.putFloat(key, clamped)?.apply()
    }

    fun reset(clear: Boolean, dark: Boolean) {
        if (clear) {
            setTint(true, dark, GlassTint.NONE)
            setTransparency(true, dark, DEFAULT_CLEAR_GLASS_TRANSPARENCY)
            setDarkness(true, dark, if (dark) DEFAULT_CLEAR_GLASS_TINT_DARKNESS else DEFAULT_CLEAR_GLASS_TINT_DARKNESS_LIGHT)
            setBlur(true, dark, DEFAULT_CLEAR_GLASS_BLUR)
            setSaturation(true, dark, DEFAULT_CLEAR_GLASS_SATURATION)
        } else {
            setTint(false, dark, GlassTint.DEFAULT)
            setTransparency(false, dark, DEFAULT_GLASS_TRANSPARENCY)
            setDarkness(false, dark, if (dark) DEFAULT_GLASS_TINT_DARKNESS else DEFAULT_GLASS_TINT_DARKNESS_LIGHT)
            setBlur(false, dark, DEFAULT_GLASS_BLUR)
            setSaturation(false, dark, DEFAULT_GLASS_SATURATION)
        }
    }

    fun isDefault(clear: Boolean, dark: Boolean): Boolean {
        val o = options(clear, dark)
        return if (clear) {
            o.tint.value == GlassTint.NONE &&
                o.transparency.value == DEFAULT_CLEAR_GLASS_TRANSPARENCY &&
                o.darkness.value == (if (dark) DEFAULT_CLEAR_GLASS_TINT_DARKNESS else DEFAULT_CLEAR_GLASS_TINT_DARKNESS_LIGHT) &&
                o.blur.value == DEFAULT_CLEAR_GLASS_BLUR &&
                o.saturation.value == DEFAULT_CLEAR_GLASS_SATURATION
        } else {
            o.tint.value == GlassTint.DEFAULT &&
                o.transparency.value == DEFAULT_GLASS_TRANSPARENCY &&
                o.darkness.value == (if (dark) DEFAULT_GLASS_TINT_DARKNESS else DEFAULT_GLASS_TINT_DARKNESS_LIGHT) &&
                o.blur.value == DEFAULT_GLASS_BLUR &&
                o.saturation.value == DEFAULT_GLASS_SATURATION
        }
    }

    private fun readTint(prefs: SharedPreferences, key: String, fallback: GlassTint): GlassTint =
        runCatching { GlassTint.valueOf(prefs.getString(key, null) ?: fallback.name) }.getOrDefault(fallback)

    private const val KEY_CLEAR_STYLE = "glass_clear_style"
    private const val KEY_CLASSIC_DARK_TINT = "glass_classic_dark_tint"
    private const val KEY_CLASSIC_DARK_TRANSP = "glass_classic_dark_transparency"
    private const val KEY_CLASSIC_DARK_DARKNESS = "glass_classic_dark_darkness"
    private const val KEY_CLASSIC_DARK_BLUR = "glass_classic_dark_blur"
    private const val KEY_CLASSIC_DARK_SAT = "glass_classic_dark_saturation"
    private const val KEY_CLASSIC_LIGHT_TINT = "glass_classic_light_tint"
    private const val KEY_CLASSIC_LIGHT_TRANSP = "glass_classic_light_transparency"
    private const val KEY_CLASSIC_LIGHT_DARKNESS = "glass_classic_light_darkness"
    private const val KEY_CLASSIC_LIGHT_BLUR = "glass_classic_light_blur"
    private const val KEY_CLASSIC_LIGHT_SAT = "glass_classic_light_saturation"
    private const val KEY_CLEAR_DARK_TINT = "glass_clear_dark_tint"
    private const val KEY_CLEAR_DARK_TRANSP = "glass_clear_dark_transparency"
    private const val KEY_CLEAR_DARK_DARKNESS = "glass_clear_dark_darkness"
    private const val KEY_CLEAR_DARK_BLUR = "glass_clear_dark_blur"
    private const val KEY_CLEAR_DARK_SAT = "glass_clear_dark_saturation"
    private const val KEY_CLEAR_LIGHT_TINT = "glass_clear_light_tint"
    private const val KEY_CLEAR_LIGHT_TRANSP = "glass_clear_light_transparency"
    private const val KEY_CLEAR_LIGHT_DARKNESS = "glass_clear_light_darkness"
    private const val KEY_CLEAR_LIGHT_BLUR = "glass_clear_light_blur"
    private const val KEY_CLEAR_LIGHT_SAT = "glass_clear_light_saturation"
}
