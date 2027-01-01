package com.music.bitchord.data.settings

import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * The Now Playing layout feature's own store: which of the five skins the
 * full player draws — Default, Vinyl, Poster, Tape Deck, Speaker — and each
 * skin's own customization and volume-bar choice. Kept apart from
 * [AppSettings] so the player's skins can read one small, well-named object
 * instead of reaching across the app's whole settings, and so the keys land
 * in the same `bitchord_settings` file the rest of the app uses.
 */
object NowPlayingLayoutSettings {
    private var prefs: SharedPreferences? = null

    /** Called from [AppSettings.init], once, with the app's own prefs file. */
    fun init(prefs: SharedPreferences) {
        this.prefs = prefs
        readAll()
    }

    /** The skin the full player draws. */
    val layout = MutableStateFlow(NowPlayingLayout.DEFAULT)

    /** The Poster screen's word style for its lyrics. */
    val lyricsStyle = MutableStateFlow(LyricsStyle.MOTION)

    /** Vinyl: colour mode, finish, and the custom colours those two can name. */
    val vinylAppearance = MutableStateFlow(VinylAppearance())

    /** Tape Deck: reel finish and colouring, tape colour, and the cover's cut. */
    val tapeDeckAppearance = MutableStateFlow(TapeDeckAppearance())

    /** Speaker: cone finish, colouring, and whether it pumps with the bass. */
    val speakerAppearance = MutableStateFlow(SpeakerAppearance())

    /** Poster: live audio bars along the curved rim. */
    val posterVisualizer = MutableStateFlow(false)

    /** Poster: expressive animated lyrics in place of the plain preview strip. */
    val posterInteractiveLyrics = MutableStateFlow(true)

    /** Poster: animated artwork and Spotify Canvas inside the cover. */
    val posterAnimatedArtwork = MutableStateFlow(true)

    /** Vinyl: the whole disc in landscape instead of the cropped portrait style. */
    val vinylLandscapeFullDisc = MutableStateFlow(false)

    /** Tape Deck: both reels whole in landscape instead of cropped by the edges. */
    val tapeDeckWholeReels = MutableStateFlow(true)

    /** Tape Deck: whole reels level with each other instead of staggered. */
    val tapeDeckReelsLevel = MutableStateFlow(false)

    /** The Default layout's volume bar is [AppSettings]' own; each skin keeps its own. */
    val hideVinylVolumeBar = MutableStateFlow(false)
    val hidePosterVolumeBar = MutableStateFlow(false)
    val hideTapeDeckVolumeBar = MutableStateFlow(false)
    val hideSpeakerVolumeBar = MutableStateFlow(false)

    fun setNowPlayingLayout(value: NowPlayingLayout) {
        if (layout.value == value) return
        layout.value = value
        prefs?.edit()?.putString(KEY_NOW_PLAYING_LAYOUT, value.name)?.apply()
    }

    fun setLyricsStyle(value: LyricsStyle) {
        lyricsStyle.value = value
        prefs?.edit()?.putString(KEY_LYRICS_STYLE, value.name)?.apply()
    }

    fun setHideVinylVolumeBar(enabled: Boolean) = putFlag(KEY_HIDE_VINYL_VOLUME_BAR, hideVinylVolumeBar, enabled)
    fun setHidePosterVolumeBar(enabled: Boolean) = putFlag(KEY_HIDE_POSTER_VOLUME_BAR, hidePosterVolumeBar, enabled)
    fun setHideTapeDeckVolumeBar(enabled: Boolean) = putFlag(KEY_HIDE_TAPE_DECK_VOLUME_BAR, hideTapeDeckVolumeBar, enabled)
    fun setHideSpeakerVolumeBar(enabled: Boolean) = putFlag(KEY_HIDE_SPEAKER_VOLUME_BAR, hideSpeakerVolumeBar, enabled)

    fun setPosterVisualizer(enabled: Boolean) = putFlag(KEY_POSTER_VISUALIZER, posterVisualizer, enabled)
    fun setPosterInteractiveLyrics(enabled: Boolean) = putFlag(KEY_POSTER_INTERACTIVE_LYRICS, posterInteractiveLyrics, enabled)
    fun setPosterAnimatedArtwork(enabled: Boolean) = putFlag(KEY_POSTER_ANIMATED_ARTWORK, posterAnimatedArtwork, enabled)
    fun setVinylLandscapeFullDisc(enabled: Boolean) = putFlag(KEY_VINYL_LANDSCAPE_FULL_DISC, vinylLandscapeFullDisc, enabled)
    fun setTapeDeckWholeReels(enabled: Boolean) = putFlag(KEY_TAPE_DECK_WHOLE_REELS, tapeDeckWholeReels, enabled)
    fun setTapeDeckReelsLevel(enabled: Boolean) = putFlag(KEY_TAPE_DECK_REELS_LEVEL, tapeDeckReelsLevel, enabled)

