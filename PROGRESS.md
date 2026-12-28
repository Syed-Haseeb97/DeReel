# PROGRESS

## Current State

Custom Instagram-style distraction-free bottom bar, section-level Reels/feed shielding, WebView lifecycle fixes, CI artifact retention, and updated project docs are implemented and verified.

## Completed

- **Native Stories tray & Back-to-Home navigation**:
  - Added `StoryTrayModels.kt` (`StoryTrayItem`, `StoryTrayParser`), native horizontal Stories row on `DeReelHomeScreen` (unseen sunset rings, Close Friends green rings, seen gray rings, cached HTTPS avatars + initials fallback, refresh button), and session-scoped `fetchStoriesTray()` in `InstagramUiShield.kt` (`api/v1/feed/reels_tray/`, never loads `/`).
  - Added `InstagramRoutes.isTopLevelSectionUrl()` and `onStoryClosedToHome` so pressing Back from any top-level section (DM inbox, Search, Activity, own Profile) or closing a Story opened from Home jumps straight to Home.
  - Added `StoryTrayParserTest` and top-level Back tests (47/47 unit tests passing, 0 lint errors).
- **Inline DM Reel overlay lock & Home badge fix**:
  - Live device testing caught that opening a Reel from a DM thread keeps the URL at `/direct/t/<id>/` while mounting a 15-video vertical scroller directly over the chat. Added `lockInlineDmReelScrollers()` in `InstagramUiShield.kt` to lock that scroller to Reel #0 only (`overflow: hidden`, `touch-action: none`, `scrollTop = 0`, slides `#1..N` hidden and videos paused, plus capture-phase `touchmove`/`wheel`/`scroll` blocking) without affecting normal DM chat history.
  - Updated `DeReelHomeScreen.kt` to render the real `ic_launcher_background` + `ic_launcher_foreground` adaptive icon drawables so the Home screen badge matches the launcher icon.
- **Bottom bar reorder, native Home & modern UI**:
  - Reordered `DeReelBottomBar` to **Home · Search · DMs (center) · Activity · Profile** (removed Explore).
  - Added clean native `DeReelHomeScreen` (DeReel brand header lives **only on Home**, keeping all Instagram tabs full-screen edge-to-edge under the status bar).
  - Smart Back navigation: Back from DM inbox (or tabs without allowed history) returns to Home; WebView stays mounted underneath Home to preserve login tokens and scroll position.
  - Upgraded `Theme.kt` and XML themes to pure OLED black (`#000000`) / crisp white (`#FFFFFF`) matching Instagram Android.
- **Full-bleed Instagram-matched adaptive app icon**:
  - Vector `ic_launcher_background.xml` (yellow bottom-left → hot pink/red middle-right → violet/indigo top-left), `ic_launcher_foreground.xml` (rounded square + geometric `D` + top-right flash dot), `ic_launcher_monochrome.xml`, `ic_launcher_round.xml`, and updated legacy fallback `mipmap-nodpi/ic_launcher.jpg` (zero white borders).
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
