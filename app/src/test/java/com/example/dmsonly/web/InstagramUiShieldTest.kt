package com.example.dmsonly.web

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InstagramUiShieldTest {

    @Test
    fun shieldHidesHomeAndReelsButKeepsExploreAndSearchControls() {
        val script = InstagramUiShield.script

        assertTrue(script.contains("""html[data-dms-only-home=\"true\"] main article"""))
        assertTrue(script.contains("""a[href^=\"/reels\"]"""))
        assertTrue(script.contains("""a[href^=\"/feed\"]"""))
        assertTrue(script.contains("""a[aria-label=\"Home\"]"""))
        assertFalse(script.contains("""a[href^=\"/explore\"]"""))
        assertFalse(script.contains("""a[aria-label=\"Explore\"]"""))
        assertFalse(script.contains("""a[aria-label=\"Search\"]"""))
        assertTrue(script.contains("visibility: hidden !important"))
        assertTrue(script.contains("pointer-events: none !important"))
        assertFalse(script.contains("function hideFeedPosts()"))
        assertFalse(script.contains("setProperty(\"display\", \"none\""))
        assertFalse(script.contains("/explore"))
        assertFalse(script.contains("aria-label=\\\"Search\\\""))
    }

    @Test
    fun shieldBlocksBlockedSpaRoutesIncludingRoot() {
        val script = InstagramUiShield.script

        assertTrue(script.contains("function isBlockedPath(path)"))
        assertTrue(script.contains("""if (normalized === "/") return true;"""))
        assertTrue(script.contains("function isBlockedUrl(raw)"))
        assertTrue(script.contains("function guardLocation()"))
        assertTrue(script.contains("""["pushState", "replaceState"]"""))
        assertTrue(script.contains("""window.addEventListener("popstate", applyShield)"""))
        assertTrue(script.contains("""window.addEventListener("hashchange", applyShield)"""))
    }

    @Test
    fun shieldGuardsDmReelContextAndVerticalSwipeEscape() {
        val script = InstagramUiShield.script

        assertTrue(script.contains("function isDirectPath(path)"))
        assertTrue(script.contains("function isIndividualReelPath(path)"))
        assertTrue(script.contains("function sameIndividualReel(raw, reference)"))
        assertTrue(script.contains("!sameIndividualReel(target.href, lastDmReelUrl)"))
        assertTrue(script.contains("function routeTransitionBlocked(raw)"))
        assertTrue(script.contains("function returnToDmReel()"))
        assertTrue(script.contains("dmReelTouchStart"))
        assertTrue(script.contains("!dmReelContextActive || !isIndividualReelPath(location.pathname)"))
        assertTrue(script.contains("event.preventDefault()"))
        assertTrue(script.contains("passive: false"))
    }

    @Test
    fun shieldDoesNotPersistReelContextInStorage() {
        val script = InstagramUiShield.script

        assertFalse(script.contains("sessionStorage"))
        assertFalse(script.contains("localStorage"))
    }
}
