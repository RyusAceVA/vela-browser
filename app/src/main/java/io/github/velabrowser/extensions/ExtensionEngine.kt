package io.github.velabrowser.extensions

import android.content.Context
import android.content.SharedPreferences
import android.webkit.JavascriptInterface
import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.util.UUID
import java.util.zip.ZipInputStream

enum class ExtensionKind(val label: String) {
    WEB_EXTENSION("WebExtension (MV2/MV3)"),
    USERSCRIPT("Userscript (.user.js)"),
}

enum class RunAt {
    DOCUMENT_START,
    DOCUMENT_END,
    DOCUMENT_IDLE,
}

@Immutable
data class ExtensionContentScript(
    val matches: List<String> = listOf("<all_urls>"),
    val excludeMatches: List<String> = emptyList(),
    val jsCode: String = "",
    val cssCode: String = "",
    val runAt: RunAt = RunAt.DOCUMENT_END,
)

@Immutable
data class VelaExtension(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val version: String = "1.0.0",
    val description: String = "",
    val kind: ExtensionKind = ExtensionKind.USERSCRIPT,
    val enabled: Boolean = true,
    val isBuiltIn: Boolean = false,
    val contentScripts: List<ExtensionContentScript> = emptyList(),
)

/**
 * JavaScript bridge exposed as `window.__velaBridge` so installed extensions & userscripts
 * can persist per-extension state (`GM_getValue`, `GM_setValue`, `chrome.storage.local`).
 */
class VelaExtensionBridge(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("vela_ext_storage_v1", Context.MODE_PRIVATE)

    @JavascriptInterface
    fun getValue(extId: String, key: String, defaultValue: String): String =
        prefs.getString("${extId}::$key", defaultValue) ?: defaultValue

    @JavascriptInterface
    fun setValue(extId: String, key: String, value: String) {
        prefs.edit().putString("${extId}::$key", value).apply()
    }

    @JavascriptInterface
    fun removeValue(extId: String, key: String) {
        prefs.edit().remove("${extId}::$key").apply()
    }
}

/**
 * Full local WebExtension (`.zip` / `.crx` Manifest V2/V3) & Userscript (`.user.js`) manager.
 */
class ExtensionRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("vela_extensions_v1", Context.MODE_PRIVATE)

    fun loadExtensions(): List<VelaExtension> {
        val raw = prefs.getString("extensions_json", null)
        val saved = if (raw != null) {
            runCatching { decodeList(JSONArray(raw)) }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        val byId = saved.associateBy { it.id }
        val builtIns = builtInExtensions().map { def ->
            val existing = byId[def.id]
            if (existing != null) def.copy(enabled = existing.enabled) else def
        }
        val userInstalled = saved.filterNot { it.isBuiltIn }
        return builtIns + userInstalled
    }

    fun saveExtensions(list: List<VelaExtension>) {
        prefs.edit().putString("extensions_json", encodeList(list).toString()).apply()
    }

    fun reset(): List<VelaExtension> {
        prefs.edit().clear().apply()
        return builtInExtensions()
    }

    companion object {
        /**
         * Parses a `.user.js` Greasemonkey / Tampermonkey / Violentmonkey userscript.
         */
        fun parseUserscript(source: String, fallbackName: String = "Userscript"): VelaExtension {
            var name = fallbackName
            var version = "1.0.0"
            var description = ""
            val matches = mutableListOf<String>()
            val excludes = mutableListOf<String>()
            var runAt = RunAt.DOCUMENT_END

            val metaStart = source.indexOf("==UserScript==")
            val metaEnd = source.indexOf("==/UserScript==")
            if (metaStart != -1 && metaEnd > metaStart) {
                val block = source.substring(metaStart, metaEnd)
                block.lineSequence().forEach { line ->
                    val cleaned = line.trim().removePrefix("//").trim()
                    when {
                        cleaned.startsWith("@name ") -> name = cleaned.removePrefix("@name").trim()
                        cleaned.startsWith("@version ") -> version = cleaned.removePrefix("@version").trim()
                        cleaned.startsWith("@description ") -> description = cleaned.removePrefix("@description").trim()
                        cleaned.startsWith("@match ") -> matches.add(cleaned.removePrefix("@match").trim())
                        cleaned.startsWith("@include ") -> matches.add(cleaned.removePrefix("@include").trim())
                        cleaned.startsWith("@exclude ") -> excludes.add(cleaned.removePrefix("@exclude").trim())
                        cleaned.startsWith("@run-at ") -> {
                            runAt = when (cleaned.removePrefix("@run-at").trim()) {
                                "document-start" -> RunAt.DOCUMENT_START
                                "document-idle" -> RunAt.DOCUMENT_IDLE
                                else -> RunAt.DOCUMENT_END
                            }
                        }
                    }
                }
            }
            if (matches.isEmpty()) matches.add("<all_urls>")

            return VelaExtension(
                name = name.ifBlank { fallbackName },
                version = version.ifBlank { "1.0.0" },
                description = description.ifBlank { "Script utilisateur installé localement" },
                kind = ExtensionKind.USERSCRIPT,
                enabled = true,
                isBuiltIn = false,
                contentScripts = listOf(
                    ExtensionContentScript(
                        matches = matches,
                        excludeMatches = excludes,
                        jsCode = source,
                        runAt = runAt,
                    ),
                ),
            )
        }

        /**
         * Parses a Chrome/Firefox WebExtension archive (`.zip`, `.xpi`, or `.crx`).
         * Automatically skips CRX2/CRX3 binary headers by locating the ZIP `PK\x03\x04` signature.
         */
        fun parseExtensionArchive(input: InputStream, fallbackName: String = "Extension"): Result<VelaExtension> =
            runCatching {
                val allBytes = input.readBytes()
                val zipOffset = findZipMagicOffset(allBytes)
                    ?: error("Archive ZIP/CRX/XPI invalide (en-tête ZIP introuvable)")

                val files = mutableMapOf<String, String>()
                ZipInputStream(ByteArrayInputStream(allBytes, zipOffset, allBytes.size - zipOffset)).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory) {
                            val norm = entry.name.trimStart('/')
                            if (norm.endsWith(".json") || norm.endsWith(".js") || norm.endsWith(".css")) {
                                files[norm] = zis.readBytes().toString(Charsets.UTF_8)
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }

                val manifestKey = files.keys.firstOrNull { it == "manifest.json" || it.endsWith("/manifest.json") }
                    ?: error("manifest.json introuvable dans l'extension")
                val prefix = manifestKey.removeSuffix("manifest.json")
                val manifest = JSONObject(files.getValue(manifestKey))

                val name = manifest.optString("name").ifBlank { fallbackName }
                val version = manifest.optString("version", "1.0.0")
                val description = manifest.optString("description", "Extension WebExtension importée")
                val scripts = mutableListOf<ExtensionContentScript>()

                val csArr = manifest.optJSONArray("content_scripts")
                if (csArr != null) {
                    for (i in 0 until csArr.length()) {
                        val cs = csArr.optJSONObject(i) ?: continue
                        val matches = jsonStringList(cs.optJSONArray("matches")).ifEmpty { listOf("<all_urls>") }
                        val excludes = jsonStringList(cs.optJSONArray("exclude_matches"))
                        val jsFiles = jsonStringList(cs.optJSONArray("js"))
                        val cssFiles = jsonStringList(cs.optJSONArray("css"))
                        val runAt = when (cs.optString("run_at")) {
                            "document_start" -> RunAt.DOCUMENT_START
                            "document_idle" -> RunAt.DOCUMENT_IDLE
                            else -> RunAt.DOCUMENT_END
                        }
                        val mergedJs = jsFiles.mapNotNull { files[prefix + it.trimStart('/')] }.joinToString("\n;\n")
                        val mergedCss = cssFiles.mapNotNull { files[prefix + it.trimStart('/')] }.joinToString("\n")
                        if (mergedJs.isNotBlank() || mergedCss.isNotBlank()) {
                            scripts.add(
                                ExtensionContentScript(
                                    matches = matches,
                                    excludeMatches = excludes,
                                    jsCode = mergedJs,
                                    cssCode = mergedCss,
                                    runAt = runAt,
                                ),
                            )
                        }
                    }
                }

                VelaExtension(
                    name = name,
                    version = version,
                    description = description,
                    kind = ExtensionKind.WEB_EXTENSION,
                    enabled = true,
                    isBuiltIn = false,
                    contentScripts = scripts,
                )
            }

        private fun findZipMagicOffset(bytes: ByteArray): Int? {
            for (i in 0..(bytes.size - 4)) {
                if (bytes[i] == 0x50.toByte() &&
                    bytes[i + 1] == 0x4B.toByte() &&
                    bytes[i + 2] == 0x03.toByte() &&
                    bytes[i + 3] == 0x04.toByte()
                ) {
                    return i
                }
            }
            return null
        }

        private fun jsonStringList(arr: JSONArray?): List<String> {
            if (arr == null) return emptyList()
            return buildList {
                for (i in 0 until arr.length()) {
                    val s = arr.optString(i)
                    if (s.isNotBlank()) add(s)
                }
            }
        }

        /** Checks whether a URL matches a WebExtension or Userscript pattern. */
        fun urlMatches(url: String, patterns: List<String>, excludes: List<String> = emptyList()): Boolean {
            if (excludes.any { matchSingle(url, it) }) return false
            return patterns.any { matchSingle(url, it) }
        }

        private fun matchSingle(url: String, pattern: String): Boolean {
            val p = pattern.trim()
            if (p == "<all_urls>" || p == "*" || p == "*://*/*") return true
            val regexStr = buildString {
                append("^")
                p.forEach { ch ->
                    when (ch) {
                        '*' -> append(".*")
                        '.', '?', '+', '(', ')', '[', ']', '{', '}', '^', '$', '|', '\\' -> {
                            append('\\')
                            append(ch)
                        }
                        else -> append(ch)
                    }
                }
                append("$")
            }
            return runCatching { Regex(regexStr, RegexOption.IGNORE_CASE).matches(url) }.getOrDefault(false)
        }

        /**
         * Wraps an extension's CSS and JS with a lightweight `GM_*` + `chrome.storage.local`
         * compatibility shim backed by `window.__velaBridge`.
         */
        fun buildInjectableScript(ext: VelaExtension, script: ExtensionContentScript): String {
            val safeId = ext.id.replace("'", "")
            val cssBlock = if (script.cssCode.isNotBlank()) {
                val escapedCss = script.cssCode.replace("\\", "\\\\").replace("`", "\\`").replace("\$", "\\\$")
                """
                (function(){
                  var st = document.createElement('style');
                  st.setAttribute('data-vela-ext', '$safeId');
                  st.textContent = `$escapedCss`;
                  (document.head || document.documentElement).appendChild(st);
                })();
                """.trimIndent()
            } else {
                ""
            }

            val jsBlock = if (script.jsCode.isNotBlank()) {
                """
                (function(){
                  var __extId = '$safeId';
                  var GM_addStyle = function(css) {
                    var s = document.createElement('style');
                    s.textContent = css;
                    (document.head || document.documentElement).appendChild(s);
                    return s;
                  };
                  var GM_getValue = function(k, def) {
                    try {
                      if (!window.__velaBridge) return def;
                      var raw = window.__velaBridge.getValue(__extId, String(k), '__VELA_MISSING__');
                      if (raw === '__VELA_MISSING__') return def;
                      return JSON.parse(raw);
                    } catch(e) { return def; }
                  };
                  var GM_setValue = function(k, v) {
                    try {
                      if (window.__velaBridge) window.__velaBridge.setValue(__extId, String(k), JSON.stringify(v));
                    } catch(e) {}
                  };
                  var GM_deleteValue = function(k) {
                    try {
                      if (window.__velaBridge) window.__velaBridge.removeValue(__extId, String(k));
                    } catch(e) {}
                  };
                  var __velaStorageLocal = {
                    get: function(keys, cb) {
                      var res = {};
                      var list = Array.isArray(keys) ? keys : (typeof keys === 'string' ? [keys] : Object.keys(keys || {}));
                      list.forEach(function(k) {
                        var v = GM_getValue(k, undefined);
                        if (v !== undefined) res[k] = v;
                      });
                      if (typeof cb === 'function') cb(res);
                      return Promise.resolve(res);
                    },
                    set: function(items, cb) {
                      Object.keys(items || {}).forEach(function(k) { GM_setValue(k, items[k]); });
                      if (typeof cb === 'function') cb();
                      return Promise.resolve();
                    }
                  };
                  var chrome = window.chrome || {};
                  chrome.storage = chrome.storage || { local: __velaStorageLocal };
                  var browser = window.browser || chrome;
                  try {
                    ${script.jsCode}
                  } catch (err) {
                    console.warn('[VelaExt:' + __extId + ']', err);
                  }
                })();
                """.trimIndent()
            } else {
                ""
            }

            return "$cssBlock\n$jsBlock"
        }

        /**
         * Curated open-source built-in extensions — transparent, local, zero tracking,
         * and toggleable at any time by the user.
         */
        fun builtInExtensions(): List<VelaExtension> = listOf(
            VelaExtension(
                id = "builtin-cookie-reject",
                name = "Auto-Refus Cookies",
                version = "1.0.0",
                description = "Clique automatiquement sur « Refuser / Continuer sans accepter » sur les bannières RGPD courantes.",
                kind = ExtensionKind.USERSCRIPT,
                enabled = true,
                isBuiltIn = true,
                contentScripts = listOf(
                    ExtensionContentScript(
                        matches = listOf("<all_urls>"),
                        runAt = RunAt.DOCUMENT_END,
                        jsCode = """
                            var selectors = [
                              '#didomi-notice-disagree-button',
                              '.didomi-continue-without-agreeing',
                              '#onetrust-reject-all-handler',
                              'button[id*="reject" i]',
                              'button[class*="reject" i]',
                              'button[aria-label*="refus" i]',
                              'button[aria-label*="reject" i]'
                            ];
                            function tryReject() {
                              for (var i = 0; i < selectors.length; i++) {
                                var btn = document.querySelector(selectors[i]);
                                if (btn && btn.offsetParent !== null) { btn.click(); return true; }
                              }
                              return false;
                            }
                            if (!tryReject()) setTimeout(tryReject, 1200);
                        """.trimIndent(),
                    ),
                ),
            ),
            VelaExtension(
                id = "builtin-yt-clean",
                name = "YouTube Sans Shorts & Pubs",
                version = "1.0.0",
                description = "Masque les étagères Shorts sur m.youtube.com et accélère/passe les publicités vidéo.",
                kind = ExtensionKind.USERSCRIPT,
                enabled = false,
                isBuiltIn = true,
                contentScripts = listOf(
                    ExtensionContentScript(
                        matches = listOf("*://*.youtube.com/*"),
                        runAt = RunAt.DOCUMENT_END,
                        cssCode = """
                            ytm-reel-shelf-renderer, ytd-reel-shelf-renderer,
                            ytm-promoted-sparkles-web-renderer, .ad-showing .video-ads {
                              display: none !important;
                            }
                        """.trimIndent(),
                        jsCode = """
                            setInterval(function() {
                              var skip = document.querySelector('.ytp-ad-skip-button, .ytp-ad-skip-button-modern, .ytp-skip-ad-button');
                              if (skip) skip.click();
                              var ad = document.querySelector('.ad-showing video');
                              if (ad && isFinite(ad.duration) && ad.duration > 0) {
                                ad.currentTime = ad.duration;
                              }
                            }, 800);
                        """.trimIndent(),
                    ),
                ),
            ),
            VelaExtension(
                id = "builtin-video-speed",
                name = "Contrôle Vitesse Vidéo",
                version = "1.0.0",
                description = "Ajoute une pastille discrète pour changer la vitesse des vidéos HTML5 (1x, 1.25x, 1.5x, 2x).",
                kind = ExtensionKind.USERSCRIPT,
                enabled = false,
                isBuiltIn = true,
                contentScripts = listOf(
                    ExtensionContentScript(
                        matches = listOf("<all_urls>"),
                        runAt = RunAt.DOCUMENT_END,
                        jsCode = """
                            if (document.getElementById('vela-vspeed')) return;
                            var rates = [1, 1.25, 1.5, 2];
                            var idx = 0;
                            function attach() {
                              var v = document.querySelector('video');
                              if (!v || document.getElementById('vela-vspeed')) return;
                              var btn = document.createElement('button');
                              btn.id = 'vela-vspeed';
                              btn.textContent = '1x';
                              btn.style.cssText = 'position:fixed;bottom:84px;right:14px;z-index:2147483647;background:rgba(20,20,28,0.82);color:#fff;border:1px solid rgba(255,255,255,0.22);border-radius:999px;padding:6px 12px;font:600 12px system-ui;backdrop-filter:blur(8px);';
                              btn.onclick = function() {
                                idx = (idx + 1) % rates.length;
                                document.querySelectorAll('video').forEach(function(el){ el.playbackRate = rates[idx]; });
                                btn.textContent = rates[idx] + 'x';
                              };
                              document.body.appendChild(btn);
                            }
                            setTimeout(attach, 1500);
                        """.trimIndent(),
                    ),
                ),
            ),
            VelaExtension(
                id = "builtin-dark-reader",
                name = "Mode Sombre Universel",
                version = "1.0.0",
                description = "Applique un thème sombre doux sur les sites qui ne proposent pas de mode nuit natif.",
                kind = ExtensionKind.USERSCRIPT,
                enabled = false,
                isBuiltIn = true,
                contentScripts = listOf(
                    ExtensionContentScript(
                        matches = listOf("<all_urls>"),
                        runAt = RunAt.DOCUMENT_END,
                        cssCode = """
                            html { filter: invert(0.92) hue-rotate(180deg) !important; background: #111 !important; }
                            img, video, picture, svg, canvas, iframe { filter: invert(1) hue-rotate(180deg) !important; }
                        """.trimIndent(),
                    ),
                ),
            ),
        )
    }

    private fun encodeList(list: List<VelaExtension>): JSONArray = JSONArray().apply {
        list.forEach { ext ->
            put(JSONObject().apply {
                put("id", ext.id)
                put("name", ext.name)
                put("version", ext.version)
                put("description", ext.description)
                put("kind", ext.kind.name)
                put("enabled", ext.enabled)
                put("isBuiltIn", ext.isBuiltIn)
                put("contentScripts", JSONArray().apply {
                    ext.contentScripts.forEach { cs ->
                        put(JSONObject().apply {
                            put("matches", JSONArray(cs.matches))
                            put("excludeMatches", JSONArray(cs.excludeMatches))
                            put("jsCode", cs.jsCode)
                            put("cssCode", cs.cssCode)
                            put("runAt", cs.runAt.name)
                        })
                    }
                })
            })
        }
    }

    private fun decodeList(arr: JSONArray): List<VelaExtension> = buildList {
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val scripts = mutableListOf<ExtensionContentScript>()
            val csArr = o.optJSONArray("contentScripts")
            if (csArr != null) {
                for (j in 0 until csArr.length()) {
                    val cs = csArr.optJSONObject(j) ?: continue
                    scripts.add(
                        ExtensionContentScript(
                            matches = jsonStringList(cs.optJSONArray("matches")).ifEmpty { listOf("<all_urls>") },
                            excludeMatches = jsonStringList(cs.optJSONArray("excludeMatches")),
                            jsCode = cs.optString("jsCode"),
                            cssCode = cs.optString("cssCode"),
                            runAt = runCatching { RunAt.valueOf(cs.optString("runAt")) }.getOrDefault(RunAt.DOCUMENT_END),
                        ),
                    )
                }
            }
            add(
                VelaExtension(
                    id = o.optString("id", UUID.randomUUID().toString()),
                    name = o.optString("name", "Extension"),
                    version = o.optString("version", "1.0.0"),
                    description = o.optString("description"),
                    kind = runCatching { ExtensionKind.valueOf(o.optString("kind")) }.getOrDefault(ExtensionKind.USERSCRIPT),
                    enabled = o.optBoolean("enabled", true),
                    isBuiltIn = o.optBoolean("isBuiltIn", false),
                    contentScripts = scripts,
                ),
            )
        }
    }
}
