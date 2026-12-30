package com.example.dmsonly.web

import android.annotation.SuppressLint
import android.content.pm.ApplicationInfo
import android.graphics.Color
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.NavigationListener
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.posthog.PostHog

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InstagramWebView(
    modifier: Modifier = Modifier,
    initialWebViewState: Bundle? = null,
    reloadToken: Int = 0,
    onWebViewReady: (WebView) -> Unit,
    onLoadingChanged: (Boolean) -> Unit,
    onError: (String) -> Unit,
    onRecovered: () -> Unit,
    onCurrentUrlChanged: (String?) -> Unit = {},
    onProfileUrlDiscovered: (String) -> Unit = {},
    onStoriesUpdated: (List<StoryTrayItem>) -> Unit = {},
    onStoryClosedToHome: () -> Unit = {},
    onShieldSave: () -> Unit = {},
) {
    var webView by remember { mutableStateOf<WebView?>(null) }
    var generation by remember { mutableIntStateOf(0) }

    val latestOnLoading by rememberUpdatedState(onLoadingChanged)
    val latestOnError by rememberUpdatedState(onError)
    val latestOnRecovered by rememberUpdatedState(onRecovered)
    val latestOnCurrentUrlChanged by rememberUpdatedState(onCurrentUrlChanged)
    val latestOnProfileUrlDiscovered by rememberUpdatedState(onProfileUrlDiscovered)
    val latestOnStoriesUpdated by rememberUpdatedState(onStoriesUpdated)
    val latestOnStoryClosedToHome by rememberUpdatedState(onStoryClosedToHome)
    val latestOnShieldSave by rememberUpdatedState(onShieldSave)

    val chromeClient = remember {
        InstagramWebChromeClient { latestOnLoading(it < 100) }
    }

    val chooserLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        chromeClient.deliverFileChooserResult(result.resultCode, result.data)
    }

    SideEffect {
        chromeClient.launchChooser = { intent -> chooserLauncher.launch(intent) }
    }

    LaunchedEffect(reloadToken) {
        if (reloadToken > 0) webView?.reload()
    }

    key(generation) {
        AndroidView(
            modifier = modifier,
            factory = { context ->
                WebView(context).apply {
                    visibility = View.INVISIBLE
                    setBackgroundColor(Color.TRANSPARENT)
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )

                    if ((context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
                        WebView.setWebContentsDebuggingEnabled(true)
                    }

                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        @Suppress("DEPRECATION")
                        databaseEnabled = true
                        builtInZoomControls = false
                        displayZoomControls = false
                        javaScriptCanOpenWindowsAutomatically = false
                        setSupportMultipleWindows(false)
                        allowFileAccess = false
                        allowContentAccess = false
                        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        mediaPlaybackRequiresUserGesture = true
                        setGeolocationEnabled(false)
                        cacheMode = WebSettings.LOAD_DEFAULT
                        // Keep the installed WebView's current User-Agent; never hard-code an old UA.
                    }

                    CookieManager.getInstance().setAcceptCookie(true)
                    // Instagram login/session behavior can depend on third-party cookies.
                    // Keep this enabled for compatibility; no credentials are stored by the app.
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

                    val client = InstagramWebViewClient(
                        onLoadingChanged = latestOnLoading,
                        onMainFrameError = latestOnError,
                        onMainFrameRecovered = latestOnRecovered,
                        onRendererGone = {
                            latestOnError("Instagram's WebView process stopped. Recreating the WebView…")
                            generation++
                        },
                        onCurrentUrlChanged = latestOnCurrentUrlChanged,
                        onStoryClosedToHome = latestOnStoryClosedToHome,
                        onShieldSave = latestOnShieldSave,
                    )
                    webViewClient = client
                    webChromeClient = chromeClient
                    addJavascriptInterface(
                        DmReelGuardJavascriptBridge(
                            webView = this,
                            client = client,
                            onProfileUrl = { rawUrl ->
                                InstagramRoutes.sanitizeProfileUrl(rawUrl)?.let { sanitized ->
                                    latestOnProfileUrlDiscovered(sanitized)
                                }
                            },
                            onStoriesJson = { rawJson ->
                                val parsed = StoryTrayParser.parse(rawJson)
                                latestOnStoriesUpdated(parsed)
                            },
                            onShieldSave = { latestOnShieldSave() },
                        ),
                        "DeReelGuard"
                    )

                    val reelSwipeDetector = DmReelSwipeDetector(
                        ViewConfiguration.get(context).scaledTouchSlop.toFloat()
                    )
                    setOnTouchListener { _, event ->
                        when (event.actionMasked) {
                            MotionEvent.ACTION_DOWN -> {
                                reelSwipeDetector.start(event.x, event.y, client.isDmReelPinned)
                                false
                            }
                            MotionEvent.ACTION_MOVE -> {
                                reelSwipeDetector.consumeVerticalMove(
                                    event.x,
                                    event.y,
                                    client.isDmReelPinned
                                ) {
                                    PostHog.capture(event = "dm_reel_exited")
                                    client.exitPinnedReelToDm(this)
                                }
                            }
                            MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_POINTER_UP -> {
                                reelSwipeDetector.onPointerChange()
                            }
                            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                                reelSwipeDetector.endGesture()
                            }
                            else -> false
                        }
                    }

                    if (WebViewFeature.isFeatureSupported(WebViewFeature.NAVIGATION_LISTENER)) {
                        runCatching {
                            WebViewCompat.addNavigationListener(
                                this,
                                object : NavigationListener {
                                    override fun onNavigationStarted(
                                        navigation: androidx.webkit.Navigation
                                    ) {
                                        client.handleNavigationStarted(this@apply, navigation.url)
                                        // NavigationListener is also invoked for
                                        // same-document SPA transitions, which do
                                        // not go through shouldOverrideUrlLoading.
                                    }
                                }
                            )
                        }
                    }

                    installDocumentStartShieldIfSupported(this)

                    val restoredList = if (generation == 0 && initialWebViewState != null && !initialWebViewState.isEmpty) {
                        restoreState(initialWebViewState)
                    } else {
                        null
                    }
                    val restoredUrl = restoredList?.currentItem?.url ?: url
                    if (restoredList == null || restoredList.size == 0 || restoredUrl.isNullOrBlank() ||
                        InstagramRoutes.isBlocked(restoredUrl)) {
                        loadUrl(
                            InstagramRoutes.DM_INBOX,
                            InstagramLanguagePreferences.requestHeaders
                        )
                        latestOnCurrentUrlChanged(InstagramRoutes.DM_INBOX)
                    } else {
                        latestOnCurrentUrlChanged(restoredUrl)
                    }

                    webView = this
                    onWebViewReady(this)
                }
            },
            update = {
                webView = it
                onWebViewReady(it)
            },
            onRelease = {
                it.stopLoading()
                it.destroy()
                if (webView === it) webView = null
            }
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            CookieManager.getInstance().flush()
        }
    }
}

