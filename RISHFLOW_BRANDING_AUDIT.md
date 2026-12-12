# RishFlow — Complete Codebase Branding Audit & Cleanup Report

**Date:** 2026-12-12  
**Target Identity:**  
- **App Name:** RishFlow  
- **Tagline:** Music, Your Way.  
- **Developer:** OG RISHI  
- **Email:** [workwithmrrishi@gmail.com](mailto:workwithmrrishi@gmail.com)

---

## 1. Files Scanned

The entire repository was scanned (excluding `.gradle/`, `.kotlin/`, `build/`, `Screenshots/`, and generated module `bin/main/` outputs):

- **Total repository files in scope:** 2,245 files (including binary images/assets/libraries)
- **Total text/source/config files parsed line-by-line:** 1,821 files
  - Kotlin (`.kt`): 922
  - XML (`.xml`): 627
  - JSON (`.json`): 141
  - Gradle Kotlin DSL (`.kts`): 24
  - C/C++ headers & sources (`.h`, `.cpp`): 27
  - Markdown (`.md`): 10
  - YAML (`.yml`): 10
  - Rust (`.rs`): 10
  - SVG (`.svg`): 6
  - Text / Fastlane metadata (`.txt`): 5
  - TOML (`.toml`): 5
  - Properties / Templates (`.properties`, `.template`): 6
  - Python (`.py`): 4
  - JavaScript (`.js`): 3
  - ProGuard (`.pro`), HTML (`.html`), Shell (`.sh`), and extensionless config/script files (`LICENSE`, `gradlew`, `.gitignore`, etc.): 21

---

## 2. EchoMusic References Discovered

Across the initial full-repository scan:
- **966 text files** matched the broad brand/package pattern (`EchoMusic`, `Echo Music`, `echomusic`, `Echo`, `iad1tya`, `Aditya`, `echodh`, `Ashokan`, and upstream project names).
- Filtering out Kotlin `package` / `import` statements, `echo.music.iad1tya.*` type qualifiers, resource IDs (`R.*`), and POSIX shell `echo` commands left **513 lines** for line-by-line classification across source code, XML resources, documentation, Fastlane metadata, CI workflows, and scripts.
- Key categories discovered:
  1. **User-facing UI strings & localization**: App title, Wrapped story cards/receipts/share text, Equalizer preset name (`Echo Tuning`), App Icon search label (`Echo Cat Icon`), LAN Connect fallback peer name (`Echo Desktop`), Search suggestion footer (`echo-music`), Discord Rich Presence defaults, ListenBrainz client strings, crash report headers, and exported image paths.
  2. **Logos, icons & banners**: Adaptive launcher icons, monochrome/notification/Quick Settings drawables, Android TV banner (`tv_banner.png`), and showcase assets.
  3. **Documentation & metadata**: `README.md`, `AGENT.md`, `DESIGN.md`, `PRIVACY_POLICY.md`, `SECURITY.md`, `SETUP.md`, `CODE_OF_CONDUCT.md`, `CONTRIBUTING.md`, `docs/ECHO_CONNECT.md`, `upcomingupdate.json`, `fastlane/metadata/android/en-US/*`, `.github/ISSUE_TEMPLATE/*`, `.github/workflows/android-build.yml`, `settings.gradle.kts`.
  4. **External URLs, GitHub/social identities & upstream credits**: `.github/FUNDING.yml`, `DiscordRPC.kt`, `DiscordSettings.kt`, `DiscordExperimental.kt`, `UpdateSettings.kt`, `UpdateAvailableDialog.kt`, `UpdateNotificationHelper.kt`, `ExtensionSettings.kt`, `SettingDialoge.kt`, `AboutScreen.kt` (contributors API + commented block), `ListenTogetherServers.kt`, `EchoMusicCanvasProvider.kt`, `YTItem.kt`, `PlaylistEntity.kt`, `OpenRouterService.kt`, `OpenRouterStreamingService.kt`.
  5. **Legitimate technical / non-branding identifiers**: `BluetoothUtils.kt` (`"echo"` for Amazon Echo speakers), `CastDevicePickerSheet.kt` (`"echo"` Cast speaker keyword), `CrossmixPlanner.kt` (`"Echo Fade"` audio transition), `RingtoneTrimmerDialog.kt` (waveform seed `"echo"`), `CipherWebView.kt` (comment `"echo back"`), `WrappedAnalyticsTest.kt` (`"Tech Echo Show"` test fixture), JNI/Rust/C++ namespaces, DataStore/SharedPreferences keys, and mDNS service type (`_echomusic._tcp.`).

---

## 3. References Successfully Fixed

