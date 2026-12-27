package io.github.velabrowser.update

import androidx.compose.runtime.Immutable
import io.github.velabrowser.BuildConfig
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

@Immutable
data class AvailableUpdate(
    val tagName: String,
    val title: String,
    val releaseNotes: String,
    val apkDownloadUrl: String?,
    val releasePageUrl: String,
)

/**
 * Privacy-respecting GitHub Releases update checker.
 * Queries the public GitHub Releases endpoint for `RyusAceVA/vela-browser` with zero identifiers.
 */
object GitHubUpdateChecker {
    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/RyusAceVA/vela-browser/releases/latest"

    fun checkLatestSync(): Result<AvailableUpdate?> = runCatching {
        val conn = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
            connectTimeout = 6000
            readTimeout = 8000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "VelaBrowser/${BuildConfig.VERSION_NAME}")
        }
        val code = conn.responseCode
        if (code !in 200..299) {
            conn.disconnect()
            error("HTTP $code")
        }
        val body = conn.inputStream.bufferedReader().use { it.readText() }
        conn.disconnect()

        val json = JSONObject(body)
        val tagName = json.optString("tag_name").trim()
        if (tagName.isBlank()) return@runCatching null

        if (!isNewerVersion(remoteTag = tagName, currentVersion = BuildConfig.VERSION_NAME)) {
            return@runCatching null
        }

        val assets = json.optJSONArray("assets")
        var apkUrl: String? = null
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val a = assets.optJSONObject(i) ?: continue
                val name = a.optString("name")
                if (name.endsWith(".apk", ignoreCase = true)) {
                    apkUrl = a.optString("browser_download_url")
                    break
                }
            }
        }

        AvailableUpdate(
            tagName = tagName,
            title = json.optString("name").ifBlank { "Vela $tagName" },
            releaseNotes = json.optString("body").trim(),
            apkDownloadUrl = apkUrl,
            releasePageUrl = json.optString("html_url", "https://github.com/RyusAceVA/vela-browser/releases/latest"),
        )
    }

    internal fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean {
        val r = parseSemver(remoteTag)
        val c = parseSemver(currentVersion)
        for (i in 0 until maxOf(r.size, c.size)) {
            val rv = r.getOrElse(i) { 0 }
            val cv = c.getOrElse(i) { 0 }
            if (rv > cv) return true
            if (rv < cv) return false
        }
        return false
    }

    private fun parseSemver(raw: String): List<Int> =
        raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore("-")
            .split(".")
            .mapNotNull { it.toIntOrNull() }
}
