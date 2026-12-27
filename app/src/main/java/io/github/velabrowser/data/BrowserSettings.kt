package io.github.velabrowser.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import io.github.expressivekit.theme.ExpressiveColorMode
import io.github.expressivekit.theme.ExpressivePalette
import io.github.expressivekit.theme.ExpressivePalettes
import org.json.JSONArray
import org.json.JSONObject

enum class ToolbarPosition(val label: String) {
    BOTTOM("En bas (recommandé)"),
    TOP("En haut"),
}

enum class AddressBarStyle(val label: String, val description: String) {
    FLOATING_PILL("Pilule flottante", "Barre détachée M3E avec flou progressif"),
    DOCKED("Barre ancrée", "Barre pleine largeur bord-à-bord"),
}

enum class MotionPreference(val label: String, val description: String) {
    EXPRESSIVE("Expressif", "Ressorts M3E complets, morphing et flou progressif"),
    BALANCED("Équilibré", "Transitions rapides et fluides"),
    CALM("Calme", "Animations minimales, économie d'énergie"),
}

enum class SearchEngine(
    val id: String,
    val label: String,
    val searchUrlTemplate: String,
    val privacyNote: String,
) {
    DUCKDUCKGO("ddg", "DuckDuckGo", "https://duckduckgo.com/?q=%s", "Sans suivi par défaut"),
    STARTPAGE("startpage", "Startpage", "https://www.startpage.com/sp/search?query=%s", "Résultats Google sans profilage"),
    QWANT("qwant", "Qwant", "https://www.qwant.com/?q=%s", "Moteur européen respectueux"),
    BRAVE("brave", "Brave Search", "https://search.brave.com/search?q=%s", "Index indépendant"),
    ECOSIA("ecosia", "Ecosia", "https://www.ecosia.org/search?q=%s", "Écologique"),
    GOOGLE("google", "Google", "https://www.google.com/search?q=%s", "Standard"),
    CUSTOM("custom", "Personnalisé", "https://duckduckgo.com/?q=%s", "URL avec %s"),
    ;

    fun buildQueryUrl(query: String, customTemplate: String): String {
        val encoded = android.net.Uri.encode(query)
        val template = if (this == CUSTOM && customTemplate.contains("%s")) customTemplate else searchUrlTemplate
        return template.replace("%s", encoded)
    }

    companion object {
        fun fromId(id: String): SearchEngine = entries.firstOrNull { it.id == id } ?: DUCKDUCKGO
    }
}

/** Actions available in the Long-Press Link context menu. */
enum class LinkMenuAction(val id: String, val label: String) {
    SNEAK_PEEK("sneak_peek", "Aperçu rapide (Sneak Peek)"),
    OPEN_NEW_TAB("open_new_tab", "Ouvrir dans un nouvel onglet"),
    OPEN_BACKGROUND("open_bg", "Ouvrir en arrière-plan"),
    OPEN_PRIVATE("open_private", "Ouvrir en onglet privé"),
    COPY_LINK("copy_link", "Copier l'adresse du lien"),
    SHARE_LINK("share_link", "Partager le lien"),
    DOWNLOAD_LINK("download_link", "Télécharger la cible"),
    ;

    companion object {
        fun fromId(id: String): LinkMenuAction? = entries.firstOrNull { it.id == id }
    }
}

/** Actions available in the Long-Press Image context menu. */
enum class ImageMenuAction(val id: String, val label: String) {
    COPY_IMAGE("copy_image", "Copier l'image"),
    OPEN_IMAGE("open_image", "Ouvrir l'image dans un onglet"),
    DOWNLOAD_IMAGE("download_image", "Télécharger l'image"),
    COPY_IMAGE_URL("copy_image_url", "Copier l'URL de l'image"),
    SHARE_IMAGE("share_image", "Partager l'image"),
    ;

    companion object {
        fun fromId(id: String): ImageMenuAction? = entries.firstOrNull { it.id == id }
    }
}

