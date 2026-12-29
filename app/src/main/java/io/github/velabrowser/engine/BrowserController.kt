package io.github.velabrowser.engine

import android.annotation.SuppressLint
import android.app.Activity
import android.app.DownloadManager
import android.app.UiModeManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.MutableContextWrapper
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Base64
import android.view.View
import android.view.ViewGroup
import androidx.core.content.FileProvider
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import android.webkit.CookieManager
import android.webkit.MimeTypeMap
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature
import io.github.expressivekit.theme.ExpressiveColorMode
import io.github.velabrowser.data.BookmarkItem
import io.github.velabrowser.data.BrowserDataStore
import io.github.velabrowser.data.BrowserSettings
import io.github.velabrowser.data.BrowserSettingsStore
import io.github.velabrowser.data.DownloadRecord
import io.github.velabrowser.data.FaviconCache
import io.github.velabrowser.data.HistoryEntry
import io.github.velabrowser.data.SavedSession
import io.github.velabrowser.data.SavedTabGroupRecord
import io.github.velabrowser.data.SavedTabRecord
import io.github.velabrowser.extensions.ExtensionRepository
import io.github.velabrowser.extensions.RunAt
import io.github.velabrowser.extensions.VelaExtension
import io.github.velabrowser.extensions.VelaExtensionBridge
import io.github.velabrowser.privacy.AdBlockEngine
import io.github.velabrowser.privacy.BlockCategory
import io.github.velabrowser.update.AvailableUpdate
import io.github.velabrowser.update.GitHubUpdateChecker
import java.util.UUID

@Immutable
data class TabGroup(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Groupe",
    val colorArgb: Long = 0xFF4F52D6L,
)

@Immutable
data class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val url: String = "",
    val title: String = "Nouvel onglet",
    val isPrivate: Boolean = false,
    val progress: Int = 100,
    val isLoading: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isDesktopMode: Boolean = false,
    val blockedOnPage: Int = 0,
    val groupId: String? = null,
) {
    val isHome: Boolean get() = url.isBlank()
}

enum class ContextMenuTargetType {
    LINK,
    IMAGE,
}

@Immutable
data class ContextMenuRequest(
    val type: ContextMenuTargetType,
    val url: String,
    val extraTitle: String = "",
)

@Immutable
data class ReaderArticle(
    val title: String,
    val url: String,
    val paragraphs: List<String>,
)

