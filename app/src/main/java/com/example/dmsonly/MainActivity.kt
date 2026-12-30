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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.dmsonly.update.AppUpdater
import com.example.dmsonly.update.UpdateState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.dmsonly.data.DailyFactsProvider
import com.example.dmsonly.data.DeReelStatsStore
import com.example.dmsonly.data.TimeGreeting
import com.example.dmsonly.ui.DeReelBottomBar
import com.example.dmsonly.ui.DeReelHomeScreen
import com.example.dmsonly.ui.DeReelOnboardingScreen
import com.example.dmsonly.ui.theme.DeReelTheme
import kotlinx.coroutines.delay
import java.util.Calendar
import com.example.dmsonly.web.DeReelTab
import com.example.dmsonly.web.InstagramBackNavigation
import com.example.dmsonly.web.InstagramLanguagePreferences
import com.example.dmsonly.web.InstagramRoutes
import com.example.dmsonly.web.InstagramWebView
import com.example.dmsonly.web.StoryTrayItem
import com.example.dmsonly.web.clearInstagramSession
import com.posthog.PostHog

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
    var showHome by rememberSaveable { mutableStateOf(true) }
    var storyOpenedFromHome by rememberSaveable { mutableStateOf(false) }
    var stories by remember { mutableStateOf<List<StoryTrayItem>>(emptyList()) }
    var updateState by remember { mutableStateOf<UpdateState>(UpdateState.Idle) }
    val context = LocalContext.current
    val statsStore = remember(context) { DeReelStatsStore(context) }
    var userProfile by remember { mutableStateOf(statsStore.getUserProfile()) }
    var editingProfile by rememberSaveable { mutableStateOf(false) }
    var statsVersion by remember { mutableIntStateOf(0) }
    var remoteFacts by remember { mutableStateOf(DailyFactsProvider.loadCachedRemoteFacts(context)) }
    var isAppResumed by remember { mutableStateOf(false) }
    val sessionTracker = remember {
        object {
            var startedMs: Long = 0L
            fun flush(store: DeReelStatsStore, keepRunning: Boolean): Boolean {
                if (startedMs <= 0L) return false
                val now = System.currentTimeMillis()
                val delta = (now - startedMs).coerceIn(0L, 6L * 60L * 60L * 1000L)
                startedMs = if (keepRunning) now else 0L
                if (delta > 0L) {
                    store.addForegroundMillis(delta)
                    return true
                }
                return false
            }
        }
    }

    // Track real active foreground time on DeReel (flushed on pause and every 15s while active).
    DisposableEffect(context) {
        val activity = context as? ComponentActivity
        if (activity == null) {
            onDispose { }
        } else {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> {
                        isAppResumed = true
                        sessionTracker.startedMs = System.currentTimeMillis()
                    }
                    Lifecycle.Event.ON_PAUSE -> {
                        isAppResumed = false
                        if (sessionTracker.flush(statsStore, keepRunning = false)) {
                            statsVersion++
                        }
                    }
                    else -> Unit
                }
            }
            activity.lifecycle.addObserver(observer)
            if (activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                isAppResumed = true
                sessionTracker.startedMs = System.currentTimeMillis()
            }
            onDispose {
                isAppResumed = false
                if (sessionTracker.flush(statsStore, keepRunning = false)) {
                    statsVersion++
                }
                activity.lifecycle.removeObserver(observer)
            }
        }
    }

    LaunchedEffect(isAppResumed) {
        if (!isAppResumed) return@LaunchedEffect
        while (true) {
            delay(15_000L)
            if (sessionTracker.flush(statsStore, keepRunning = true)) {
                statsVersion++
            }
        }
    }

    LaunchedEffect(Unit) {
        val synced = DailyFactsProvider.syncRemoteFactsIfStale(context.applicationContext)
        if (synced.isNotEmpty()) {
            remoteFacts = synced
        }
    }

    LaunchedEffect(Unit) {
        updateState = AppUpdater.checkAndDownloadSilently(
            context = context.applicationContext,
            currentVersion = BuildConfig.VERSION_NAME,
            repo = BuildConfig.UPDATE_REPO,
        )
    }

    val isAuthScreen = InstagramRoutes.isAuthFlowUrl(currentUrl)
    val isOnboardingVisible = userProfile == null || editingProfile
    val isHomeVisible = !isOnboardingVisible && showHome && !isAuthScreen
    val selectedTab = if (isHomeVisible) DeReelTab.HOME else InstagramRoutes.tabForUrl(currentUrl, ownProfileUrl)

    LaunchedEffect(isHomeVisible) {
        if (isHomeVisible) {
            webView?.evaluateJavascript(
                "window.__DM_ONLY_FETCH_STORIES__ && window.__DM_ONLY_FETCH_STORIES__(false)",
                null
            )
        }
    }

    SideEffect {
        onRegisterBackHandler {
            if (editingProfile && userProfile != null) {
                editingProfile = false
                return@onRegisterBackHandler true
            }
            if (isOnboardingVisible || isHomeVisible) return@onRegisterBackHandler false
            val wv = webView ?: run {
                showHome = true
                return@onRegisterBackHandler true
            }
            if (isAuthScreen) {
                return@onRegisterBackHandler InstagramBackNavigation.goBack(wv)
            }
            if (storyOpenedFromHome && InstagramRoutes.isStoryUrl(wv.url)) {
                storyOpenedFromHome = false
                showHome = true
                return@onRegisterBackHandler true
            }
            if (InstagramRoutes.isTopLevelSectionUrl(wv.url, ownProfileUrl)) {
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
            if (!isAuthScreen && !isOnboardingVisible) {
                DeReelBottomBar(
                    selectedTab = selectedTab,
                    onTabSelected = { tab ->
                        errorMessage = null
                        storyOpenedFromHome = false
                        PostHog.capture(
                            event = "tab_selected",
                            properties = mapOf("tab" to tab.name.lowercase()),
                        )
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
                        if (!url.isNullOrBlank()) {
                            currentUrl = url
                            if (!InstagramRoutes.isStoryUrl(url)) {
                                storyOpenedFromHome = false
                            }
                        }
                    },
                    onProfileUrlDiscovered = { profileUrl ->
                        ownProfileUrl = profileUrl
                    },
                    onStoriesUpdated = { parsed ->
                        stories = parsed
                    },
                    onStoryClosedToHome = {
                        if (storyOpenedFromHome) {
                            storyOpenedFromHome = false
                            showHome = true
                        }
                    },
                    onShieldSave = {
                        if (statsStore.recordShieldSave()) {
                            PostHog.capture(event = "distraction_blocked")
                            statsVersion++
                        }
                    },
                )

                if (isLoading && !isHomeVisible) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .align(Alignment.TopCenter),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.background,
                    )
                }

                if (!isHomeVisible) {
                    errorMessage?.let { message ->
                        ErrorOverlay(
                            message = message,
                            onRetry = {
                                PostHog.capture(event = "load_retry_clicked")
                                errorMessage = null
                                reloadToken++
                            },
                        )
                    }
                }
            }

            if (isOnboardingVisible) {
                DeReelOnboardingScreen(
                    initialName = userProfile?.name.orEmpty(),
                    initialAge = userProfile?.age?.toString().orEmpty(),
                    isEditing = userProfile != null,
                    onSubmit = { name, age ->
                        // Name and age stay on the device; only the action is recorded.
                        PostHog.capture(
                            event = if (userProfile == null) "onboarding_completed" else "profile_updated",
                        )
                        statsStore.saveUserProfile(name, age)
                        userProfile = statsStore.getUserProfile()
                        editingProfile = false
                        statsVersion++
                    },
                )
            } else if (isHomeVisible) {
                val profile = userProfile
                val activeName = profile?.name.orEmpty()
                val activeAge = profile?.age ?: 22
                val todayStats = remember(statsVersion, activeAge) {
                    statsStore.todayStats(activeAge)
                }
                val currentHour = remember(statsVersion) {
                    Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                }
                val dayOfYear = remember(statsVersion) {
                    Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
                }
                val greeting = remember(statsVersion, activeName) {
                    TimeGreeting.currentGreeting(activeName)
                }
                val timeBucketLabel = remember(currentHour) {
                    TimeGreeting.bucketLabel(currentHour)
                }
                val isDaytime = remember(currentHour) {
                    TimeGreeting.isDaytime(currentHour)
                }
                val dailyFact = remember(dayOfYear, activeAge, remoteFacts) {
                    DailyFactsProvider.factForDate(dayOfYear, activeAge, remoteFacts)
                }
                DeReelHomeScreen(
                    stories = stories,
                    isLoggedIn = true,
                    greeting = greeting,
                    timeBucketLabel = timeBucketLabel,
                    isDaytime = isDaytime,
                    todayStats = todayStats,
                    dailyFact = dailyFact,
                    onStoryClick = { item ->
                        PostHog.capture(
                            event = "story_opened",
                            properties = mapOf("has_unseen" to item.hasUnseen),
                        )
                        errorMessage = null
                        storyOpenedFromHome = true
                        showHome = false
                        currentUrl = item.storyUrl
                        webView?.let { wv ->
                            wv.stopLoading()
                            wv.loadUrl(item.storyUrl, InstagramLanguagePreferences.requestHeaders)
                        }
                    },
                    onRefreshStories = {
                        PostHog.capture(event = "stories_refreshed")
                        webView?.evaluateJavascript(
                            "window.__DM_ONLY_FETCH_STORIES__ && window.__DM_ONLY_FETCH_STORIES__(true)",
                            null
                        )
                    },
                    onEditProfile = {
                        editingProfile = true
                    },
                    onRefreshSession = {
                        PostHog.capture(event = "instagram_session_refreshed")
                        errorMessage = null
                        reloadToken++
                        showHome = false
                    },
                    onClearSession = {
                        showClearDialog = true
                    },
                )
            }

            // Shown only after a silent background download completes (zero progress bar).
            val readyUpdate = updateState as? UpdateState.Ready
            if (readyUpdate != null) {
                UpdateReadyBanner(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    onRestartClick = {
                        val activity = context as? ComponentActivity ?: return@UpdateReadyBanner
                        PostHog.capture(
                            event = "app_update_install_clicked",
                            properties = mapOf("version" to readyUpdate.versionTag),
                        )
                        AppUpdater.launchInstallAndRestart(activity, readyUpdate.apkFile)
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
                        PostHog.capture(event = "instagram_session_cleared")
                        showClearDialog = false
                        showHome = false
                        storyOpenedFromHome = false
                        stories = emptyList()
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
private fun UpdateReadyBanner(
    onRestartClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "The app has been updated, click to restart",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Button(
                onClick = onRestartClick,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Text(
                    text = "Restart",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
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
