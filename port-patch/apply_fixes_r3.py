#!/usr/bin/env python3
"""PORT-FIX round 3: the :app module's own compile errors (from the run #7 log).

LiquidGlass.kt draws its glass sheen with Brush.verticalGradient but lost the
androidx.compose.ui.graphics.Brush import when the Dial glass engine was merged
in, and SettingsSheet.kt carries a stray comma after the stringResource(...)
call inside the App style SegmentedControl's styles.map lambda -- a comma in
statement position, which the parser rejects.

Idempotent: every step checks its own marker and is skipped when already
applied. Exits non-zero with a clear message if a fix cannot be applied.
"""
import os, sys

ROOT = os.path.abspath(sys.argv[1]) if len(sys.argv) > 1 else os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
APP = os.path.join(ROOT, "app/src/main/java/com/music/bitchord")
LOG = []

def read(path):
    with open(path, encoding="utf-8") as f:
        return f.read()

def write(path, s):
    with open(path, "w", encoding="utf-8") as f:
        f.write(s)

def edit(content, old, new, label, path):
    if old in content:
        if content.count(old) != 1:
            raise RuntimeError("%s: anchor not unique (%dx): %r" % (label, content.count(old), old[:80]))
        LOG.append("%s: applied" % label)
        return content.replace(old, new)
    if new in content:
        LOG.append("%s: already applied" % label)
        return content
    raise RuntimeError("%s: anchor missing and fix absent in %s" % (label, path))

LOG.append("PORT-FIX r3 start")

# LiquidGlass.kt: GLASS_SHEEN is built with Brush.verticalGradient, but the
# import was lost when the Dial glass engine's declarations were merged over
# this file's own. The anchor spans the clip import above it so the fix is
# idempotent: once the Brush import sits between them, the anchor is gone and
# the step reports "already applied" instead of stacking a second import.
p = os.path.join(APP, "ui/components/LiquidGlass.kt")
s = read(p)
s = edit(s, "import androidx.compose.ui.draw.clip\nimport androidx.compose.ui.graphics.Color\n",
         "import androidx.compose.ui.draw.clip\nimport androidx.compose.ui.graphics.Brush\nimport androidx.compose.ui.graphics.Color\n",
         "LiquidGlass: Brush import", p)
write(p, s)

# SettingsSheet.kt: the App style segmented control closes its stringResource(
# call with a trailing comma -- but that comma sits in the styles.map lambda's
# statement position, not in an argument list, which is a syntax error.
p = os.path.join(APP, "ui/screens/SettingsSheet.kt")
s = read(p)
s = edit(s, """                                AppStyle.SOLID -> R.string.app_style_solid
                            },
                        ),""",
"""                                AppStyle.SOLID -> R.string.app_style_solid
                            },
                        )""",
         "SettingsSheet: stray comma in styles.map", p)
write(p, s)

LOG.append("PORT-FIX r3 done")
print("\n".join(LOG))
