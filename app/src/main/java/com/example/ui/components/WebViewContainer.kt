package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.CookieManager
import android.webkit.DownloadListener
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.example.adblock.AdBlockEngine
import com.example.customization.UserCustomization
import com.example.imagesearch.ImageSearchManager
import com.example.viewmodel.BrowserTab
import com.example.viewmodel.BrowserViewModel
import com.example.viewmodel.ContextMenuData

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebViewContainer(
    tab: BrowserTab,
    customization: UserCustomization,
    viewModel: BrowserViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var webViewInstance by remember(tab.id) { mutableStateOf<WebView?>(null) }
    var customView by remember { mutableStateOf<View?>(null) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    // Intercept back presses for web history
    BackHandler(enabled = tab.canGoBack || customView != null) {
        if (customView != null) {
            customViewCallback?.onCustomViewHidden()
            customView = null
        } else if (webViewInstance?.canGoBack() == true) {
            webViewInstance?.goBack()
        }
    }

    // Dynamic desktop user agent switching
    LaunchedEffect(tab.isDesktopMode, webViewInstance) {
        webViewInstance?.let { webView ->
            val defaultUa = WebSettings.getDefaultUserAgent(context)
            if (tab.isDesktopMode) {
                webView.settings.userAgentString = defaultUa.replace("Mobile", "X11")
                    .replace("Android", "Linux x86_64") + " DesktopMode/1.0"
            } else {
                webView.settings.userAgentString = null
            }
            if (tab.url.startsWith("http")) {
                webView.reload()
            }
        }
    }

    // Dynamic URL loading
    LaunchedEffect(tab.url, webViewInstance) {
        webViewInstance?.let { webView ->
            val currentLoadedUrl = webView.url ?: ""
            if (tab.url.startsWith("http") && tab.url != currentLoadedUrl) {
                webView.loadUrl(tab.url)
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )

                    // WebSettings
                    settings.apply {
                        javaScriptEnabled = customization.isJavaScriptEnabled
                        domStorageEnabled = true
                        databaseEnabled = true
                        setSupportZoom(true)
                        builtInZoomControls = true
                        displayZoomControls = false
                        useWideViewPort = true
                        loadWithOverviewMode = true
                        mediaPlaybackRequiresUserGesture = false
                        mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                        allowFileAccess = true
                        allowContentAccess = true
                        cacheMode = WebSettings.LOAD_DEFAULT
                    }

                    // Cookies
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, !tab.isIncognito)

                    // AdBlocking WebViewClient
                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): WebResourceResponse? {
                            val requestUrl = request?.url?.toString()
                            if (AdBlockEngine.isAdOrTracker(
                                    url = requestUrl,
                                    adBlockEnabled = customization.isAdBlockEnabled,
                                    trackerBlockEnabled = customization.isTrackerBlockEnabled
                                )
                            ) {
                                viewModel.incrementBlockedAds(1)
                                return AdBlockEngine.createDummyBlockedResponse()
                            }
                            return super.shouldInterceptRequest(view, request)
                        }

                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            super.onPageStarted(view, url, favicon)
                            viewModel.updateActiveTabProgress(10, true)
                            if (url != null) {
                                viewModel.updateActiveTabUrlAndTitle(url, url)
                            }
                            viewModel.updateActiveTabNavState(
                                canGoBack = view?.canGoBack() ?: false,
                                canGoForward = view?.canGoForward() ?: false
                            )

                            // Inject cosmetic filter early
                            if (customization.isCosmeticFilterEnabled) {
                                view?.evaluateJavascript(AdBlockEngine.COSMETIC_FILTER_JS, null)
                            }
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            viewModel.updateActiveTabProgress(100, false)
                            val pageTitle = view?.title ?: url ?: ""
                            if (url != null) {
                                viewModel.updateActiveTabUrlAndTitle(url, pageTitle)
                            }
                            viewModel.updateActiveTabNavState(
                                canGoBack = view?.canGoBack() ?: false,
                                canGoForward = view?.canGoForward() ?: false
                            )

                            // Inject cosmetic ad filter on complete
                            if (customization.isCosmeticFilterEnabled) {
                                view?.evaluateJavascript(AdBlockEngine.COSMETIC_FILTER_JS, null)
                            }

                            // Extract images from page
                            view?.evaluateJavascript(ImageSearchManager.EXTRACT_IMAGES_JS) { jsonResult ->
                                if (jsonResult != null && jsonResult != "null" && jsonResult.length > 5) {
                                    val unquoted = if (jsonResult.startsWith("\"") && jsonResult.endsWith("\"")) {
                                        try {
                                            org.json.JSONTokener(jsonResult).nextValue().toString()
                                        } catch (_: Exception) { jsonResult }
                                    } else {
                                        jsonResult
                                    }
                                    viewModel.setExtractedImagesForActiveTab(unquoted)
                                }
                            }

                            // Extract text content for AI context
                            view?.evaluateJavascript("document.body.innerText") { textResult ->
                                if (textResult != null && textResult != "null") {
                                    val cleanText = if (textResult.startsWith("\"") && textResult.endsWith("\"")) {
                                        try {
                                            org.json.JSONTokener(textResult).nextValue().toString()
                                        } catch (_: Exception) { textResult }
                                    } else {
                                        textResult
                                    }
                                    viewModel.setPageTextForActiveTab(cleanText)
                                }
                            }
                        }
                    }

                    // WebChromeClient (Progress, Title, Fullscreen Video)
                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            super.onProgressChanged(view, newProgress)
                            viewModel.updateActiveTabProgress(newProgress, newProgress < 100)
                        }

                        override fun onReceivedTitle(view: WebView?, title: String?) {
                            super.onReceivedTitle(view, title)
                            val currentUrl = view?.url ?: ""
                            if (title != null && currentUrl.isNotBlank()) {
                                viewModel.updateActiveTabUrlAndTitle(currentUrl, title)
                            }
                        }

                        override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                            customView = view
                            customViewCallback = callback
                        }

                        override fun onHideCustomView() {
                            customView = null
                            customViewCallback?.onCustomViewHidden()
                            customViewCallback = null
                        }
                    }

                    // Universal Download Listener
                    setDownloadListener(DownloadListener { url, userAgent, contentDisposition, mimetype, contentLength ->
                        viewModel.startDownload(
                            url = url,
                            userAgent = userAgent,
                            contentDisposition = contentDisposition,
                            mimeType = mimetype,
                            contentLength = contentLength
                        )
                    })

                    // Long press context menu for images and links
                    setOnLongClickListener {
                        val hitResult = hitTestResult
                        when (hitResult.type) {
                            WebView.HitTestResult.IMAGE_TYPE,
                            WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE -> {
                                val imgUrl = hitResult.extra
                                viewModel.setContextMenu(
                                    ContextMenuData(
                                        type = hitResult.type,
                                        extra = imgUrl ?: "",
                                        imageUrl = imgUrl
                                    )
                                )
                                true
                            }
                            WebView.HitTestResult.SRC_ANCHOR_TYPE -> {
                                val linkUrl = hitResult.extra
                                viewModel.setContextMenu(
                                    ContextMenuData(
                                        type = hitResult.type,
                                        extra = linkUrl ?: "",
                                        linkUrl = linkUrl
                                    )
                                )
                                true
                            }
                            else -> false
                        }
                    }

                    if (tab.url.startsWith("http")) {
                        loadUrl(tab.url)
                    }
                    webViewInstance = this
                }
            },
            update = { webView ->
                webViewInstance = webView
            }
        )

        // Fullscreen view overlay for video playback
        customView?.let { v ->
            AndroidView(
                factory = { _ ->
                    FrameLayout(context).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        addView(v)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    DisposableEffect(tab.id) {
        onDispose {
            webViewInstance?.stopLoading()
            webViewInstance?.destroy()
            webViewInstance = null
        }
    }
}
