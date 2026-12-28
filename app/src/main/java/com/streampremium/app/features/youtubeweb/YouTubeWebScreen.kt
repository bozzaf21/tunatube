package com.streampremium.app.features.youtubeweb

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView

class YouTubeWebHolder(
    context: Context,
    private val onFullscreenChanged: (View?, WebChromeClient.CustomViewCallback?) -> Unit,
    private val onExternalUrl: (Uri) -> Unit,
) {
    var loadProgress by mutableIntStateOf(0)
        private set

    val webView: WebView = createConfiguredWebView(context)

    private fun createConfiguredWebView(context: Context): WebView {
        return WebView(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            )
            setBackgroundColor(android.graphics.Color.parseColor("#0F0F0F"))

            val cookies = CookieManager.getInstance()
            cookies.setAcceptCookie(true)
            cookies.setAcceptThirdPartyCookies(this, true)

            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                mediaPlaybackRequiresUserGesture = false
                allowFileAccess = false
                allowContentAccess = false
                loadWithOverviewMode = true
                useWideViewPort = true
                builtInZoomControls = false
                displayZoomControls = false
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            }

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?,
                ): Boolean {
                    val uri = request?.url ?: return false
                    if (YouTubeWebPolicy.shouldOpenInApp(uri.toString())) {
                        return false
                    }
                    onExternalUrl(uri)
                    return true
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    loadProgress = newProgress
                }

                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                    onFullscreenChanged(view, callback)
                }

                override fun onHideCustomView() {
                    onFullscreenChanged(null, null)
                }
            }

            loadUrl(YouTubeWebPolicy.HOME_URL)
        }
    }

    fun goHome() {
        webView.loadUrl(YouTubeWebPolicy.HOME_URL)
    }

    fun reload() {
        webView.reload()
    }

    fun canGoBack(): Boolean = webView.canGoBack()

    fun goBack() {
        if (webView.canGoBack()) webView.goBack()
    }

    fun destroy() {
        webView.stopLoading()
        webView.destroy()
    }
}

@Composable
fun YouTubeWebScreen(
    holder: YouTubeWebHolder,
    isFullscreen: Boolean,
    onExitFullscreen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(enabled = isFullscreen || holder.canGoBack()) {
        if (isFullscreen) onExitFullscreen()
        else holder.goBack()
    }

    Box(modifier = modifier.fillMaxSize().background(Color(0xFF0F0F0F))) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = {
                (holder.webView.parent as? ViewGroup)?.removeView(holder.webView)
                holder.webView
            },
        )
        if (holder.loadProgress in 1..99) {
            LinearProgressIndicator(
                progress = { holder.loadProgress / 100f },
                color = Color(0xFFFF0033),
                trackColor = Color.Transparent,
                modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
            )
        }
    }
}

fun openExternalUri(context: Context, uri: Uri) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
