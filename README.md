<div align="center">
  <img src="assets/hover-logo.png" alt="Hover Music Logo" width="128" height="128"/>

  <h1>Hover Music</h1>
  <p><b>Music, Your Way.</b></p>
  <p>A modern Android music app by <b>OG RISHI</b> (<a href="mailto:workwithmrrishi@gmail.com">workwithmrrishi@gmail.com</a>) with Spotify-style Firebase Auth, ad-free streaming, synced lyrics, offline playback, and an intuitive user experience.</p>

  <br/>
  <img src="assets/banner.png" alt="Hover Music Showcase Banner"/>
</div>

---

## Overview

**Hover Music** (short name: **Hover**) delivers a seamless, premium listening experience backed by Firebase Authentication (Google Sign-In, Email/Password, Mandatory Phone OTP) and Cloud Firestore alongside YouTube Music playback — without ads.

- **App Name**: Hover Music (Short Name: Hover)
- **Package ID**: `com.ogrishi.hovermusic` (Firebase Project: `hovermusic`)
- **Tagline**: Music, Your Way.
- **Developer & Customizer**: OG RISHI ([workwithmrrishi@gmail.com](mailto:workwithmrrishi@gmail.com))

### Official Social Media

- **Instagram**: [@_ogrishi](https://www.instagram.com/_ogrishi)
- **GitHub**: [utkarshrishii](https://github.com/utkarshrishii)
- **X (Twitter)**: [@RealRishiOG](https://x.com/RealRishiOG)
- **YouTube**: [@utkarshrishii](https://www.youtube.com/@utkarshrishii)

---

## Table of Contents

- [Overview](#overview)
- [Screenshots](#screenshots)
- [Features](#features)
- [RishFlow Connect (Cross-Device Sync & Handoff)](#rishflow-connect-cross-device-sync--handoff)
- [320 kbps Audio Extension](#320-kbps-audio-extension)
- [Lossless Audio Extension](#lossless-audio-extension)
- [Installation & Setup](#installation--setup)
- [Brand Logo Options](#brand-logo-options)
- [Special Thanks](#special-thanks)
- [Legal Disclaimer & Terms of Use](#legal-disclaimer--terms-of-use)

---

## Screenshots

<div align="left">
  <table style="margin: 0 auto; border-collapse: collapse;">
    <tr>
      <td align="center" style="padding: 15px; border: none;">
        <b>Home Screen</b><br><br>
        <img src="Screenshots/Home.png" alt="Home Screen" width="220" style="border-radius: 12px; box-shadow: 0 8px 16px rgba(0,0,0,0.2);"/>
      </td>
      <td align="center" style="padding: 15px; border: none;">
        <b>Material Player</b><br><br>
        <img src="Screenshots/Material%20you%20music%20page.png" alt="Material Player" width="220" style="border-radius: 12px; box-shadow: 0 8px 16px rgba(0,0,0,0.2);"/>
      </td>
      <td align="center" style="padding: 15px; border: none;">
        <b>Apple Style Player</b><br><br>
        <img src="Screenshots/Apple%20inspired%20music%20page.png" alt="Apple Style Player" width="220" style="border-radius: 12px; box-shadow: 0 8px 16px rgba(0,0,0,0.2);"/>
      </td>
    </tr>
    <tr>
      <td align="center" style="padding: 15px; border: none;">
        <b>Synchronized Lyrics</b><br><br>
        <img src="Screenshots/lyrics.png" alt="Synchronized Lyrics" width="220" style="border-radius: 12px; box-shadow: 0 8px 16px rgba(0,0,0,0.2);"/>
      </td>
      <td align="center" style="padding: 15px; border: none;">
        <b>Search & Explore</b><br><br>
        <img src="Screenshots/search%20page.png" alt="Search & Explore" width="220" style="border-radius: 12px; box-shadow: 0 8px 16px rgba(0,0,0,0.2);"/>
      </td>
      <td align="center" style="padding: 15px; border: none;">
        <b>Music Library</b><br><br>
        <img src="Screenshots/library.png" alt="Music Library" width="220" style="border-radius: 12px; box-shadow: 0 8px 16px rgba(0,0,0,0.2);"/>
      </td>
    </tr>
  </table>
</div>

---

## Features

### What's New

> **Music DNA (New!)** — Instantly uncover the backstory of any track. RishFlow queries Genius for deep track annotations, and intelligently falls back to Wikipedia API extracts for regional or obscure tracks where crowd-sourced meanings are missing.

<br>

<details>
<summary><b>Streaming & Playback</b></summary>
<br>

- **Ad-Free** — Stream without any interruptions.
- **Lossless & Hi-Res Audio Streaming** — Stream uncompressed studio-quality FLAC/ALAC up to 24-bit/192kHz with custom lossless extension support.
- **High-Quality 320 kbps Streaming** — Stream crystal-clear 320 kbps audio with third-party extension support.
- **Data Saver Mode** — Reduce data consumption when streaming on cellular networks.
- **Seamless Playback** — Switch effortlessly between audio-only and video modes.
- **Background Playback** — Listen while using other apps or with the screen off.
- **Offline Mode** — Download tracks, albums, and playlists via a dedicated download manager.
- **Crossfade** — Smooth transitions between tracks.
- **Canvas Animations** — Visual animations while playing music.

</details>

<details>
<summary><b>Discovery & RishFlow Find</b></summary>
<br>

- **RishFlow Find** — Identify songs playing around you using advanced audio recognition.
- **RishFlow Brain** — An intelligent, on-device engine that analyzes your listening momentum and auto-injects perfectly aligned tracks into your queue.
- **Smart Recommendations** — Personalized suggestions based on your listening history.
- **Comprehensive Browsing** — Explore Charts, Podcasts, Moods, and Genres.

</details>

<details>
<summary><b>Lyrics</b></summary>
<br>

- **Multiple Lyric Animations** — Choose from various lyric display styles.
- **Word-by-Word Lyrics** — Precise per-word synchronization.
- **Lyrics+** — Enhanced lyrics provider for improved accuracy and coverage.
- **AI Translation** — Built-in AI lyrics translation support for lyrics in any language.

</details>

<details>
<summary><b>Integrations</b></summary>
<br>

- **Music Sharing via Odesli** — Share songs as Song.link for cross-platform listening.
- **Set as Ringtone** — Directly set any song as your device ringtone.

</details>

<details>
<summary><b>Smart Playback</b></summary>
<br>

- **Pause on Mute** — Auto-pause when your device is muted.
- **Resume on Bluetooth** — Playback resumes when headphones or earbuds reconnect.

</details>

<details>
<summary><b>Customization</b></summary>
<br>

- **UI Density Scale** — Adjust interface spacing to your preference.
- **High Refresh Rate Support** — Smoother UI and animations on supported displays.
- **Fluid UI & Animations** — Material 3 Emphasized easing and GPU-accelerated lyrics for a silky smooth, lag-free experience.
- **Hide Player Thumbnail** — Keep the player minimal without album art.
- **Crop Album Art** — Adjust album art display to fit your style.
- **Hide Video Songs** — Filter out video content from your feed.
- **Hide YouTube Shorts** — Keep Shorts out of your music browsing.

</details>

---

## RishFlow Connect (Cross-Device Sync & Handoff)

**RishFlow Connect** links **RishFlow (Android)** with **RishFlow Desktop** over your local Wi-Fi network — with zero cloud servers.

### Key Capabilities
- **6-Digit Device Pairing**: Open **Settings → RishFlow Connect** (right below **Account**) and tap your Desktop to generate a 6-digit code (auto-refreshes every 60s), or initiate pairing from Desktop and enter the code in the Android popup.
- **Automatic Google Account Login**: Automatically signs Desktop into your YouTube Music Google account upon binding.
- **Bidirectional Local & Spotify Playlist Sync**: Keeps locally created playlists synced between Android and Desktop with zero overlap/duplicates, and syncs your connected Spotify playlists to Desktop's Library.
- **Podcast Progress Sync**: Merges episode timestamps and finished status across devices.
- **5-Minute Auto-Sync & Force Sync**: Automatically syncs every 5 minutes in the background, with a **Force Sync** button and timestamped sync history log showing what synced and when.
- **Seamless Playback Handoff & Remote Control**: Switch playback between **This Phone** and your paired Desktop from the player's audio output sheet or **Settings → RishFlow Connect**. Control play/pause, exact seek position, next/previous, volume, shuffle, and repeat from either device.

📖 **Full Guide**: See [docs/ECHO_CONNECT.md](./docs/ECHO_CONNECT.md) for step-by-step setup, pairing, sync details, and troubleshooting.

---

## 320 kbps Audio Extension

RishFlow includes built-in support for third-party extension sources, allowing you to stream high-fidelity **320 kbps** audio directly within the app.

### How to Enable 320 kbps Audio:

1. **Add the Server in RishFlow**:
   - Open the RishFlow app on your Android device.
   - Tap your profile avatar in the top-right corner to open the **Account** sheet.
   - Tap **Extensions** to open the Extension Sources settings.
   - Scroll down to the **Add new** section and tap **Add Custom Server**.
   - Enter a name (such as `320kbps Audio`) and paste your server's endpoint URL.
   - Save the server.

2. **Set Playback Priority**:
   - In the **Extensions** menu, ensure **Prefer Extension Audio** is toggled **ON**.
   - With this enabled, RishFlow will automatically search and stream high-bitrate 320 kbps audio from your extension before falling back to YouTube Music.

---

## Lossless Audio Extension

RishFlow features a dedicated lossless audio pipeline with bit-perfect DAC pass-through, real-time Bluetooth codec telemetry (LDAC, aptX HD), and live format badges (`FLAC`, `Hi-Res`, `Bit-Perfect`).

### How to Enable Lossless Audio:

1. **Add the Lossless Server in RishFlow**:
   - Open the RishFlow app on your Android device.
   - Tap your profile avatar (or the **Settings** gear icon) to open the **Account / Settings** sheet.
   - Tap **Extensions** to open the Extension Sources screen.
   - Scroll down to the **Add new** section and tap **Add Custom Server**.
   - Enter your server configuration (`Name` and `Server URL`) and tap **Done**.

2. **Configure Playback Priority & Audio Pipeline**:
   - In the **Extensions** menu, ensure **Prefer Extension Audio** is toggled **ON**.
   - *(Optional — Audiophile Hardware)*:
     - **External USB DAC**: Connect a USB DAC via OTG to automatically activate RishFlow's **Bit-Perfect Audio Pipeline**, bypassing Android's OS resampling engine (`Bit-Perfect • 24-bit / 192 kHz`).
     - **Hi-Res Bluetooth**: Connect headphones supporting LDAC, aptX HD, or LC3 to view real-time Bluetooth telemetry and the gold **Hi-Res** badge on the player.

---

## Installation & Setup

### Building from Source

1. **Configure Android SDK**
   Create a `local.properties` file:

   ```bash
   echo "sdk.dir=/path/to/your/android/sdk" > local.properties
   ```

   _(For detailed paths on Windows/macOS/Linux, refer to [SETUP.md](SETUP.md))_

2. **Firebase Configuration (Optional)**
   Firebase is optional for analytics and crash reporting. See the instructions in [SETUP.md](SETUP.md#3-configure-firebase-optional) for adding your `google-services.json`.

3. **Build the Application**
   To build the Universal Debug variant:
   ```bash
   ./gradlew assembleUniversalGmsDebug
   ```

   _(For optimized ARM64 builds, release builds, or other options, refer to [SETUP.md](SETUP.md))_

---

## Brand Logo Options

Six original SVG logo concepts for RishFlow are available in [`assets/logos/`](assets/logos/):
- Open [`assets/logos/preview-gallery.html`](assets/logos/preview-gallery.html) in any browser to compare all 6 concepts side-by-side across light/dark surfaces, masks, and sizes.

---

## Special Thanks

RishFlow stands on the shoulders of several excellent open-source projects. Sincere thanks to:

| Project | Description |
| :--- | :--- |
| **[Echo Music](https://github.com/EchoMusicApp/Echo-Music)** | Upstream open-source project foundation |
| **[Metrolist](https://github.com/MetrolistGroup/Metrolist)** | Foundational inspiration and architecture reference |
| **[Vivi Music](https://github.com/vivizzz007/vivi-music)** | Spotify authentication architecture, nuance recovery mechanism, and token implementation |
| **[ArchiveTune](https://github.com/koiverse/ArchiveTune)** | Material You UI inspiration |
| **[Better Lyrics](https://better-lyrics.boidu.dev/)** | Lyrics enhancement and synchronization |
| **[SimpMusic](https://github.com/maxrave-dev/SimpMusic)** | Lyrics implementation reference |
| **[Music Recognizer](https://github.com/aleksey-saenko/MusicRecognizer)** | Audio recognition (RishFlow Find) |
| **[BravePipe](https://github.com/bravepipeproject/BravePipe)** | Decryption handling and backup playback engine |

---

## Legal Disclaimer & Terms of Use

### 1. 100% Free, Open-Source & Strictly Non-Commercial

RishFlow is a fully open-source project (FOSS) created purely for educational purposes and personal use. We do not sell this application, nor do we monetize it in any way. There are no advertisements, no premium features, no subscriptions, and no hidden fees within the app.

### 2. A Custom Browser with Content Filtering

RishFlow acts strictly as a specialized, third-party web browser and client. It parses publicly available website content and APIs of YouTube and YouTube Music, rendering them in a custom user interface.

### 3. Support Content Creators

We deeply respect the hard work of artists, musicians, and content creators, and encourage users to support them directly or via official subscriptions such as [YouTube Premium](https://www.youtube.com/premium).

### 4. No Hosting of Copyrighted Material

We do not host, upload, distribute, or store any audio, video, or copyrighted media files on our own servers. All content accessed through this application remains on its respective third-party servers and belongs to its respective copyright owners.

### 5. User Responsibility & Developer Contact

The software is provided "AS IS", without warranty of any kind. Users are solely responsible for ensuring their usage of this app complies with their local copyright laws and the Terms of Service of the platforms they access.

For inquiries or legal concerns regarding the source code, please contact **OG RISHI** via email at: [workwithmrrishi@gmail.com](mailto:workwithmrrishi@gmail.com)

---

<div align="center">
  <p><b>RishFlow</b> — <i>Music, Your Way.</i> &middot; Developed and customized by <b>OG RISHI</b></p>
  <p>Licensed under <a href="LICENSE">GPL-3.0</a></p>
</div>
