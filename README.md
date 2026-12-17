# Radio Horizon

An Android internet radio player built with Jetpack Compose and Media3, featuring global station discovery, background audio playback, favorites, listening history, and customizable signal preferences.

## Screenshots

| Home | Signals | Library | Settings |
| :---: | :---: | :---: | :---: |
| ![Home](home.jpeg) | ![Signals](signals.jpeg) | ![Library](library.jpeg) | ![Settings](settings.jpeg) |

## Features

- **Home (Explorer):** Interactive 3D globe set against a deep-space backdrop with animated shooting stars, active station pulsing green ring, Signal Analyzer (live local time and weather for the active station), Random Signal shuffle button, and **Hop Mode** constellation arcs connecting stations across countries by shared genre or language.
- **Signals (Broadcasters):** Browse the Radio Browser directory with **Curated Moods / Vibes** (`Lo-Fi`, `Jazz`, `News` with live indicator, `Classical`, `Ambient`, `Rock`, `Electronic`), search by station name or tag, filter via the country dropdown or saved preferences, and load more signals on demand.
- **Library (Wishlist, History & Custom):** Manage your Wishlist, revisit recent listening history, add and play **Custom Stations** by direct stream URL, and view your local **Listening Profile** (total listening time, top countries, and top genres).
- **Mini-Player, Equalizer & Recording:** Play, pause, stop, or wishlist the active station; tap the station title for **Listen Together** sharing (`https://radiohorizon.vercel.app/?station=...` with a cosmic QR code card); expand **EQ** controls for Volume and Equalizer presets (`Flat`, `Bass Boost`, `Voice`); and record live streams to MP3 (`Music/RadioHorizon`).
- **Background Playback:** Powered by Media3 `ExoPlayer` and `MediaSessionService` (`RadioService`) for continuous audio playback and system media controls.
- **Settings (Preferences):** Configure Globe Visuals (`Performance`, `Balanced`, `High Fidelity` with confirmation prompt), toggle **Constellation Arcs (Hop Mode)** and **Atmosphere Glow**, set preferred languages and countries, and clear wishlist, history, or all local app data.

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose, Material 3, Figtree typography
- **3D Globe:** `globe.gl` & Three.js via `WebView`
- **Audio & Media:** AndroidX Media3 (`ExoPlayer`, `MediaSessionService`, `MediaController`), `android.media.audiofx.Equalizer`
- **QR Generation:** ZXing (`com.google.zxing:core`)
- **Architecture:** MVVM with Unidirectional Data Flow (`RadioViewModel` + `StateFlow`)
- **Navigation:** Navigation Compose (`Splash`, `Dashboard`, `Stations`, `Wishlist`, `Settings`)
- **Local Storage:** Room (`StationDao`, `HistoryDao`) and DataStore Preferences (`SettingsManager`)
- **SDK:** `minSdk 24`, `targetSdk 36`, `compileSdk 36`, Java 11

## Getting Started

1. Clone the repository.
2. Open the project in Android Studio.
3. Sync Gradle and run the `app` configuration on an emulator or device (Android 7.0+ / API 24+).

### Command-Line Build

```zsh
./gradlew assembleDebug
```
