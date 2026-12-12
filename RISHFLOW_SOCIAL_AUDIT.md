# RISHFLOW — OFFICIAL SOCIAL MEDIA REBRANDING AUDIT

## 1. Official Developer & Social Media Identity

| Field | Official Value |
| :--- | :--- |
| **Application Name** | RishFlow |
| **Tagline** | Music, Your Way. |
| **Developer Name** | OG RISHI |
| **Developer Email** | `workwithmrrishi@gmail.com` (`mailto:workwithmrrishi@gmail.com`) |
| **Instagram** | `@_ogrishi` — https://www.instagram.com/_ogrishi |
| **GitHub** | `utkarshrishii` — https://github.com/utkarshrishii |
| **X (Twitter)** | `@RealRishiOG` — https://x.com/RealRishiOG |
| **YouTube** | `@utkarshrishii` — https://www.youtube.com/@utkarshrishii |

Only these four social media accounts (plus the official developer email) are associated with **RishFlow** in developer-facing UI, settings search, Discord Rich Presence defaults, GitHub funding metadata, OpenRouter API headers, and documentation.

---

## 2. Removed / Replaced Old Social Media & Promotional Identities

| Old Identity / Handle / URL | Platform / Type | Location(s) | Action Taken |
| :--- | :--- | :--- | :--- |
| `iad1tya` (GitHub sponsor) | GitHub Sponsors | `.github/FUNDING.yml:1` | Replaced with `github: utkarshrishii` |
| `buy_me_a_coffee: iad1tya` | Buy Me a Coffee | `.github/FUNDING.yml:2` | Removed |
| `patreon: iad1tya` | Patreon | `.github/FUNDING.yml:3` | Removed |
| `https://support.iad1tya.cyou` | Custom support site | `.github/FUNDING.yml:4` | Removed |
| `https://api.github.com/repos/EchoMusicApp/Echo-Music/contributors` & clickable contributor GitHub avatar strip | Old project GitHub contributor profiles | `app/src/main/kotlin/com/music/echo/ui/screens/settings/AboutScreen.kt:61-86, 143-165` | Removed contributor fetch and UI strip from About screen so upstream developer GitHub profiles no longer render as RishFlow's developer profiles |
| Commented-out `AboutSectionCard` (`EchoMusicApp/Echo-Music`, `discord.gg/EcfV3AxH5c`, `t.me/EchoMusicApp`) | Old GitHub repo, Discord invite, Telegram channel | `app/src/main/kotlin/com/music/echo/ui/screens/settings/AboutScreen.kt:187-210` (pre-edit) | Removed stale commented block and replaced with official 4-account `Social Media` group |
| `https://github.com/EchoMusicApp/Echo-Music` (Discord RPC Button 2 custom URL default) | Discord RPC Button 2 default URL | `app/src/main/kotlin/com/music/echo/ui/screens/settings/DiscordSettings.kt:300, 1289`<br>`app/src/main/kotlin/com/music/echo/utils/DiscordRPC.kt:285` | Replaced with `https://github.com/utkarshrishii` |
| `https://echomusic.fun` (Discord Experimental Button 2 custom URL default) | Discord RPC experimental default URL | `app/src/main/kotlin/com/music/echo/ui/screens/settings/DiscordExperimental.kt:83` | Replaced with `https://github.com/utkarshrishii` |
| `https://github.com/EchoMusicApp/Echo-Music` (`HTTP-Referer` header) | OpenRouter API attribution header | `lyrics/src/main/kotlin/echo/music/iad1tya/api/OpenRouterService.kt:74`<br>`lyrics/src/main/kotlin/echo/music/iad1tya/api/OpenRouterStreamingService.kt:133` | Replaced with `https://github.com/utkarshrishii` (matching `X-Title: RishFlow`) |
| `https://github.com/YOUR_USERNAME/Echo-Music.git`, `cd Echo-Music`, `https://github.com/EchoMusicApp/Echo-Music.git` | Contribution clone/upstream instructions | `CONTRIBUTING.md:63-74` | Replaced with OG RISHI GitHub maintainer link (`https://github.com/utkarshrishii`), `<your-fork-repository-url>`, `cd RishFlow`, and `<upstream-repository-url>` |

---

## 3. Updated Files & Official Social Account Placement

