package com.music.bitchord.data.settings

import android.content.SharedPreferences
import com.music.bitchord.ui.components.GlassTint
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * The glass customization store: how see-through Liquid Glass surfaces are,
 * the colour washed into them and how dark that is, how much colour they give
 * what is behind them and how far they blur it — a set of options for each
 * style, Classic and New (clear), and for each theme, dark and light. The
 * keys land in the same `bitchord_settings` file the rest of the app uses.
 */
object CustomizationSettings {
    private var prefs: SharedPreferences? = null

    /** Called from [AppSettings.init], once, with the app's own prefs file. */
    fun init(prefs: SharedPreferences) {
        this.prefs = prefs
        readAll()
    }

    // ---- The option flows --------------------------------------------------

    /** How see-through Liquid Glass surfaces are, 0 (opaque fill) to 1 (no fill at all). */
    val glassTransparency = MutableStateFlow(DEFAULT_GLASS_TRANSPARENCY)

    /** The colour washed into Liquid Glass surfaces; it ships as the theme's own black or white. */
    val glassTint = MutableStateFlow(GlassTint.themeNeutral(dark = true))

    /** How far the glass's fill is darkened towards black, 0 (not at all) to 1. */
    val glassTintDarkness = MutableStateFlow(DEFAULT_GLASS_TINT_DARKNESS)

    /** How much colour Liquid Glass gives what is behind it: 0 grey, 1 as it is, 2 doubled. */
    val glassSaturation = MutableStateFlow(DEFAULT_GLASS_SATURATION)

    /** How far Liquid Glass blurs what is behind it, in dp. */
    val glassBlur = MutableStateFlow(DEFAULT_GLASS_BLUR)

    /**
     * Draws Liquid Glass in the New (clear) style, ClearLiquidGlass.kt,
     * instead of the Classic frosted one.
     */
    val clearGlassStyle = MutableStateFlow(true)

    val clearGlassTransparency = MutableStateFlow(DEFAULT_CLEAR_GLASS_TRANSPARENCY)
    val clearGlassBlur = MutableStateFlow(DEFAULT_CLEAR_GLASS_BLUR)
    val clearGlassSaturation = MutableStateFlow(DEFAULT_CLEAR_GLASS_SATURATION)

    /** The New style's own tint; it ships black on the dark theme and white on the light one. */
    val clearGlassTint = MutableStateFlow(DEFAULT_CLEAR_GLASS_TINT)

    /**
     * The New style's tint darkness, one for each theme: a dark page takes
     * more shade than a light one before the glass reads as darkened.
     */
    val clearGlassTintDarkness = MutableStateFlow(DEFAULT_CLEAR_GLASS_TINT_DARKNESS)
    val clearGlassTintDarknessLight = MutableStateFlow(DEFAULT_CLEAR_GLASS_TINT_DARKNESS_LIGHT)

    // The light theme's own copy of every option (the ones above are the dark theme's)
    val glassTransparencyLight = MutableStateFlow(DEFAULT_GLASS_TRANSPARENCY)
    val glassTintLight = MutableStateFlow(GlassTint.themeNeutral(dark = false))
    val glassTintDarknessLight = MutableStateFlow(DEFAULT_GLASS_TINT_DARKNESS_LIGHT)
    val glassSaturationLight = MutableStateFlow(DEFAULT_GLASS_SATURATION)
    val glassBlurLight = MutableStateFlow(DEFAULT_GLASS_BLUR)
    val clearGlassTransparencyLight = MutableStateFlow(DEFAULT_CLEAR_GLASS_TRANSPARENCY)
    val clearGlassBlurLight = MutableStateFlow(DEFAULT_CLEAR_GLASS_BLUR)
    val clearGlassSaturationLight = MutableStateFlow(DEFAULT_CLEAR_GLASS_SATURATION)
    val clearGlassTintLight = MutableStateFlow(DEFAULT_CLEAR_GLASS_TINT_LIGHT)

    /** One theme's glass options for one style, Classic or New. */
    class GlassOptionSet(
        val transparency: MutableStateFlow<Float>,
        val blur: MutableStateFlow<Float>,
        val saturation: MutableStateFlow<Float>,
        val tint: MutableStateFlow<GlassTint>,
        val darkness: MutableStateFlow<Float>,
    )

