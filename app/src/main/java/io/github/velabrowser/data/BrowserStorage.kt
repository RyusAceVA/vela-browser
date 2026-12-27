package io.github.velabrowser.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

@Immutable
data class BookmarkItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Immutable
data class HistoryEntry(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String,
    val visitedAt: Long = System.currentTimeMillis(),
)

@Immutable
data class DownloadRecord(
    val id: String = UUID.randomUUID().toString(),
    val fileName: String,
    val url: String,
    val systemDownloadId: Long,
    val createdAt: Long = System.currentTimeMillis(),
)

/**
 * Local-only storage for bookmarks, history, and downloads.
 * Starts completely empty (zero dummy data) and never transmits anything off-device.
 */
class BrowserDataStore(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("vela_data_v1", Context.MODE_PRIVATE)

    fun loadBookmarks(): List<BookmarkItem> {
        val raw = prefs.getString("bookmarks", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        BookmarkItem(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            title = o.optString("title"),
                            url = o.optString("url"),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveBookmarks(items: List<BookmarkItem>) {
        val arr = JSONArray()
        items.forEach { b ->
            arr.put(JSONObject().apply {
                put("id", b.id)
                put("title", b.title)
                put("url", b.url)
                put("createdAt", b.createdAt)
            })
        }
        prefs.edit().putString("bookmarks", arr.toString()).apply()
    }

    fun loadHistory(): List<HistoryEntry> {
        val raw = prefs.getString("history", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        HistoryEntry(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            title = o.optString("title"),
                            url = o.optString("url"),
                            visitedAt = o.optLong("visitedAt", System.currentTimeMillis()),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveHistory(entries: List<HistoryEntry>) {
        val arr = JSONArray()
        entries.take(500).forEach { h ->
            arr.put(JSONObject().apply {
                put("id", h.id)
                put("title", h.title)
                put("url", h.url)
                put("visitedAt", h.visitedAt)
            })
        }
        prefs.edit().putString("history", arr.toString()).apply()
    }

    fun loadDownloads(): List<DownloadRecord> {
        val raw = prefs.getString("downloads", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        DownloadRecord(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            fileName = o.optString("fileName"),
                            url = o.optString("url"),
                            systemDownloadId = o.optLong("systemDownloadId", -1L),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveDownloads(items: List<DownloadRecord>) {
        val arr = JSONArray()
        items.take(200).forEach { d ->
            arr.put(JSONObject().apply {
                put("id", d.id)
                put("fileName", d.fileName)
                put("url", d.url)
                put("systemDownloadId", d.systemDownloadId)
                put("createdAt", d.createdAt)
            })
        }
        prefs.edit().putString("downloads", arr.toString()).apply()
    }

    fun clearHistory() {
        prefs.edit().remove("history").apply()
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }
}
