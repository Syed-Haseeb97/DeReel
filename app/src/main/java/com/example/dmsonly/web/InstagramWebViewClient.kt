package com.example.dmsonly.web

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.net.http.SslError
import android.os.Build
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.view.View
import com.example.dmsonly.web.InstagramRoutes.Decision
import com.posthog.PostHog
import org.json.JSONObject

class InstagramWebViewClient(
    private val onLoadingChanged: (Boolean) -> Unit,
    private val onMainFrameError: (String) -> Unit,
    private val onMainFrameRecovered: () -> Unit,
    private val onRendererGone: () -> Unit,
    private val onCurrentUrlChanged: (String?) -> Unit = {},
    private val onStoryClosedToHome: () -> Unit = {},
    private val onShieldSave: () -> Unit = {},
) : WebViewClient() {
    private val dmReelNavigationGuard = DmReelNavigationGuard()

    /**
     * Receives modern Jetpack WebKit navigation callbacks, including
     * same-document SPA navigations such as history.pushState/replaceState.
     *
     * This is a second line of defense behind the synchronous page-side
     * history hook in InstagramUiShield.
     */
    fun handleNavigationStarted(view: WebView, url: String) {
        dmReelNavigationGuard.redirectTarget(url)?.let { returnTo ->
            if (returnTo != url) view.loadUrl(returnTo)
            return
        }

        if (InstagramRoutes.isStoryUrl(url) &&
            !InstagramRoutes.canOpenStoryFrom(storySourceUrl(view))) {
            view.visibility = View.INVISIBLE
            view.stopLoading()
            view.loadUrl(InstagramRoutes.DM_INBOX)
            return
        }

        if (InstagramRoutes.isBlocked(url)) {
            view.visibility = View.INVISIBLE
            view.stopLoading()
            val cameFromStory = InstagramRoutes.isStoryUrl(lastObservedMainFrameUrl)
            lastObservedMainFrameUrl = url
            if (cameFromStory) onStoryClosedToHome() else onShieldSave()
            view.loadUrl(InstagramRoutes.SAFE_BACK_URL)
            return
        }
        lastObservedMainFrameUrl = url
        onCurrentUrlChanged(url)
        pinDmReelInPage(view)
    }

    private var lastObservedMainFrameUrl: String? = null

    private fun storySourceUrl(view: WebView): String? =
        view.url?.takeIf(InstagramRoutes::isBlocked) ?: lastObservedMainFrameUrl ?: view.url

    val isDmReelPinned: Boolean
        get() = dmReelNavigationGuard.isDmReelPinned

    fun pinDmReelFromPage(originUrl: String, reelUrl: String) {
        dmReelNavigationGuard.pinFromPage(originUrl, reelUrl)
    }

    fun clearDmReelFromPage(currentUrl: String, webViewUrl: String?) {
        if (InstagramRoutes.isDirectUrl(currentUrl) && InstagramRoutes.isDirectUrl(webViewUrl)) {
            dmReelNavigationGuard.clearPinnedFromPage()
        }
    }

    fun exitPinnedReelToDm(view: WebView) {
        val origin = dmReelNavigationGuard.exitToOriginatingDm() ?: InstagramRoutes.DM_INBOX
        lastObservedMainFrameUrl = origin
        onCurrentUrlChanged(origin)
        view.stopLoading()
        view.loadUrl(origin)
    }

    private fun pinDmReelInPage(view: WebView) {
        val origin = dmReelNavigationGuard.originatingDmUrl() ?: return
        val reel = dmReelNavigationGuard.pinnedReelUrl() ?: return
        view.evaluateJavascript(
            "window.__DM_ONLY_PIN_DM_REEL__ && window.__DM_ONLY_PIN_DM_REEL__(" +
                JSONObject.quote(origin) + "," + JSONObject.quote(reel) + ")",
            null
        )
    }

    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
        if (!request.isForMainFrame) return false
        dmReelNavigationGuard.redirectTarget(view.url)
        dmReelNavigationGuard.redirectTarget(request.url.toString())?.let { returnTo ->
            view.stopLoading()
            view.loadUrl(returnTo)
            return true
        }
        if (InstagramRoutes.isStoryUrl(request.url.toString()) &&
            !InstagramRoutes.canOpenStoryFrom(storySourceUrl(view))) {
            view.visibility = View.INVISIBLE
            view.stopLoading()
            view.loadUrl(InstagramRoutes.DM_INBOX)
            return true
        }
        return when (val decision = InstagramRoutes.decide(request.url)) {
            Decision.Allow -> {
                if (InstagramLanguagePreferences.shouldApply(request.method, request.url.host)) {
                    view.loadUrl(
                        request.url.toString(),
                        InstagramLanguagePreferences.requestHeaders
                    )
                    true
                } else {
                    false
                }
            }
            Decision.Block -> true
            is Decision.Redirect -> {
                view.visibility = View.INVISIBLE
                view.stopLoading()
                val cameFromStory = InstagramRoutes.isStoryUrl(view.url) ||
                    InstagramRoutes.isStoryUrl(lastObservedMainFrameUrl)
                lastObservedMainFrameUrl = request.url.toString()
                if (cameFromStory) onStoryClosedToHome() else onShieldSave()
                view.loadUrl(decision.url)
                true
            }
            is Decision.OpenExternally -> {
                openExternal(view, Uri.parse(decision.url))
                true
            }
        }
    }

    override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
        dmReelNavigationGuard.redirectTarget(url)?.let { returnTo ->
            view.stopLoading()
            view.loadUrl(returnTo)
            return
        }
        if (InstagramRoutes.isStoryUrl(url) &&
            !InstagramRoutes.canOpenStoryFrom(storySourceUrl(view))) {
            view.visibility = View.INVISIBLE
            view.stopLoading()
            view.loadUrl(InstagramRoutes.DM_INBOX)
            return
        }
        if (InstagramRoutes.isBlocked(url)) {
            view.visibility = View.INVISIBLE
            view.stopLoading()
            val cameFromStory = InstagramRoutes.isStoryUrl(lastObservedMainFrameUrl)
            lastObservedMainFrameUrl = url
            if (cameFromStory) onStoryClosedToHome() else onShieldSave()
            view.loadUrl(InstagramRoutes.SAFE_BACK_URL)
            return
        }
        lastObservedMainFrameUrl = url
        onCurrentUrlChanged(url)
        super.doUpdateVisitedHistory(view, url, isReload)
    }

    override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
        val history = view.copyBackForwardList()
        if (history.currentIndex >= 0) {
            dmReelNavigationGuard.restoreFromHistory(
                (0..history.currentIndex).map { history.getItemAtIndex(it).url },
                history.currentIndex
            )
        }
        dmReelNavigationGuard.redirectTarget(url)?.let { returnTo ->
            view.stopLoading()
            view.loadUrl(returnTo)
            return
        }
        if (InstagramRoutes.isStoryUrl(url) &&
            !InstagramRoutes.canOpenStoryFrom(storySourceUrl(view))) {
            view.visibility = View.INVISIBLE
            view.stopLoading()
            view.loadUrl(InstagramRoutes.DM_INBOX)
            return
        }
        if (InstagramRoutes.isBlocked(url)) {
            view.visibility = View.INVISIBLE
            view.stopLoading()
            val cameFromStory = InstagramRoutes.isStoryUrl(lastObservedMainFrameUrl)
            lastObservedMainFrameUrl = url
            if (cameFromStory) onStoryClosedToHome() else onShieldSave()
            view.loadUrl(InstagramRoutes.SAFE_BACK_URL)
            return
        }
        lastObservedMainFrameUrl = url
        onCurrentUrlChanged(url)
        pinDmReelInPage(view)
        onLoadingChanged(true)
        super.onPageStarted(view, url, favicon)
    }

    override fun onPageFinished(view: WebView, url: String?) {
        if (!InstagramRoutes.canRevealPage(url, view.url)) {
            if (InstagramRoutes.isBlocked(view.url)) {
                view.visibility = View.INVISIBLE
                view.stopLoading()
                view.loadUrl(InstagramRoutes.SAFE_BACK_URL)
            }
            return
        }
        if (InstagramRoutes.isStoryUrl(url) &&
            !InstagramRoutes.canOpenStoryFrom(storySourceUrl(view))) {
            view.visibility = View.INVISIBLE
            view.stopLoading()
            view.loadUrl(InstagramRoutes.DM_INBOX)
            return
        }
        if (runCatching { InstagramRoutes.isInstagramHost(Uri.parse(url ?: "")) }.getOrDefault(false)) {
            InstagramUiShield.install(view)
            pinDmReelInPage(view)
        }
        onCurrentUrlChanged(url)
        view.visibility = View.VISIBLE
        onLoadingChanged(false)
        onMainFrameRecovered()
        super.onPageFinished(view, url)
    }

    override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
        if (request.isForMainFrame) {
            PostHog.capture(
                event = "instagram_load_failed",
                properties = mapOf("failure_type" to "network", "error_code" to error.errorCode),
            )
            PostHog.logger.warn(
                "instagram main frame load failed",
                mapOf("failure_type" to "network", "error_code" to error.errorCode),
            )
            onLoadingChanged(false)
            onMainFrameError(error.description?.toString() ?: "Unable to connect to Instagram")
        }
        super.onReceivedError(view, request, error)
    }

    override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, errorResponse: WebResourceResponse) {
        if (request.isForMainFrame && errorResponse.statusCode >= 400) {
            PostHog.capture(
                event = "instagram_load_failed",
                properties = mapOf("failure_type" to "http", "status_code" to errorResponse.statusCode),
            )
            onLoadingChanged(false)
            onMainFrameError("Instagram returned HTTP " + errorResponse.statusCode + ". Try again in a moment.")
        }
        super.onReceivedHttpError(view, request, errorResponse)
    }

    override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
        handler.cancel()
        if (error.url == view.url) {
            PostHog.capture(
                event = "instagram_load_failed",
                properties = mapOf("failure_type" to "ssl", "error_code" to error.primaryError),
            )
            onLoadingChanged(false)
            onMainFrameError("The secure connection to Instagram could not be verified.")
        }
    }

    override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
        PostHog.capture(
            event = "instagram_load_failed",
            properties = mapOf("failure_type" to "renderer_gone"),
        )
        PostHog.logger.error(
            "webview renderer process gone",
            mapOf("did_crash" to (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && detail.didCrash())),
        )
        onLoadingChanged(false)
        onRendererGone()
        return true
    }

    private fun openExternal(view: WebView, uri: Uri) {
        try {
            view.context.startActivity(Intent(Intent.ACTION_VIEW, uri))
            PostHog.capture(event = "external_link_opened")
        } catch (_: ActivityNotFoundException) {
            onMainFrameError("No app can open this link.")
        }
    }
}
