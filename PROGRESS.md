# PROGRESS

## Current State

Custom Instagram-style distraction-free bottom bar, section-level Reels/feed shielding, WebView lifecycle fixes, CI artifact retention, and updated project docs are implemented and verified.

## Completed

- **Custom native bottom bar** (`DeReelBottomBar.kt` + `MainActivity.kt`):
  - Added 5-tab Instagram-style bottom bar: **DMs**, **Search**, **Explore**, **Activity**, **Profile** (no Home feed, no Reels).
  - Custom outlined/filled Compose vector icons adapting to light/dark theme (including cutout crease on filled DM paper-plane and Explore compass).
  - Automatically hidden on auth/login screens and synced to live WebView URL via `onCurrentUrlChanged`.
- **Section-level anti-Reels & anti-feed shielding** (`InstagramRoutes.kt` + `InstagramUiShield.kt`):
  - Blocked `/<username>/reels` and `/<username>/reels/*` inside profiles.
  - Added `/notifications/` routing alongside `/accounts/activity/*` (Instagram redirects `/accounts/activity/` → `/notifications/` on mobile web).
  - Replaced single-shot style observer with debounced `scheduleContentFilter()` so lazily rendered `/p/`, `/reel/`, `/reels/`, `/tv/`, and `main video` elements stay hidden across Search, Explore, Activity/Notifications, and Profile.
  - Added calm inline banners in Explore and filtered Profile grids.
  - Added dynamic own-profile URL discovery via `window.DeReelGuard.reportProfileUrl(...)` with strict validation in `InstagramRoutes.sanitizeProfileUrl(...)`.
  - Added targeted DOM hiding for Instagram's duplicate mobile-web bottom nav bar and floating `"Use the app"` promo strip.
- **WebView lifecycle fixes** (`InstagramWebView.kt` + `MainActivity.kt`):
  - Fixed empty `restoreState()` blank-spinner bug (only saves non-empty state; falls back to `DM_INBOX` when restore is null/empty/blank/blocked).
  - Fixed double `WebView.destroy()` (owned solely by `AndroidView.onRelease`; `DisposableEffect` only flushes cookies).
- **Tests & CI**:
  - Updated and expanded `InstagramRoutesTest.kt` (16 tests) and `InstagramUiShieldTest.kt` (7 tests).
  - Added `retention-days: 7` to `.github/workflows/android.yml` artifact upload to prevent Actions storage buildup.
  - Replaced stale `SPEC.md` (previously describing "Unplug") and outdated `PROGRESS.md` with accurate DeReel documentation.

## Verified On Device

Tested live on **Samsung Galaxy S21 FE (`SM-G990E`, Android 16)** over Wireless Debugging:
- Cold launch succeeds cleanly with no blank spinner loop.
- Login screen hides bottom bar and renders dark theme cleanly.
- DMs (`/direct/inbox/`), Search (`/explore/search/`), Explore (`/explore/`), Activity (`/notifications/`), and Profile (`/syed424893/`, auto-discovered) all load with accurate tab highlighting, zero Home feed, zero Reels, and duplicate Instagram bottom nav bar hidden.
- `"Use the app"` promo strip hiding widened to `r.bottom >= vh - 140` and re-verified.

## Known Limitations

- Instagram's web DOM and routes change periodically; selectors in `InstagramUiShield.kt` may need updates after future Instagram web changes.
- Individual `/reel/<id>/` remains reachable only when opened from a DM thread (and pinned with vertical swipe blocking).
