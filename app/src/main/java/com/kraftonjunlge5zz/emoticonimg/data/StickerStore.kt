package com.kraftonjunlge5zz.emoticonimg.data

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException

/** An image the user registered. A larger [id] means it was added more recently. */
data class Sticker(val id: Long, val file: File, val mimeType: String)

fun Sticker.contentUri(context: Context): Uri =
    FileProvider.getUriForFile(context, "${context.packageName}.stickers", file)

/**
 * Keeps the registered images as files in app-private storage.
 *
 * Images are copied rather than referenced, so they keep working after the original is moved or
 * deleted, and the app needs no storage permission.
 */
class StickerStore(context: Context) {
    private val context = context.applicationContext
    private val dir = File(this.context.filesDir, "stickers")
    private val writeLock = Mutex()
    private val _stickers = MutableStateFlow(readStickers())

    /** Newest first. */
    val stickers: StateFlow<List<Sticker>> = _stickers.asStateFlow()

    /** Copies the images into the store and returns how many of them could not be read. */
    suspend fun add(uris: List<Uri>): Int = withContext(Dispatchers.IO) {
        writeLock.withLock {
            dir.mkdirs()
            val firstId = maxOf(
                System.currentTimeMillis(),
                (_stickers.value.firstOrNull()?.id ?: 0) + 1,
            )
            // Ids descend through the batch so that it is listed in the order it was picked.
            val added = uris.withIndex().count { (index, uri) ->
                importImage(uri, id = firstId + uris.lastIndex - index)
            }
            _stickers.value = readStickers()
            uris.size - added
        }
    }

    suspend fun delete(ids: Set<Long>) = withContext(Dispatchers.IO) {
        writeLock.withLock {
            _stickers.value.filter { it.id in ids }.forEach { it.file.delete() }
            _stickers.value = readStickers()
        }
    }

    private fun readStickers(): List<Sticker> =
        dir.listFiles().orEmpty()
            .mapNotNull { file ->
                val id = file.nameWithoutExtension.toLongOrNull() ?: return@mapNotNull null
                val mimeType = MIME_TYPES[file.extension] ?: return@mapNotNull null
                Sticker(id, file, mimeType)
            }
            .sortedByDescending { it.id }

    private fun importImage(uri: Uri, id: Long): Boolean {
        // Written elsewhere first so that a failed import never leaves a broken image in the store.
        val temp = File.createTempFile("import", null, context.cacheDir)
        return try {
            val mimeType = context.contentResolver.getType(uri)
            val extension = MIME_TYPES.entries.firstOrNull { it.value == mimeType }?.key
                ?.also { copyTo(temp, uri) }
                ?: convertTo(temp, uri)
            temp.length() > 0 && temp.renameTo(File(dir, "$id.$extension"))
        } catch (_: IOException) {
            false
        } catch (_: SecurityException) {
            false
        } finally {
            temp.delete()
        }
    }

    private fun copyTo(target: File, uri: Uri) {
        val input = context.contentResolver.openInputStream(uri) ?: throw FileNotFoundException()
        input.use { source -> target.outputStream().use { source.copyTo(it) } }
    }

    /** Re-encodes formats chat apps often reject, such as HEIC, and returns the file extension. */
    private fun convertTo(target: File, uri: Uri): String {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val longestSide = maxOf(info.size.width, info.size.height)
            decoder.setTargetSampleSize((longestSide / MAX_CONVERTED_SIZE).coerceAtLeast(1))
        }
        val (format, extension) =
            if (bitmap.hasAlpha()) Bitmap.CompressFormat.PNG to "png"
            else Bitmap.CompressFormat.JPEG to "jpg"
        target.outputStream().use { bitmap.compress(format, 95, it) }
        return extension
    }

    companion object {
        private const val MAX_CONVERTED_SIZE = 2048

        /** Formats stored untouched, which also keeps GIF and animated WebP moving. */
        private val MIME_TYPES = mapOf(
            "gif" to "image/gif",
            "png" to "image/png",
            "jpg" to "image/jpeg",
            "webp" to "image/webp",
        )

        @SuppressLint("StaticFieldLeak") // Only ever holds the application context.
        @Volatile
        private var instance: StickerStore? = null

        /** The app and the keyboard run in one process and must share an instance to stay in sync. */
        fun get(context: Context): StickerStore =
            instance ?: synchronized(this) {
                instance ?: StickerStore(context).also { instance = it }
            }
    }
}
