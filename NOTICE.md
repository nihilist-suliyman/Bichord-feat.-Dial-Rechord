# Third-Party Notices & Attributions

This build is based on **BitChord** (`https://github.com/TeamBitChord/BitChord`, GPL-3.0) with selective feature ports and optimizations from the following open-source projects:

## ReChord (GPL-3.0)
- Repository: https://github.com/dabestakoh/ReChord
- Ported features:
  - **Speed & Pitch** (`PlaybackTuning.kt`, `PlaybackTuningTest.kt`, independent tempo/semitone pitch and concert tuning `440 Hz` / `A4=432 Hz` / `C5=528 Hz`).
  - **Now Playing Layouts** (`NowPlayingLayout`, `AlternateNowPlaying.kt`, `AlternateTrackSwipe.kt`, `VinylRecord.kt`, `VinylAppearanceEditor.kt`, `TapeDeck.kt`, `TapeDeckAppearanceEditor.kt`, `SpeakerDriver.kt`, `SpeakerAppearanceEditor.kt`, `PosterExpressiveLyrics.kt`).
- Skin concept attribution preserved from ReChord: Vinyl (black) and Poster skin concepts inspired by **Mochy Music** by `@realidkroo` (`https://github.com/realidkroo/Mochy-Music`, GPL-3.0).

## Dial (GPL-3.0)
- Repository: https://github.com/shteeeb/Dial
- Ported features:
  - **App Style** (`AppStyle.kt`: `Glass` / `Frost` / `Solid`).
  - **Adjust Glass Effect** (`GlassSettings.kt`, `GlassOptionsDialog.kt`, `ClearLiquidGlass.kt`: Classic vs. New Clear AGSL style, per-theme Dark/Light transparency, blur, saturation, tint color, and tint darkness).
- Shader attribution preserved from Dial: `ClearLiquidGlass.kt` is a Compose/AGSL port of `nordify/css-liquid-glass` (MIT, Copyright (c) 2026 Nordify, `https://github.com/nordify/css-liquid-glass`).