/** Actions available in the Main Overflow Menu (⋮). Can be pinned as top icon buttons, reordered, or hidden. */
enum class MainMenuAction(val id: String, val label: String) {
    HOME("home", "Revenir à l'accueil"),
    BOOKMARK_TOGGLE("bookmark_toggle", "Ajouter aux favoris"),
    RELOAD("reload", "Actualiser"),
    COPY_URL("copy_url", "Copier l'URL"),
    FORWARD("forward", "Page suivante"),
    NEW_TAB("new_tab", "Nouvel onglet"),
    NEW_PRIVATE_TAB("new_private_tab", "Nouvel onglet privé"),
    BOOKMARKS("bookmarks", "Favoris"),
    HISTORY("history", "Historique"),
    DOWNLOADS("downloads", "Téléchargements"),
    EXTENSIONS("extensions", "Extensions"),
    FIND_IN_PAGE("find_in_page", "Rechercher dans la page"),
    DESKTOP_MODE("desktop_mode", "Version ordinateur"),
    READER_MODE("reader_mode", "Mode lecture"),
    LISTEN_PAGE("listen_page", "Écouter la page"),
    FORCE_DARK("force_dark", "Mode sombre forcé"),
    SHARE("share", "Partager"),
    SETTINGS("settings", "Paramètres"),
    ;

    companion object {
        fun fromId(id: String): MainMenuAction? = entries.firstOrNull { it.id == id }
    }
}

enum class ToolbarVerticalSwipeAction(val label: String) {
    OPEN_TABS("Ouvrir les onglets"),
    NEW_TAB("Nouvel onglet"),
    GO_HOME("Revenir à l'accueil"),
    RELOAD("Actualiser"),
    CLOSE_TAB("Fermer l'onglet"),
    NONE("Désactivé"),
}

enum class ToolbarDoubleTapAction(val label: String) {
    COPY_URL("Copier l'URL"),
    RELOAD("Actualiser"),
    BOOKMARK("Favori"),
    READER_MODE("Mode lecture"),
    NONE("Désactivé"),
}

enum class BookmarkDisplayStyle(val label: String) {
    ICON_ONLY("Icône seule"),
    ICON_TITLE("Icône + Titre"),
    ICON_URL("Icône + Lien"),
    LIST_FULL("Liste complète"),
}

enum class BookmarkTileSize(val label: String) {
    SMALL("Petit"),
    MEDIUM("Moyen"),
    LARGE("Grand"),
}

@Immutable
data class MenuItemEntry(
    val id: String,
    val enabled: Boolean = true,
    val pinned: Boolean = false,
)

