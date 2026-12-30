/*
 * Now Playing layout & skin appearance persistence ported from ReChord by @dabestakoh
 * (https://github.com/dabestakoh/ReChord, GPL-3.0).
 */
package com.music.bitchord.data.settings

import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Holds the active [NowPlayingLayout] skin (`Default`, `Vinyl`, `Poster`, `Tape Deck`, `Speaker`)
 * and per-skin customization preferences, backed by BitChord's existing [SharedPreferences].
 */
object NowPlayingLayoutSettings {
    private var prefs: SharedPreferences? = null

    val layout = MutableStateFlow(NowPlayingLayout.DEFAULT)
    val vinylAppearance = MutableStateFlow(VinylAppearance())
    val tapeDeckAppearance = MutableStateFlow(TapeDeckAppearance())
    val speakerAppearance = MutableStateFlow(SpeakerAppearance())
    val posterAnimatedArtwork = MutableStateFlow(true)
    val posterExpressiveLyrics = MutableStateFlow(true)

    fun init(sharedPreferences: SharedPreferences) {
        prefs = sharedPreferences
        layout.value = runCatching {
            NowPlayingLayout.valueOf(sharedPreferences.getString(KEY_LAYOUT, null) ?: NowPlayingLayout.DEFAULT.name)
        }.getOrDefault(NowPlayingLayout.DEFAULT)

        vinylAppearance.value = VinylAppearance(
            colorMode = runCatching {
                VinylColorMode.valueOf(sharedPreferences.getString(KEY_VINYL_COLOR_MODE, null) ?: VinylColorMode.BLACK.name)
            }.getOrDefault(VinylColorMode.BLACK),
            finish = runCatching {
                VinylFinish.valueOf(sharedPreferences.getString(KEY_VINYL_FINISH, null) ?: VinylFinish.PLAIN.name)
            }.getOrDefault(VinylFinish.PLAIN),
            customColor = sharedPreferences.getInt(KEY_VINYL_CUSTOM_COLOR, 0xFF275C79.toInt()),
            secondaryColor = if (sharedPreferences.contains(KEY_VINYL_SECONDARY_COLOR)) {
                sharedPreferences.getInt(KEY_VINYL_SECONDARY_COLOR, 0xFF275C79.toInt())
            } else null,
        )

        tapeDeckAppearance.value = TapeDeckAppearance(
            finish = runCatching {
                ReelFinish.valueOf(sharedPreferences.getString(KEY_TAPE_FINISH, null) ?: ReelFinish.ALUMINUM.name)
            }.getOrDefault(ReelFinish.ALUMINUM),
            colorMode = runCatching {
                ReelColorMode.valueOf(sharedPreferences.getString(KEY_TAPE_COLOR_MODE, null) ?: ReelColorMode.NATURAL.name)
            }.getOrDefault(ReelColorMode.NATURAL),
            customColor = sharedPreferences.getInt(KEY_TAPE_CUSTOM_COLOR, 0xFF33668D.toInt()),
            tape = runCatching {
                TapeColor.valueOf(sharedPreferences.getString(KEY_TAPE_COLOR, null) ?: TapeColor.BROWN.name)
            }.getOrDefault(TapeColor.BROWN),
            cover = runCatching {
                ReelCover.valueOf(sharedPreferences.getString(KEY_TAPE_COVER, null) ?: ReelCover.CENTER.name)
            }.getOrDefault(ReelCover.CENTER),
        )

        speakerAppearance.value = SpeakerAppearance(
            finish = runCatching {
                SpeakerConeFinish.valueOf(sharedPreferences.getString(KEY_SPEAKER_FINISH, null) ?: SpeakerConeFinish.PAPER.name)
            }.getOrDefault(SpeakerConeFinish.PAPER),
            colorMode = runCatching {
                SpeakerColorMode.valueOf(sharedPreferences.getString(KEY_SPEAKER_COLOR_MODE, null) ?: SpeakerColorMode.GRAPHITE.name)
            }.getOrDefault(SpeakerColorMode.GRAPHITE),
            customColor = sharedPreferences.getInt(KEY_SPEAKER_CUSTOM_COLOR, 0xFF4B4E6D.toInt()),
            fullSpeaker = sharedPreferences.getBoolean(KEY_SPEAKER_FULL, false),
            moveWithMusic = sharedPreferences.getBoolean(KEY_SPEAKER_MOVE, true),
        )

        posterAnimatedArtwork.value = sharedPreferences.getBoolean(KEY_POSTER_ANIMATED_ART, true)
        posterExpressiveLyrics.value = sharedPreferences.getBoolean(KEY_POSTER_EXPRESSIVE_LYRICS, true)
    }