| File | Changes Applied |
| :--- | :--- |
| `app/src/main/kotlin/com/music/echo/ui/screens/settings/AboutScreen.kt` | Removed `EchoMusicApp/Echo-Music/contributors` GitHub API call and contributor UI strip; removed stale commented `EchoMusicApp`/`discord.gg`/`t.me` block; added `Material3SettingsGroup(title = "Social Media")` with the 4 official clickable items using existing drawables (`ic_instagram_new`, `github`, `ic_x_new`, `ic_smart_display`). Kept existing `Developer` group (`OG RISHI`, `workwithmrrishi@gmail.com`) and `AboutAppCard` layout unchanged. |
| `app/src/main/kotlin/com/music/echo/ui/screens/WelcomeDialog.kt` | Kept existing `WelcomeSectionCard(title = "Developer")` (`OG RISHI`, `workwithmrrishi@gmail.com`); added `WelcomeSectionCard(title = "Social Media")` using existing `WelcomeActionRow` and `WelcomeDivider` composables for Instagram (`@_ogrishi`), GitHub (`utkarshrishii`), X (`@RealRishiOG`), and YouTube (`@utkarshrishii`). |
| `app/src/main/kotlin/com/music/echo/ui/screens/settings/SearchableSettings.kt` | Added searchable entries at lines 1974–1980 (`OG RISHI`, `Email`, `Instagram`, `GitHub`, `X (Twitter)`, `YouTube`) routing to `"settings/about"`. |
| `app/src/main/kotlin/com/music/echo/ui/screens/settings/DiscordSettings.kt` | Updated `button2CustomUrl` defaults (lines 300, 1289) from `https://github.com/EchoMusicApp/Echo-Music` to `https://github.com/utkarshrishii`. |
| `app/src/main/kotlin/com/music/echo/ui/screens/settings/DiscordExperimental.kt` | Updated `button2CustomUrl` default (line 83) from `https://echomusic.fun` to `https://github.com/utkarshrishii`. |
| `app/src/main/kotlin/com/music/echo/utils/DiscordRPC.kt` | Updated fallback `button2CustomUrl` (line 285) from `https://github.com/EchoMusicApp/Echo-Music` to `https://github.com/utkarshrishii`. |
| `lyrics/src/main/kotlin/echo/music/iad1tya/api/OpenRouterService.kt` | Updated `HTTP-Referer` header (line 74) to `https://github.com/utkarshrishii`. |
| `lyrics/src/main/kotlin/echo/music/iad1tya/api/OpenRouterStreamingService.kt` | Updated `HTTP-Referer` header (line 133) to `https://github.com/utkarshrishii`. |
| `.github/FUNDING.yml` | Removed `buy_me_a_coffee`, `patreon`, and `custom` (`support.iad1tya.cyou`) keys; updated `github` to `utkarshrishii`. |
| `README.md` | Added `### Official Social Media` (lines 22–27) listing Instagram, GitHub, X (Twitter), and YouTube while preserving `Special Thanks` and `Legal Disclaimer & Terms of Use`. |
| `CONTRIBUTING.md` | Updated Fork and Clone section (lines 63–74) to link `https://github.com/utkarshrishii` and use `cd RishFlow`. |

---

## 4. Retained Legal Attributions, Licenses & Technical / API Integrations

All legally required attributions, licenses, and functional playback/update/API integrations were preserved untouched:

- **Open-Source License & Upstream Attribution**:
  - `LICENSE` (GPL-3.0) preserved unmodified.
  - `README.md` `## Special Thanks` table (lines 253–266) retained verbatim for upstream projects: `Echo Music` (`EchoMusicApp/Echo-Music`), `Metrolist`, `Vivi Music`, `ArchiveTune`, `Better Lyrics`, `SimpMusic`, `Music Recognizer`, and `BravePipe`.
  - Existing copyright headers (such as `SpotifyImportScreen.kt`, `SpotifyLoginScreen.kt`, `SpotifyLoginWebView.kt`) retained.