@Immutable
data class BrowserSettings(
    val onboardingCompleted: Boolean = false,
    val languageCode: String = "system",
    // Appearance
    val colorMode: ExpressiveColorMode = ExpressiveColorMode.SYSTEM,
    val paletteId: String = ExpressivePalettes.Cobalt.id,
    val dynamicColor: Boolean = true,
    val motionPreference: MotionPreference = MotionPreference.EXPRESSIVE,
    val hapticsEnabled: Boolean = true,
    val toolbarPosition: ToolbarPosition = ToolbarPosition.BOTTOM,
    val addressBarStyle: AddressBarStyle = AddressBarStyle.FLOATING_PILL,
    val autoHideToolbar: Boolean = false,
    val swipeUrlToSwitchTabs: Boolean = true,
    val swipeTabsToClose: Boolean = true,
    val openSearchOnNewTab: Boolean = true,
    val toolbarVerticalSwipeAction: ToolbarVerticalSwipeAction = ToolbarVerticalSwipeAction.OPEN_TABS,
    val toolbarSwipeDownAction: ToolbarVerticalSwipeAction = ToolbarVerticalSwipeAction.RELOAD,
    // Default NONE so single-tap on the URL bar is 0ms instant (double-tap requires waiting 300ms)
    val toolbarDoubleTapAction: ToolbarDoubleTapAction = ToolbarDoubleTapAction.NONE,
    val bookmarkDisplayStyle: BookmarkDisplayStyle = BookmarkDisplayStyle.ICON_TITLE,
    val bookmarkTileSize: BookmarkTileSize = BookmarkTileSize.MEDIUM,
    val textZoom: Int = 100,
    val forceDarkWebPages: Boolean = false,
    val pullToRefresh: Boolean = true,
    // Search
    val searchEngine: SearchEngine = SearchEngine.DUCKDUCKGO,
    val customSearchUrl: String = "https://duckduckgo.com/?q=%s",
    // Privacy & AdBlock (100% local, zero telemetry)
    val adBlockEnabled: Boolean = true,
    val blockTrackers: Boolean = true,
    val cosmeticFiltering: Boolean = true,
    val blockCookieBanners: Boolean = true,
    val stripTrackingParams: Boolean = true,
    val httpsUpgrade: Boolean = true,
    val blockThirdPartyCookies: Boolean = true,
    val sendGpcAndDnt: Boolean = true,
    val adBlockWhitelist: Set<String> = emptySet(),
    val customBlockDomains: Set<String> = emptySet(),
    val totalBlockedAds: Long = 0L,
    val totalBlockedTrackers: Long = 0L,
    // Customizable Menus (order + visibility)
    val linkMenuItems: List<MenuItemEntry> = defaultLinkMenu(),
    val imageMenuItems: List<MenuItemEntry> = defaultImageMenu(),
    val mainMenuItems: List<MenuItemEntry> = defaultMainMenu(),
) {
    val palette: ExpressivePalette
        get() = ExpressivePalettes.All.firstOrNull { it.id == paletteId } ?: ExpressivePalettes.Cobalt

    companion object {
        private val DEFAULT_PINNED_MAIN_IDS = setOf(
            MainMenuAction.HOME.id,
            MainMenuAction.BOOKMARK_TOGGLE.id,
            MainMenuAction.RELOAD.id,
            MainMenuAction.COPY_URL.id,
            MainMenuAction.SETTINGS.id,
        )

        fun defaultLinkMenu(): List<MenuItemEntry> = LinkMenuAction.entries.map { MenuItemEntry(it.id, true) }
        fun defaultImageMenu(): List<MenuItemEntry> = ImageMenuAction.entries.map { MenuItemEntry(it.id, true) }
        fun defaultMainMenu(): List<MenuItemEntry> = MainMenuAction.entries.map {
            MenuItemEntry(
                id = it.id,
                enabled = true,
                pinned = it.id in DEFAULT_PINNED_MAIN_IDS,
            )
        }
    }
}

