package com.example.dmsonly.web

import android.net.Uri
import java.net.URI

enum class DeReelTab {
    HOME,
    SEARCH,
    DMS,
    NOTIFICATIONS,
    PROFILE,
}

object InstagramRoutes {
    const val DM_INBOX = "https://www.instagram.com/direct/inbox/"
    const val SEARCH_URL = "https://www.instagram.com/explore/search/"
    const val EXPLORE_URL = "https://www.instagram.com/explore/"
    const val NOTIFICATIONS_URL = "https://www.instagram.com/notifications/"
    const val PROFILE_FALLBACK_URL = "https://www.instagram.com/accounts/edit/"
    const val SAFE_BACK_URL = DM_INBOX
    private const val INSTAGRAM_HOST = "instagram.com"
    private const val WWW_INSTAGRAM_HOST = "www.instagram.com"

    val FEED_HOSTS = setOf(INSTAGRAM_HOST, WWW_INSTAGRAM_HOST)
    val BLOCKED_FIRST_SEGMENTS = setOf("feed", "home", "timeline", "reels", "p", "tv")

    private val RESERVED_FIRST_SEGMENTS = setOf(
        "accounts",
        "challenge",
        "checkpoint",
        "consent",
        "direct",
        "explore",
        "feed",
        "home",
        "legal",
        "notifications",
        "oauth",
        "p",
        "reel",
        "reels",
        "stories",
        "timeline",
        "tv",
        "web",
    )

    fun isInstagramHost(uri: Uri): Boolean = isInstagramHostName(uri.host)
    private fun isInstagramHostName(host: String?): Boolean {
        val normalized = host?.lowercase() ?: return false
        return normalized == INSTAGRAM_HOST || normalized == WWW_INSTAGRAM_HOST
    }

    fun isInstagramHost(raw: String?): Boolean = parseJavaUri(raw)?.host?.let(::isInstagramHostName) == true

    fun isInboxUrl(raw: String?): Boolean = parseJavaUri(raw)?.let { uri ->
        isInstagramHostName(uri.host) && normalizePath(uri.path) == "/direct/inbox"
    } == true

    fun isDirectUrl(raw: String?): Boolean = parseJavaUri(raw)?.let { uri ->
        isInstagramHostName(uri.host) && isDirectPath(uri.path)
    } == true

    fun isStoryUrl(raw: String?): Boolean = parseJavaUri(raw)?.let { uri ->
        isInstagramHostName(uri.host) && isStoryPath(uri.path)
    } == true

    /** Home-launched Stories are rejected because their underlying page is a blocked feed. */
    fun canOpenStoryFrom(sourceUrl: String?): Boolean = !isBlocked(sourceUrl)

    fun isStoryPath(path: String?): Boolean {
        val normalized = normalizePath(path).lowercase()
        return normalized == "/stories" || normalized.startsWith("/stories/")
    }

    fun isAuthFlowUrl(raw: String?): Boolean = parseJavaUri(raw)?.let { uri ->
        isInstagramHostName(uri.host) && isAuthenticationRoute(normalizePath(uri.path))
    } == true

    fun isBlocked(uri: Uri): Boolean = isInstagramHost(uri) && isBlockedPath(uri.path)

    fun isBlocked(raw: String?): Boolean = parseJavaUri(raw)?.let { uri ->
        isInstagramHostName(uri.host) && isBlockedPath(uri.path)
    } == true

    fun canRevealPage(finishedUrl: String?, currentUrl: String?): Boolean {
        if (finishedUrl.isNullOrBlank() || currentUrl.isNullOrBlank()) return false
        val finished = parseJavaUri(finishedUrl) ?: return false
        val current = parseJavaUri(currentUrl) ?: return false
        if (!isInstagramHostName(finished.host) || !isInstagramHostName(current.host)) return false
        return finished.toASCIIString() == current.toASCIIString() &&
            !isBlockedPath(finished.path) && !isBlockedPath(current.path)
    }

    fun decide(uri: Uri): Decision = when {
        isInstagramHost(uri) && isBlocked(uri) -> Decision.Redirect(DM_INBOX)
        isInstagramHost(uri) -> Decision.Allow
        uri.scheme == "http" || uri.scheme == "https" -> Decision.OpenExternally(uri.toString())
        else -> Decision.Block
    }

    fun decide(raw: String): Decision? = parseJavaUri(raw)?.let { uri ->
        when {
            isInstagramHostName(uri.host) && isBlockedPath(uri.path) -> Decision.Redirect(DM_INBOX)
            isInstagramHostName(uri.host) -> Decision.Allow
            uri.scheme == "http" || uri.scheme == "https" -> Decision.OpenExternally(uri.toString())
            else -> Decision.Block
        }
    }

    fun isBlockedPath(path: String?): Boolean {
        val normalized = normalizePath(path)
        if (normalized == "/") return true
        val segments = normalized.removePrefix("/").split("/")
        val first = decodeSegment(segments.getOrNull(0).orEmpty()).lowercase()
        val second = decodeSegment(segments.getOrNull(1).orEmpty()).lowercase()
        if (first == "explore") return !isPeopleSearchPath(normalized)
        if (first in BLOCKED_FIRST_SEGMENTS) return true
        // Block Reels tab inside any profile page (/<username>/reels or /<username>/reels/*).
        if (second == "reels" && first !in RESERVED_FIRST_SEGMENTS) return true
        return false
    }

    fun isPeopleSearchPath(path: String?): Boolean {
        val normalized = normalizePath(path).lowercase()
        return normalized == "/explore" || normalized == "/explore/search" ||
            normalized.startsWith("/explore/search/")
    }