- **Technical Identifiers, Playback, Share Links & Service Endpoints**:
  - Android namespace / package ID (`echo.music.iad1tya` in `app/build.gradle.kts`, `app/google-services.json`, `app/src/main/res/xml/shortcuts.xml`, `CONTRIBUTING.md:98`) preserved so app compilation, Firebase config, and package namespaces remain valid.
  - Sharing deep links and canvas/sync/updater endpoints (`share.echomusic.fun` in `AndroidManifest.xml`, `MainActivity.kt`, `PlaylistEntity.kt`, `YTItem.kt`, `MusicService.kt`, menus/screens; `canvas.echomusic.fun` in `EchoMusicCanvasProvider.kt`; `ListenTogetherServers.kt`; updater/changelog/commit endpoints in `echomusicupdater.kt`, `changelogscreen.kt`, `commitscreen.kt`, `UpdateSettings.kt`, `UpdateAvailableDialog.kt`, `UpdateNotificationHelper.kt`; `320kbps.echomusic.fun` in `ExtensionSettings.kt`; `desktop.echomusic.fun` in `SettingDialoge.kt`) preserved to avoid breaking playback, sharing, updates, or external integrations.
  - Discord Rich Presence `"appicon"` asset URL (`https://avatars.githubusercontent.com/u/258176326?s=200&v=4` in `DiscordRPC.kt:43-44`, `DiscordSettings.kt:1380, 1409`, `DiscordImageResolver.kt:89`), Shazam model field (`twitter` in `ShazamModels.kt:85`), Discord WebSocket gateway (`wss://gateway.discord.gg` in `GatewayUtils.kt:20`), TikTok canvas provider entry (`YouTubeVideoCanvasProvider.kt:67`), Instagram Story share intent (`com.instagram.android` in `WrappedShareHelper.kt` and `WrappedShareEditor.kt`), and local Innertube response test JSON (`app/yt_video_next.json`) preserved untouched as functional/technical code and test data.

---

## 5. Final Verification Results

1. **Social Identity & Profile Verification (`verify_social.py`)**:
   - **Remaining old personal social/donation hits**: `0` in source, configuration, and documentation (the single regex match `app/yt_video_next.json:1` is a captured YouTube/Innertube API fixture payload).
   - **Verified Official Social Profile & Identity Occurrences**:
     - `https://www.instagram.com/_ogrishi`: **3 occurrences** (`README.md:24`, `WelcomeDialog.kt:81`, `AboutScreen.kt:146`)
     - `https://github.com/utkarshrishii`: **10 occurrences** (`CONTRIBUTING.md:65`, `README.md:25`, `WelcomeDialog.kt:88`, `AboutScreen.kt:152`, `DiscordExperimental.kt:83`, `DiscordSettings.kt:300`, `DiscordSettings.kt:1289`, `DiscordRPC.kt:285`, `OpenRouterService.kt:74`, `OpenRouterStreamingService.kt:133`), plus `github: utkarshrishii` in `.github/FUNDING.yml:1`
     - `https://x.com/RealRishiOG`: **3 occurrences** (`README.md:26`, `WelcomeDialog.kt:95`, `AboutScreen.kt:158`)
     - `https://www.youtube.com/@utkarshrishii`: **3 occurrences** (`README.md:27`, `WelcomeDialog.kt:102`, `AboutScreen.kt:164`)
     - `workwithmrrishi@gmail.com`: **17 occurrences** (`CODE_OF_CONDUCT.md:39, 80`, `CONTRIBUTING.md:431, 446`, `PRIVACY_POLICY.md:122`, `README.md:6, 20, 292`, `SECURITY.md:18, 63`, `WelcomeDialog.kt:65, 71, 72`, `AboutScreen.kt:130, 131`, `SearchableSettings.kt:1976`, `Wikipedia.kt:74`)
2. **XML & Asset Verification (`verify_rebrand.py`)**:
   - Parsed **193 XML files** (`values*/` and `mipmap-anydpi-v26/`): **0 errors**.
   - Remaining user-facing old branding hits in XML string values: **0**.
   - Verified 6 SVG logo files, preview gallery (`assets/logos/preview-gallery.html`), and 10 PNG icon/banner assets.
3. **Build Environment Note**:
   - Kotlin UI edits follow the exact existing Compose `Material3SettingsGroup`, `Material3SettingsItem`, `WelcomeSectionCard`, `WelcomeActionRow`, and `SearchableSetting` signatures and existing vector drawables (`ic_instagram_new`, `github`, `ic_x_new`, `ic_smart_display`).
   - A full Android Gradle build was not re-run in this session because `ANDROID_HOME` / `local.properties` (Android SDK) is absent on this host (established in the prior audit pass).
