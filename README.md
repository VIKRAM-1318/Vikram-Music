<div align="center">
  <img src="assets/banner.png" alt="Vikram Music Banner"/>

  <h1>Vikram Music</h1>
  <p><b>A personal/learning fork of <a href="https://github.com/EchoMusicApp/Echo-Music">Echo Music</a> (GPL-3.0) — Android Kotlin / Jetpack Compose music player with ad-free playback, synced lyrics, USB bit-perfect DAC support, Adaptive Sound profiles, and local Wi-Fi handoff.</b></p>
</div>

---

## Overview

Vikram Music extends the multi-module Android music player architecture from **Echo Music by EchoMusicApp** while keeping original upstream attributions and the **GPL-3.0** license intact (see [FORK-NOTES.md](./FORK-NOTES.md)).

> [!IMPORTANT]
> In-app OTA updates are removed. Build from source with Android Studio / Gradle or install manually from verified build artifacts.

---

## Architecture

### Multi-Module Gradle Topology (`settings.gradle.kts`)

```mermaid
flowchart TD
    App[":app — Compose UI, Navigation, Widgets"]
    Domain[":domain — Use Cases & Models"]
    Core[":core — Shared Utilities & Networking"]

    subgraph Audio["Playback & Audio Pipeline"]
        Play[":playback"]
        DSP[":audio-dsp & :dsp-core"]
        USB[":usbaudio — USB DAC Bit-Perfect"]
        Unison[":unison"]
    end

    subgraph Sources["Catalog, Metadata & Recognition"]
        Innertube[":innertube"]
        Meta[":metadata"]
        Shazam[":shazamkit"]
        Canvas[":canvas, :echomusiccanvas, :applecanvas, :artistvideo"]
    end

    subgraph Lyrics["Synchronized Lyrics Providers"]
        LyrCore[":lyrics"]
        Providers[":lrclib | :kugou | :betterlyrics | :simpmusic | :youlyplus | :paxsenixlyrics"]
    end

    App --> Domain
    App --> Audio
    App --> Sources
    App --> Lyrics
    Audio --> Core
    Sources --> Core
    Lyrics --> LyrCore --> Core
```

### Adaptive Sound & Playback Flow

```mermaid
flowchart LR
    BT["Bluetooth / Wired / USB Audio Output"] --> DB["HeadphoneDatabase.kt\nProfile Match"]
    DB --> Engine["AdaptiveSoundEngine.kt\n10-Band EQ + Bass/Clarity Tuning"]
    Engine --> Pipeline["playback / audio-dsp / usbaudio"]
    Pipeline --> Player["Material / Apple-Style Player UI"]
```

---

## UI Screens & Wireframe

### Layout Preview

```text
+-----------------------------------------------------------------------+
|  Vikram Music                       [Vikram Find] [Search] [Profile]  |
+-----------------------------------+-----------------------------------+
|  Home & Personalized Mixes        |  Now Playing (Material / Apple)   |
|  +-----------------------------+  |  +-----------------------------+  |
|  | [IndiaFirst Regional Mixes] |  |  |        Album Canvas / Art   |  |
|  | Telugu · Tamil · Hindi      |  |  +-----------------------------+  |
|  +-----------------------------+  |  FLAC / 320kbps | Adaptive EQ     |
|                                   |  <|   ||   |>   [Lyrics] [Cast]   |
|  Library & Offline Downloads      |  Sync Lyrics / Karaoke View       |
+-----------------------------------+-----------------------------------+
```

### Application Screenshots

| Home Screen | Material You Player | Apple-Style Player |
| :---: | :---: | :---: |
| <img src="Screenshots/Home.png" alt="Home Screen" width="210"/> | <img src="Screenshots/Material%20you%20music%20page.png" alt="Material You Player" width="210"/> | <img src="Screenshots/Apple%20inspired%20music%20page.png" alt="Apple Style Player" width="210"/> |

| Synchronized Lyrics | Search & Explore | Music Library |
| :---: | :---: | :---: |
| <img src="Screenshots/lyrics.png" alt="Synchronized Lyrics" width="210"/> | <img src="Screenshots/search%20page.png" alt="Search Page" width="210"/> | <img src="Screenshots/library.png" alt="Music Library" width="210"/> |

---

## Fork Modules (`echo.music.iad1tya.vikram.*`)

- **Adaptive Sound (`sound/`):** [`HeadphoneDatabase.kt`](app/src/main/kotlin/echo/music/iad1tya/vikram/sound/HeadphoneDatabase.kt), [`AdaptiveSoundEngine.kt`](app/src/main/kotlin/echo/music/iad1tya/vikram/sound/AdaptiveSoundEngine.kt), [`AdaptiveSoundScreen.kt`](app/src/main/kotlin/echo/music/iad1tya/vikram/sound/AdaptiveSoundScreen.kt) — tuned EQ profiles across wired, Bluetooth, and over-ear headphones.
- **Regional Discovery (`india/`):** [`IndiaFirst.kt`](app/src/main/kotlin/echo/music/iad1tya/vikram/india/IndiaFirst.kt) — Telugu/Tamil/Hindi regional presets and low-data streaming controls.
- **Karaoke & Shared Queue (`lyrics/`, `shared/`):** [`KaraokeMode.kt`](app/src/main/kotlin/echo/music/iad1tya/vikram/lyrics/KaraokeMode.kt) and [`SharedListening.kt`](app/src/main/kotlin/echo/music/iad1tya/vikram/shared/SharedListening.kt).
- **Vikram Connect & Extensions:** Local Wi-Fi Desktop pairing guide in [`docs/ECHO_CONNECT.md`](./docs/ECHO_CONNECT.md); third-party extension configuration for 320 kbps and FLAC/ALAC lossless sources via **Account → Extensions**.

---

## Setup & Build

Prerequisites: **JDK 21**, **Android Studio**, and **Android SDK** (see [SETUP.md](./SETUP.md)).

```bash
# 1. Configure local SDK path (never commit local.properties)
cp local.properties.template local.properties
# Set sdk.dir=... inside local.properties

# 2. Build debug APK (Windows: gradlew.bat)
./gradlew assembleUniversalGmsDebug

# 3. Run unit tests (Gradle)
./gradlew testUniversalGmsDebugUnitTest
```

### Repository Integrity & Config Validation (No Android SDK Required)

```bash
python scripts/verify_repo_integrity.py
```

Validates all XML Android resources, JSON asset manifests, module directories, and checks for leaked secret patterns.

---

## Security & Licensing

- **Security:** Release signing credentials (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`) must be supplied via environment variables or untracked `gradle.properties` / `.env` files (`.env`, `*.jks`, and `*.keystore` are excluded in `.gitignore`). See [SECURITY.md](./SECURITY.md) and [PRIVACY_POLICY.md](./PRIVACY_POLICY.md).
- **License:** **GNU General Public License v3.0 ([LICENSE](./LICENSE))** — non-commercial personal/educational fork preserving all upstream notices from **Echo Music by EchoMusicApp**.
