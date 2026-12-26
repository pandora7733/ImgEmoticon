package com.kraftonjunlge5zz.emoticonimg.keyboard

import android.annotation.SuppressLint
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kraftonjunlge5zz.emoticonimg.R
import com.kraftonjunlge5zz.emoticonimg.data.Sticker
import com.kraftonjunlge5zz.emoticonimg.ui.StickerGrid

@SuppressLint("ConfigurationScreenWidthHeight") // The window here is the keyboard, not the screen.
@Composable
fun KeyboardPanel(
    stickers: List<Sticker>,
    isCopyNoticeVisible: Boolean,
    onSend: (Sticker) -> Unit,
    onSwitchBack: () -> Unit,
    onAdd: () -> Unit,
    onBackspace: () -> Unit,
) {
    // Capped so that the chat stays visible above the panel in landscape.
    val gridHeight = minOf(264.dp, LocalConfiguration.current.screenHeightDp.dp * 0.4f)

    Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(
            Modifier
                .fillMaxWidth()
                // Includes the close and switch buttons the system draws below a keyboard.
                .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Bottom))
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(gridHeight)
            ) {
                if (stickers.isEmpty()) {
                    EmptyPanel(onAdd)
                } else {
                    StickerGrid(stickers, onClick = onSend, modifier = Modifier.fillMaxSize())
                }
            }
            Row(
                modifier = Modifier.padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onSwitchBack) {
                    Icon(
                        painterResource(R.drawable.ic_keyboard),
                        stringResource(R.string.keyboard_switch_back),
                    )
                }
                Box(Modifier.weight(1f)) {
                    if (isCopyNoticeVisible) CopyNotice()
                }
                IconButton(onClick = onAdd) {
                    Icon(painterResource(R.drawable.ic_add), stringResource(R.string.add_images))
                }
                IconButton(onClick = onBackspace) {
                    Icon(
                        painterResource(R.drawable.ic_backspace),
                        stringResource(R.string.keyboard_backspace),
                    )
                }
            }
        }
    }
}

/** Shown in the panel because Android blocks toasts from a keyboard without notification access. */
@Composable
private fun CopyNotice() {
    Text(
        text = stringResource(R.string.copied_unsupported),
        style = MaterialTheme.typography.bodySmall,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun EmptyPanel(onAdd: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.empty_title), style = MaterialTheme.typography.titleMedium)
        Button(onClick = onAdd) { Text(stringResource(R.string.add_images)) }
    }
}
