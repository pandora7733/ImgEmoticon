package com.kraftonjunlge5zz.emoticonimg

import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import com.kraftonjunlge5zz.emoticonimg.data.StickerStore
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StickerStoreTest {
    private val context = RuntimeEnvironment.getApplication()
    private lateinit var provider: TestImageProvider
    private lateinit var store: StickerStore

    @Before
    fun setUp() {
        provider = Robolectric.setupContentProvider(TestImageProvider::class.java, TEST_AUTHORITY)
        store = StickerStore(context)
    }

    @Test
    fun keepsSupportedImagesByteForByte() = runBlocking {
        val gif = "GIF89a-animated".toByteArray()

        assertEquals(0, store.add(listOf(provider.put("a", "image/gif", gif))))

        val sticker = store.stickers.value.single()
        assertEquals("image/gif", sticker.mimeType)
        assertArrayEquals(gif, sticker.file.readBytes())
    }

    @Test
    fun listsNewestFirstAndKeepsPickOrderWithinABatch() = runBlocking {
        fun put(name: String) = provider.put(name, "image/png", name.toByteArray())

        store.add(listOf(put("first"), put("second")))
        store.add(listOf(put("third"), put("fourth")))

        assertEquals(listOf("third", "fourth", "first", "second"), contents(store))
    }

    @Test
    fun convertsOtherFormatsToOneThatChatAppsAccept() = runBlocking {
        val bmpLike = provider.put("a", "image/heic", imageBytes(Color.RED))

        assertEquals(0, store.add(listOf(bmpLike)))

        val sticker = store.stickers.value.single()
        assertEquals("image/png", sticker.mimeType)
        assertNotNull(BitmapFactory.decodeFile(sticker.file.path))
    }

    @Test
    fun reportsUnreadableImagesAndKeepsTheRest() = runBlocking {
        val good = provider.put("good", "image/png", "good".toByteArray())
        val empty = provider.put("empty", "image/png", ByteArray(0))
        val broken = provider.put("broken", "image/heic", "not an image".toByteArray())
        val missing = Uri.parse("content://$TEST_AUTHORITY/missing")

        assertEquals(3, store.add(listOf(good, empty, broken, missing)))

        assertEquals(listOf("good"), contents(store))
    }

    @Test
    fun remembersImagesAndDeletionsAfterRestart() = runBlocking {
        store.add(listOf("a", "b", "c").map { provider.put(it, "image/png", it.toByteArray()) })
        val deleted = store.stickers.value[1]

        store.delete(setOf(deleted.id))

        assertTrue(!deleted.file.exists())
        assertEquals(listOf("a", "c"), contents(StickerStore(context)))
    }

    private fun contents(store: StickerStore) =
        store.stickers.value.map { it.file.readText() }
}
