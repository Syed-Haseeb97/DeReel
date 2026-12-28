package com.example.dmsonly

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.webkit.WebView
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.dmsonly.ui.DeReelBottomBar
import com.example.dmsonly.ui.DeReelHomeScreen
import com.example.dmsonly.ui.theme.DeReelTheme
import com.example.dmsonly.web.DeReelTab
import com.example.dmsonly.web.InstagramBackNavigation
import com.example.dmsonly.web.InstagramLanguagePreferences
import com.example.dmsonly.web.InstagramRoutes
import com.example.dmsonly.web.InstagramWebView
import com.example.dmsonly.web.clearInstagramSession

private const val WEBVIEW_STATE_KEY = "webview_state"

class MainActivity : ComponentActivity() {

    private var activeWebView: WebView? = null
    private var restoredWebViewState: Bundle? = null
    private var backHandlerAction: (() -> Boolean)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        restoredWebViewState = savedInstanceState?.getBundle(WEBVIEW_STATE_KEY)

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (backHandlerAction?.invoke() == true) {
                        return
                    }
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        )

        setContent {
            DeReelTheme {
                val darkTheme = isSystemInDarkTheme()
                val systemBarColor = MaterialTheme.colorScheme.surface.toArgb()
                SideEffect {
                    @Suppress("DEPRECATION")
                    window.statusBarColor = systemBarColor
                    val supportsLightNavigationBar = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1
                    @Suppress("DEPRECATION")
                    window.navigationBarColor =
                        if (supportsLightNavigationBar) systemBarColor else Color.BLACK
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = !darkTheme
                        isAppearanceLightNavigationBars = supportsLightNavigationBar && !darkTheme
                    }
                }
                DeReelApp(
                    initialWebViewState = restoredWebViewState,
                    onWebViewReady = { activeWebView = it },
                    onRegisterBackHandler = { handler -> backHandlerAction = handler },
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        activeWebView?.let { webView ->
            // Avoid persisting an empty bundle during an early configuration relaunch,
            // which previously caused restoreState() to stall on a blank screen.
            if (!webView.url.isNullOrBlank()) {
                val webViewState = Bundle()
                val savedList = webView.saveState(webViewState)
                if (savedList != null && savedList.size > 0) {
                    outState.putBundle(WEBVIEW_STATE_KEY, webViewState)
                }
            }
        }
        super.onSaveInstanceState(outState)
    }
}

@Composable
private fun DeReelApp(
    initialWebViewState: Bundle?,
    onWebViewReady: (WebView) -> Unit,
    onRegisterBackHandler: (() -> Boolean) -> Unit,
) {
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var reloadToken by remember { mutableIntStateOf(0) }
    var showClearDialog by remember { mutableStateOf(false) }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var currentUrl by rememberSaveable { mutableStateOf<String?>(InstagramRoutes.DM_INBOX) }
    var ownProfileUrl by rememberSaveable { mutableStateOf<String?>(null) }
    var showHome by rememberSaveable { mutableStateOf(false) }

    val isAuthScreen = InstagramRoutes.isAuthFlowUrl(currentUrl)
    val selectedTab = if (showHome) DeReelTab.HOME else InstagramRoutes.tabForUrl(currentUrl, ownProfileUrl)

    SideEffect {
        onRegisterBackHandler {
            if (showHome) return@onRegisterBackHandler false
            val wv = webView ?: return@onRegisterBackHandler false
            if (isAuthScreen) {
                return@onRegisterBackHandler InstagramBackNavigation.goBack(wv)
            }
            if (InstagramRoutes.isInboxUrl(wv.url)) {
                showHome = true
                return@onRegisterBackHandler true
            }
            if (InstagramBackNavigation.goBack(wv)) {
                return@onRegisterBackHandler true
            }
            showHome = true
            true
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showHome || !isAuthScreen) {
                DeReelBottomBar(
                    selectedTab = selectedTab,
                    onTabSelected = { tab ->
                        errorMessage = null
                        if (tab == DeReelTab.HOME) {
                            showHome = true
                            return@DeReelBottomBar
                        }
                        showHome = false
                        val targetUrl = InstagramRoutes.targetUrlForTab(tab, ownProfileUrl) ?: return@DeReelBottomBar
                        currentUrl = targetUrl
                        webView?.let { wv ->
                            if (wv.url != targetUrl) {
                                wv.stopLoading()
                                wv.loadUrl(targetUrl, InstagramLanguagePreferences.requestHeaders)
                                if (tab == DeReelTab.PROFILE && ownProfileUrl == null) {
                                    isLoading = true
                                }
                            }
                        }
                    },
                )
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(bottom = padding.calculateBottomPadding()),
        ) {
            // Keep the WebView mounted underneath Home so login tokens, cookies,
            // and scroll state stay instant and intact when switching tabs.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
            ) {
                InstagramWebView(
                    modifier = Modifier.fillMaxSize(),
                    initialWebViewState = initialWebViewState,
                    reloadToken = reloadToken,
                    onWebViewReady = {
                        webView = it
                        onWebViewReady(it)
                    },
                    onLoadingChanged = { isLoading = it },
                    onError = { errorMessage = it },
                    onRecovered = { errorMessage = null },
                    onCurrentUrlChanged = { url ->
                        if (!url.isNullOrBlank()) currentUrl = url
                    },
                    onProfileUrlDiscovered = { profileUrl ->
                        ownProfileUrl = profileUrl
                    },
                )

                if (isLoading && !showHome) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .align(Alignment.TopCenter),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.background,
                    )
                }

                if (!showHome) {
                    errorMessage?.let { message ->
                        ErrorOverlay(
                            message = message,
                            onRetry = {
                                errorMessage = null
                                reloadToken++
                            },
                        )
                    }
                }
            }

            if (showHome) {
                DeReelHomeScreen(
                    onRefreshSession = {
                        errorMessage = null
                        reloadToken++
                        showHome = false
                    },
                    onClearSession = {
                        showClearDialog = true
                    },
                )
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("Clear Instagram session?") },
            text = {
                Text(
                    "This clears this app's WebView cookies, cache, and history. " +
                        "It does not change your Instagram account."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        showHome = false
                        ownProfileUrl = null
                        currentUrl = InstagramRoutes.DM_INBOX
                        clearInstagramSession(webView) {
                            errorMessage = null
                            isLoading = true
                        }
                    }
                ) {
                    Text("Clear")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun ErrorOverlay(
    message: String,
    onRetry: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(message, color = MaterialTheme.colorScheme.onBackground)
                TextButton(onClick = onRetry) {
                    Text("Retry")
                }
            }
        }
    }
}