    fun setVinylAppearance(value: VinylAppearance) {
        vinylAppearance.value = value
        prefs?.edit()?.apply {
            putString(VINYL_COLOR_MODE, value.colorMode.name)
            putString(VINYL_FINISH, value.finish.name)
            putInt(VINYL_CUSTOM_COLOR, value.customColor)
            val secondary = value.secondaryColor
            if (secondary != null) putInt(VINYL_SECONDARY_COLOR, secondary) else remove(VINYL_SECONDARY_COLOR)
            apply()
        }
    }

    fun setTapeDeckAppearance(value: TapeDeckAppearance) {
        tapeDeckAppearance.value = value
        prefs?.edit()?.apply {
            putString(TAPE_DECK_REEL_FINISH, value.finish.name)
            putString(TAPE_DECK_COLOR_MODE, value.colorMode.name)
            putInt(TAPE_DECK_CUSTOM_COLOR, value.customColor)
            putString(TAPE_DECK_TAPE_COLOR, value.tape.name)
            putString(TAPE_DECK_ALBUM_COVER, value.cover.name)
            apply()
        }
    }

    fun setSpeakerAppearance(value: SpeakerAppearance) {
        speakerAppearance.value = value
        prefs?.edit()?.apply {
            putString(SPEAKER_CONE_FINISH, value.finish.name)
            putString(SPEAKER_COLOR_MODE, value.colorMode.name)
            putInt(SPEAKER_CUSTOM_COLOR, value.customColor)
            putBoolean(SPEAKER_FULL, value.fullSpeaker)
            putBoolean(SPEAKER_MOVE_WITH_MUSIC, value.moveWithMusic)
            apply()
        }
    }

    private fun putFlag(key: String, flow: MutableStateFlow<Boolean>, value: Boolean) {
        flow.value = value
        prefs?.edit()?.putBoolean(key, value)?.apply()
    }

    private fun readAll() {
        val p = prefs ?: return
        layout.value = NowPlayingLayout.entries.firstOrNull { it.name == p.getString(KEY_NOW_PLAYING_LAYOUT, null) }
            ?: NowPlayingLayout.DEFAULT
        lyricsStyle.value = LyricsStyle.entries.firstOrNull { it.name == p.getString(KEY_LYRICS_STYLE, null) }
            ?: LyricsStyle.MOTION
        val defaultVinyl = VinylAppearance()
        vinylAppearance.value = VinylAppearance(
            colorMode = VinylColorMode.entries.firstOrNull { it.name == p.getString(VINYL_COLOR_MODE, null) }
                ?: defaultVinyl.colorMode,
            finish = VinylFinish.entries.firstOrNull { it.name == p.getString(VINYL_FINISH, null) }
                ?: defaultVinyl.finish,
            customColor = p.getInt(VINYL_CUSTOM_COLOR, defaultVinyl.customColor),
            secondaryColor = if (p.contains(VINYL_SECONDARY_COLOR)) p.getInt(VINYL_SECONDARY_COLOR, 0) else null,
        )
        val defaultTapeDeck = TapeDeckAppearance()
        tapeDeckAppearance.value = TapeDeckAppearance(
            finish = ReelFinish.entries.firstOrNull { it.name == p.getString(TAPE_DECK_REEL_FINISH, null) }
                ?: defaultTapeDeck.finish,
            colorMode = ReelColorMode.entries.firstOrNull { it.name == p.getString(TAPE_DECK_COLOR_MODE, null) }
                ?: defaultTapeDeck.colorMode,
            customColor = p.getInt(TAPE_DECK_CUSTOM_COLOR, defaultTapeDeck.customColor),
            tape = TapeColor.entries.firstOrNull { it.name == p.getString(TAPE_DECK_TAPE_COLOR, null) }
                ?: defaultTapeDeck.tape,
            cover = ReelCover.entries.firstOrNull { it.name == p.getString(TAPE_DECK_ALBUM_COVER, null) }
                ?: defaultTapeDeck.cover,
        )
        val defaultSpeaker = SpeakerAppearance()
        speakerAppearance.value = SpeakerAppearance(
            finish = SpeakerConeFinish.entries.firstOrNull { it.name == p.getString(SPEAKER_CONE_FINISH, null) }
                ?: defaultSpeaker.finish,
            colorMode = SpeakerColorMode.entries.firstOrNull { it.name == p.getString(SPEAKER_COLOR_MODE, null) }
                ?: defaultSpeaker.colorMode,
            customColor = p.getInt(SPEAKER_CUSTOM_COLOR, defaultSpeaker.customColor),
            fullSpeaker = p.getBoolean(SPEAKER_FULL, defaultSpeaker.fullSpeaker),
            moveWithMusic = p.getBoolean(SPEAKER_MOVE_WITH_MUSIC, defaultSpeaker.moveWithMusic),
        )
        posterVisualizer.value = p.getBoolean(KEY_POSTER_VISUALIZER, false)
        posterInteractiveLyrics.value = p.getBoolean(KEY_POSTER_INTERACTIVE_LYRICS, true)
        posterAnimatedArtwork.value = p.getBoolean(KEY_POSTER_ANIMATED_ARTWORK, true)
        vinylLandscapeFullDisc.value = p.getBoolean(KEY_VINYL_LANDSCAPE_FULL_DISC, false)
        tapeDeckWholeReels.value = p.getBoolean(KEY_TAPE_DECK_WHOLE_REELS, true)
        tapeDeckReelsLevel.value = p.getBoolean(KEY_TAPE_DECK_REELS_LEVEL, false)
        hideVinylVolumeBar.value = p.getBoolean(KEY_HIDE_VINYL_VOLUME_BAR, false)
        hidePosterVolumeBar.value = p.getBoolean(KEY_HIDE_POSTER_VOLUME_BAR, false)
        hideTapeDeckVolumeBar.value = p.getBoolean(KEY_HIDE_TAPE_DECK_VOLUME_BAR, false)
        hideSpeakerVolumeBar.value = p.getBoolean(KEY_HIDE_SPEAKER_VOLUME_BAR, false)
    }

