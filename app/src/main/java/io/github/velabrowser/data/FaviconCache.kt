package io.github.velabrowser.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import io.github.velabrowser.privacy.AdBlockEngine
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap

/**
 * Lightweight local disk + memory cache for site favicons.
 * Stores tiny PNG icons per host in app-private storage (zero network telemetry).
 */
class FaviconCache(context: Context) {
    private val dir = File(context.filesDir, "favicons").apply { mkdirs() }
    private val memory = ConcurrentHashMap<String, ImageBitmap>()

    fun put(url: String?, bitmap: Bitmap?) {
        if (url.isNullOrBlank() || bitmap == null || bitmap.isRecycled) return
        val host = AdBlockEngine.extractHost(url) ?: return
        val safeName = host.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        memory[host] = bitmap.asImageBitmap()
        runCatching {
            val file = File(dir, "$safeName.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 90, out)
            }
        }
    }

    fun get(url: String?): ImageBitmap? {
        val host = AdBlockEngine.extractHost(url) ?: return null
        memory[host]?.let { return it }
        val safeName = host.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val file = File(dir, "$safeName.png")
        if (!file.exists()) return null
        return runCatching {
            BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()?.also {
                memory[host] = it
            }
        }.getOrNull()
    }

    fun clear() {
        memory.clear()
        runCatching { dir.listFiles()?.forEach { it.delete() } }
    }
}
