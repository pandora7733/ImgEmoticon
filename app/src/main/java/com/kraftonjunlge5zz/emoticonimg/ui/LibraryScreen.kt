package com.kraftonjunlge5zz.emoticonimg.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kraftonjunlge5zz.emoticonimg.R
import com.kraftonjunlge5zz.emoticonimg.data.Sticker

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    stickers: List<Sticker>,
    isKeyboardEnabled: Boolean,
    onAdd: () -> Unit,
    onCopy: (Sticker) -> Unit,
    onDelete: (Set<Long>) -> Unit,
    onEnableKeyboard: () -> Unit,
    onChooseKeyboard: () -> Unit,
) {
    var selectedIds by rememberSaveable { mutableStateOf(emptySet<Long>()) }
    var isConfirmingDelete by rememberSaveable { mutableStateOf(false) }
    val isSelecting = selectedIds.isNotEmpty()

    fun toggle(sticker: Sticker) {
        selectedIds =
            if (sticker.id in selectedIds) selectedIds - sticker.id else selectedIds + sticker.id
    }

    BackHandler(enabled = isSelecting) { selectedIds = emptySet() }

    Scaffold(
        topBar = {
            if (isSelecting) {
                TopAppBar(
                    title = { Text(stringResource(R.string.selected_count, selectedIds.size)) },
                    navigationIcon = {
                        IconButton(onClick = { selectedIds = emptySet() }) {
                            Icon(
                                painterResource(R.drawable.ic_close),
                                stringResource(R.string.cancel_selection),
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { isConfirmingDelete = true }) {
                            Icon(
                                painterResource(R.drawable.ic_delete),
                                stringResource(R.string.delete),
                            )
                        }
                    },
                )
            } else {
                TopAppBar(
                    title = { Text(stringResource(R.string.library_title)) },
                    actions = {
                        if (isKeyboardEnabled) {
                            IconButton(onClick = onChooseKeyboard) {
                                Icon(
                                    painterResource(R.drawable.ic_keyboard),
                                    stringResource(R.string.choose_keyboard),
                                )
                            }
                        }
                    },
                )
            }
        },
        floatingActionButton = {
            if (!isSelecting) {
                ExtendedFloatingActionButton(
                    onClick = onAdd,
                    // The button hides its text from screen readers, so the icon carries the label.
                    icon = {
                        Icon(
                            painterResource(R.drawable.ic_add),
                            stringResource(R.string.add_images),
                        )
                    },
                    text = { Text(stringResource(R.string.add_images)) },
                )
            }
        },
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (!isKeyboardEnabled) {
                KeyboardSetupCard(onEnableKeyboard, Modifier.padding(horizontal = 12.dp))
            }
            if (stickers.isEmpty()) {
                EmptyLibrary(Modifier.weight(1f))
            } else {
                StickerGrid(
                    stickers = stickers,
                    onClick = { if (isSelecting) toggle(it) else onCopy(it) },
                    onLongClick = ::toggle,
                    selectedIds = selectedIds,
                    minCellSize = 104.dp,
                    // Leaves room to scroll the last row out from under the add button.
                    contentPadding = PaddingValues(12.dp, 12.dp, 12.dp, 96.dp),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    if (isConfirmingDelete) {
        AlertDialog(
            onDismissRequest = { isConfirmingDelete = false },
            title = { Text(stringResource(R.string.delete_title, selectedIds.size)) },
            text = { Text(stringResource(R.string.delete_body)) },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(selectedIds)
                    selectedIds = emptySet()
                    isConfirmingDelete = false
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { isConfirmingDelete = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun KeyboardSetupCard(onEnable: () -> Unit, modifier: Modifier = Modifier) {
    Card(modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                stringResource(R.string.setup_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                stringResource(R.string.setup_body),
                style = MaterialTheme.typography.bodyMedium,
            )
            Button(onClick = onEnable, modifier = Modifier.align(Alignment.End)) {
                Text(stringResource(R.string.setup_action))
            }
        }
    }
}

@Composable
private fun EmptyLibrary(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(R.string.empty_title),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            stringResource(R.string.empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
