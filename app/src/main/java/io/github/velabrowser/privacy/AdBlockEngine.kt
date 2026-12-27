package io.github.velabrowser.privacy

import android.net.Uri
import android.webkit.WebResourceResponse
import io.github.velabrowser.data.BrowserSettings
import java.io.ByteArrayInputStream

enum class BlockCategory {
    NONE,
    AD,
    TRACKER,
}

/**
 * High-performance native ad & tracker blocking engine.
 *
 * Uses O(1) domain & parent-domain hash lookups plus lightweight path substring checks
 * so `shouldInterceptRequest` adds sub-millisecond overhead even on 120Hz scrolling pages.
 */
object AdBlockEngine {

    private val EMPTY_RESPONSE_BYTES = ByteArray(0)

    fun createEmptyResponse(): WebResourceResponse =
        WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(EMPTY_RESPONSE_BYTES))

    /** Major advertising networks & popunder/malvertising domains (EasyList / AdGuard core). */
    private val AD_DOMAINS: Set<String> = hashSetOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "googletagservices.com",
        "pagead2.googlesyndication.com",
        "tpc.googlesyndication.com",
        "adservice.google.com",
        "adservice.google.fr",
        "ads.google.com",
        "adsense.google.com",
        "amazon-adsystem.com",
        "aax.amazon-adsystem.com",
        "criteo.com",
        "criteo.net",
        "taboola.com",
        "outbrain.com",
        "adnxs.com",
        "pubmatic.com",
        "rubiconproject.com",
        "openx.net",
        "casalemedia.com",
        "indexww.com",
        "bidswitch.net",
        "smartadserver.com",
        "teads.tv",
        "sharethrough.com",
        "triplelift.com",
        "spotxchange.com",
        "advertising.com",
        "adroll.com",
        "adsrvr.org",
        "adform.net",
        "adtech.de",
        "adcolony.com",
        "unityads.unity3d.com",
        "applovin.com",
        "vungle.com",
        "mopub.com",
        "inmobi.com",
        "media.net",
        "revcontent.com",
        "mgid.com",
        "zergnet.com",
        "propellerads.com",
        "popads.net",
        "popcash.net",
        "exoclick.com",
        "juicyads.com",
        "trafficjunky.net",
        "adsterra.com",
        "hilltopads.net",
        "clickadu.com",
        "admaven.com",
        "pushame.com",
        "richpush.co",
        "zedo.com",
        "yieldmo.com",
        "kargo.com",
        "33across.com",
        "sovrn.com",
        "lijit.com",
        "gumgum.com",
        "undertone.com",
        "nativo.com",
        "connatix.com",
        "primis.tech",
        "mediavine.com",
        "adthrive.com",
        "raptive.com",
        "ezoic.net",
        "carbonads.com",
        "buysellads.com",
        "ads.yahoo.com",
        "ads.twitter.com",
        "ads-twitter.com",
        "ads.linkedin.com",
        "ads.pinterest.com",
        "ads.reddit.com",
        "ads.tiktok.com",
        "ads.youtube.com",
        "an.facebook.com",
        "ad.doubleclick.net",
        "static.ads-twitter.com",
        "fls-na.amazon.com",
        "serving-sys.com",
        "sizmek.com",
        "moatads.com",
        "doubleverify.com",
        "adsafeprotected.com",
        "2mdn.net",
        "fwmrm.net",
        "innovid.com",
        "flashtalking.com",
        "eyeota.net",
        "krxd.net",
        "bluekai.com",
        "exelator.com",
        "lotame.com",
        "demdex.net",
        "omtrdc.net",
        "turn.com",
        "rlcdn.com",
        "tapad.com",
        "pippio.com",
        "liadm.com",
        "id5-sync.com",
        "3lift.com",
        "contextweb.com",
        "rhythmone.com",
        "sonobi.com",
        "unrulymedia.com",
        "adition.com",
        "weborama.fr",
        "appnexus.com",
        "prebid.org",
    )

    /** Analytics, telemetry beacons, session replay, and social tracking pixels (EasyPrivacy core). */
    private val TRACKER_DOMAINS: Set<String> = hashSetOf(
        "google-analytics.com",
        "ssl.google-analytics.com",
        "www.google-analytics.com",
        "analytics.google.com",
        "googletagmanager.com",
        "stats.g.doubleclick.net",
        "connect.facebook.net",
        "pixel.facebook.com",
        "tr.snapchat.com",
        "analytics.tiktok.com",
        "analytics.twitter.com",
        "px.ads.linkedin.com",
        "snap.licdn.com",
        "bat.bing.com",
        "clarity.ms",
        "hotjar.com",
        "hotjar.io",
        "fullstory.com",
        "mouseflow.com",
        "crazyegg.com",
        "luckyorange.com",
        "inspectlet.com",
        "logrocket.com",
        "mixpanel.com",
        "api.mixpanel.com",
        "segment.io",
        "segment.com",
        "cdn.segment.com",
        "amplitude.com",
        "api.amplitude.com",
        "heapanalytics.com",
        "kissmetrics.com",
        "optimizely.com",
        "vwo.com",
        "chartbeat.com",
        "chartbeat.net",
        "scorecardresearch.com",
        "quantserve.com",
        "quantcount.com",
        "newrelic.com",
        "bam.nr-data.net",
        "js-agent.newrelic.com",
        "sentry.io",
        "browser-intake-datadoghq.com",
        "bugsnag.com",
        "branch.io",
        "app.link",
        "adjust.com",
        "appsflyer.com",
        "kochava.com",
        "singular.net",
        "onesignal.com",
        "braze.com",
        "clevertap.com",
        "hubspot.com",
        "hs-analytics.net",
        "hs-scripts.com",
        "marketo.net",
        "mktoresp.com",
        "pardot.com",
        "piano.io",
        "tinypass.com",
        "parsely.com",
        "permutive.com",
        "fingerprintjs.com",
        "fpjs.io",
        "coinhive.com",
        "cryptoloot.pro",
        "minero.cc",
        "mc.yandex.ru",
        "metrika.yandex.ru",
        "hm.baidu.com",
        "matomo.cloud",
        "xiti.com",
        "ati-host.net",
        "eulerian.net",
        "tagcommander.com",
        "commander1.com",
        "didomi.io",
        "privacy-center.org",
        "cookielaw.org",
        "onetrust.com",
        "trustarc.com",
        "quantcast.mgr.consensu.org",
    )

    private val AD_PATH_FRAGMENTS = listOf(
        "/pagead/",
        "/ads/ad",
        "/adserver/",
        "/adsystem/",
        "/prebid",
        "/doubleclick",
        "/sponsored/",
        "/popunder",
        "/banner_ad",
        "/ad_banner",
        "google_ads",
        "adsense",
        "ad_unit",
    )

    private val TRACKING_QUERY_PARAMS = hashSetOf(
        "utm_source", "utm_medium", "utm_campaign", "utm_term", "utm_content", "utm_id",
        "utm_name", "utm_reader", "utm_viz_id", "utm_pubreferrer", "utm_swu",
        "fbclid", "gclid", "gclsrc", "dclid", "gbraid", "wbraid",
        "msclkid", "yclid", "twclid", "ttclid", "li_fat_id",
        "igshid", "igsh", "si", "mc_cid", "mc_eid",
        "_hsenc", "_hsmi", "hsctatracking", "mkt_tok",
        "oly_anon_id", "oly_enc_id", "vero_id", "rb_clickid", "s_cid",
    )

    fun extractHost(url: String?): String? {
        if (url.isNullOrBlank()) return null
        return runCatching { Uri.parse(url).host?.lowercase()?.removePrefix("www.") }.getOrNull()
    }

    fun isWhitelisted(pageUrl: String?, settings: BrowserSettings): Boolean {
        val host = extractHost(pageUrl) ?: return false
        return settings.adBlockWhitelist.any { allowed ->
            host == allowed || host.endsWith(".$allowed")
        }
    }

    /**
     * Evaluates a sub-resource request URL against ad, tracker, and user custom rules.
     * Never blocks top-level main frame navigations to avoid breaking user-intended visits.
     */
    fun evaluateRequest(
        requestUrl: String,
        pageUrl: String?,
        isMainFrame: Boolean,
        settings: BrowserSettings,
    ): BlockCategory {
        if (isMainFrame) return BlockCategory.NONE
        if (!settings.adBlockEnabled && !settings.blockTrackers) return BlockCategory.NONE
        if (isWhitelisted(pageUrl, settings)) return BlockCategory.NONE

        val uri = runCatching { Uri.parse(requestUrl) }.getOrNull() ?: return BlockCategory.NONE
        val host = uri.host?.lowercase() ?: return BlockCategory.NONE
        val pageHost = extractHost(pageUrl)

        // Check custom user-blocked domains first
        if (settings.customBlockDomains.isNotEmpty() && matchesDomainSet(host, settings.customBlockDomains)) {
            return BlockCategory.AD
        }

        if (settings.adBlockEnabled) {
            if (matchesDomainSet(host, AD_DOMAINS)) return BlockCategory.AD
            // Path-based ad check for third-party requests
            val lowerPath = (uri.path ?: "").lowercase()
            if (pageHost != null && !host.endsWith(pageHost)) {
                if (AD_PATH_FRAGMENTS.any { lowerPath.contains(it) }) {
                    return BlockCategory.AD
                }
            }
        }

        if (settings.blockTrackers && matchesDomainSet(host, TRACKER_DOMAINS)) {
            return BlockCategory.TRACKER
        }

        return BlockCategory.NONE
    }

    private fun matchesDomainSet(host: String, domainSet: Set<String>): Boolean {
        var current = host
        while (true) {
            if (current in domainSet) return true
            val dotIndex = current.indexOf('.')
            if (dotIndex == -1 || dotIndex == current.lastIndex) return false
            current = current.substring(dotIndex + 1)
        }
    }

    /**
     * Strips known tracking parameters (utm_*, fbclid, gclid, etc.) from a URL.
     */
    fun stripTrackingParameters(url: String): String {
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return url
        val names = uri.queryParameterNames
        if (names.isEmpty()) return url
        val hasTracker = names.any { it.lowercase() in TRACKING_QUERY_PARAMS }
        if (!hasTracker) return url

        val builder = uri.buildUpon().clearQuery()
        for (name in names) {
            if (name.lowercase() !in TRACKING_QUERY_PARAMS) {
                uri.getQueryParameters(name).forEach { value ->
                    builder.appendQueryParameter(name, value)
                }
            }
        }
        return builder.build().toString()
    }

    /** Upgrades plain http:// to https:// (excluding localhost / local IPs). */
    fun upgradeHttpsIfNeeded(url: String): String {
        if (!url.startsWith("http://", ignoreCase = true)) return url
        val host = extractHost(url) ?: return url
        if (host == "localhost" || host.startsWith("127.") || host.startsWith("192.168.") ||
            host.startsWith("10.") || host.endsWith(".local")
        ) {
            return url
        }
        return "https://" + url.removePrefix("http://").removePrefix("HTTP://")
    }

    /**
     * Parses a user-provided hosts or EasyList-like text blocklist into clean domain entries.
     */
    fun parseCustomFilterList(rawText: String): Set<String> {
        val out = linkedSetOf<String>()
        rawText.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#") || line.startsWith("!") || line.startsWith("[")) return@forEach
            val candidate = when {
                line.startsWith("||") -> line.removePrefix("||").substringBefore("^").substringBefore("/")
                line.startsWith("0.0.0.0 ") || line.startsWith("127.0.0.1 ") ->
                    line.substringAfter(" ").trim().substringBefore("#").trim()
                else -> line.substringBefore("^").substringBefore("/")
            }.lowercase().removePrefix("www.")
            if (candidate.contains(".") && !candidate.contains(" ") && candidate.length in 4..253) {
                out.add(candidate)
            }
        }
        return out
    }

    /**
     * Generates lightweight cosmetic CSS injection JS to collapse empty ad containers
     * and optionally dismiss cookie consent banners.
     */
    fun buildCosmeticScript(settings: BrowserSettings): String? {
        if (!settings.adBlockEnabled && !settings.blockCookieBanners) return null
        val selectors = buildList {
            if (settings.adBlockEnabled && settings.cosmeticFiltering) {
                add("ins.adsbygoogle")
                add("[id^='google_ads_iframe']")
                add("[id^='div-gpt-ad']")
                add(".adsbygoogle")
                add(".ad-container")
                add(".ad-wrapper")
                add(".ad-slot")
                add(".sponsored-content")
                add(".taboola-widget")
                add("#taboola-below-article-thumbnails")
                add(".OUTBRAIN")
                add("[data-ad-slot]")
                add("[data-google-query-id]")
                add("iframe[src*='doubleclick.net']")
                add("iframe[src*='googlesyndication.com']")
                add("iframe[src*='criteo']")
                add("amp-ad")
                add("amp-sticky-ad")
            }
            if (settings.blockCookieBanners) {
                add("#onetrust-banner-sdk")
                add("#onetrust-consent-sdk")
                add("#didomi-host")
                add(".didomi-popup-container")
                add("#CybotCookiebotDialog")
                add("#qc-cmp2-container")
                add(".cc-window.cc-banner")
                add("[id*='cookie-banner']")
                add("[class*='cookie-banner']")
                add("[class*='cookie-consent']")
                add("#tarteaucitronRoot")
            }
        }
        if (selectors.isEmpty()) return null
        val css = selectors.joinToString(",") + "{display:none!important;visibility:hidden!important;height:0!important;min-height:0!important;opacity:0!important;pointer-events:none!important;}"
        val escapedCss = css.replace("\\", "\\\\").replace("'", "\\'")
        return """
            (function(){
              if(document.getElementById('vela-cosmetic-style')) return;
              var s=document.createElement('style');
              s.id='vela-cosmetic-style';
              s.textContent='$escapedCss';
              (document.head||document.documentElement).appendChild(s);
              if(document.body && document.body.style.overflow==='hidden'){
                document.body.style.overflow='auto';
              }
            })();
        """.trimIndent()
    }
}