    private val classicDarkGlass by lazy {
        GlassOptionSet(glassTransparency, glassBlur, glassSaturation, glassTint, glassTintDarkness)
    }
    private val classicLightGlass by lazy {
        GlassOptionSet(glassTransparencyLight, glassBlurLight, glassSaturationLight, glassTintLight, glassTintDarknessLight)
    }
    private val clearDarkGlass by lazy {
        GlassOptionSet(clearGlassTransparency, clearGlassBlur, clearGlassSaturation, clearGlassTint, clearGlassTintDarkness)
    }
    private val clearLightGlass by lazy {
        GlassOptionSet(
            clearGlassTransparencyLight,
            clearGlassBlurLight,
            clearGlassSaturationLight,
            clearGlassTintLight,
            clearGlassTintDarknessLight,
        )
    }

    /** The glass options for the New ([clear]) or Classic style, in the [dark] or the light theme. */
    fun glassOptions(clear: Boolean, dark: Boolean): GlassOptionSet = when {
        clear && dark -> clearDarkGlass
        clear -> clearLightGlass
        dark -> classicDarkGlass
        else -> classicLightGlass
    }

    // ---- Reading -----------------------------------------------------------

    private fun readAll() {
        val p = prefs ?: return
        // The glass's defaults were redrawn (90% see-through, 4dp→10dp frost,
        // 90% saturation, black shaded 30% on dark, white unshaded on light).
        // The light theme's set was written out on first launch whether or not
        // it was ever touched, so what is saved cannot be told from a choice:
        // every install starts once from the new defaults.
        if (p.getInt(KEY_GLASS_DEFAULTS, 0) < GLASS_DEFAULTS_VERSION) {
            val edit = p.edit()
            for (key in GLASS_OPTION_KEYS) edit.remove(key).remove(key + LIGHT)
            edit.remove(KEY_CLEAR_GLASS_TINT_DARKNESS_LIGHT)
                .putInt(KEY_GLASS_DEFAULTS, GLASS_DEFAULTS_VERSION)
                .apply()
            // The removals are read back below: apply() updates the in-memory
            // map at once, the disk write follows.
        }
        glassTransparency.value = p.getFloat(KEY_GLASS_TRANSPARENCY, DEFAULT_GLASS_TRANSPARENCY).coerceIn(0f, 1f)
        glassTint.value = GlassTint.fromSaved(p.getString(KEY_GLASS_TINT, null), dark = true)
            ?: GlassTint.themeNeutral(dark = true)
        glassTintDarkness.value = p.getFloat(KEY_GLASS_TINT_DARKNESS, DEFAULT_GLASS_TINT_DARKNESS).coerceIn(0f, 1f)
        glassBlur.value = p.getFloat(KEY_GLASS_BLUR, DEFAULT_GLASS_BLUR).coerceIn(0f, MAX_GLASS_BLUR)
        glassSaturation.value = p.getFloat(KEY_GLASS_SATURATION, DEFAULT_GLASS_SATURATION).coerceIn(0f, MAX_GLASS_SATURATION)
        clearGlassStyle.value = p.getBoolean(KEY_CLEAR_GLASS_STYLE, true)
        clearGlassTransparency.value =
            p.getFloat(KEY_CLEAR_GLASS_TRANSPARENCY, DEFAULT_CLEAR_GLASS_TRANSPARENCY).coerceIn(0f, 1f)
        clearGlassBlur.value = p.getFloat(KEY_CLEAR_GLASS_BLUR, DEFAULT_CLEAR_GLASS_BLUR).coerceIn(0f, MAX_GLASS_BLUR)
        clearGlassSaturation.value =
            p.getFloat(KEY_CLEAR_GLASS_SATURATION, DEFAULT_CLEAR_GLASS_SATURATION).coerceIn(0f, MAX_GLASS_SATURATION)
        clearGlassTint.value = GlassTint.fromSaved(p.getString(KEY_CLEAR_GLASS_TINT, null), dark = true)
            ?: DEFAULT_CLEAR_GLASS_TINT
        clearGlassTintDarkness.value =
            p.getFloat(KEY_CLEAR_GLASS_TINT_DARKNESS, DEFAULT_CLEAR_GLASS_TINT_DARKNESS).coerceIn(0f, 1f)
        clearGlassTintDarknessLight.value =
            p.getFloat(KEY_CLEAR_GLASS_TINT_DARKNESS_LIGHT, DEFAULT_CLEAR_GLASS_TINT_DARKNESS_LIGHT).coerceIn(0f, 1f)
        // The light theme's set: what the dark theme has, until it is given its own.
        glassTransparencyLight.value =
            p.getFloat(KEY_GLASS_TRANSPARENCY + LIGHT, glassTransparency.value).coerceIn(0f, 1f)
        glassTintLight.value = GlassTint.fromSaved(p.getString(KEY_GLASS_TINT + LIGHT, null), dark = false)
            ?: GlassTint.themeNeutral(dark = false)
        glassTintDarknessLight.value =
            p.getFloat(KEY_GLASS_TINT_DARKNESS + LIGHT, DEFAULT_GLASS_TINT_DARKNESS_LIGHT).coerceIn(0f, 1f)
        glassBlurLight.value = p.getFloat(KEY_GLASS_BLUR + LIGHT, glassBlur.value).coerceIn(0f, MAX_GLASS_BLUR)
        glassSaturationLight.value =
            p.getFloat(KEY_GLASS_SATURATION + LIGHT, glassSaturation.value).coerceIn(0f, MAX_GLASS_SATURATION)
        clearGlassTransparencyLight.value =
            p.getFloat(KEY_CLEAR_GLASS_TRANSPARENCY + LIGHT, clearGlassTransparency.value).coerceIn(0f, 1f)
        clearGlassBlurLight.value =
            p.getFloat(KEY_CLEAR_GLASS_BLUR + LIGHT, clearGlassBlur.value).coerceIn(0f, MAX_GLASS_BLUR)
        clearGlassSaturationLight.value =
            p.getFloat(KEY_CLEAR_GLASS_SATURATION + LIGHT, clearGlassSaturation.value).coerceIn(0f, MAX_GLASS_SATURATION)
        clearGlassTintLight.value = GlassTint.fromSaved(p.getString(KEY_CLEAR_GLASS_TINT + LIGHT, null), dark = false)
            ?: DEFAULT_CLEAR_GLASS_TINT_LIGHT
        // Written out the first time, so a later change to the dark theme's
        // options does not move the light theme's on the next launch.
        if (!p.contains(KEY_GLASS_TRANSPARENCY + LIGHT)) {
            p.edit()
                .putFloat(KEY_GLASS_TRANSPARENCY + LIGHT, glassTransparencyLight.value)
                .putString(KEY_GLASS_TINT + LIGHT, glassTintLight.value.name)
                .putFloat(KEY_GLASS_TINT_DARKNESS + LIGHT, glassTintDarknessLight.value)
                .putFloat(KEY_GLASS_BLUR + LIGHT, glassBlurLight.value)
                .putFloat(KEY_GLASS_SATURATION + LIGHT, glassSaturationLight.value)
                .putFloat(KEY_CLEAR_GLASS_TRANSPARENCY + LIGHT, clearGlassTransparencyLight.value)
                .putFloat(KEY_CLEAR_GLASS_BLUR + LIGHT, clearGlassBlurLight.value)
                .putFloat(KEY_CLEAR_GLASS_SATURATION + LIGHT, clearGlassSaturationLight.value)
                .putString(KEY_CLEAR_GLASS_TINT + LIGHT, clearGlassTintLight.value.name)
                .apply()
        }
    }