### A. Cleanup Fixes Applied During This Audit
1. **Equalizer Preset Display Name** — `app/src/main/kotlin/com/music/echo/ui/screens/equalizer/axion/AxionEqViewModel.kt:153`: `"Echo Tuning"` → `"RishFlow Tuning"` *(kept internal `id = "echo_tuning"` to preserve saved user EQ profiles)*.
2. **Settings Search Entry** — `app/src/main/kotlin/com/music/echo/ui/screens/settings/SearchableSettings.kt:2458`: `"Echo Cat Icon"` → `"RishFlow Cat Icon"`.
3. **Wrapped Story & Share Export Branding**:
   - `app/src/main/kotlin/com/music/echo/ui/screens/wrapped/EchoWrappedViewModel.kt:707`: `"${timeMachineYears.size} years on Echo"` → `"${timeMachineYears.size} years on RishFlow"`.
   - `app/src/main/kotlin/com/music/echo/ui/screens/wrapped/WrappedAnalytics.kt:536`: `"Echo Global Rotation"` → `"RishFlow Global Rotation"`.
   - `app/src/main/kotlin/com/music/echo/ui/screens/wrapped/WrappedIllustrations.kt:524, 712`: `"on Echo."` → `"on RishFlow."`; `"ECHO RECEIPT #$orderNumber"` → `"RISHFLOW RECEIPT #$orderNumber"`.
   - `app/src/main/kotlin/com/music/echo/ui/screens/wrapped/WrappedModels.kt:375, 389, 411`: `"Echo Sound Studio"` → `"RishFlow Sound Studio"`; `"Echo Listener"` → `"RishFlow Listener"`; `"making Echo part"` → `"making RishFlow part"`.
   - `app/src/main/kotlin/com/music/echo/ui/screens/wrapped/WrappedShareCard.kt:697, 737, 741`: `"ECHO TIME MACHINE"` → `"RISHFLOW TIME MACHINE"`; `"and Echo creators"` → `"and RishFlow creators"`; `"on Echo!"` → `"on RishFlow!"`.
   - `app/src/main/kotlin/com/music/echo/ui/screens/wrapped/WrappedSlides.kt:1198`: `"Echo will track"` → `"RishFlow will track"`.
   - `app/src/main/kotlin/com/music/echo/ui/screens/wrapped/WrappedSlidesPart2.kt:506, 970`: `"Echo Tier:"` → `"RishFlow Tier:"`; `"Echo Podcast Network"` → `"RishFlow Podcast Network"`.
   - `app/src/main/kotlin/com/music/echo/ui/screens/wrapped/WrappedShareEditor.kt:139`: `"Echo_Wrapped_..."` → `"RishFlow_Wrapped_..."`.
   - `app/src/main/kotlin/com/music/echo/ui/screens/wrapped/WrappedShareHelper.kt:155, 182`: `"echo_wrapped_sticker"` → `"rishflow_wrapped_sticker"`; `"echo_wrapped_${data.yearLabel}"` → `"rishflow_wrapped_${data.yearLabel}"`.
4. **LAN Sync Default Device Name** — `app/src/main/kotlin/com/music/echo/lansync/LanSyncManager.kt:937`: `"Echo Desktop"` → `"RishFlow Desktop"`.
5. **Changelog User-Agent** — `app/src/main/kotlin/com/music/echo/echomusic/changelog/changelogscreen.kt:136, 212`: `"echomusic-Changelog-App"` → `"RishFlow-Changelog-App"`.
6. **Agent Guide Documentation** — `AGENT.md:1, 76, 107, 109, 159, 193, 410`: Updated `Echo Music` / `Echo Find` / `Echo Wrapped` headings & prose to `RishFlow` / `RishFlow Find` / `RishFlow Wrapped` *(preserving exact Kotlin package paths for developer accuracy)*.

### B. Previously Applied Core Rebrand (Verified Intact)
- **App Name & Store Metadata**: `app/src/main/res/values/app_name.xml` (`RishFlow`), `fastlane/metadata/android/en-US/title.txt`, `fastlane/metadata/android/en-US/full_description.txt`, `settings.gradle.kts` (`rootProject.name = "RishFlow"`).
- **99 Localized XML Resource Files**: All `strings.xml`, `echo_strings.xml`, and `updater_strings.xml` text values updated across all locales (`RishFlow`, `RishFlow Brain`, `RishFlow Extractor`, `RishFlow Signature`, widget titles, Discord RPC phrases, developer attribution `OG RISHI`).
- **About & Welcome Screens**: `AboutScreen.kt` and `WelcomeDialog.kt` updated with `RishFlow`, tagline `Music, Your Way.`, and developer attribution `OG RISHI` / `workwithmrrishi@gmail.com`.
- **6 SVG Logo Concepts & Preview Gallery**: Created in `assets/logos/rishflow-01-sonic-crest.svg` through `rishflow-06-swiss-glyph.svg` and `assets/logos/preview-gallery.html`; applied Option 1 to adaptive/legacy/static launcher icons, notification/QS/no-bg icons, and Android TV banner.
- **Documentation & CI**: Updated `README.md`, `DESIGN.md`, `PRIVACY_POLICY.md`, `SECURITY.md`, `SETUP.md`, `CODE_OF_CONDUCT.md`, `CONTRIBUTING.md`, `docs/ECHO_CONNECT.md`, `upcomingupdate.json`, `.github/ISSUE_TEMPLATE/*.yml`, and `.github/workflows/android-build.yml`.

---

## 4. Remaining References with Explanations

