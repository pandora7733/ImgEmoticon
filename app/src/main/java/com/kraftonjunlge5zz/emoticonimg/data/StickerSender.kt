package com.kraftonjunlge5zz.emoticonimg.data

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputContentInfo

fun copyToClipboard(context: Context, sticker: Sticker) {
    val clip = ClipData.newUri(context.contentResolver, "emoticon", sticker.contentUri(context))
    context.getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
}

/** Inserts the image into the focused text field. Returns false if the field does not take it. */
fun insertIntoEditor(
    context: Context,
    sticker: Sticker,
    editorInfo: EditorInfo?,
    connection: InputConnection?,
): Boolean {
    if (editorInfo == null || connection == null) return false
    val isAccepted = editorInfo.contentMimeTypes.orEmpty().any {
        ClipDescription.compareMimeTypes(sticker.mimeType, it)
    }
    if (!isAccepted) return false

    val content = InputContentInfo(
        sticker.contentUri(context),
        ClipDescription("emoticon", arrayOf(sticker.mimeType)),
    )
    return connection.commitContent(
        content,
        InputConnection.INPUT_CONTENT_GRANT_READ_URI_PERMISSION,
        null,
    )
}