    // ---- Writing -----------------------------------------------------------

    /*
     * Each glass setter writes the dark theme's option, or the light theme's
     * when [dark] is false. The light theme's keys are the dark one's plus
     * [LIGHT], and are always written out, a reset included: left out, a
     * light option reads back as whatever the dark theme's is.
     */

    fun setGlassTransparency(value: Float, dark: Boolean = true) =
        putGlass(glassOptions(clear = false, dark).transparency, KEY_GLASS_TRANSPARENCY, dark, value.coerceIn(0f, 1f))

    fun setGlassTint(value: GlassTint, dark: Boolean = true) =
        putGlassTint(glassOptions(clear = false, dark).tint, KEY_GLASS_TINT, dark, value)

    fun setGlassTintDarkness(value: Float, dark: Boolean = true) =
        putGlass(glassOptions(clear = false, dark).darkness, KEY_GLASS_TINT_DARKNESS, dark, value.coerceIn(0f, 1f))

    fun setGlassBlur(value: Float, dark: Boolean = true) =
        putGlass(glassOptions(clear = false, dark).blur, KEY_GLASS_BLUR, dark, value.coerceIn(0f, MAX_GLASS_BLUR))

    fun setGlassSaturation(value: Float, dark: Boolean = true) = putGlass(
        glassOptions(clear = false, dark).saturation,
        KEY_GLASS_SATURATION,
        dark,
        value.coerceIn(0f, MAX_GLASS_SATURATION),
    )