    fun isNotificationsPath(path: String?): Boolean {
        val normalized = normalizePath(path).lowercase()
        return normalized == "/notifications" || normalized.startsWith("/notifications/") ||
            normalized == "/accounts/activity" || normalized.startsWith("/accounts/activity/")
    }

    fun isProfilePath(path: String?): Boolean {
        val normalized = normalizePath(path)
        if (normalized == "/") return false
        val segments = normalized.removePrefix("/").split("/")
        val first = decodeSegment(segments.getOrNull(0).orEmpty()).lowercase()
        if (first.isEmpty() || first in RESERVED_FIRST_SEGMENTS) return false
        if (segments.size == 1) return true
        val second = decodeSegment(segments.getOrNull(1).orEmpty()).lowercase()
        return segments.size == 2 && (second == "tagged" || second == "saved" || second == "followers" || second == "following")
    }

    /** Validates and canonicalizes a discovered own-profile URL from the WebView DOM. */
    fun sanitizeProfileUrl(raw: String?): String? {
        val uri = parseJavaUri(raw) ?: return null
        if (!isInstagramHostName(uri.host)) return null
        val normalized = normalizePath(uri.path)
        val segments = normalized.removePrefix("/").split("/")
        if (segments.size != 1) return null
        val username = decodeSegment(segments[0])
        if (username.isBlank() || username.lowercase() in RESERVED_FIRST_SEGMENTS) return null
        if (!username.matches(Regex("[A-Za-z0-9._]{1,30}"))) return null
        return "https://www.instagram.com/$username/"
    }

    fun tabForUrl(raw: String?, ownProfileUrl: String? = null): DeReelTab? {
        val uri = parseJavaUri(raw) ?: return null
        if (!isInstagramHostName(uri.host)) return null
        val path = normalizePath(uri.path).lowercase()
        return when {
            isAuthenticationRoute(path) -> null
            isDirectPath(path) -> DeReelTab.DMS
            path == "/explore" || path == "/explore/search" || path.startsWith("/explore/search/") -> DeReelTab.SEARCH
            isNotificationsPath(path) -> DeReelTab.NOTIFICATIONS
            path == "/accounts/edit" || path.startsWith("/accounts/edit/") -> DeReelTab.PROFILE
            ownProfileUrl != null && sanitizeProfileUrl(ownProfileUrl)?.let {
                path == normalizePath(parseJavaUri(it)?.path).lowercase() ||
                    path.startsWith(normalizePath(parseJavaUri(it)?.path).lowercase() + "/")
            } == true -> DeReelTab.PROFILE
            isProfilePath(path) -> DeReelTab.PROFILE
            else -> null
        }
    }

    /** Returns null for [DeReelTab.HOME], which renders natively instead of inside the WebView. */
    fun targetUrlForTab(tab: DeReelTab, ownProfileUrl: String?): String? = when (tab) {
        DeReelTab.HOME -> null
        DeReelTab.SEARCH -> SEARCH_URL
        DeReelTab.DMS -> DM_INBOX
        DeReelTab.NOTIFICATIONS -> NOTIFICATIONS_URL
        DeReelTab.PROFILE -> sanitizeProfileUrl(ownProfileUrl) ?: PROFILE_FALLBACK_URL
    }

    /**
     * Returns true when [raw] is a top-level destination whose Back action
     * should return directly to DeReel's native Home screen rather than
     * cycling through previously visited tabs.
     */
    fun isTopLevelSectionUrl(raw: String?, ownProfileUrl: String? = null): Boolean {
        val uri = parseJavaUri(raw) ?: return false
        if (!isInstagramHostName(uri.host)) return false
        val path = normalizePath(uri.path).lowercase()
        if (isAuthenticationRoute(path)) return false
        if (path == "/direct/inbox" || path == "/explore" || path == "/explore/search") return true
        if (path == "/notifications" || path == "/accounts/activity" || path == "/accounts/edit") return true
        val ownPath = ownProfileUrl?.let { sanitizeProfileUrl(it) }
            ?.let { parseJavaUri(it)?.path }
            ?.let { normalizePath(it).lowercase() }
        if (ownPath != null && path == ownPath) return true
        return false
    }

    private fun decodeSegment(segment: String): String =
        runCatching { URI("/$segment").path.removePrefix("/").substringBefore("/") }
            .getOrDefault(segment)

    private fun isAuthenticationRoute(path: String): Boolean =
        path == "/accounts/login" || path.startsWith("/accounts/login/") ||
        path == "/challenge" || path.startsWith("/challenge/") ||
        path == "/checkpoint" || path.startsWith("/checkpoint/") ||
        path == "/oauth" || path.startsWith("/oauth/") ||
        path == "/consent" || path.startsWith("/consent/")

    private fun isDirectPath(path: String?): Boolean {
        val normalized = normalizePath(path)
        return normalized == "/direct" || normalized.startsWith("/direct/")
    }

    private fun normalizePath(path: String?): String {
        val value = path?.trim().orEmpty()
        if (value.isEmpty()) return "/"
        return value.replace(Regex("/+"), "/").let { if (it.length > 1) it.trimEnd('/') else it }
    }

    private fun parseJavaUri(raw: String?): URI? =
        raw?.takeIf { it.isNotBlank() }?.let { runCatching { URI(it) }.getOrNull() }

    sealed interface Decision {
        data object Allow : Decision
        data object Block : Decision
        data class Redirect(val url: String) : Decision
        data class OpenExternally(val url: String) : Decision
    }
}
