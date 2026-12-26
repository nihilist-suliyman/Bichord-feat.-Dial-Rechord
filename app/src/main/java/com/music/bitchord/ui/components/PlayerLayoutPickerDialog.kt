package com.music.bitchord.ui.components

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.settings.NowPlayingLayoutSettings
import com.music.bitchord.ui.components.backdrop.Backdrop
import com.music.bitchord.ui.player.NowPlayingLayoutPicker

/**
 * The Now Playing layout picker, on the liquid glass panel that grows out of
 * the ⋯ menu: the player's own captured still when opened from the player,
 * the recorded page from Settings. Skin switching inside the picker is kept
 * free of the pager's own jitter: previews are laid out at a fixed stage size
 * and scaled once on the GPU, and Apply reads the pager's settled page so a
 * swipe cannot commit the skin it is still leaving.
 */
@Composable
fun PlayerLayoutPickerDialog(
    windowWidth: Dp,
    windowHeight: Dp,
    artwork: String?,
    onDismiss: () -> Unit,
    backdrop: Backdrop? = null,
) {
    val nowPlayingLayout by NowPlayingLayoutSettings.layout.collectAsStateWithLifecycle()
    LiquidExpandSurface(onDismiss = onDismiss) {
        LiquidDialogPanel(
            backdrop = backdrop,
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier
                .padding(horizontal = 18.dp, vertical = 24.dp)
                .widthIn(max = if (windowWidth > windowHeight) 740.dp else 460.dp)
                .heightIn(max = (windowHeight - 48.dp).coerceAtLeast(320.dp)),
        ) {
            NowPlayingLayoutPicker(
                selected = nowPlayingLayout,
                onApply = {
                    NowPlayingLayoutSettings.setNowPlayingLayout(it)
                    onDismiss()
                },
                onDismiss = onDismiss,
                artwork = artwork,
            )
        }
    }
}
