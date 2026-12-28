# DeReel: SPEC

DeReel is an Android utility wrapping Instagram's mobile web client in a hardened WebView so users can use DMs, people search, Explore (filtered), notifications, and profiles without Home feed or Reels scrolling.

## 1. Identity & Stack

- Application ID / namespace: `com.example.dmsonly`
- Language & UI: Kotlin, Jetpack Compose, Material 3 (system light/dark theme)
- Web engine: Android `WebView` + `androidx.webkit:webkit` (`DOCUMENT_START_SCRIPT`, `NAVIGATION_LISTENER`)
- SDK levels: `minSdk = 24`, `compileSdk = 37`, `targetSdk = 37`, JDK 17
- Tests: JUnit 4 unit tests under `app/src/test/java/com/example/dmsonly/web/`

## 2. Navigation & Custom Bottom Bar

DeReel provides an Instagram-style native bottom bar (`DeReelBottomBar`) hidden on auth/login screens and synced to the active WebView URL:

1. **DMs** → `https://www.instagram.com/direct/inbox/` (default landing screen)
2. **Search** → `https://www.instagram.com/explore/search/` (people search only)
3. **Explore** → `https://www.instagram.com/explore/` (discovery chrome only; feed/Reels hidden with a calm banner)
4. **Activity** → `https://www.instagram.com/notifications/` (also maps `/accounts/activity/*`)
5. **Profile** → dynamically discovered own profile URL (`https://www.instagram.com/<username>/`, falling back to `/accounts/edit/`)

Home Feed and Reels are intentionally excluded from the bottom bar.

## 3. Route & Content Shielding Policy

- **Blocked routes (redirected to DM inbox or originating DM):**
  - `/`, `/feed/*`, `/home/*`, `/timeline/*`, `/reels/*`, `/p/*`, `/tv/*`
  - `/explore/*` except `/explore` and `/explore/search/*`
  - `/<username>/reels` and `/<username>/reels/*` (Reels tab inside profiles)
  - `/stories/*` when opened from a blocked route
  - Individual `/reel/<id>/` when not opened from `/direct/*`
- **DM-shared Reel confinement:**
  - Opening an individual `/reel/<id>/` from a DM thread pins the navigation to that exact shortcode via `DmReelNavigationGuard` and the `window.DeReelGuard` JS bridge.
  - Vertical swipes, wheel scrolls, and transitions to another Reel or blocked route return immediately to the originating DM thread.
- **DOM/CSS shielding (`InstagramUiShield`):**
  - Injected at document start and on page finish, with a debounced `MutationObserver` (`scheduleContentFilter`).
  - Hides Home/Reels navigation controls, post/Reel/video cards inside Search, Explore, Activity/Notifications, and Profile grids, Instagram's duplicate mobile-web bottom nav bar, and the floating `"Use the app"` promo banner.
  - Discovers the signed-in user's own profile URL and reports it via `window.DeReelGuard.reportProfileUrl(...)` (validated strictly in `InstagramRoutes.sanitizeProfileUrl`).
- **External links & auth:**
  - Auth routes (`/accounts/login`, `/challenge`, `/checkpoint`, `/oauth`, `/consent`) remain allowed and hide the bottom bar.
  - Non-Instagram HTTP(S) links open in an external browser; non-HTTP(S) schemes are blocked.

## 4. Reliability & Quality Bar

- Never persist an empty WebView state bundle; fall back to `DM_INBOX` if `restoreState()` returns null, empty history, a blank URL, or a blocked route.
- Own `WebView.destroy()` solely in `AndroidView.onRelease` (never double-destroy).
- Respect system light/dark themes and `Accept-Language: en-US,en;q=0.9` on Instagram GET navigations.
- CI (`./gradlew testDebugUnitTest assembleDebug lintDebug`) must pass with 0 errors. Artifacts use `retention-days: 7`.
- Never commit `local.properties`, keystores, `keystore.properties`, or credentials.