    fun setLayout(value: NowPlayingLayout) {
        if (layout.value == value) return
        layout.value = value
        prefs?.edit()?.putString(KEY_LAYOUT, value.name)?.apply()
    }

    fun setVinylAppearance(value: VinylAppearance) {
        vinylAppearance.value = value
        prefs?.edit()?.apply {
            putString(KEY_VINYL_COLOR_MODE, value.colorMode.name)
            putString(KEY_VINYL_FINISH, value.finish.name)
            putInt(KEY_VINYL_CUSTOM_COLOR, value.customColor)
            val secondary = value.secondaryColor
            if (secondary != null) {
                putInt(KEY_VINYL_SECONDARY_COLOR, secondary)
            } else {
                remove(KEY_VINYL_SECONDARY_COLOR)
            }
            apply()
        }
    }

    fun setTapeDeckAppearance(value: TapeDeckAppearance) {
        tapeDeckAppearance.value = value
        prefs?.edit()
            ?.putString(KEY_TAPE_FINISH, value.finish.name)
            ?.putString(KEY_TAPE_COLOR_MODE, value.colorMode.name)
            ?.putInt(KEY_TAPE_CUSTOM_COLOR, value.customColor)
            ?.putString(KEY_TAPE_COLOR, value.tape.name)
            ?.putString(KEY_TAPE_COVER, value.cover.name)
            ?.apply()
    }

    fun setSpeakerAppearance(value: SpeakerAppearance) {
        speakerAppearance.value = value
        prefs?.edit()
            ?.putString(KEY_SPEAKER_FINISH, value.finish.name)
            ?.putString(KEY_SPEAKER_COLOR_MODE, value.colorMode.name)
            ?.putInt(KEY_SPEAKER_CUSTOM_COLOR, value.customColor)
            ?.putBoolean(KEY_SPEAKER_FULL, value.fullSpeaker)
            ?.putBoolean(KEY_SPEAKER_MOVE, value.moveWithMusic)
            ?.apply()
    }

    fun setPosterAnimatedArtwork(value: Boolean) {
        posterAnimatedArtwork.value = value
        prefs?.edit()?.putBoolean(KEY_POSTER_ANIMATED_ART, value)?.apply()
    }

    fun setPosterExpressiveLyrics(value: Boolean) {
        posterExpressiveLyrics.value = value
        prefs?.edit()?.putBoolean(KEY_POSTER_EXPRESSIVE_LYRICS, value)?.apply()
    }

    private const val KEY_LAYOUT = "now_playing_layout"
    private const val KEY_VINYL_COLOR_MODE = "vinyl_color_mode"
    private const val KEY_VINYL_FINISH = "vinyl_finish"
    private const val KEY_VINYL_CUSTOM_COLOR = "vinyl_custom_color"
    private const val KEY_VINYL_SECONDARY_COLOR = "vinyl_secondary_color"
    private const val KEY_TAPE_FINISH = "tape_reel_finish"
    private const val KEY_TAPE_COLOR_MODE = "tape_reel_color_mode"
    private const val KEY_TAPE_CUSTOM_COLOR = "tape_reel_custom_color"
    private const val KEY_TAPE_COLOR = "tape_color"
    private const val KEY_TAPE_COVER = "tape_reel_cover"
    private const val KEY_SPEAKER_FINISH = "speaker_cone_finish"
    private const val KEY_SPEAKER_COLOR_MODE = "speaker_color_mode"
    private const val KEY_SPEAKER_CUSTOM_COLOR = "speaker_custom_color"
    private const val KEY_SPEAKER_FULL = "speaker_full"
    private const val KEY_SPEAKER_MOVE = "speaker_move_with_music"
    private const val KEY_POSTER_ANIMATED_ART = "poster_animated_artwork"
    private const val KEY_POSTER_EXPRESSIVE_LYRICS = "poster_expressive_lyrics"
}