    private const val KEY_NOW_PLAYING_LAYOUT = "now_playing_layout"
    private const val KEY_LYRICS_STYLE = "lyrics_style"
    private const val KEY_HIDE_VINYL_VOLUME_BAR = "hide_vinyl_volume_bar"
    private const val KEY_HIDE_POSTER_VOLUME_BAR = "hide_poster_volume_bar"
    private const val KEY_HIDE_TAPE_DECK_VOLUME_BAR = "hide_tape_deck_volume_bar"
    private const val KEY_HIDE_SPEAKER_VOLUME_BAR = "hide_speaker_volume_bar"
    private const val KEY_POSTER_VISUALIZER = "poster_visualizer"
    private const val KEY_POSTER_INTERACTIVE_LYRICS = "poster_interactive_lyrics"
    private const val KEY_POSTER_ANIMATED_ARTWORK = "poster_animated_artwork"
    private const val KEY_VINYL_LANDSCAPE_FULL_DISC = "vinyl_landscape_full_disc"
    private const val KEY_TAPE_DECK_WHOLE_REELS = "tape_deck_whole_reels"
    private const val KEY_TAPE_DECK_REELS_LEVEL = "tape_deck_reels_level"
    private const val VINYL_COLOR_MODE = "vinyl_color_mode"
    private const val VINYL_FINISH = "vinyl_finish"
    private const val VINYL_CUSTOM_COLOR = "vinyl_custom_color"
    private const val VINYL_SECONDARY_COLOR = "vinyl_secondary_color"
    private const val TAPE_DECK_REEL_FINISH = "tape_deck_reel_finish"
    private const val TAPE_DECK_COLOR_MODE = "tape_deck_color_mode"
    private const val TAPE_DECK_CUSTOM_COLOR = "tape_deck_custom_color"
    private const val TAPE_DECK_TAPE_COLOR = "tape_deck_tape_color"
    private const val TAPE_DECK_ALBUM_COVER = "tape_deck_album_cover"
    private const val SPEAKER_CONE_FINISH = "speaker_cone_finish"
    private const val SPEAKER_COLOR_MODE = "speaker_color_mode"
    private const val SPEAKER_CUSTOM_COLOR = "speaker_custom_color"
    private const val SPEAKER_FULL = "speaker_full"
    private const val SPEAKER_MOVE_WITH_MUSIC = "speaker_move_with_music"
}