| Category | Examples & Locations | Reason Preserved |
| :--- | :--- | :--- |
| **Package Names, Application ID & Namespaces** | `echo.music.iad1tya`, `com.music.echo`, `echo.music.dsp.audio`, `echo.music.usbaudio` (`app/build.gradle.kts:34, 39`, module `build.gradle.kts`, `AndroidManifest.xml`, `shortcuts.xml`) | Changing package IDs/namespaces across 22 modules would alter architecture, break Room/Hilt/Firebase `google-services.json` binding, and break JNI symbols. |
| **JNI / C++ / Rust Native Symbols** | `app/src/main/cpp/vibrafp/lib/vibra_jni.cpp:7` (`Java_com_echomusic_music_recognition_VibraSignature_fromI16`), `rust/echo_dsp/src/lib.rs`, `rust/echo_metadata/src/lib.rs`, `rust/echo_usbaudio/src/lib.rs`, `usbaudio/src/main/cpp/*` | Compiled native bridge signatures must match Java/Kotlin class paths verbatim. |
| **Persisted Preference, Cache & Route Keys** | `DensityScaler.kt:16` & `AppearanceSettings.kt:290` (`"echomusic_settings"`), `PreferenceKeys.kt:566` (`echomusic_1`), `AxionEqViewModel.kt:30, 49, 152` (`"echo_eq_prefs"`, `"echo_tuning"`), `WrappedHistoryStore.kt:23` (`"echo_wrapped_history"`), `DownloadUtil.kt:456`, `NetworkConfig.kt:69`, `NavigationBuilder.kt:337` (`"settings/echo_connect"`) | Preserves existing user settings, cached downloads, EQ profiles, and navigation routes without data loss. |
| **mDNS & LAN Sync Wire Protocol** | `LanSyncManager.kt:131, 362, 444, 483` (`_echomusic._tcp.`, `EchoMusic-...`), `docs/ECHO_CONNECT.md:10` | Required for mDNS service discovery compatibility with paired desktop clients. |
| **Live Backend / Share / Updater / Extension URLs** | `echomusiccanvas/.../EchoMusicCanvasProvider.kt:21` (`canvas.echomusic.fun`), `YTItem.kt`, `PlaylistEntity.kt`, `MusicService.kt:5852`, `AndroidManifest.xml:140, 153` (`echomusic://`, `share.echomusic.fun`), `ListenTogetherServers.kt:31`, `echomusicupdater.kt`, `UpdateSettings.kt`, `ExtensionSettings.kt` (`320kbps.echomusic.fun`), `SettingDialoge.kt:104` (`desktop.echomusic.fun`) | External APIs, deep links, and update/server endpoints left untouched to avoid breaking integrations or returning 404s. |
| **Google Assistant Voice Intent Doc Comment** | `MediaLibrarySessionCallback.kt:1114` (`"… on Echo Music"`) | Code comment documenting Google Assistant query parsing. |
| **Legitimate Technical & Device Terms** | `BluetoothUtils.kt:60` (`"echo"`), `CastDevicePickerSheet.kt:98` (`"echo"`), `CrossmixPlanner.kt:24` (`"Echo Fade"`), `RingtoneTrimmerDialog.kt:111` (`"echo"`), `CipherWebView.kt:42`, `WrappedAnalyticsTest.kt:369, 388`, shell `echo` in `gradlew`/`build-fftw-android.sh` | Amazon Echo hardware detection, acoustic echo-fade effect, English verb, test fixture, and shell commands. |
| **Upstream OSS Licenses & Copyright Headers** | `LICENSE` (GPL-3.0), `Metrolist`, `vivimusic`, `ArchiveTune`, `InnerTune`, `ViMusic`, `Kyant0/backdrop`, `hetu_spotify_gql_client`, `yt-dlp/ejs` headers; `README.md` Special Thanks; `ActivityHistory.kt:1`, `Spotify*.kt:2` | Required open-source attribution and copyright preservation. |
| **Internal XML Theme / Style / Resource Names** | `Theme.echomusic`, `Theme.Widget.echomusic`, `Theme.Metrolist.Transparent`, `R.drawable.ic_echo_*`, `R.drawable.echomusicnotification`, `R.drawable.ic_qs_echo_logo`, `R.mipmap.echo_cat_icon` | Internal resource identifiers referenced across layouts, manifest, and Kotlin code (not user-facing text). |
| **Search Alias Fallbacks & Highlight Key** | `SettingsScreen.kt:117, 120, 149` (`"echo connect"`, `"Echo Connect"`, `"echo wrapped"`), `SearchableSettings.kt` (`R.string.echomusic_1`, `R.string.echomusic_canvas`) | Keeps settings search aliases and highlight routing functional. |
| **Regression Script Self-Check & Unused Assets** | `scripts/playlist_position_regression.py:2, 23-25`, `assets/Echo-new.png`, `app/src/main/res/drawable/dev.jpg`, `app/src/main/res/drawable/birthday_image*` | Developer utility script referencing `core/.../echo/music/iad1tya/db/`, plus unedited legacy image files. |

---

## 5. Original Developer Identities Discovered

| Identity / Alias | Where Found | Role / Context |
| :--- | :--- | :--- |
| **Aditya Yadav** (`iad1tya`, `@iad1tya`, `@xad1tya`, `iad1tya@upi`, `iad1tya.cyou`) | `.github/FUNDING.yml:1-4`, `app/build.gradle.kts:34, 39` (`echo.music.iad1tya`), `app/google-services.json:12, 31`, `CONTRIBUTING.md:98-99, 367`, `docs/ECHO_CONNECT.md:20` *(updated to `OG RISHI`)*, `AboutScreen.kt` / `WelcomeDialog.kt` / `README.md` / `PRIVACY_POLICY.md` / `MainActivity.kt:647` *(previously updated)* | Original EchoMusic developer & maintainer |
| **echoDH / echoDH P ASHOKAN** (`echodh`) | `values/updater_strings.xml:61`, `values-bn/updater_strings.xml:59`, `values-bn-rIN/updater_strings.xml:59`, `values-es/updater_strings.xml:60`, `values-fa/updater_strings.xml:61`, `values-fr/updater_strings.xml:61`, `values-tr/updater_strings.xml:59`, `values*/echo_strings.xml` (`wrapped_special_thanks`) *(all updated to `OG RISHI`)* | Original EchoMusic creator/developer string entries |
| **EchoMusicApp** (`Echo-Music`) | `AboutScreen.kt:67, 192-193, 206-207`, `DiscordSettings.kt:300, 1289`, `DiscordRPC.kt:43-44, 285`, `DiscordImageResolver.kt:89`, `UpdateSettings.kt:88`, `echomusicupdater.kt`, `changelogscreen.kt:134, 210`, `commitscreen.kt:103`, `ListenTogetherServers.kt:31`, `OpenRouterService.kt:74`, `OpenRouterStreamingService.kt:133`, `CONTRIBUTING.md:68-69, 73`, `README.md:252` | Original GitHub organization, repository, Discord, Telegram, and avatar asset |
| **`support@echomusic.app` / `hello@echomusic.fun` / `security@echomusic.fun`** | `Wikipedia.kt:74`, `README.md`, `CODE_OF_CONDUCT.md`, `SECURITY.md` *(all updated to `workwithmrrishi@gmail.com`)* | Original project contact emails |

