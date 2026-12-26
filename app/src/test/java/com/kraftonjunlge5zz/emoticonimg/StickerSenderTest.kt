package com.kraftonjunlge5zz.emoticonimg

import android.content.ClipboardManager
import android.os.Bundle
import android.view.View
import android.view.inputmethod.BaseInputConnection
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputContentInfo
import com.kraftonjunlge5zz.emoticonimg.data.Sticker
import com.kraftonjunlge5zz.emoticonimg.data.StickerStore
import com.kraftonjunlge5zz.emoticonimg.data.contentUri
import com.kraftonjunlge5zz.emoticonimg.data.copyToClipboard
import com.kraftonjunlge5zz.emoticonimg.data.insertIntoEditor
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StickerSenderTest {
    private val context = RuntimeEnvironment.getApplication()
    private val bytes = "GIF89a".toByteArray()
    private val connection = RecordingConnection()
    private lateinit var sticker: Sticker

    @Before
    fun setUp() {
        resetFileProvider()
        val provider = Robolectric.setupContentProvider(TestImageProvider::class.java, TEST_AUTHORITY)
        val store = StickerStore(context)
        runBlocking { store.add(listOf(provider.put("a", "image/gif", bytes))) }
        sticker = store.stickers.value.single()
    }

    @Test
    fun insertsIntoAFieldThatAcceptsImages() {
        assertTrue(insertIntoEditor(context, sticker, editor("image/*"), connection))

        val content = connection.content!!
        assertEquals("image/gif", content.description.getMimeType(0))
        assertEquals(InputConnection.INPUT_CONTENT_GRANT_READ_URI_PERMISSION, connection.flags)
        assertArrayEquals(
            bytes,
            context.contentResolver.openInputStream(content.contentUri)!!.use { it.readBytes() },
        )
    }

    @Test
    fun refusesFieldsThatDoNotTakeTheImage() {
        assertFalse(insertIntoEditor(context, sticker, editor(), connection))
        assertFalse(insertIntoEditor(context, sticker, editor("image/png"), connection))
        assertFalse(insertIntoEditor(context, sticker, null, null))
        assertNull(connection.content)
    }

    @Test
    fun copiesTheImageItselfToTheClipboard() {
        copyToClipboard(context, sticker)

        val clip = context.getSystemService(ClipboardManager::class.java).primaryClip!!
        assertEquals(sticker.contentUri(context), clip.getItemAt(0).uri)
    }

    private fun editor(vararg mimeTypes: String) = EditorInfo().apply {
        contentMimeTypes = arrayOf(*mimeTypes)
    }

    private inner class RecordingConnection : BaseInputConnection(View(context), true) {
        var content: InputContentInfo? = null
        var flags = 0

        override fun commitContent(info: InputContentInfo, flags: Int, opts: Bundle?): Boolean {
            content = info
            this.flags = flags
            return true
        }
    }
}