    fun setClearGlassStyle(value: Boolean) {
        clearGlassStyle.value = value
        prefs?.edit()?.putBoolean(KEY_CLEAR_GLASS_STYLE, value)?.apply()
    }

    fun setClearGlassTransparency(value: Float, dark: Boolean = true) = putGlass(
        glassOptions(clear = true, dark).transparency,
        KEY_CLEAR_GLASS_TRANSPARENCY,
        dark,
        value.coerceIn(0f, 1f),
    )

    fun setClearGlassBlur(value: Float, dark: Boolean = true) =
        putGlass(glassOptions(clear = true, dark).blur, KEY_CLEAR_GLASS_BLUR, dark, value.coerceIn(0f, MAX_GLASS_BLUR))

    fun setClearGlassSaturation(value: Float, dark: Boolean = true) = putGlass(
        glassOptions(clear = true, dark).saturation,
        KEY_CLEAR_GLASS_SATURATION,
        dark,
        value.coerceIn(0f, MAX_GLASS_SATURATION),
    )

    fun setClearGlassTint(value: GlassTint, dark: Boolean = true) =
        putGlassTint(glassOptions(clear = true, dark).tint, KEY_CLEAR_GLASS_TINT, dark, value)

    /** Sets the New style's tint darkness for the dark theme, or the light one's when [dark] is false. */
    fun setClearGlassTintDarkness(value: Float, dark: Boolean = true) {
        val clamped = value.coerceIn(0f, 1f)
        if (dark) {
            clearGlassTintDarkness.value = clamped
            prefs?.edit()?.putFloat(KEY_CLEAR_GLASS_TINT_DARKNESS, clamped)?.apply()
        } else {
            clearGlassTintDarknessLight.value = clamped
            prefs?.edit()?.putFloat(KEY_CLEAR_GLASS_TINT_DARKNESS_LIGHT, clamped)?.apply()
        }
    }

    private fun putGlass(flow: MutableStateFlow<Float>, key: String, dark: Boolean, value: Float) {
        flow.value = value
        prefs?.edit()?.putFloat(if (dark) key else key + LIGHT, value)?.apply()
    }

    private fun putGlassTint(flow: MutableStateFlow<GlassTint>, key: String, dark: Boolean, value: GlassTint) {
        flow.value = value
        prefs?.edit()?.putString(if (dark) key else key + LIGHT, value.name)?.apply()
    }

    /**
     * Puts the New style's transparency, tint, darkness, saturation and blur
     * back to how it ships, for the [dark] theme or the light one.
     */
    fun resetClearGlassOptions(dark: Boolean = true) {
        setClearGlassTransparency(DEFAULT_CLEAR_GLASS_TRANSPARENCY, dark)
        setClearGlassBlur(DEFAULT_CLEAR_GLASS_BLUR, dark)
        setClearGlassSaturation(DEFAULT_CLEAR_GLASS_SATURATION, dark)
        setClearGlassTint(if (dark) DEFAULT_CLEAR_GLASS_TINT else DEFAULT_CLEAR_GLASS_TINT_LIGHT, dark)
        setClearGlassTintDarkness(
            if (dark) DEFAULT_CLEAR_GLASS_TINT_DARKNESS else DEFAULT_CLEAR_GLASS_TINT_DARKNESS_LIGHT,
            dark,
        )
    }

    /**
     * Puts Classic's transparency, tint, its darkness, saturation and blur
     * back to how the glass ships, for the [dark] theme or the light one.
     */
    fun resetGlassOptions(dark: Boolean = true) {
        setGlassTransparency(DEFAULT_GLASS_TRANSPARENCY, dark)
        setGlassTint(GlassTint.themeNeutral(dark), dark)
        setGlassTintDarkness(if (dark) DEFAULT_GLASS_TINT_DARKNESS else DEFAULT_GLASS_TINT_DARKNESS_LIGHT, dark)
        setGlassSaturation(DEFAULT_GLASS_SATURATION, dark)
        setGlassBlur(DEFAULT_GLASS_BLUR, dark)
    }

    // ---- Defaults, references, keys ----------------------------------------

