package io.github.velabrowser.ui

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Preview
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import io.github.expressivekit.components.ExpressiveBottomSheet
import io.github.expressivekit.haptics.HapticFeedbackKind
import io.github.expressivekit.haptics.LocalExpressiveHaptics
import io.github.velabrowser.engine.BrowserController
import io.github.velabrowser.privacy.AdBlockEngine
import io.github.velabrowser.privacy.BlockCategory

/**
 * Live M3E "Sneak Peek" sheet for previewing any hyperlink or Google Search result
 * without leaving the current page. Protected by Vela's native AdBlock & Tracker Engine.
 */
@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SneakPeekSheet(
    initialUrl: String,
    controller: BrowserController,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val haptics = LocalExpressiveHaptics.current
    var currentUrl by remember(initialUrl) { mutableStateOf(initialUrl) }
    var pageTitle by remember(initialUrl) { mutableStateOf(AdBlockEngine.extractHost(initialUrl) ?: "Aperçu rapide") }
    var progress by remember(initialUrl) { mutableIntStateOf(15) }
    var peekWebView by remember { mutableStateOf<WebView?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            peekWebView?.apply {
                stopLoading()
                destroy()
            }
            peekWebView = null
        }
    }

    ExpressiveBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.84f),
        ) {
            // Sneak Peek Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = if (currentUrl.startsWith("https://")) Icons.Rounded.Lock else Icons.Rounded.Preview,
                    contentDescription = null,
                    tint = cs.primary,
                    modifier = Modifier.size(18.dp),
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        text = pageTitle,
                        style = MaterialTheme.typography.titleSmallEmphasized,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = AdBlockEngine.extractHost(currentUrl) ?: currentUrl,
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                FilledTonalIconButton(
                    onClick = {
                        haptics.perform(HapticFeedbackKind.MEDIUM)
                        controller.copyToClipboard("Lien", currentUrl)
                    },
                    shapes = IconButtonDefaults.shapes(),
                    modifier = Modifier.size(38.dp),
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copier l'URL", modifier = Modifier.size(18.dp))
                }
                FilledTonalIconButton(
                    onClick = {
                        haptics.perform(HapticFeedbackKind.SELECTION)
                        controller.createNewTab(url = currentUrl, select = true)
                        onDismiss()
                    },
                    shapes = IconButtonDefaults.shapes(),
                    modifier = Modifier.size(38.dp),
                ) {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = "Ouvrir en plein écran", modifier = Modifier.size(18.dp))
                }
                FilledTonalIconButton(
                    onClick = onDismiss,
                    shapes = IconButtonDefaults.shapes(),
                    modifier = Modifier.size(38.dp),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Fermer", modifier = Modifier.size(18.dp))
                }
            }

            if (progress in 1..99) {
                LinearWavyProgressIndicator(
                    progress = { (progress / 100f).coerceIn(0.05f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                )
            }

            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        peekWebView = this
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.useWideViewPort = true
                        settings.loadWithOverviewMode = true
                        CookieManager.getInstance().setAcceptCookie(true)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, !controller.settings.blockThirdPartyCookies)

                        webViewClient = object : WebViewClient() {
                            override fun shouldInterceptRequest(
                                view: WebView,
                                request: WebResourceRequest,
                            ): WebResourceResponse? {
                                val cat = AdBlockEngine.evaluateRequest(
                                    requestUrl = request.url.toString(),
                                    pageUrl = currentUrl,
                                    isMainFrame = request.isForMainFrame,
                                    settings = controller.settings,
                                )
                                return if (cat != BlockCategory.NONE) AdBlockEngine.createEmptyResponse() else null
                            }

                            override fun onPageFinished(view: WebView, url: String?) {
                                if (!url.isNullOrBlank()) currentUrl = url
                                if (!view.title.isNullOrBlank()) pageTitle = view.title!!
                                progress = 100
                                AdBlockEngine.buildCosmeticScript(controller.settings)?.let { script ->
                                    view.evaluateJavascript(script, null)
                                }
                            }
                        }
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView, newProgress: Int) {
                                progress = newProgress
                            }

                            override fun onReceivedTitle(view: WebView, title: String?) {
                                if (!title.isNullOrBlank()) pageTitle = title
                            }
                        }

                        var target = initialUrl
                        if (controller.settings.stripTrackingParams) target = AdBlockEngine.stripTrackingParameters(target)
                        if (controller.settings.httpsUpgrade) target = AdBlockEngine.upgradeHttpsIfNeeded(target)
                        loadUrl(target)
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
        }
    }
}
