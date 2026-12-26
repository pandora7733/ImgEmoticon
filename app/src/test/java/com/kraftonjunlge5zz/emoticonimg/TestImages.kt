package com.kraftonjunlge5zz.emoticonimg

import android.content.ContentProvider
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileNotFoundException

const val TEST_AUTHORITY = "test.images"

/** Stands in for the photo picker: serves registered bytes under a declared MIME type. */
class TestImageProvider : ContentProvider() {
    private class Entry(val mimeType: String, val bytes: ByteArray)

    private val entries = mutableMapOf<String, Entry>()

    fun put(name: String, mimeType: String, bytes: ByteArray): Uri {
        entries[name] = Entry(mimeType, bytes)
        return Uri.parse("content://$TEST_AUTHORITY/$name")
    }

    override fun onCreate() = true
    override fun getType(uri: Uri) = entries[uri.lastPathSegment]?.mimeType

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        val entry = entries[uri.lastPathSegment] ?: throw FileNotFoundException(uri.toString())
        val file = File.createTempFile("provider", null, context!!.cacheDir)
        file.writeBytes(entry.bytes)
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun query(u: Uri, p: Array<String>?, s: String?, a: Array<String>?, o: String?) = null
    override fun insert(uri: Uri, values: ContentValues?) = null
    override fun delete(uri: Uri, selection: String?, args: Array<String>?) = 0
    override fun update(u: Uri, v: ContentValues?, s: String?, a: Array<String>?) = 0
}

fun imageBytes(
    color: Int,
    width: Int = 120,
    height: Int = 120,
    format: Bitmap.CompressFormat = Bitmap.CompressFormat.PNG,
): ByteArray {
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    Canvas(bitmap).apply {
        if (format == Bitmap.CompressFormat.JPEG) drawColor(Color.WHITE)
        drawCircle(width / 2f, height / 2f, minOf(width, height) / 2f, Paint().apply { this.color = color })
    }
    return ByteArrayOutputStream().also { bitmap.compress(format, 100, it) }.toByteArray()
}

/** FileProvider caches its folder statically, but Robolectric gives every test a new one. */
fun resetFileProvider() {
    val cache = FileProvider::class.java.getDeclaredField("sCache").apply { isAccessible = true }
    (cache.get(null) as MutableMap<*, *>).clear()
}