---

## 6. Complete Social Media IDs and External Links Inventory

### A. Original EchoMusic Developer & Project Social/External Links (Still Present in Codebase — Untouched per Instructions)

| Platform | Handle / ID | Full URL | File Path & Line | Context | Ownership | Layer |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **GitHub** | `iad1tya` | `https://github.com/iad1tya` | `.github/FUNDING.yml:1` | GitHub Sponsors funding config | Original EchoMusic dev | Metadata / CI |
| **Buy Me a Coffee** | `iad1tya` | `https://buymeacoffee.com/iad1tya` | `.github/FUNDING.yml:2` | GitHub funding button | Original EchoMusic dev | Metadata / CI |
| **Patreon** | `iad1tya` | `https://www.patreon.com/iad1tya` | `.github/FUNDING.yml:3` | GitHub funding button | Original EchoMusic dev | Metadata / CI |
| **Personal Website** | `support.iad1tya.cyou` | `https://support.iad1tya.cyou` | `.github/FUNDING.yml:4` | Custom funding URL | Original EchoMusic dev | Metadata / CI |
| **GitHub** | `EchoMusicApp/Echo-Music` | `https://github.com/EchoMusicApp/Echo-Music` | `app/src/main/kotlin/com/music/echo/ui/screens/settings/AboutScreen.kt:192-193` *(commented block)* | Commented App section GitHub row | Original EchoMusic org | Source code (commented UI) |
| **GitHub API** | `EchoMusicApp/Echo-Music` | `https://api.github.com/repos/EchoMusicApp/Echo-Music/contributors` | `app/src/main/kotlin/com/music/echo/ui/screens/settings/AboutScreen.kt:67` | Contributors avatar strip in About | Original EchoMusic org | UI / Source code |
| **GitHub API / Releases** | `EchoMusicApp/Echo-Music` | `https://api.github.com/repos/EchoMusicApp/Echo-Music/releases` (+ `/latest`, `/commits`, `/releases/download/...`) | `changelogscreen.kt:134, 210`, `commitscreen.kt:103`, `echomusicupdater.kt:348, 677, 697, 817, 839`, `UpdateSettings.kt:88` | In-app changelog, commit log, and update checker | Original EchoMusic org | Source code / API |
| **GitHub Raw** | `EchoMusicApp/Echo-Music` | `https://raw.githubusercontent.com/EchoMusicApp/Echo-Music/refs/heads/main/app/server.json` | `app/src/main/kotlin/com/music/echo/listentogether/ListenTogetherServers.kt:31` | Listen Together server directory | Original EchoMusic org | Source code / API |
| **GitHub (Discord RPC)** | `EchoMusicApp/Echo-Music` | `https://github.com/EchoMusicApp/Echo-Music` | `DiscordSettings.kt:300, 1289`, `DiscordRPC.kt:285` | Default Button 2 custom URL in Discord RPC | Original EchoMusic org | UI / Source code |
| **GitHub (OpenRouter)** | `EchoMusicApp/Echo-Music` | `https://github.com/EchoMusicApp/Echo-Music` | `lyrics/.../OpenRouterService.kt:74`, `OpenRouterStreamingService.kt:133` | `HTTP-Referer` header on AI translation requests | Original EchoMusic org | Source code / API |
| **GitHub Avatar** | `258176326` | `https://avatars.githubusercontent.com/u/258176326?s=200&v=4` | `DiscordSettings.kt:1380, 1409`, `DiscordImageResolver.kt:89`, `DiscordRPC.kt:43-44` | Default `appicon` / pause image URL in Discord Rich Presence | Original EchoMusic org | UI / Source code |
| **Discord** | `EcfV3AxH5c` | `https://discord.gg/EcfV3AxH5c` | `app/src/main/kotlin/com/music/echo/ui/screens/settings/AboutScreen.kt:199-200` *(commented block)* | Commented App section Discord invite | Original EchoMusic org | Source code (commented UI) |
| **Telegram** | `EchoMusicApp` | `https://t.me/EchoMusicApp` | `app/src/main/kotlin/com/music/echo/ui/screens/settings/AboutScreen.kt:206-207` *(commented block)* | Commented App section Telegram link | Original EchoMusic org | Source code (commented UI) |
| **Web / Domain** | `echomusic.fun` | `https://echomusic.fun` | `UpdateNotificationHelper.kt:34`, `UpdateAvailableDialog.kt:199`, `UpdateSettings.kt:137`, `DiscordExperimental.kt:83` | Update download website & Discord experimental button URL | Original EchoMusic org | UI / Source code |
| **Web / Subdomain** | `desktop.echomusic.fun` | `https://desktop.echomusic.fun/` | `app/src/main/kotlin/com/music/echo/ui/screens/SettingDialoge.kt:104` | "Desktop Client is Out" banner click URI | Original EchoMusic org | UI / Source code |
| **Web / Subdomain** | `320kbps.echomusic.fun` | `https://320kbps.echomusic.fun/` | `ExtensionSettings.kt:138, 150`, `SearchableSettings.kt:2197` | 320 kbps extension setup guide link | Original EchoMusic org | UI / Source code |
| **Web / Subdomain** | `share.echomusic.fun` | `https://share.echomusic.fun/...` | `AndroidManifest.xml:153`, `MainActivity.kt:2160`, `MusicService.kt:5852`, `Lyrics.kt:1146`, `*Menu.kt`, `AlbumScreen.kt:829`, `PlaylistEntity.kt:42`, `YTItem.kt:54, 69, 89, 105` | Share links & deep-link intent filter | Original EchoMusic org | Manifest / Source code |
| **Web / Subdomain** | `canvas.echomusic.fun` | `https://canvas.echomusic.fun/canvas.json` | `echomusiccanvas/.../EchoMusicCanvasProvider.kt:21` | Canvas manifest endpoint | Original EchoMusic org | Source code / API |
| **GitHub (Docs)** | `EchoMusicApp/Echo-Music`, `YOUR_USERNAME/Echo-Music` | `https://github.com/EchoMusicApp/Echo-Music.git`, `https://github.com/YOUR_USERNAME/Echo-Music.git`, `https://github.com/EchoMusicApp/Echo-Music` | `CONTRIBUTING.md:68, 73`, `README.md:252` | Upstream fork/clone instructions & Special Thanks | Original EchoMusic org | Documentation |

