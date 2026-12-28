# DeReel

DeReel is a distraction-free Android client wrapping Instagram's mobile web app in a hardened WebView — built for DMs, people search, notifications, profiles, and Stories without the Home feed or endless Reels.

Instagram sign-in happens directly inside the WebView; DeReel does not store credentials or send data to any third-party server.

## Features

- **Distraction-free bottom bar** (`Home · Search · DMs · Activity · Profile`):
  - **Home** — Default landing screen (when signed in). Native Compose screen showing the DeReel brand header (with `Refresh` and `Clear Instagram session` menu) and a **native Stories tray** fetched directly from the logged-in WebView session (`/api/v1/feed/reels_tray/`), never loading `instagram.com/`. Unseen gradient rings, green Close Friends rings, muted seen rings, cached avatars with initials fallback, and a refresh button.
  - **Search** — People search (`/explore/search/`) with post/Reels/video cards stripped out.
  - **DMs** — Centered direct messages inbox (`/direct/inbox/`).
  - **Activity** — Notifications (`/notifications/` and `/accounts/activity/`).
  - **Profile** — Dynamically discovered own profile (`/accounts/edit/` fallback) with the Reels tab and media grids hidden.
  - Automatically hidden on login/challenge/checkpoint screens.
- **Full-screen Instagram tabs & OLED theme:** The `DeReel` header appears only on Home. Instagram tabs run edge-to-edge under the status bar in pure black (`#000000`) / white (`#FFFFFF`) matching Instagram Android, with Instagram's duplicate mobile-web bottom nav bar and `"Use the app"` promo strip hidden.
- **Smart Back-to-Home navigation:** Pressing Back from any top-level section (DMs inbox, Search, Activity, own Profile) or closing a Story opened from Home jumps straight to Home. The WebView stays mounted underneath Home to keep login cookies and scroll state intact.
- **Route & DM-shared Reel lockdown:**
  - Blocks `/`, `/feed`, `/home`, `/timeline`, `/reels`, `/p`, `/tv`, non-search `/explore/*`, and `/<username>/reels/*`.
  - **URL-based Reel pinning:** An individual `/reel/<id>/` is allowed only when opened from `/direct/*`, and vertical swipes or transitions to another Reel/feed route return to the originating DM thread (`DmReelNavigationGuard` + `window.DeReelGuard`).
  - **Inline DM Reel scroller lock:** Locks Instagram's inline multi-video Reels overlay inside `/direct/t/<id>/` to the single shared Reel (`overflow: hidden`, `touch-action: none`, `scrollTop = 0`, extra slides hidden & paused) without affecting normal chat history.
- **Full-bleed adaptive icon:** Instagram-matched sunset vector gradient background (yellow bottom-left → hot pink/red middle-right → violet/indigo top-left), rounded-square frame with geometric `D` and top-right dot, plus an Android 13–16 `<monochrome>` themed icon.

## Requirements & Build

- JDK 17+
- Android SDK 37 (`minSdk = 24`, `compileSdk = 37`, `targetSdk = 37`)

```sh
./gradlew testDebugUnitTest assembleDebug lintDebug
```

- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`
- Android namespace / application ID: `com.example.dmsonly`
- CI (`.github/workflows/android.yml`) runs unit tests, debug build, and lint on pushes to `main` and PRs, uploading `DeReel-debug-apk` with `retention-days: 7`.

## Release Signing

Release builds fall back to the debug signing config when `keystore.properties` is absent. To create a release key locally:

```sh
keytool -genkeypair -v -keystore dereel-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias dereel
```

Create an untracked `keystore.properties` file at the repo root:

```properties
storeFile=dereel-release.jks
storePassword=YOUR_STORE_PASSWORD
keyAlias=dereel
keyPassword=YOUR_KEY_PASSWORD
```

Keep the keystore and its passwords private. Do not commit either file.

## Notes

Instagram changes its mobile web routes and DOM periodically, so selectors and `reels_tray` behavior in `InstagramUiShield.kt` may need updates after site changes. See [SPEC.md](SPEC.md) for architecture rules and [PROGRESS.md](PROGRESS.md) for recent changes and device verification status.