private class DmReelGuardJavascriptBridge(
    private val webView: WebView,
    private val client: InstagramWebViewClient,
    private val onProfileUrl: (String) -> Unit,
    private val onStoriesJson: (String) -> Unit,
    private val onShieldSave: () -> Unit,
) {
    @JavascriptInterface
    fun pin(originUrl: String, reelUrl: String) {
        // This only mutates the synchronized in-memory guard; publishing it
        // immediately arms native touch interception before the next gesture.
        client.pinDmReelFromPage(originUrl, reelUrl)
    }

    @JavascriptInterface
    fun clear(currentUrl: String) {
        webView.post { client.clearDmReelFromPage(currentUrl, webView.url) }
    }

    @JavascriptInterface
    fun reportProfileUrl(url: String) {
        webView.post { onProfileUrl(url) }
    }

    @JavascriptInterface
    fun reportStories(json: String) {
        webView.post { onStoriesJson(json) }
    }

    @JavascriptInterface
    fun reportShieldSave() {
        webView.post { onShieldSave() }
    }
}

private fun installDocumentStartShieldIfSupported(webView: WebView) {
    if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
        WebViewCompat.addDocumentStartJavaScript(
            webView,
            InstagramUiShield.script,
            setOf("https://instagram.com", "https://*.instagram.com")
        )
    }
}

fun clearInstagramSession(webView: WebView?, onComplete: () -> Unit) {
    if (webView == null) {
        onComplete()
        return
    }

    webView.stopLoading()
    webView.loadUrl("about:blank")
    webView.clearHistory()
    webView.clearCache(true)
    webView.clearFormData()
    WebStorage.getInstance().deleteAllData()

    CookieManager.getInstance().removeAllCookies {
        CookieManager.getInstance().flush()
        webView.loadUrl(InstagramRoutes.DM_INBOX, InstagramLanguagePreferences.requestHeaders)
        onComplete()
    }
}
