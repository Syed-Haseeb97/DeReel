# PROGRESS

## Current State

Custom Instagram-style distraction-free bottom bar, section-level Reels/feed shielding, WebView lifecycle fixes, CI artifact retention, and updated project docs are implemented and verified.

## Completed

- **Atmospheric dark-mode art, Instagram-sunset circular Screen Time ring & simplified Home**:
  - Replaced linear bar and removed estimated "saved time" and weekly share receipt card (`WeeklyReceiptExporter.kt` removed).
  - Added Apple/Oura-inspired circular Screen Time ring (`Canvas` + `rotate(-90f)` + `Brush.sweepGradient` in Instagram sunset hues `#FCAF45 → #F77737 → #E1306C → #C13584 → #833AB4`, matching tinted track, soft glow, animated sweep, crisp `TODAY` + duration readout, focus grade badge, and real rabbit-holes-stopped counter).
  - Added cohesive offline raster JPEGs in `drawable-nodpi/` (`onboarding_hero.jpg`, `home_day.jpg`, `home_night.jpg`, `fact_card_bg.jpg`) for onboarding, time-aware greeting banners (day vs. night), and Daily Fact card backdrop, plus a 69 KB muted ambient sunset loop (`res/raw/onboarding_loop.mp4`) rendered cleanly via `TextureView` + `MediaPlayer` on onboarding (pauses on `ON_PAUSE`, falls back silently to `onboarding_hero.jpg`).
  - Added `TimeGreeting.isDaytime()` and `TimeGreeting.bucketLabel()` + unit tests.
- **Production release signing & CI release pipeline**:
  - Updated `app/build.gradle.kts` to support release signing via `keystore.properties` or CI env vars (`RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`), explicitly set `isDebuggable = false`, and fail loudly on any release task without valid credentials (removed silent fallback to debug signing).
  - Updated `app/proguard-rules.pro` to preserve `@JavascriptInterface` bridge methods (`DmReelGuardJavascriptBridge`) under R8 minification.
  - Updated `.github/workflows/android.yml` so tagged `v*` releases run `assembleRelease` (instead of publishing `DeReel-debug-apk`), verify with `aapt2`/`apksigner` that the APK is non-debuggable and not signed with `CN=Android Debug`, stage `DeReel-<tag>.apk`, and clean up the temporary keystore (`if: always()`).
- **Home dashboard, onboarding & remote daily facts** (no fake streak / 7-dots):
  - Added polished OLED one-time onboarding (`OnboardingScreen.kt`) collecting name and age (`13–99`) strictly on-device, editable later via `⋮ → Edit name & age`.
  - Added local-only `DeReelStatsStore.kt` tracking active foreground DeReel minutes (flushed every 15s + on `ON_PAUSE`), real blocked Reel/feed/inline-DM-swipe **Shield Saves** (debounced in both JS and Kotlin), estimated time reclaimed vs. age-bracket daily benchmark (`13–17`: 210m, `18–24`: 180m, `25–34`: 135m, `35+`: 105m), and honest focus grade (`A+`..`D`).
  - Added `DailyContent.kt`: exact time-aware greetings across all 7 buckets (Early morning, Morning, Afternoon, Evening, Night, Late night, Any time) + age-tailored rotating daily fact card (14 bundled offline facts + silent 24h remote sync from `https://dereel-4of.pages.dev/facts.json` + automatic hyphen/en-dash age bracket matching).
  - Added `WeeklyReceiptExporter.kt` generating a 1080×1350 pure-black PNG receipt card shared via Android share sheet (`FileProvider`).
  - Wired `reportShieldSave()` in `InstagramUiShield.kt` (`lockInlineDmReelScrollers()`, blocked vertical swipes, blocked route redirects, blocked `popstate`) and `onShieldSave` in `InstagramWebViewClient.kt` / `InstagramWebView.kt` (skipping intentional Story-close redirects).
  - Added `DailyContentTest.kt` and expanded `InstagramUiShieldTest.kt`.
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
