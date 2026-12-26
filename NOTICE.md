# Notices & Credits

BitChord is GPL-3.0 licensed — see [LICENSE](LICENSE). This build carries
features ported from other GPL-3.0 forks of the same project, and one MIT
design reference. Their code remains the work of their authors.

## Ported features

### ReChord — Speed & Pitch, Now Playing Layout
- Source: <https://github.com/dabestakoh/ReChord> (GPL-3.0).
- Ported: independent playback speed & pitch with concert tunings
  (440 Hz / A4 = 432 Hz / C5 = 528 Hz), the Now Playing layouts
  (Default, Vinyl, Poster, Tape Deck, Speaker) and their appearance editors.

### Dial — App Style & Glass customization
- Source: <https://github.com/shteeeb/Dial> (GPL-3.0).
- Ported: App Style (Glass / Frost / Solid), the Adjust Glass Effect options
  (style Classic/New, transparency, tint, tint darkness, saturation, blur,
  per-theme sets, reset), and the clear-glass AGSL rendering.

### css-liquid-glass — New glass style reference
- Source: <https://github.com/nordify/css-liquid-glass> (MIT,
  Copyright (c) 2026 Nordify). The AGSL port in `ClearLiquidGlass.kt`
  follows its refraction profile, fold band, rim light and caustic.

### Vendored libraries (upstream attribution kept in-package)
- Kyant0/backdrop (Apache-2.0), vendored at
  `com.music.bitchord.ui.components.backdrop`.
- Chris Banes' Haze (Apache-2.0) for the frost paths.
