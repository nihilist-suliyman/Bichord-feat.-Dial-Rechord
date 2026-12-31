# port-patch — ReChord/Dial port build-time fixes

`apply_fixes.py` restores the shared helper definitions (PlayerState cover caching,
PlayerDock artwork handoff, ArtworkMeshBackdrop loading state, the alternate-skins
video stage, lyrics style spec, etc.) that the ported Now Playing skins reference
but that BitChord v1.12's base files never carried.

The root `build.gradle.kts` runs this script at configuration time. It is
idempotent (each step checks its own marker and skips when already applied) and
fails the build loudly if any fix cannot be applied. The bigger blocks are pulled
verbatim from the pinned ReChord upstream
(github.com/dabestakoh/ReChord @ 9f867e437995d933cf0aed4cc83610789883eadf, GPL-3.0);
see NOTICE.md for the full attribution.