*(Note: During the earlier rebrand pass, active personal links in `AboutScreen.kt`, `WelcomeDialog.kt`, and `README.md` belonging to Aditya (`iad1tya.cyou`, `@iad1tya` Instagram, `@xad1tya` X, `buymeacoffee.com/iad1tya`, `patreon.com/cw/iad1tya`, `iad1tya@upi`, `discord.gg/Xt5hgsJJuA`, and `github.com/iad1tya`) were replaced with **OG RISHI** and `workwithmrrishi@gmail.com`.)*

### B. Official OG RISHI Identity Currently Configured

| Platform | Handle / ID | Full URL | File Path & Line | Context | Ownership | Layer |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Email** | `workwithmrrishi@gmail.com` | `mailto:workwithmrrishi@gmail.com` | `AboutScreen.kt:180-181`, `WelcomeDialog.kt:65, 72`, `Wikipedia.kt:74`, `README.md:6, 20, 285`, `PRIVACY_POLICY.md:122`, `SECURITY.md:18, 63`, `CODE_OF_CONDUCT.md:39, 80`, `CONTRIBUTING.md:431, 446` | Developer contact & legal/security email | OG RISHI | UI / Source / Docs |

### C. Third-Party & Upstream Project Social/External Links (Preserved Attribution & Services)