@Stable
class BrowserController(private val appContext: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val settingsStore = BrowserSettingsStore(appContext)
    private val dataStore = BrowserDataStore(appContext)
    private val extensionRepo = ExtensionRepository(appContext)
    private val extensionBridge = VelaExtensionBridge(appContext)
    val faviconCache = FaviconCache(appContext)
    val audioPlayer = PageAudioPlayer(appContext)

    var availableUpdate by mutableStateOf<AvailableUpdate?>(null)
        private set

    var checkingForUpdates by mutableStateOf(false)
        private set

    private var pendingInstallApkUrl: String? = null

    private var pendingFilePathCallback: ValueCallback<Array<Uri>>? = null
    var onLaunchFileChooser: ((Intent) -> Boolean)? = null

    fun onFileChooserResult(resultCode: Int, data: Intent?) {
        val callback = pendingFilePathCallback ?: return
        pendingFilePathCallback = null
        if (resultCode != Activity.RESULT_OK || data == null) {
            callback.onReceiveValue(null)
            return
        }
        val uris = buildList {
            val clip = data.clipData
            if (clip != null && clip.itemCount > 0) {
                for (i in 0 until clip.itemCount) {
                    clip.getItemAt(i)?.uri?.let { add(it) }
                }
            } else {
                data.data?.let { add(it) }
            }
        }
        callback.onReceiveValue(if (uris.isEmpty()) null else uris.toTypedArray())
    }

    var settings by mutableStateOf(settingsStore.load())
        private set

    // Lock-free snapshots for Chromium IO threads (shouldInterceptRequest)
    @Volatile
    private var settingsSnapshot: BrowserSettings = settings
    private val tabUrls = ConcurrentHashMap<String, String>()
    private val pendingAdBlocks = AtomicInteger(0)
    private val pendingTrackerBlocks = AtomicInteger(0)
    private val pendingPerTabBlocks = ConcurrentHashMap<String, AtomicInteger>()
    @Volatile
    private var flushScheduled = false

    var tabPreviews by mutableStateOf<Map<String, ImageBitmap>>(emptyMap())
        private set

    var tabFavicons by mutableStateOf<Map<String, ImageBitmap>>(emptyMap())
        private set

    var bookmarks by mutableStateOf(dataStore.loadBookmarks())
        private set

    var history by mutableStateOf(dataStore.loadHistory())
        private set

    var downloads by mutableStateOf(dataStore.loadDownloads())
        private set

    var extensions by mutableStateOf(extensionRepo.loadExtensions())
        private set

    private val initialSession: SavedSession? = dataStore.loadSession()

    var tabs by mutableStateOf(
        initialSession?.tabs?.map { st ->
            BrowserTab(
                id = st.id,
                url = st.url,
                title = st.title,
                isPrivate = false,
                isDesktopMode = st.isDesktopMode,
                groupId = st.groupId,
            )
        }?.ifEmpty { listOf(BrowserTab()) } ?: listOf(BrowserTab()),
    )
        private set

    var tabGroups by mutableStateOf(
        initialSession?.groups?.map { sg ->
            TabGroup(id = sg.id, name = sg.name, colorArgb = sg.colorArgb)
        } ?: emptyList(),
    )
        private set

    var activeTabId by mutableStateOf(
        initialSession?.activeTabId?.takeIf { id -> tabs.any { it.id == id } } ?: tabs.first().id,
    )
        private set

    private fun persistSession() {
        val normalTabs = tabs.filterNot { it.isPrivate }
        val activeNormalId = activeTabId.takeIf { id -> normalTabs.any { it.id == id } }
            ?: normalTabs.firstOrNull()?.id
        val usedGroupIds = normalTabs.mapNotNull { it.groupId }.toSet()
        dataStore.saveSession(
            SavedSession(
                tabs = normalTabs.map {
                    SavedTabRecord(
                        id = it.id,
                        url = it.url,
                        title = it.title,
                        isDesktopMode = it.isDesktopMode,
                        groupId = it.groupId,
                    )
                },
                groups = tabGroups.filter { it.id in usedGroupIds }.map {
                    SavedTabGroupRecord(id = it.id, name = it.name, colorArgb = it.colorArgb)
                },
                activeTabId = activeNormalId,
            ),
        )
    }

    private val ioExecutor = Executors.newSingleThreadExecutor()

    var activeContextMenu by mutableStateOf<ContextMenuRequest?>(null)
    var sneakPeekUrl by mutableStateOf<String?>(null)
    var readerArticle by mutableStateOf<ReaderArticle?>(null)

    var findInPageActive by mutableStateOf(false)
    var findQuery by mutableStateOf("")
    var findCurrentMatch by mutableStateOf(0)
    var findTotalMatches by mutableStateOf(0)

    var statusToast by mutableStateOf<String?>(null)
    var statusToastActionLabel by mutableStateOf<String?>(null)
    var statusToastAction by mutableStateOf<(() -> Unit)?>(null)

    private var lastClosedTab: BrowserTab? = null
    private val webViews = mutableMapOf<String, WebView>()

    init {
        syncAppNightMode(settings, isPrivate = false)
        // Pre-warm Chromium Blink/V8 engine right after first frame so first search is instant!
        mainHandler.postDelayed({
            runCatching { getOrCreateWebView(activeTab) }
        }, 180L)
        // Silent privacy-preserving check for newer GitHub Releases after startup settles
        mainHandler.postDelayed({
            checkForUpdates(userInitiated = false)
        }, 2500L)
    }

    /**
     * Synchronizes Android's application-level Night Mode (API 31+) so Chromium WebView
     * sends the exact native `prefers-color-scheme: dark/light` to Google Search and all websites,
     * regardless of whether the device system theme is light or dark!
     */
    fun syncAppNightMode(s: BrowserSettings = settings, isPrivate: Boolean = activeTab.isPrivate) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                val uiModeManager = appContext.getSystemService(UiModeManager::class.java) ?: return
                val targetMode = when {
                    isPrivate -> UiModeManager.MODE_NIGHT_YES
                    s.colorMode == ExpressiveColorMode.LIGHT -> UiModeManager.MODE_NIGHT_NO
                    s.colorMode == ExpressiveColorMode.DARK ||
                        s.colorMode == ExpressiveColorMode.DUSK ||
                        s.colorMode == ExpressiveColorMode.OLED -> UiModeManager.MODE_NIGHT_YES
                    else -> UiModeManager.MODE_NIGHT_AUTO
                }
                uiModeManager.setApplicationNightMode(targetMode)
            }
        }
    }

    fun dismissAvailableUpdate() {
        availableUpdate = null
    }

    fun resumePendingUpdateInstallIfPermitted() {
        val url = pendingInstallApkUrl ?: return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || appContext.packageManager.canRequestPackageInstalls()) {
            pendingInstallApkUrl = null
            downloadAndInstallUpdateApk(url)
        }
    }

    /**
     * Downloads the release APK directly to app cache (following GitHub 302 redirects)
     * and launches Android's Package Installer automatically as soon as download finishes!
     */
    fun downloadAndInstallUpdateApk(apkUrl: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !appContext.packageManager.canRequestPackageInstalls()) {
            pendingInstallApkUrl = apkUrl
            notify("Autorisez l'installation depuis Vela — la mise à jour démarrera automatiquement au retour")
            runCatching {
                val permIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${appContext.packageName}"),
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                appContext.startActivity(permIntent)
            }
            return
        }
        pendingInstallApkUrl = null

        notify("Téléchargement de la mise à jour…")
        ioExecutor.execute {
            runCatching {
                val dir = File(appContext.cacheDir, "apk_updates").apply { mkdirs() }
                val outFile = File(dir, "vela-update.apk")
                if (outFile.exists()) outFile.delete()

                var currentUrl = apkUrl
                var redirects = 0
                var conn: HttpURLConnection
                while (true) {
                    conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 10000
                        readTimeout = 25000
                        instanceFollowRedirects = false
                        setRequestProperty("User-Agent", "VelaBrowser/${io.github.velabrowser.BuildConfig.VERSION_NAME}")
                    }
                    val code = conn.responseCode
                    if (code in 300..399 && redirects < 8) {
                        val loc = conn.getHeaderField("Location") ?: break
                        conn.disconnect()
                        currentUrl = loc
                        redirects++
                    } else {
                        break
                    }
                }
                if (conn.responseCode !in 200..299) {
                    conn.disconnect()
                    error("HTTP ${conn.responseCode}")
                }
                conn.inputStream.use { input ->
                    outFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                conn.disconnect()

                val apkUri = FileProvider.getUriForFile(
                    appContext,
                    "${appContext.packageName}.fileprovider",
                    outFile,
                )
                mainHandler.post {
                    notify("Lancement de l'installation…")
                    runCatching {
                        val installIntent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(apkUri, "application/vnd.android.package-archive")
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        appContext.startActivity(installIntent)
                    }.onFailure {
                        notify("Impossible de lancer l'installateur Android")
                    }
                }
            }.onFailure {
                mainHandler.post {
                    notify("Échec du téléchargement de la mise à jour")
                }
            }
        }
    }

    fun checkForUpdates(userInitiated: Boolean = false) {
        if (checkingForUpdates) return
        checkingForUpdates = true
        ioExecutor.execute {
            val result = GitHubUpdateChecker.checkLatestSync()
            mainHandler.post {
                checkingForUpdates = false
                result.onSuccess { update ->
                    if (update != null) {
                        availableUpdate = update
                    } else if (userInitiated) {
                        notify("Vela est déjà à jour (v${io.github.velabrowser.BuildConfig.VERSION_NAME})")
                    }
                }.onFailure {
                    if (userInitiated) {
                        notify("Impossible de vérifier les mises à jour")
                    }
                }
            }
        }
    }

    val activeTab: BrowserTab
        get() = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()

    fun notify(message: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
        statusToast = message
        statusToastActionLabel = actionLabel
        statusToastAction = onAction
    }

    fun consumeToast() {
        statusToast = null
        statusToastActionLabel = null
        statusToastAction = null
    }

    fun updateSettings(transform: (BrowserSettings) -> BrowserSettings) {
        val prev = settings
        val updated = transform(prev)
        val colorOrDarkChanged = updated.colorMode != prev.colorMode ||
            updated.forceDarkWebPages != prev.forceDarkWebPages
        val webViewRelevantChanged = updated.textZoom != prev.textZoom ||
            colorOrDarkChanged ||
            updated.blockThirdPartyCookies != prev.blockThirdPartyCookies
        settings = updated
        settingsSnapshot = updated
        settingsStore.save(updated)
        if (webViewRelevantChanged) {
            syncAppNightMode(updated, activeTab.isPrivate)
            webViews.forEach { (id, wv) ->
                val isPriv = tabs.firstOrNull { it.id == id }?.isPrivate ?: false
                applySettingsToWebView(wv, updated, isPrivate = isPriv)
                if (colorOrDarkChanged) {
                    val currentUrl = tabUrls[id] ?: wv.url
                    injectGoogleOledScript(wv, isGoogleOledActive(updated, isPriv, currentUrl))
                    val targetUrl = currentUrl?.let { applyGoogleColorSchemeParam(it, isPriv) }
                    if (!targetUrl.isNullOrBlank() && targetUrl != currentUrl) {
                        wv.loadUrl(targetUrl, buildPrivacyHeaders(isPriv))
                    } else if (!currentUrl.isNullOrBlank()) {
                        wv.reload()
                    }
                }
            }
        }
    }

    private fun isGoogleOledActive(s: BrowserSettings, isPrivate: Boolean, url: String?): Boolean {
        if (isPrivate) return false
        if (s.colorMode != ExpressiveColorMode.OLED) return false
        val host = AdBlockEngine.extractHost(url) ?: return false
        return host.contains("google.")
    }

    private fun isEffectiveDarkTheme(s: BrowserSettings, isPrivate: Boolean): Boolean {
        if (isPrivate) return true
        return when (s.colorMode) {
            ExpressiveColorMode.DARK, ExpressiveColorMode.DUSK, ExpressiveColorMode.OLED -> true
            ExpressiveColorMode.LIGHT -> false
            ExpressiveColorMode.SYSTEM -> {
                val nightMask = appContext.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                nightMask == Configuration.UI_MODE_NIGHT_YES
            }
        }
    }

    fun resetEverything() {
        settings = settingsStore.reset()
        dataStore.clearAll()
        faviconCache.clear()
        bookmarks = emptyList()
        history = emptyList()
        downloads = emptyList()
        tabPreviews = emptyMap()
        tabFavicons = emptyMap()
        extensions = extensionRepo.reset()
        clearBrowsingData(clearCookies = true, clearCache = true, clearHistory = true)
        webViews.values.forEach { it.destroy() }
        webViews.clear()
        val fresh = BrowserTab()
        tabs = listOf(fresh)
        tabGroups = emptyList()
        activeTabId = fresh.id
        notify("Vela a été réinitialisé")
    }

    fun getFaviconFor(url: String?, tabId: String? = null): ImageBitmap? {
        if (tabId != null) tabFavicons[tabId]?.let { return it }
        return faviconCache.get(url)
    }

    /** Captures a lightweight downscaled screenshot of the given (or active) tab for the visual tab grid. */
    fun captureTabPreview(tabId: String = activeTabId) {
        val tab = tabs.firstOrNull { it.id == tabId } ?: return
        if (tab.isHome) return
        val wv = webViews[tabId] ?: return
        if (wv.width <= 0 || wv.height <= 0) return
        runCatching {
            val targetWidth = 360
            val scale = targetWidth.toFloat() / wv.width.toFloat()
            val targetHeight = (wv.height * scale).toInt().coerceIn(220, 640)
            val bmp = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.RGB_565)
            val canvas = Canvas(bmp)
            canvas.scale(scale, scale)
            canvas.translate(-wv.scrollX.toFloat(), -wv.scrollY.toFloat())
            wv.draw(canvas)
            tabPreviews = tabPreviews + (tabId to bmp.asImageBitmap())
        }
    }

    fun getOrCreateWebView(tab: BrowserTab): WebView {
        webViews[tab.id]?.let { return it }
        val wv = createConfiguredWebView(tab.id, tab.isPrivate)
        webViews[tab.id] = wv
        // If this tab was restored from saved session, load its saved URL lazily!
        if (!tab.isHome && wv.url.isNullOrBlank()) {
            tabUrls[tab.id] = tab.url
            val headers = buildPrivacyHeaders(tab.isPrivate)
            if (headers.isEmpty()) wv.loadUrl(tab.url) else wv.loadUrl(tab.url, headers)
        }
        return wv
    }

    private val chromeMobileUserAgent: String by lazy {
        val raw = runCatching { WebSettings.getDefaultUserAgent(appContext) }.getOrDefault("")
        raw.replace("; wv)", ")")
            .replace(Regex("Version/\\d+\\.\\d+\\s+"), "")
            .ifBlank {
                "Mozilla/5.0 (Linux; Android 15; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
            }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createConfiguredWebView(tabId: String, isPrivate: Boolean): WebView {
        val wv = WebView(MutableContextWrapper(appContext)).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            isFocusable = true
            isFocusableInTouchMode = true
            // IMPORTANT: Keep default LAYER_TYPE_NONE so Chromium uses direct GPU compositing
            // (LAYER_TYPE_HARDWARE adds a second offscreen FBO copy per frame and slows down animations!)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false)
            }
            addJavascriptInterface(extensionBridge, "__velaBridge")
        }

        applySettingsToWebView(wv, settings, isPrivate)

        wv.setFindListener { activeMatchOrdinal, numberOfMatches, _ ->
            if (tabId == activeTabId) {
                findCurrentMatch = if (numberOfMatches > 0) activeMatchOrdinal + 1 else 0
                findTotalMatches = numberOfMatches
            }
        }

        wv.setOnLongClickListener {
            val hit = wv.hitTestResult
            when (hit.type) {
                WebView.HitTestResult.SRC_ANCHOR_TYPE,
                WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE,
                -> {
                    val url = hit.extra
                    if (!url.isNullOrBlank()) {
                        activeContextMenu = ContextMenuRequest(ContextMenuTargetType.LINK, url)
                        return@setOnLongClickListener true
                    }
                }

                WebView.HitTestResult.IMAGE_TYPE -> {
                    val url = hit.extra
                    if (!url.isNullOrBlank()) {
                        activeContextMenu = ContextMenuRequest(ContextMenuTargetType.IMAGE, url)
                        return@setOnLongClickListener true
                    }
                }
            }
            false
        }

        wv.setDownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
            enqueueDownload(url, userAgent, contentDisposition, mimetype)
        }

        wv.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val rawUrl = request.url.toString()
                if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) {
                    var processed = rawUrl
                    if (settings.stripTrackingParams) {
                        processed = AdBlockEngine.stripTrackingParameters(processed)
                    }
                    if (settings.httpsUpgrade) {
                        processed = AdBlockEngine.upgradeHttpsIfNeeded(processed)
                    }
                    // On Android 12+, UiModeManager already signals native prefers-color-scheme to Google;
                    // avoid cancelling/reloading in-page Google transitions (like Mode IA udm=50)!
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                        processed = applyGoogleColorSchemeParam(processed, isPrivate)
                    }
                    if (processed != rawUrl) {
                        view.loadUrl(processed, buildPrivacyHeaders(isPrivate))
                        return true
                    }
                    return false
                }
                // External schemes (mailto:, tel:, intent://)
                return runCatching {
                    val intent = if (rawUrl.startsWith("intent://")) {
                        Intent.parseUri(rawUrl, Intent.URI_INTENT_SCHEME)
                    } else {
                        Intent(Intent.ACTION_VIEW, Uri.parse(rawUrl))
                    }
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    appContext.startActivity(intent)
                    true
                }.getOrDefault(true)
            }

            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                if (request.isForMainFrame) return null
                val s = settingsSnapshot
                if (!s.adBlockEnabled && !s.blockTrackers) return null
                val reqUrl = request.url.toString()
                val currentUrl = tabUrls[tabId]
                val category = AdBlockEngine.evaluateRequest(
                    requestUrl = reqUrl,
                    pageUrl = currentUrl,
                    isMainFrame = false,
                    settings = s,
                )
                if (category != BlockCategory.NONE) {
                    queueBlockedStat(tabId, category)
                    return AdBlockEngine.createEmptyResponse()
                }
                return null
            }

            override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                val safeUrl = url ?: return
                tabUrls[tabId] = safeUrl
                updateTab(tabId) {
                    it.copy(
                        url = safeUrl,
                        isLoading = true,
                        progress = 15,
                        blockedOnPage = 0,
                        canGoBack = view.canGoBack(),
                        canGoForward = view.canGoForward(),
                    )
                }
                // Inject GPC & DOCUMENT_START extensions immediately
                injectScriptsForPage(view, safeUrl, RunAt.DOCUMENT_START)
                // Instant pure-black canvas on Google when browser theme is OLED (prevents grey flash)
                val tabObj = tabs.firstOrNull { it.id == tabId }
                if (isGoogleOledActive(settingsSnapshot, tabObj?.isPrivate == true, safeUrl)) {
                    injectGoogleOledScript(view, enable = true)
                }
            }

            override fun onPageFinished(view: WebView, url: String?) {
                val safeUrl = url ?: return
                tabUrls[tabId] = safeUrl
                val pageTitle = view.title?.takeIf { it.isNotBlank() } ?: (AdBlockEngine.extractHost(safeUrl) ?: safeUrl)
                updateTab(tabId) {
                    it.copy(
                        url = safeUrl,
                        title = pageTitle,
                        isLoading = false,
                        progress = 100,
                        canGoBack = view.canGoBack(),
                        canGoForward = view.canGoForward(),
                    )
                }
                // Record history & persist session only for non-private tabs
                val tab = tabs.firstOrNull { it.id == tabId }
                if (tab != null && !tab.isPrivate && (safeUrl.startsWith("http://") || safeUrl.startsWith("https://"))) {
                    recordHistory(pageTitle, safeUrl)
                    persistSession()
                }

                // Luminance-verified theme sync + lightweight top GPU blur (skipped on AI/chat pages for 120Hz animations!)
                val tabObj = tabs.firstOrNull { it.id == tabId }
                val wantDark = settingsSnapshot.forceDarkWebPages ||
                    isEffectiveDarkTheme(settingsSnapshot, tabObj?.isPrivate == true)
                val schemeValue = if (wantDark) "dark" else "light"
                val hostLower = (AdBlockEngine.extractHost(safeUrl) ?: "").lowercase()
                val isGoogleHost = hostLower.contains("google.")
                val isHeavyInteractiveAi = safeUrl.contains("udm=50") ||
                    hostLower.contains("gemini.google.") ||
                    hostLower.contains("chatgpt.com") ||
                    hostLower.contains("claude.ai")
                view.evaluateJavascript(
                    """
                    (function(){
                      try {
                        var m = document.querySelector('meta[name="color-scheme"]');
                        if (!m) { m = document.createElement('meta'); m.name = 'color-scheme'; (document.head||document.documentElement).appendChild(m); }
                        m.content = '$schemeValue';
                        document.documentElement.style.colorScheme = '$schemeValue';

                        var oldBot = document.getElementById('vela-real-blur-bottom');
                        if (oldBot) oldBot.remove();
                        var oldTop = document.getElementById('vela-real-blur-top');
                        if ($isHeavyInteractiveAi) {
                          if (oldTop) oldTop.remove();
                        } else if (!oldTop) {
                          var topBlur = document.createElement('div');
                          topBlur.id = 'vela-real-blur-top';
                          topBlur.style.cssText = 'position:fixed;top:0;left:0;right:0;height:14px;pointer-events:none;z-index:2147483646;will-change:transform;contain:strict;backdrop-filter:blur(8px);-webkit-backdrop-filter:blur(8px);-webkit-mask-image:linear-gradient(to bottom,rgba(0,0,0,1) 0%,rgba(0,0,0,0) 100%);mask-image:linear-gradient(to bottom,rgba(0,0,0,1) 0%,rgba(0,0,0,0) 100%);';
                          document.documentElement.appendChild(topBlur);
                        }

                        var oldTheme = document.getElementById('vela-theme-sync');
                        if (oldTheme) oldTheme.remove();

                        function parseLum(bg) {
                          if (!bg || bg === 'transparent' || bg === 'rgba(0, 0, 0, 0)') return null;
                          var match = bg.match(/rgba?\((\d+),\s*(\d+),\s*(\d+)/);
                          if (!match) return null;
                          return (0.299 * (+match[1]) + 0.587 * (+match[2]) + 0.114 * (+match[3])) / 255.0;
                        }
                        var lum = parseLum(getComputedStyle(document.body || document.documentElement).backgroundColor);
                        if (lum === null) lum = parseLum(getComputedStyle(document.documentElement).backgroundColor);
                        if (lum === null) lum = 1.0;

                        var wantDark = $wantDark;
                        var isGoogle = $isGoogleHost;
                        if (wantDark && lum > 0.55) {
                          var darkStyle = document.createElement('style');
                          darkStyle.id = 'vela-theme-sync';
                          darkStyle.textContent = 'html{filter:invert(0.92) hue-rotate(180deg)!important;background:#121212!important;}img,video,picture,svg,canvas,iframe{filter:invert(1) hue-rotate(180deg)!important;}';
                          (document.head||document.documentElement).appendChild(darkStyle);
                        } else if (!wantDark && isGoogle && lum < 0.35) {
                          var lightStyle = document.createElement('style');
                          lightStyle.id = 'vela-theme-sync';
                          lightStyle.textContent = 'html{filter:invert(1) hue-rotate(180deg) brightness(1.15) contrast(1.04)!important;background:#ffffff!important;}img,video,picture,svg,canvas,iframe{filter:invert(1) hue-rotate(180deg)!important;}';
                          (document.head||document.documentElement).appendChild(lightStyle);
                        }
                      } catch(e){}
                    })();
                    """.trimIndent(),
                    null,
                )

                // Pure OLED black theme for Google Search ONLY when browser colorMode == OLED
                injectGoogleOledScript(
                    view,
                    enable = isGoogleOledActive(settingsSnapshot, tabObj?.isPrivate == true, safeUrl),
                )

                // Inject cosmetic adblock CSS if site is not whitelisted
                if (!AdBlockEngine.isWhitelisted(safeUrl, settingsSnapshot)) {
                    AdBlockEngine.buildCosmeticScript(settingsSnapshot)?.let { script ->
                        view.evaluateJavascript(script, null)
                    }
                }
                // Inject DOCUMENT_END & DOCUMENT_IDLE extensions
                injectScriptsForPage(view, safeUrl, RunAt.DOCUMENT_END)
                injectScriptsForPage(view, safeUrl, RunAt.DOCUMENT_IDLE)
            }
        }

        wv.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, newProgress: Int) {
                val cur = tabs.firstOrNull { it.id == tabId }
                val nextLoading = newProgress in 1..99
                if (cur != null && cur.isLoading == nextLoading && kotlin.math.abs(cur.progress - newProgress) < 12 && newProgress != 100) {
                    return
                }
                updateTab(tabId) {
                    it.copy(
                        progress = newProgress,
                        isLoading = nextLoading,
                    )
                }
            }

            override fun onReceivedTitle(view: WebView, title: String?) {
                if (!title.isNullOrBlank()) {
                    updateTab(tabId) { it.copy(title = title) }
                }
            }

            override fun onReceivedIcon(view: WebView, icon: Bitmap?) {
                if (icon == null || icon.isRecycled) return
                val tab = tabs.firstOrNull { it.id == tabId }
                tabFavicons = tabFavicons + (tabId to icon.asImageBitmap())
                if (tab != null && !tab.isPrivate) {
                    faviconCache.put(view.url ?: tab.url, icon)
                }
            }

            override fun onShowFileChooser(
                webView: WebView,
                filePathCallback: ValueCallback<Array<Uri>>,
                fileChooserParams: FileChooserParams,
            ): Boolean {
                // Always clear any stale callback so Chromium never locks <input type="file">
                pendingFilePathCallback?.onReceiveValue(null)
                pendingFilePathCallback = filePathCallback

                val normalizedMimes = fileChooserParams.acceptTypes
                    .orEmpty()
                    .flatMap { it.split(",") }
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .mapNotNull { raw ->
                        when {
                            raw.contains("/") -> raw
                            raw.startsWith(".") -> MimeTypeMap.getSingleton()
                                .getMimeTypeFromExtension(raw.removePrefix(".").lowercase())
                            else -> null
                        }
                    }
                    .distinct()

                val baseIntent = Intent(Intent.ACTION_GET_CONTENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    type = if (normalizedMimes.size == 1) normalizedMimes.first() else "*/*"
                    if (normalizedMimes.size > 1) {
                        putExtra(Intent.EXTRA_MIME_TYPES, normalizedMimes.toTypedArray())
                    }
                    if (fileChooserParams.mode == FileChooserParams.MODE_OPEN_MULTIPLE) {
                        putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                    }
                }

                val chooserTitle = fileChooserParams.title?.takeIf { it.isNotBlank() } ?: "Sélectionner un fichier"
                val launched = onLaunchFileChooser?.invoke(Intent.createChooser(baseIntent, chooserTitle)) == true
                if (!launched) {
                    pendingFilePathCallback = null
                    filePathCallback.onReceiveValue(null)
                    return false
                }
                return true
            }
        }

        return wv
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun applySettingsToWebView(wv: WebView, s: BrowserSettings, isPrivate: Boolean) {
        wv.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = !isPrivate
            // Strip "; wv" & "Version/4.0" so Google Search & Gemini AI Mode serve the fast Chrome Mobile bundle!
            if (userAgentString.isNullOrBlank() || userAgentString.contains("; wv)")) {
                userAgentString = chromeMobileUserAgent
            }
            useWideViewPort = true
            loadWithOverviewMode = true
            builtInZoomControls = true
            displayZoomControls = false
            setSupportZoom(true)
            mediaPlaybackRequiresUserGesture = false
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            textZoom = s.textZoom
            loadsImagesAutomatically = true
            blockNetworkImage = false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                safeBrowsingEnabled = false
            }
            cacheMode = if (isPrivate) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
            if (isPrivate) {
                @Suppress("DEPRECATION")
                saveFormData = false
            }
        }
        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(wv, !s.blockThirdPartyCookies && !isPrivate)
        }
        if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
            val wantDark = s.forceDarkWebPages || isEffectiveDarkTheme(s, isPrivate)
            WebSettingsCompat.setAlgorithmicDarkeningAllowed(wv.settings, wantDark)
        }
        val bgColor = when {
            !isPrivate && s.colorMode == ExpressiveColorMode.OLED -> android.graphics.Color.BLACK
            s.forceDarkWebPages || isEffectiveDarkTheme(s, isPrivate) -> android.graphics.Color.parseColor("#1F1F1F")
            else -> android.graphics.Color.WHITE
        }
        wv.setBackgroundColor(bgColor)
    }

    /**
     * Pure GPU-native CSS OLED black (`#000000`) theme for Google Search — active ONLY when Vela's
     * colorMode == OLED (never classic Dark). Zero MutationObserver & zero per-frame getComputedStyle
     * so Gemini / Google AI Mode streaming animations stay buttery-smooth at 120Hz!
     */
    private fun injectGoogleOledScript(view: WebView, enable: Boolean) {
        if (!enable) {
            view.evaluateJavascript(
                """
                (function(){
                  try {
                    var s = document.getElementById('vela-google-oled');
                    if (s) s.remove();
                    if (window.__velaOledObs) { window.__velaOledObs.disconnect(); window.__velaOledObs = null; }
                  } catch(e){}
                })();
                """.trimIndent(),
                null,
            )
            return
        }
        view.evaluateJavascript(
            """
            (function(){
              try {
                if (window.__velaOledObs) { window.__velaOledObs.disconnect(); window.__velaOledObs = null; }
                var css = [
                  ':root, html, body {',
                  '  --XHUGZc: #000000 !important;',
                  '  --gS5jXb: #1a1a1a !important;',
                  '  --m3c2: #000000 !important;',
                  '  --m3c5: #000000 !important;',
                  '  --m3c6: #000000 !important;',
                  '  --m3c7: #0b0b0b !important;',
                  '  --m3c10: #000000 !important;',
                  '  --m3c11: #000000 !important;',
                  '  --m3c12: #000000 !important;',
                  '  --m3c15: #000000 !important;',
                  '  --m3c16: #000000 !important;',
                  '  --m3c17: #000000 !important;',
                  '  --m3c22: #0b0b0b !important;',
                  '  --gm3-sys-color-surface: #000000 !important;',
                  '  --gm3-sys-color-surface-dim: #000000 !important;',
                  '  --gm3-sys-color-surface-bright: #0a0a0a !important;',
                  '  --gm3-sys-color-surface-container-lowest: #000000 !important;',
                  '  --gm3-sys-color-surface-container-low: #000000 !important;',
                  '  --gm3-sys-color-surface-container: #000000 !important;',
                  '  --gm3-sys-color-surface-container-high: #0a0a0a !important;',
                  '  --gm3-sys-color-surface-container-highest: #111111 !important;',
                  '  --surface: #000000 !important;',
                  '  --bg-color: #000000 !important;',
                  '}',
                  'html, body, #main, #cnt, #rcnt, #center_col, #search, #rso, #topstuff, #botstuff,',
                  '#appbar, #hdtb, #sfcnt, #fbar, header, footer, main, nav, section, article, aside,',
                  '.sfbg, .minidiv, .Ww4FFb, .MjjYud, .mnr-c, .xpd, .kp-blk, .s8GCU,',
                  '.g, .tF2Cxc, .N54PNb, .hlcw0c, .dURPMd, .uEierd, .v7W49e, .sATSHe, .PmEWq, .P94G9b, .cUnQKe, .VjDLd,',
                  'g-card, g-inner-card, g-section-with-header, g-scrolling-carousel, g-expandable-container,',
                  'g-accordion-expander, g-more-link, c-wiz, video-voyager,',
                  '[role="main"], [role="banner"], [role="contentinfo"], [role="navigation"], [role="dialog"], [role="listbox"], [role="listitem"] {',
                  '  background-color: #000000 !important;',
                  '}',
                  '[data-vela-oled="bg"] { background-color: #000000 !important; }'
                ].join('\n');

                var styleEl = document.getElementById('vela-google-oled');
                if (!styleEl) {
                  styleEl = document.createElement('style');
                  styleEl.id = 'vela-google-oled';
                  (document.head || document.documentElement).appendChild(styleEl);
                }
                if (styleEl.textContent !== css) styleEl.textContent = css;

                // Chunked idle sweep ONLY on standard search/video/image tabs (never during AI Mode streaming!)
                var isAiMode = location.href.indexOf('udm=50') !== -1 || location.hostname.indexOf('gemini.') !== -1;
                if (!isAiMode && document.body && !document.body.__velaOledInit) {
                  document.body.__velaOledInit = true;
                  var scheduleIdle = window.requestIdleCallback || function(cb) { return setTimeout(cb, 120); };
                  var sweepChunked = function() {
                    try {
                      var nodes = document.body.querySelectorAll('div, section, article, li, a, g-card, g-inner-card, c-wiz, video-voyager');
                      var idx = 0;
                      var step = function() {
                        var end = Math.min(idx + 140, nodes.length);
                        for (; idx < end; idx++) {
                          var el = nodes[idx];
                          if (el.__velaOledDone || el.id === 'vela-real-blur-top') continue;
                          el.__velaOledDone = true;
                          var cs = getComputedStyle(el);
                          var bg = cs.backgroundColor;
                          if (!bg || bg === 'transparent' || bg === 'rgba(0, 0, 0, 0)' || bg === 'rgb(0, 0, 0)') continue;
                          var m = bg.match(/rgba?\((\d+),\s*(\d+),\s*(\d+)(?:,\s*([0-9.]+))?\)/);
                          if (!m) continue;
                          if (m[4] !== undefined && parseFloat(m[4]) < 0.75) continue;
                          var r = +m[1], g = +m[2], b = +m[3];
                          var maxC = Math.max(r, g, b), minC = Math.min(r, g, b);
                          if (maxC - minC <= 16 && maxC >= 8 && maxC <= 64) {
                            var role = el.getAttribute('role') || '';
                            var isPill = role === 'button' || role === 'combobox' || role === 'search' || (parseFloat(cs.borderRadius) >= 16 && el.offsetHeight > 0 && el.offsetHeight <= 56 && maxC >= 40);
                            if (!isPill) el.setAttribute('data-vela-oled', 'bg');
                          }
                        }
                        if (idx < nodes.length) scheduleIdle(step, { timeout: 500 });
                      };
                      scheduleIdle(step, { timeout: 400 });
                    } catch(e){}
                  };
                  sweepChunked();
                  // Re-sweep newly scrolled-in video/search cards only after scroll settles (passive, 0 jank)
                  var scrollTimer = null;
                  window.addEventListener('scroll', function() {
                    if (scrollTimer) clearTimeout(scrollTimer);
                    scrollTimer = setTimeout(sweepChunked, 450);
                  }, { passive: true });
                }
              } catch(e){}
            })();
            """.trimIndent(),
            null,
        )
    }

    private fun buildPrivacyHeaders(isPrivate: Boolean = activeTab.isPrivate): Map<String, String> {
        val headers = mutableMapOf<String, String>()
        val wantDark = settings.forceDarkWebPages || isEffectiveDarkTheme(settings, isPrivate)
        headers["Sec-CH-Prefers-Color-Scheme"] = if (wantDark) "dark" else "light"
        if (settings.sendGpcAndDnt) {
            headers["DNT"] = "1"
            headers["Sec-GPC"] = "1"
        }
        return headers
    }

    private fun injectScriptsForPage(view: WebView, url: String, runAt: RunAt) {
        if (runAt == RunAt.DOCUMENT_START && settings.sendGpcAndDnt) {
            view.evaluateJavascript(
                "try{Object.defineProperty(navigator,'globalPrivacyControl',{value:true,configurable:true});}catch(e){}",
                null,
            )
        }
        extensions.filter { it.enabled }.forEach { ext ->
            ext.contentScripts.filter { it.runAt == runAt }.forEach { cs ->
                if (ExtensionRepository.urlMatches(url, cs.matches, cs.excludeMatches)) {
                    val code = ExtensionRepository.buildInjectableScript(ext, cs)
                    if (code.isNotBlank()) {
                        view.evaluateJavascript(code, null)
                    }
                }
            }
        }
    }

    private fun queueBlockedStat(tabId: String, category: BlockCategory) {
        when (category) {
            BlockCategory.AD -> pendingAdBlocks.incrementAndGet()
            BlockCategory.TRACKER -> pendingTrackerBlocks.incrementAndGet()
            BlockCategory.NONE -> return
        }
        pendingPerTabBlocks.computeIfAbsent(tabId) { AtomicInteger(0) }.incrementAndGet()
        if (!flushScheduled) {
            flushScheduled = true
            mainHandler.postDelayed({ flushBlockedStats() }, 400L)
        }
    }

    private fun flushBlockedStats() {
        flushScheduled = false
        val ads = pendingAdBlocks.getAndSet(0)
        val trackers = pendingTrackerBlocks.getAndSet(0)
        if (ads > 0 || trackers > 0) {
            val next = settings.copy(
                totalBlockedAds = settings.totalBlockedAds + ads,
                totalBlockedTrackers = settings.totalBlockedTrackers + trackers,
            )
            settings = next
            settingsSnapshot = next
            settingsStore.save(next)
        }
        if (pendingPerTabBlocks.isNotEmpty()) {
            val snapshot = HashMap<String, Int>()
            pendingPerTabBlocks.forEach { (id, counter) ->
                val count = counter.getAndSet(0)
                if (count > 0) snapshot[id] = count
            }
            if (snapshot.isNotEmpty()) {
                tabs = tabs.map { t ->
                    val add = snapshot[t.id] ?: 0
                    if (add > 0) t.copy(blockedOnPage = t.blockedOnPage + add) else t
                }
            }
        }
    }

    private fun updateTab(tabId: String, transform: (BrowserTab) -> BrowserTab) {
        tabs = tabs.map { if (it.id == tabId) transform(it) else it }
    }

    /**
     * Appends Google's native server-side color scheme query parameter (`cs=0` Light / `cs=1` Dark)
     * to Google Search URLs so Google renders true native pure-white or native dark HTML directly!
     */
    private fun applyGoogleColorSchemeParam(url: String, isPrivate: Boolean): String {
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return url
        val host = uri.host?.lowercase() ?: return url
        val path = uri.path?.lowercase() ?: ""
        if (!host.contains("google.") || !path.startsWith("/search")) return url
        val wantDark = settings.forceDarkWebPages || isEffectiveDarkTheme(settings, isPrivate)
        val desiredCs = if (wantDark) "1" else "0"
        if (uri.getQueryParameter("cs") == desiredCs) return url

        val builder = uri.buildUpon().clearQuery()
        for (name in uri.queryParameterNames) {
            if (name != "cs") {
                uri.getQueryParameters(name).forEach { v -> builder.appendQueryParameter(name, v) }
            }
        }
        builder.appendQueryParameter("cs", desiredCs)
        return builder.build().toString()
    }

    fun navigate(rawInput: String, tabId: String = activeTabId) {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return

        val tab = tabs.firstOrNull { it.id == tabId } ?: return
        var targetUrl = resolveInputToUrl(trimmed)
        if (settings.stripTrackingParams) {
            targetUrl = AdBlockEngine.stripTrackingParameters(targetUrl)
        }
        if (settings.httpsUpgrade) {
            targetUrl = AdBlockEngine.upgradeHttpsIfNeeded(targetUrl)
        }
        targetUrl = applyGoogleColorSchemeParam(targetUrl, tab.isPrivate)

        tabUrls[tabId] = targetUrl
        updateTab(tabId) {
            it.copy(url = targetUrl, title = AdBlockEngine.extractHost(targetUrl) ?: targetUrl, isLoading = true, progress = 10)
        }
        val wv = getOrCreateWebView(tab)
        val headers = buildPrivacyHeaders(tab.isPrivate)
        if (headers.isEmpty()) wv.loadUrl(targetUrl) else wv.loadUrl(targetUrl, headers)
    }

    private fun resolveInputToUrl(input: String): String {
        if (input.startsWith("http://", ignoreCase = true) || input.startsWith("https://", ignoreCase = true)) {
            return input
        }
        val looksLikeDomain = !input.contains(" ") && input.contains(".") && !input.startsWith(".") && !input.endsWith(".")
        return if (looksLikeDomain) {
            "https://$input"
        } else {
            settings.searchEngine.buildQueryUrl(input, settings.customSearchUrl)
        }
    }

    fun createNewTab(url: String = "", isPrivate: Boolean = false, select: Boolean = true): BrowserTab {
        val newTab = BrowserTab(
            url = url,
            title = if (url.isBlank()) (if (isPrivate) "Onglet privé" else "Nouvel onglet") else (AdBlockEngine.extractHost(url) ?: url),
            isPrivate = isPrivate,
        )
        tabs = tabs + newTab
        if (select) activeTabId = newTab.id
        if (!isPrivate) persistSession()
        if (url.isNotBlank()) {
            navigate(url, newTab.id)
        }
        return newTab
    }

    fun selectTab(tabId: String) {
        if (tabs.any { it.id == tabId }) {
            captureTabPreview(activeTabId)
            activeTabId = tabId
            syncAppNightMode(settings, activeTab.isPrivate)
            readerArticle = null
            findInPageActive = false
            persistSession()
        }
    }

    fun switchAdjacentTab(delta: Int) {
        if (tabs.size <= 1) return
        val idx = tabs.indexOfFirst { it.id == activeTabId }
        if (idx == -1) return
        val nextIdx = (idx + delta).mod(tabs.size)
        selectTab(tabs[nextIdx].id)
    }

    fun goHome() {
        readerArticle = null
        findInPageActive = false
        updateTab(activeTabId) {
            it.copy(
                url = "",
                title = if (it.isPrivate) "Onglet privé" else "Nouvel onglet",
                isLoading = false,
                progress = 100,
            )
        }
    }

    fun closeTab(tabId: String) {
        val closing = tabs.firstOrNull { it.id == tabId } ?: return
        if (!closing.isPrivate && !closing.isHome) {
            lastClosedTab = closing
        }
        webViews.remove(tabId)?.apply {
            stopLoading()
            destroy()
        }
        tabPreviews = tabPreviews - tabId
        tabFavicons = tabFavicons - tabId
        val remaining = tabs.filterNot { it.id == tabId }
        val activeGroupIds = remaining.mapNotNull { it.groupId }.toSet()
        tabGroups = tabGroups.filter { it.id in activeGroupIds }
        if (closing.isPrivate && remaining.none { it.isPrivate }) {
            // Wipe ephemeral private session data
            CookieManager.getInstance().removeSessionCookies(null)
            WebStorage.getInstance().deleteAllData()
        }
        if (remaining.isEmpty()) {
            val fresh = BrowserTab()
            tabs = listOf(fresh)
            activeTabId = fresh.id
        } else {
            tabs = remaining
            if (activeTabId == tabId) {
                activeTabId = remaining.last().id
            }
        }
        if (!closing.isPrivate && !closing.isHome) {
            notify("Onglet fermé", actionLabel = "Annuler") {
                undoCloseTab()
            }
        }
        persistSession()
    }

    fun undoCloseTab() {
        val tab = lastClosedTab ?: return
        lastClosedTab = null
        createNewTab(url = tab.url, isPrivate = false, select = true)
    }

    fun closeAllTabs(privateOnly: Boolean = false) {
        val toClose = if (privateOnly) tabs.filter { it.isPrivate } else tabs
        toClose.forEach { t ->
            webViews.remove(t.id)?.apply {
                stopLoading()
                destroy()
            }
        }
        val remaining = if (privateOnly) tabs.filterNot { it.isPrivate } else emptyList()
        if (privateOnly) {
            CookieManager.getInstance().removeSessionCookies(null)
        }
        if (remaining.isEmpty()) {
            val fresh = BrowserTab()
            tabs = listOf(fresh)
            activeTabId = fresh.id
        } else {
            tabs = remaining
            if (tabs.none { it.id == activeTabId }) {
                activeTabId = remaining.last().id
            }
        }
    }

    fun goBack(): Boolean {
        if (readerArticle != null) {
            readerArticle = null
            return true
        }
        if (findInPageActive) {
            closeFindInPage()
            return true
        }
        val wv = webViews[activeTabId]
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
            return true
        }
        if (!activeTab.isHome) {
            updateTab(activeTabId) { it.copy(url = "", title = if (it.isPrivate) "Onglet privé" else "Nouvel onglet", isLoading = false, progress = 100) }
            return true
        }
        return false
    }

    fun goForward() {
        webViews[activeTabId]?.takeIf { it.canGoForward() }?.goForward()
    }

    fun reloadOrStop() {
        val wv = webViews[activeTabId] ?: return
        if (activeTab.isLoading) wv.stopLoading() else wv.reload()
    }

    fun toggleDesktopMode() {
        val tab = activeTab
        val nextDesktop = !tab.isDesktopMode
        updateTab(tab.id) { it.copy(isDesktopMode = nextDesktop) }
        val wv = webViews[tab.id] ?: return
        wv.settings.userAgentString = if (nextDesktop) {
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
        } else {
            chromeMobileUserAgent
        }
        wv.settings.useWideViewPort = true
        wv.reload()
        notify(if (nextDesktop) "Version ordinateur activée" else "Version mobile activée")
    }

    fun toggleCurrentSiteWhitelist() {
        val host = AdBlockEngine.extractHost(activeTab.url) ?: return
        val nextSet = if (host in settings.adBlockWhitelist) {
            settings.adBlockWhitelist - host
        } else {
            settings.adBlockWhitelist + host
        }
        updateSettings { it.copy(adBlockWhitelist = nextSet) }
        webViews[activeTabId]?.reload()
        notify(if (host in nextSet) "Bouclier désactivé pour $host" else "Bouclier réactivé pour $host")
    }

    fun isCurrentPageBookmarked(): Boolean =
        activeTab.url.isNotBlank() && bookmarks.any { it.url == activeTab.url }

    fun toggleBookmarkCurrentPage() {
        val url = activeTab.url
        if (url.isBlank()) return
        val existing = bookmarks.firstOrNull { it.url == url }
        bookmarks = if (existing != null) {
            notify("Retiré des favoris")
            bookmarks.filterNot { it.id == existing.id }
        } else {
            notify("Ajouté aux favoris")
            listOf(BookmarkItem(title = activeTab.title, url = url)) + bookmarks
        }
        dataStore.saveBookmarks(bookmarks)
    }

    fun deleteBookmark(id: String) {
        bookmarks = bookmarks.filterNot { it.id == id }
        dataStore.saveBookmarks(bookmarks)
    }

    private fun recordHistory(title: String, url: String) {
        val deduped = history.filterNot { it.url == url }
        history = (listOf(HistoryEntry(title = title, url = url)) + deduped).take(500)
        dataStore.saveHistory(history)
    }

    fun deleteHistoryEntry(id: String) {
        history = history.filterNot { it.id == id }
        dataStore.saveHistory(history)
    }

    fun clearHistory() {
        history = emptyList()
        dataStore.clearHistory()
        notify("Historique effacé")
    }

    fun clearBrowsingData(clearCookies: Boolean, clearCache: Boolean, clearHistory: Boolean) {
        if (clearCookies) {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
            WebStorage.getInstance().deleteAllData()
        }
        if (clearCache) {
            webViews.values.forEach { it.clearCache(true) }
        }
        if (clearHistory) {
            history = emptyList()
            dataStore.clearHistory()
        }
        notify("Données de navigation effacées")
    }

    // --- Extensions management ---

    fun toggleExtension(id: String, enabled: Boolean) {
        extensions = extensions.map { if (it.id == id) it.copy(enabled = enabled) else it }
        extensionRepo.saveExtensions(extensions)
    }

    fun addExtension(ext: VelaExtension) {
        extensions = extensions + ext
        extensionRepo.saveExtensions(extensions)
        notify("Extension « ${ext.name} » installée")
    }

    fun deleteExtension(id: String) {
        extensions = extensions.filterNot { it.id == id && !it.isBuiltIn }
        extensionRepo.saveExtensions(extensions)
        notify("Extension supprimée")
    }

    // --- Find in page ---

    fun updateFindQuery(query: String) {
        findQuery = query
        val wv = webViews[activeTabId] ?: return
        if (query.isBlank()) {
            wv.clearMatches()
            findCurrentMatch = 0
            findTotalMatches = 0
        } else {
            wv.findAllAsync(query)
        }
    }

    fun findNext(forward: Boolean) {
        webViews[activeTabId]?.findNext(forward)
    }

    fun closeFindInPage() {
        findInPageActive = false
        findQuery = ""
        findCurrentMatch = 0
        findTotalMatches = 0
        webViews[activeTabId]?.clearMatches()
    }

    // --- Audio Page Reader (On-device TTS) ---

    fun startAudioReadingCurrentPage() {
        val tab = activeTab
        val wv = webViews[tab.id] ?: return
        val js = """
            (function(){
              var root = document.querySelector('article') || document.querySelector('main') || document.body;
              var nodes = root ? root.querySelectorAll('p, h1, h2, h3, li') : [];
              var out = [];
              for (var i = 0; i < nodes.length; i++) {
                var t = (nodes[i].innerText || '').trim();
                if (t.length > 30) out.push(t);
                if (out.length >= 80) break;
              }
              return JSON.stringify(out);
            })();
        """.trimIndent()
        wv.evaluateJavascript(js) { raw ->
            val parsed = runCatching {
                val unquoted = org.json.JSONTokener(raw).nextValue() as? String ?: return@runCatching emptyList()
                val arr = org.json.JSONArray(unquoted)
                buildList {
                    for (i in 0 until arr.length()) add(arr.optString(i))
                }
            }.getOrDefault(emptyList())
            if (parsed.isEmpty()) {
                notify("Aucun texte lisible trouvé sur cette page")
            } else {
                audioPlayer.startReading(tab.title, parsed)
            }
        }
    }

    // --- Reader Mode ---

    fun extractReaderMode() {
        val tab = activeTab
        val wv = webViews[tab.id] ?: return
        val js = """
            (function(){
              var root = document.querySelector('article') || document.querySelector('main') || document.body;
              var nodes = root ? root.querySelectorAll('p, h1, h2, h3, li') : [];
              var out = [];
              for (var i = 0; i < nodes.length; i++) {
                var t = (nodes[i].innerText || '').trim();
                if (t.length > 35) out.push(t);
                if (out.length >= 80) break;
              }
              return JSON.stringify(out);
            })();
        """.trimIndent()
        wv.evaluateJavascript(js) { raw ->
            val parsed = runCatching {
                val unquoted = org.json.JSONTokener(raw).nextValue() as? String ?: return@runCatching emptyList()
                val arr = org.json.JSONArray(unquoted)
                buildList {
                    for (i in 0 until arr.length()) add(arr.optString(i))
                }
            }.getOrDefault(emptyList())
            if (parsed.isEmpty()) {
                notify("Aucun article détecté sur cette page")
            } else {
                readerArticle = ReaderArticle(title = tab.title, url = tab.url, paragraphs = parsed)
            }
        }
    }

    // --- Clipboard, Share, Download ---

    fun createNewTabInGroup(groupId: String, isPrivate: Boolean = false): BrowserTab {
        val newTab = BrowserTab(
            title = if (isPrivate) "Onglet privé" else "Nouvel onglet",
            isPrivate = isPrivate,
            groupId = groupId,
        )
        tabs = tabs + newTab
        activeTabId = newTab.id
        return newTab
    }

    fun groupTabs(sourceTabId: String, targetTabId: String) {
        if (sourceTabId == targetTabId) return
        val source = tabs.firstOrNull { it.id == sourceTabId } ?: return
        val target = tabs.firstOrNull { it.id == targetTabId } ?: return
        if (source.isPrivate != target.isPrivate) return

        val existingGroupId = target.groupId ?: source.groupId
        val finalGroupId = if (existingGroupId != null && tabGroups.any { it.id == existingGroupId }) {
            existingGroupId
        } else {
            val paletteColors = listOf(
                0xFF4F52D6L, 0xFF006E9CL, 0xFF1F7A3EL, 0xFFB84C19L,
                0xFF9A3E82L, 0xFFD97706L, 0xFF0F766EL, 0xFFDC2626L,
            )
            val color = paletteColors[tabGroups.size % paletteColors.size]
            val newGroup = TabGroup(
                name = "Groupe ${tabGroups.size + 1}",
                colorArgb = color,
            )
            tabGroups = tabGroups + newGroup
            newGroup.id
        }

        tabs = tabs.map { t ->
            if (t.id == sourceTabId || t.id == targetTabId) t.copy(groupId = finalGroupId) else t
        }
        val activeGroupIds = tabs.mapNotNull { it.groupId }.toSet()
        tabGroups = tabGroups.filter { it.id in activeGroupIds }
        persistSession()
        notify("Onglets regroupés")
    }

    fun updateTabGroup(groupId: String, name: String, colorArgb: Long) {
        tabGroups = tabGroups.map { g ->
            if (g.id == groupId) g.copy(name = name.ifBlank { g.name }, colorArgb = colorArgb) else g
        }
        persistSession()
    }

    fun removeTabFromGroup(tabId: String) {
        tabs = tabs.map { if (it.id == tabId) it.copy(groupId = null) else it }
        val activeGroupIds = tabs.mapNotNull { it.groupId }.toSet()
        tabGroups = tabGroups.filter { it.id in activeGroupIds }
        persistSession()
    }

    fun ungroupAll(groupId: String) {
        tabs = tabs.map { if (it.groupId == groupId) it.copy(groupId = null) else it }
        tabGroups = tabGroups.filterNot { it.id == groupId }
        persistSession()
        notify("Groupe dissous")
    }

    fun openSneakPeek(url: String) {
        if (url.isNotBlank()) {
            sneakPeekUrl = url
        }
    }

    /** Loads a preview ImageBitmap asynchronously for the immersive Image long-press sheet. */
    fun loadImagePreview(imageUrl: String, onResult: (ImageBitmap?) -> Unit) {
        ioExecutor.execute {
            val bmp = runCatching {
                val bytes = if (imageUrl.startsWith("data:", ignoreCase = true)) {
                    val b64 = imageUrl.substringAfter("base64,", "")
                    Base64.decode(b64, Base64.DEFAULT)
                } else {
                    val conn = (URL(imageUrl).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 6000
                        readTimeout = 8000
                        val cookies = CookieManager.getInstance().getCookie(imageUrl)
                        if (!cookies.isNullOrBlank()) setRequestProperty("Cookie", cookies)
                        setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36")
                    }
                    conn.inputStream.use { it.readBytes() }.also { conn.disconnect() }
                }
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                var sample = 1
                while (opts.outWidth / sample > 1080 || opts.outHeight / sample > 1080) {
                    sample *= 2
                }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
                    ?.asImageBitmap()
            }.getOrNull()
            mainHandler.post { onResult(bmp) }
        }
    }

    fun copyImageToClipboard(imageUrl: String) {
        notify("Copie de l'image…")
        ioExecutor.execute {
            runCatching {
                val dir = File(appContext.cacheDir, "clipboard_images").apply { mkdirs() }
                // Clean old temp files
                dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(5)?.forEach { it.delete() }

                val (bytes, ext) = if (imageUrl.startsWith("data:", ignoreCase = true)) {
                    val mime = imageUrl.substringAfter("data:").substringBefore(";").lowercase()
                    val b64 = imageUrl.substringAfter("base64,", "")
                    val decoded = Base64.decode(b64, Base64.DEFAULT)
                    val extension = when {
                        mime.contains("png") -> "png"
                        mime.contains("webp") -> "webp"
                        mime.contains("gif") -> "gif"
                        else -> "jpg"
                    }
                    decoded to extension
                } else {
                    val conn = (URL(imageUrl).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 8000
                        readTimeout = 10000
                        val cookies = CookieManager.getInstance().getCookie(imageUrl)
                        if (!cookies.isNullOrBlank()) setRequestProperty("Cookie", cookies)
                        setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36")
                    }
                    val contentType = conn.contentType?.lowercase().orEmpty()
                    val data = conn.inputStream.use { it.readBytes() }
                    conn.disconnect()
                    val extension = when {
                        contentType.contains("png") || imageUrl.endsWith(".png", true) -> "png"
                        contentType.contains("webp") || imageUrl.endsWith(".webp", true) -> "webp"
                        contentType.contains("gif") || imageUrl.endsWith(".gif", true) -> "gif"
                        else -> "jpg"
                    }
                    data to extension
                }

                val outFile = File(dir, "vela_img_${System.currentTimeMillis()}.$ext")
                outFile.writeBytes(bytes)
                val uri = FileProvider.getUriForFile(
                    appContext,
                    "${appContext.packageName}.fileprovider",
                    outFile,
                )
                mainHandler.post {
                    val cm = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newUri(appContext.contentResolver, "Image", uri))
                    notify("Image copiée dans le presse-papiers")
                }
            }.onFailure {
                mainHandler.post {
                    notify("Impossible de copier l'image")
                }
            }
        }
    }

    fun copyToClipboard(label: String, text: String) {
        val cm = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        notify("Copié dans le presse-papiers")
    }

    fun getClipboardUrl(): String? {
        val cm = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val text = cm.primaryClip?.getItemAt(0)?.coerceToText(appContext)?.toString()?.trim() ?: return null
        return text.takeIf { it.startsWith("http://") || it.startsWith("https://") }
    }

    fun shareText(text: String, title: String = "Partager") {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        appContext.startActivity(chooser)
    }

    fun enqueueDownload(
        url: String,
        userAgent: String? = null,
        contentDisposition: String? = null,
        mimetype: String? = null,
    ) {
        runCatching {
            val fileName = URLUtil.guessFileName(url, contentDisposition, mimetype)
            val request = DownloadManager.Request(Uri.parse(url)).apply {
                setTitle(fileName)
                setDescription("Téléchargement via Vela")
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                if (!userAgent.isNullOrBlank()) addRequestHeader("User-Agent", userAgent)
                val cookies = CookieManager.getInstance().getCookie(url)
                if (!cookies.isNullOrBlank()) addRequestHeader("Cookie", cookies)
            }
            val dm = appContext.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val id = dm.enqueue(request)
            downloads = listOf(DownloadRecord(fileName = fileName, url = url, systemDownloadId = id)) + downloads
            dataStore.saveDownloads(downloads)
            notify("Téléchargement démarré : $fileName")
        }.onFailure {
            notify("Impossible de lancer le téléchargement")
        }
    }

    fun deleteDownloadRecord(id: String) {
        downloads = downloads.filterNot { it.id == id }
        dataStore.saveDownloads(downloads)
    }

    fun dispose() {
        persistSession()
        settingsStore.save(settings)
        audioPlayer.dispose()
        webViews.values.forEach { it.destroy() }
        webViews.clear()
    }
}