    /**
     * The glass as it ships, in both styles: 90% see-through, a 10dp frost,
     * the colour behind it taken down a touch (90%), and the theme's own
     * tint, black shaded 30% on the dark theme and white, unshaded, on the
     * light one.
     */
    const val DEFAULT_GLASS_TRANSPARENCY = 0.9f
    const val DEFAULT_GLASS_BLUR = 10f
    const val MAX_GLASS_BLUR = 32f
    const val DEFAULT_GLASS_SATURATION = 0.9f
    const val MAX_GLASS_SATURATION = 2f
    const val DEFAULT_GLASS_TINT_DARKNESS = 0.3f
    const val DEFAULT_GLASS_TINT_DARKNESS_LIGHT = 0f

    const val DEFAULT_CLEAR_GLASS_TRANSPARENCY = DEFAULT_GLASS_TRANSPARENCY
    const val DEFAULT_CLEAR_GLASS_BLUR = DEFAULT_GLASS_BLUR
    const val DEFAULT_CLEAR_GLASS_SATURATION = DEFAULT_GLASS_SATURATION
    val DEFAULT_CLEAR_GLASS_TINT: GlassTint get() = GlassTint.BLACK
    val DEFAULT_CLEAR_GLASS_TINT_LIGHT: GlassTint get() = GlassTint.WHITE
    const val DEFAULT_CLEAR_GLASS_TINT_DARKNESS = DEFAULT_GLASS_TINT_DARKNESS
    const val DEFAULT_CLEAR_GLASS_TINT_DARKNESS_LIGHT = DEFAULT_GLASS_TINT_DARKNESS_LIGHT

    /**
     * What the fills are measured against, which is where each style used to
     * ship: Classic's fill, tint and shade are at full strength at 60%
     * transparency and its tint as picked at 150% saturation; the New
     * style's at 80% and 110%. Kept apart from the defaults so that moving a
     * default does not change what a given slider position looks like.
     */
    const val GLASS_REFERENCE_TRANSPARENCY = 0.6f
    const val GLASS_REFERENCE_SATURATION = 1.5f
    const val CLEAR_GLASS_REFERENCE_TRANSPARENCY = 0.8f
    const val CLEAR_GLASS_REFERENCE_SATURATION = 1.1f

    /** What a glass option's key ends in for the light theme's copy of it. */
    private const val LIGHT = "_light"
    private const val KEY_GLASS_TRANSPARENCY = "custom_glass_transparency"
    private const val KEY_GLASS_TINT = "custom_glass_tint"
    private const val KEY_GLASS_BLUR = "custom_glass_blur"
    private const val KEY_GLASS_TINT_DARKNESS = "custom_glass_tint_darkness"
    private const val KEY_GLASS_SATURATION = "custom_glass_saturation"
    private const val KEY_CLEAR_GLASS_STYLE = "custom_clear_glass_style"
    private const val KEY_CLEAR_GLASS_TRANSPARENCY = "custom_clear_glass_transparency"
    private const val KEY_CLEAR_GLASS_BLUR = "custom_clear_glass_blur"
    private const val KEY_CLEAR_GLASS_SATURATION = "custom_clear_glass_saturation"
    private const val KEY_CLEAR_GLASS_TINT_DARKNESS = "custom_clear_glass_tint_darkness"
    private const val KEY_CLEAR_GLASS_TINT_DARKNESS_LIGHT = "custom_clear_glass_tint_darkness_light"
    private const val KEY_CLEAR_GLASS_TINT = "custom_clear_glass_tint"
    private const val KEY_GLASS_DEFAULTS = "custom_glass_defaults_version"
    private const val GLASS_DEFAULTS_VERSION = 2

    /** Every glass option's key, for the dark theme; the light theme's are these plus [LIGHT]. */
    private val GLASS_OPTION_KEYS = listOf(
        KEY_GLASS_TRANSPARENCY,
        KEY_GLASS_TINT,
        KEY_GLASS_BLUR,
        KEY_GLASS_TINT_DARKNESS,
        KEY_GLASS_SATURATION,
        KEY_CLEAR_GLASS_TRANSPARENCY,
        KEY_CLEAR_GLASS_BLUR,
        KEY_CLEAR_GLASS_SATURATION,
        KEY_CLEAR_GLASS_TINT_DARKNESS,
        KEY_CLEAR_GLASS_TINT,
    )
}