| Platform | Handle / ID | Full URL | File Path & Line | Context | Ownership | Layer |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **GitHub** | `MetrolistGroup/Metrolist` | `https://github.com/MetrolistGroup/Metrolist` | `README.md:253`, `LastFM.kt:51` | Upstream inspiration & LastFM User-Agent | Third-party (Metrolist) | Docs / Source |
| **GitHub** | `MetrolistGroup/innertubex` | `com.github.MetrolistGroup.innertubex:innertubex-android:v0.7.0` | `app/build.gradle.kts:336` | Dependency | Third-party (Metrolist) | Build config |
| **GitHub** | `vivizzz007/vivi-music` | `https://github.com/vivizzz007/vivi-music` | `README.md:254`, `SpotifyAuth.kt:8`, `SpotifySessionManager.kt:8`, `SpotifySession.kt:8`, `SpotifyImportRepository.kt:8`, `SpotifyImportScreen.kt:8`, `SpotifyLoginScreen.kt:8`, `SpotifyLoginWebView.kt:8` | Spotify auth & UI attribution | Third-party (Vivi Music) | Docs / Source |
| **GitHub** | `koiverse/ArchiveTune` | `https://github.com/koiverse/ArchiveTune` | `README.md:255` | Material You UI attribution | Third-party (ArchiveTune) | Docs |
| **Web** | `better-lyrics.boidu.dev` | `https://better-lyrics.boidu.dev/`, `https://lyrics-api.boidu.dev` | `README.md:256`, `BetterLyrics.kt:34`, `UptimeScreen.kt:66` | BetterLyrics attribution & API | Third-party (Boidu) | Docs / API |
| **GitHub / Web** | `maxrave-dev/SimpMusic` | `https://github.com/maxrave-dev/SimpMusic`, `https://api-lyrics.simpmusic.org` | `README.md:257`, `SimpMusicLyrics.kt:20`, `UptimeScreen.kt:82` | SimpMusic attribution & API | Third-party (SimpMusic) | Docs / API |
| **GitHub** | `aleksey-saenko/MusicRecognizer` | `https://github.com/aleksey-saenko/MusicRecognizer` | `README.md:258` | Audio recognition attribution | Third-party | Docs |
| **GitHub** | `bravepipeproject/BravePipe` | `https://github.com/bravepipeproject/BravePipe` | `README.md:259`, `settings.gradle.kts:56` | Playback/decryption attribution | Third-party (BravePipe) | Docs / Build |
| **GitHub** | `Kyant0/backdrop` | `https://github.com/Kyant0/backdrop` | `app/src/main/kotlin/com/music/echo/ui/component/backdrop/*.kt:3` (30 files) | Apache 2.0 Liquid Glass library attribution | Third-party (Kyant0) | Source |
| **GitHub** | `elyesmansour/compose-floating-tab-bar` | `https://github.com/elyesmansour/compose-floating-tab-bar` | `FloatingTabBar.kt:5` | Floating tab bar attribution | Third-party | Source |
| **GitHub** | `sonic-liberation/hetu_spotify_gql_client` | `https://github.com/sonic-liberation/hetu_spotify_gql_client` | `Spotify.kt:62` | Spotify GraphQL client reference | Third-party | Source |
| **GitHub** | `vfsfitvnm/ViMusic` | `https://github.com/vfsfitvnm/ViMusic` | `YouTube.kt:87`, `KuGou.kt:47` | Upstream library attribution | Third-party (ViMusic) | Source |
| **GitHub** | `Andrea-lyz/ColorOS-Live-Lyrics-Bridge` | `https://github.com/Andrea-lyz/ColorOS-Live-Lyrics-Bridge/blob/4.0/docs/PLAYER_INTEGRATION.md` | `OplusLyricInfo.kt:17` | ColorOS live lyrics integration docs | Third-party | Source |
| **GitHub** | `ZemerTeam/zemer-cipher` | `https://raw.githubusercontent.com/ZemerTeam/zemer-cipher/master/library/src/main/assets/player_configs.json` | `InnerTubeXResolver.kt:337` | Player config fallback | Third-party | API |
| **GitHub** | `jaakkopasanen/AutoEq` | `https://raw.githubusercontent.com/jaakkopasanen/AutoEq/...` | `AutoEqBottomSheet.kt:106` | AutoEq headphone presets | Third-party | API |
| **GitHub Gist** | `22ed9c6ba463899e933427f7de1f0eef` | `https://api.github.com/gists/22ed9c6ba463899e933427f7de1f0eef` | `SpotifyAuth.kt:39` | Spotify TOTP nuance fallback | Third-party | API |
| **Hosting / APIs** | Various third-party music, lyrics, AI, and geolocation APIs | `metroserverx.meowery.eu`, `devilmi-vivi-music-listen-together.hf.space`, `artwork-archivetune.koiiverse.cloud`, `unison.boidu.dev`, `lyricsplus.*`, `lyrics.paxsenix.org`, `lrclib.net`, `lyrics.kugou.com`, `api.tidal.com`, `amp.shazam.com`, `amp-api.music.apple.com`, `tracks.monochrome.st`, `jiosaavn.com`, `pipedapi.kavin.rocks`, `returnyoutubedislikeapi.com`, `sponsor.ajay.app`, `api.flowneuroengine.com`, `openrouter.ai`, `aimlapi.com`, `api-route.com`, `ws.audioscrobbler.com`, `api.listenbrainz.org`, `en.wikipedia.org`, `ipwho.is`, `ipapi.co`, `api.open-meteo.com`, `discord.com` | Across `app/`, `innertube/`, `lyrics/`, `canvas/`, `applecanvas/`, `artistvideo/`, `youlyplus/`, `paxsenixlyrics/`, `unison/`, `shazamkit/`, `lrclib/`, `kugou/`, `simpmusic/`, `betterlyrics/` | Core playback, lyrics, canvas, recognition, AI, scrobbling, Listen Together, and weather integrations | Third-party services | Source / API |

---

## 7. Locations Requiring Your Official Social Media IDs

Provide your official handles/URLs for any of the following locations you wish to activate or update:

1. **GitHub Funding Config** — [`.github/FUNDING.yml`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/.github/FUNDING.yml#L1-L4)  
   - Currently has `iad1tya` for `github`, `buy_me_a_coffee`, `patreon`, and `https://support.iad1tya.cyou` (`custom`).
2. **GitHub Repository & Community Links (App UI & RPC)**:
   - [`AboutScreen.kt`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/app/src/main/kotlin/com/music/echo/ui/screens/settings/AboutScreen.kt#L67) — `contributors` API URL (`EchoMusicApp/Echo-Music`), plus commented-out App section (`GitHub`, `Discord`, `Telegram`) at lines 187–210.
   - [`AboutScreen.kt`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/app/src/main/kotlin/com/music/echo/ui/screens/settings/AboutScreen.kt#L168-L184) & [`WelcomeDialog.kt`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/app/src/main/kotlin/com/music/echo/ui/screens/WelcomeDialog.kt#L60-L75) — currently list `OG RISHI` and `workwithmrrishi@gmail.com`; can add your GitHub, Instagram, X, Discord, Telegram, Website, or Support links if desired.
   - [`DiscordSettings.kt`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/app/src/main/kotlin/com/music/echo/ui/screens/settings/DiscordSettings.kt#L300), [`DiscordSettings.kt`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/app/src/main/kotlin/com/music/echo/ui/screens/settings/DiscordSettings.kt#L1289), [`DiscordRPC.kt`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/app/src/main/kotlin/com/music/echo/utils/DiscordRPC.kt#L285) — Button 2 default URL (`https://github.com/EchoMusicApp/Echo-Music`).
   - [`DiscordExperimental.kt`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/app/src/main/kotlin/com/music/echo/ui/screens/settings/DiscordExperimental.kt#L83) — Button 2 default URL (`https://echomusic.fun`).
   - [`DiscordRPC.kt`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/app/src/main/kotlin/com/music/echo/utils/DiscordRPC.kt#L42-L44), [`DiscordSettings.kt`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/app/src/main/kotlin/com/music/echo/ui/screens/settings/DiscordSettings.kt#L1380), [`DiscordImageResolver.kt`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/app/src/main/kotlin/com/music/echo/utils/DiscordImageResolver.kt#L89) — Discord Rich Presence `APP_ICON_URL` (`https://avatars.githubusercontent.com/u/258176326?s=200&v=4`).
3. **App Website, Updater & Share Links** (update once RishFlow hosts its own domain/repo):
   - [`UpdateNotificationHelper.kt`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/app/src/main/kotlin/com/music/echo/echomusic/UpdateNotificationHelper.kt#L34), [`UpdateAvailableDialog.kt`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/app/src/main/kotlin/com/music/echo/echomusic/component/UpdateAvailableDialog.kt#L199), [`UpdateSettings.kt`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/app/src/main/kotlin/com/music/echo/ui/screens/settings/UpdateSettings.kt#L88) (`EchoMusicApp/Echo-Music` & `echomusic.fun`).
   - [`echomusicupdater.kt`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/app/src/main/kotlin/com/music/echo/echomusic/updater/echomusicupdater.kt#L348), [`changelogscreen.kt`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/app/src/main/kotlin/com/music/echo/echomusic/changelog/changelogscreen.kt#L134), [`commitscreen.kt`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/app/src/main/kotlin/com/music/echo/echomusic/commitscreen/commitscreen.kt#L103).
   - [`SettingDialoge.kt`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/app/src/main/kotlin/com/music/echo/ui/screens/SettingDialoge.kt#L104) (`desktop.echomusic.fun`), [`ExtensionSettings.kt`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/app/src/main/kotlin/com/music/echo/ui/screens/settings/ExtensionSettings.kt#L150) (`320kbps.echomusic.fun`).
   - [`OpenRouterService.kt`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/lyrics/src/main/kotlin/echo/music/iad1tya/api/OpenRouterService.kt#L74) & [`OpenRouterStreamingService.kt`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/lyrics/src/main/kotlin/echo/music/iad1tya/api/OpenRouterStreamingService.kt#L133) (`HTTP-Referer`).
4. **Documentation & Readme Links**:
   - [`README.md`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/README.md), [`CONTRIBUTING.md`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/CONTRIBUTING.md#L68-L73) — add RishFlow GitHub repo URL, Discord/Telegram/social badges, or funding links if desired.

---

## 8. Hardcoded Secrets Detected (Masked)

No secrets were modified or removed during this audit. All sensitive values below are masked:

| Type | File Path & Line | Masked Value / Notes |
| :--- | :--- | :--- |
| **Last.fm API Key** | [`app/build.gradle.kts`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/app/build.gradle.kts#L49) (`line 49`) | `266d****017a` (hardcoded into `BuildConfig.LASTFM_API_KEY`) |
| **Last.fm API Secret** | [`app/build.gradle.kts`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/app/build.gradle.kts#L50) (`line 50`) | `41d3****f93b` (hardcoded into `BuildConfig.LASTFM_SECRET`) |
| **Discord Application ID** | [`app/build.gradle.kts`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/app/build.gradle.kts#L79-L80) (`lines 79–80`) | `1518***********2541` (public OAuth client/app ID) |
| **Debug Keystore Passwords** | [`app/build.gradle.kts`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/app/build.gradle.kts#L133-L135), [`lines 151–152`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/app/build.gradle.kts#L151-L152) | `"and****"` (standard Android debug keystore credentials; release keystore reads from env vars `STORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`) |
| **Firebase / Google Services API Key** | [`app/google-services.json`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/app/google-services.json#L18) (`lines 18, 37`) | `AIza****WfZg` (committed Firebase Android API key for `echo-aab3b`) |
| **Google / YouTube API Key (PoToken)** | [`PoTokenWebView.kt`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/app/src/main/kotlin/com/music/echo/utils/potoken/PoTokenWebView.kt#L342) (`line 342`) | `AIza****oAnw` + `REQUEST_KEY` `O43z****4KAo` (`line 343`) |
| **YouTube InnerTube API Key** | [`InnerTube.kt`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/innertube/src/main/kotlin/com/music/innertube/InnerTube.kt#L404) (`lines 404, 792`) | `AIza****DNX3` |
| **JioSaavn DES Decryption Key** | [`ExtraAudioSources.kt`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/app/src/main/kotlin/echo/music/iad1tya/data/sources/extra/ExtraAudioSources.kt#L42) (`line 42`) | `3834****` (hardcoded DES key for encrypted media URL decoding) |
| **Flow Neuroengine Placeholder Key** | [`gradle.properties`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/gradle.properties#L9) (`line 9`) | `dum****y` (`dummy_key` placeholder) |

*(Note: `app/google-services.json` is currently present on disk even though `SECURITY.md` and `.gitignore` advise not committing sensitive Firebase files; check git tracking if initializing a public repo.)*

---

## 9. Modified Files

### Modified During This Audit Pass
- [`app/src/main/kotlin/com/music/echo/ui/screens/equalizer/axion/AxionEqViewModel.kt`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/app/src/main/kotlin/com/music/echo/ui/screens/equalizer/axion/AxionEqViewModel.kt)
- [`app/src/main/kotlin/com/music/echo/ui/screens/settings/SearchableSettings.kt`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/app/src/main/kotlin/com/music/echo/ui/screens/settings/SearchableSettings.kt)
- [`app/src/main/kotlin/com/music/echo/ui/screens/wrapped/EchoWrappedViewModel.kt`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/app/src/main/kotlin/com/music/echo/ui/screens/wrapped/EchoWrappedViewModel.kt)
- [`app/src/main/kotlin/com/music/echo/ui/screens/wrapped/WrappedAnalytics.kt`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/app/src/main/kotlin/com/music/echo/ui/screens/wrapped/WrappedAnalytics.kt)
- [`app/src/main/kotlin/com/music/echo/ui/screens/wrapped/WrappedIllustrations.kt`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/app/src/main/kotlin/com/music/echo/ui/screens/wrapped/WrappedIllustrations.kt)
- [`app/src/main/kotlin/com/music/echo/ui/screens/wrapped/WrappedModels.kt`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/app/src/main/kotlin/com/music/echo/ui/screens/wrapped/WrappedModels.kt)
- [`app/src/main/kotlin/com/music/echo/ui/screens/wrapped/WrappedShareCard.kt`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/app/src/main/kotlin/com/music/echo/ui/screens/wrapped/WrappedShareCard.kt)
- [`app/src/main/kotlin/com/music/echo/ui/screens/wrapped/WrappedShareEditor.kt`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/app/src/main/kotlin/com/music/echo/ui/screens/wrapped/WrappedShareEditor.kt)
- [`app/src/main/kotlin/com/music/echo/ui/screens/wrapped/WrappedShareHelper.kt`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/app/src/main/kotlin/com/music/echo/ui/screens/wrapped/WrappedShareHelper.kt)
- [`app/src/main/kotlin/com/music/echo/ui/screens/wrapped/WrappedSlides.kt`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/app/src/main/kotlin/com/music/echo/ui/screens/wrapped/WrappedSlides.kt)
- [`app/src/main/kotlin/com/music/echo/ui/screens/wrapped/WrappedSlidesPart2.kt`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/app/src/main/kotlin/com/music/echo/ui/screens/wrapped/WrappedSlidesPart2.kt)
- [`app/src/main/kotlin/com/music/echo/lansync/LanSyncManager.kt`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/app/src/main/kotlin/com/music/echo/lansync/LanSyncManager.kt)
- [`app/src/main/kotlin/com/music/echo/echomusic/changelog/changelogscreen.kt`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/app/src/main/kotlin/com/music/echo/echomusic/changelog/changelogscreen.kt)
- [`AGENT.md`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/AGENT.md)
- [`RISHFLOW_BRANDING_AUDIT.md`](file:///C:/Users/BEING%20HUMAN/Desktop/RishFlow/RISHFLOW_BRANDING_AUDIT.md) *(this report)*

*(Plus all files modified in the preceding RishFlow rebrand pass: `app_name.xml`, `ic_launcher_background.xml`, `ic_launcher.xml`, `ic_launcher_round.xml`, 98 localized `strings.xml`/`echo_strings.xml`/`updater_strings.xml` files, generated PNG launcher/notification/QS/TV icons, `assets/logos/*`, `assets/rishflow-logo.png`, `MainActivity.kt`, `AboutScreen.kt`, `WelcomeDialog.kt`, `SettingDialoge.kt`, `SettingsScreen.kt`, `EchoConnectSettingsScreen.kt`, `AudioDeviceBottomSheet.kt`, `PlayerSettings.kt`, `PlayerMenu.kt`, `QueueMenu.kt`, `StatsScreen.kt`, `UptimeScreen.kt`, `TabNewsSuggestion.kt`, `AppIconSettingsScreen.kt`, `AiRecommendationHelper.kt`, `HomeViewModel.kt`, `ComposeToImage.kt`, `Lyrics.kt`, `CrashHandler.kt`, `CrashActivity.kt`, `DiscordSettings.kt`, `DiscordExperimental.kt`, `DiscordRPC.kt`, `DiscordSocialPresenceClient.kt`, `GatewayClient.kt`, `ListenBrainzManager.kt`, `JellyfinApiService.kt`, `NavidromeApiService.kt`, `Wikipedia.kt`, `OpenRouterService.kt`, `OpenRouterStreamingService.kt`, `Paxsenix.kt`, `settings.gradle.kts`, `app/build.gradle.kts`, `fastlane/metadata/android/en-US/*`, `README.md`, `DESIGN.md`, `PRIVACY_POLICY.md`, `SECURITY.md`, `SETUP.md`, `CODE_OF_CONDUCT.md`, `CONTRIBUTING.md`, `docs/ECHO_CONNECT.md`, `upcomingupdate.json`, `.github/ISSUE_TEMPLATE/*`, `.github/workflows/android-build.yml`.)*

---

## 10. Final Build and Verification Status

- **XML Resource Integrity Check:** Passed (`193` XML files across `values*/` and `mipmap-anydpi-v26/` parsed with `0` errors).
- **XML User-Facing String Branding Check:** Passed (`0` remaining EchoMusic brand hits across `<string>` / `<item>` values).
- **Kotlin String Literal Re-Scan:** Passed — all remaining string literals containing `echo` are either internal preference/cache/route/wakelock keys, mDNS service identifiers, live external URLs, third-party device/audio strings (`"echo"` speaker, `"Echo Fade"`), or external social handles intentionally left untouched pending your official IDs.
- **SVG & PNG Icon Asset Verification:** Passed (all 6 SVG concepts parse cleanly; key launcher/adaptive/notification/QS/TV PNGs verified at exact dimensions and `RGBA` mode).
- **Gradle Kotlin Compile Check (`.\gradlew.bat :app:compileUniversalGmsDebugKotlin --no-daemon`):** Gradle 9.9.3 configured `:app` cleanly, then exited with code `1` because `ANDROID_HOME` / `local.properties` (Android SDK) is not configured on this machine (`SDK location not found`). Once `sdk.dir` is set in `local.properties` or `ANDROID_HOME` is configured, run `./gradlew :app:compileUniversalGmsDebugKotlin` to complete Kotlin compilation.
