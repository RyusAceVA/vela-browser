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

@Immutable
data class SavedTabRecord(
    val id: String,
    val url: String,
    val title: String,
    val isDesktopMode: Boolean = false,
    val groupId: String? = null,
)

@Immutable
data class SavedTabGroupRecord(
    val id: String,
    val name: String,
    val colorArgb: Long,
)

@Immutable
data class SavedSession(
    val tabs: List<SavedTabRecord>,
    val groups: List<SavedTabGroupRecord>,
    val activeTabId: String?,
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

    fun saveSession(session: SavedSession) {
        val root = JSONObject().apply {
            put("activeTabId", session.activeTabId ?: "")
            put("tabs", JSONArray().apply {
                session.tabs.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("url", t.url)
                        put("title", t.title)
                        put("isDesktopMode", t.isDesktopMode)
                        put("groupId", t.groupId ?: "")
                    })
                }
            })
            put("groups", JSONArray().apply {
                session.groups.forEach { g ->
                    put(JSONObject().apply {
                        put("id", g.id)
                        put("name", g.name)
                        put("colorArgb", g.colorArgb)
                    })
                }
            })
        }
        prefs.edit().putString("session_v1", root.toString()).apply()
    }

    fun loadSession(): SavedSession? {
        val raw = prefs.getString("session_v1", null) ?: return null
        return runCatching {
            val root = JSONObject(raw)
            val tabsArr = root.optJSONArray("tabs") ?: return@runCatching null
            val tabs = buildList {
                for (i in 0 until tabsArr.length()) {
                    val o = tabsArr.optJSONObject(i) ?: continue
                    val gid = o.optString("groupId").ifBlank { null }
                    add(
                        SavedTabRecord(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            url = o.optString("url"),
                            title = o.optString("title", "Nouvel onglet"),
                            isDesktopMode = o.optBoolean("isDesktopMode", false),
                            groupId = gid,
                        ),
                    )
                }
            }
            if (tabs.isEmpty()) return@runCatching null
            val groupsArr = root.optJSONArray("groups")
            val groups = buildList {
                if (groupsArr != null) {
                    for (i in 0 until groupsArr.length()) {
                        val o = groupsArr.optJSONObject(i) ?: continue
                        add(
                            SavedTabGroupRecord(
                                id = o.optString("id"),
                                name = o.optString("name", "Groupe"),
                                colorArgb = o.optLong("colorArgb", 0xFF4F52D6L),
                            ),
                        )
                    }
                }
            }
            val activeId = root.optString("activeTabId").ifBlank { tabs.first().id }
            SavedSession(tabs = tabs, groups = groups, activeTabId = activeId)
        }.getOrNull()
    }

    fun clearHistory() {
        prefs.edit().remove("history").apply()
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }
}