class BrowserSettingsStore(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("vela_settings_v1", Context.MODE_PRIVATE)

    fun load(): BrowserSettings {
        val raw = prefs.getString("settings_json", null) ?: return BrowserSettings()
        return runCatching { fromJson(JSONObject(raw)) }.getOrElse { BrowserSettings() }
    }

    fun save(settings: BrowserSettings) {
        prefs.edit().putString("settings_json", toJson(settings).toString()).apply()
    }

    fun reset(): BrowserSettings {
        prefs.edit().clear().apply()
        return BrowserSettings()
    }

    private fun toJson(s: BrowserSettings): JSONObject = JSONObject().apply {
        put("onboardingCompleted", s.onboardingCompleted)
        put("languageCode", s.languageCode)
        put("colorMode", s.colorMode.name)
        put("paletteId", s.paletteId)
        put("dynamicColor", s.dynamicColor)
        put("motionPreference", s.motionPreference.name)
        put("hapticsEnabled", s.hapticsEnabled)
        put("toolbarPosition", s.toolbarPosition.name)
        put("addressBarStyle", s.addressBarStyle.name)
        put("autoHideToolbar", s.autoHideToolbar)
        put("swipeUrlToSwitchTabs", s.swipeUrlToSwitchTabs)
        put("swipeTabsToClose", s.swipeTabsToClose)
        put("openSearchOnNewTab", s.openSearchOnNewTab)
        put("toolbarVerticalSwipeAction", s.toolbarVerticalSwipeAction.name)
        put("toolbarSwipeDownAction", s.toolbarSwipeDownAction.name)
        put("toolbarDoubleTapAction", s.toolbarDoubleTapAction.name)
        put("bookmarkDisplayStyle", s.bookmarkDisplayStyle.name)
        put("bookmarkTileSize", s.bookmarkTileSize.name)
        put("textZoom", s.textZoom)
        put("forceDarkWebPages", s.forceDarkWebPages)
        put("pullToRefresh", s.pullToRefresh)
        put("searchEngine", s.searchEngine.id)
        put("customSearchUrl", s.customSearchUrl)
        put("adBlockEnabled", s.adBlockEnabled)
        put("blockTrackers", s.blockTrackers)
        put("cosmeticFiltering", s.cosmeticFiltering)
        put("blockCookieBanners", s.blockCookieBanners)
        put("stripTrackingParams", s.stripTrackingParams)
        put("httpsUpgrade", s.httpsUpgrade)
        put("blockThirdPartyCookies", s.blockThirdPartyCookies)
        put("sendGpcAndDnt", s.sendGpcAndDnt)
        put("adBlockWhitelist", JSONArray(s.adBlockWhitelist.toList()))
        put("customBlockDomains", JSONArray(s.customBlockDomains.toList()))
        put("totalBlockedAds", s.totalBlockedAds)
        put("totalBlockedTrackers", s.totalBlockedTrackers)
        put("linkMenuItems", encodeMenu(s.linkMenuItems))
        put("imageMenuItems", encodeMenu(s.imageMenuItems))
        put("mainMenuItems", encodeMenu(s.mainMenuItems))
    }

    private fun fromJson(j: JSONObject): BrowserSettings {
        val colorMode = runCatching {
            ExpressiveColorMode.valueOf(j.optString("colorMode", ExpressiveColorMode.SYSTEM.name))
        }.getOrDefault(ExpressiveColorMode.SYSTEM)
        val motion = runCatching {
            MotionPreference.valueOf(j.optString("motionPreference", MotionPreference.EXPRESSIVE.name))
        }.getOrDefault(MotionPreference.EXPRESSIVE)
        val toolbarPos = runCatching {
            ToolbarPosition.valueOf(j.optString("toolbarPosition", ToolbarPosition.BOTTOM.name))
        }.getOrDefault(ToolbarPosition.BOTTOM)
        val barStyle = runCatching {
            AddressBarStyle.valueOf(j.optString("addressBarStyle", AddressBarStyle.FLOATING_PILL.name))
        }.getOrDefault(AddressBarStyle.FLOATING_PILL)
        val verticalSwipe = runCatching {
            ToolbarVerticalSwipeAction.valueOf(
                j.optString("toolbarVerticalSwipeAction", ToolbarVerticalSwipeAction.OPEN_TABS.name),
            )
        }.getOrDefault(ToolbarVerticalSwipeAction.OPEN_TABS)
        val swipeDown = runCatching {
            ToolbarVerticalSwipeAction.valueOf(
                j.optString("toolbarSwipeDownAction", ToolbarVerticalSwipeAction.RELOAD.name),
            )
        }.getOrDefault(ToolbarVerticalSwipeAction.RELOAD)
        val doubleTap = runCatching {
            ToolbarDoubleTapAction.valueOf(
                j.optString("toolbarDoubleTapAction", ToolbarDoubleTapAction.NONE.name),
            )
        }.getOrDefault(ToolbarDoubleTapAction.NONE)
        val bmStyle = runCatching {
            BookmarkDisplayStyle.valueOf(
                j.optString("bookmarkDisplayStyle", BookmarkDisplayStyle.ICON_TITLE.name),
            )
        }.getOrDefault(BookmarkDisplayStyle.ICON_TITLE)
        val bmSize = runCatching {
            BookmarkTileSize.valueOf(
                j.optString("bookmarkTileSize", BookmarkTileSize.MEDIUM.name),
            )
        }.getOrDefault(BookmarkTileSize.MEDIUM)

        return BrowserSettings(
            onboardingCompleted = j.optBoolean("onboardingCompleted", false),
            languageCode = j.optString("languageCode", "system"),
            colorMode = colorMode,
            paletteId = j.optString("paletteId", ExpressivePalettes.Cobalt.id),
            dynamicColor = j.optBoolean("dynamicColor", true),
            motionPreference = motion,
            hapticsEnabled = j.optBoolean("hapticsEnabled", true),
            toolbarPosition = toolbarPos,
            addressBarStyle = barStyle,
            autoHideToolbar = j.optBoolean("autoHideToolbar", false),
            swipeUrlToSwitchTabs = j.optBoolean("swipeUrlToSwitchTabs", true),
            swipeTabsToClose = j.optBoolean("swipeTabsToClose", true),
            openSearchOnNewTab = j.optBoolean("openSearchOnNewTab", true),
            toolbarVerticalSwipeAction = verticalSwipe,
            toolbarSwipeDownAction = swipeDown,
            toolbarDoubleTapAction = doubleTap,
            bookmarkDisplayStyle = bmStyle,
            bookmarkTileSize = bmSize,
            textZoom = j.optInt("textZoom", 100).coerceIn(75, 150),
            forceDarkWebPages = j.optBoolean("forceDarkWebPages", false),
            pullToRefresh = j.optBoolean("pullToRefresh", true),
            searchEngine = SearchEngine.fromId(j.optString("searchEngine", SearchEngine.DUCKDUCKGO.id)),
            customSearchUrl = j.optString("customSearchUrl", "https://duckduckgo.com/?q=%s"),
            adBlockEnabled = j.optBoolean("adBlockEnabled", true),
            blockTrackers = j.optBoolean("blockTrackers", true),
            cosmeticFiltering = j.optBoolean("cosmeticFiltering", true),
            blockCookieBanners = j.optBoolean("blockCookieBanners", true),
            stripTrackingParams = j.optBoolean("stripTrackingParams", true),
            httpsUpgrade = j.optBoolean("httpsUpgrade", true),
            blockThirdPartyCookies = j.optBoolean("blockThirdPartyCookies", true),
            sendGpcAndDnt = j.optBoolean("sendGpcAndDnt", true),
            adBlockWhitelist = decodeStringSet(j.optJSONArray("adBlockWhitelist")),
            customBlockDomains = decodeStringSet(j.optJSONArray("customBlockDomains")),
            totalBlockedAds = j.optLong("totalBlockedAds", 0L),
            totalBlockedTrackers = j.optLong("totalBlockedTrackers", 0L),
            linkMenuItems = decodeMenu(j.optJSONArray("linkMenuItems"), BrowserSettings.defaultLinkMenu()),
            imageMenuItems = decodeMenu(j.optJSONArray("imageMenuItems"), BrowserSettings.defaultImageMenu()),
            mainMenuItems = decodeMenu(j.optJSONArray("mainMenuItems"), BrowserSettings.defaultMainMenu()),
        )
    }

    private fun encodeMenu(items: List<MenuItemEntry>): JSONArray = JSONArray().apply {
        items.forEach { item ->
            put(JSONObject().apply {
                put("id", item.id)
                put("enabled", item.enabled)
                put("pinned", item.pinned)
            })
        }
    }

    private fun decodeMenu(arr: JSONArray?, defaults: List<MenuItemEntry>): List<MenuItemEntry> {
        if (arr == null || arr.length() == 0) return defaults
        val defaultMap = defaults.associateBy { it.id }
        val parsed = mutableListOf<MenuItemEntry>()
        val seen = mutableSetOf<String>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optString("id")
            val def = defaultMap[id]
            if (def != null && seen.add(id)) {
                parsed.add(
                    MenuItemEntry(
                        id = id,
                        enabled = obj.optBoolean("enabled", def.enabled),
                        pinned = obj.optBoolean("pinned", def.pinned),
                    ),
                )
            }
        }
        // Append any newly introduced actions so upgrades never lose entries
        defaults.forEach { def -> if (def.id !in seen) parsed.add(def) }
        return parsed
    }

    private fun decodeStringSet(arr: JSONArray?): Set<String> {
        if (arr == null) return emptySet()
        val out = linkedSetOf<String>()
        for (i in 0 until arr.length()) {
            val v = arr.optString(i).trim().lowercase()
            if (v.isNotEmpty()) out.add(v)
        }
        return out
    }
}
