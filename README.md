# Radio Horizon

An Android internet radio player built with Jetpack Compose and Media3, featuring global station discovery, background audio playback, favorites, listening history, and customizable signal preferences.

## Screenshots

| Home | Signals | Library | Settings |
| :---: | :---: | :---: | :---: |
| ![Home](home.jpeg) | ![Signals](signals.jpeg) | ![Library](library.jpeg) | ![Settings](settings.jpeg) |

## Features

- **Home (Dashboard):** Interactive global station discovery with live playback status, buffering indicators, and quick play/pause/stop controls.
- **Signals:** Browse and scan worldwide radio stations filtered by preferred languages and countries.
- **Library:** Save favorite stations to your wishlist and revisit recently played stations from local listening history.
- **Background Playback:** Powered by Media3 `ExoPlayer` and `MediaSessionService` (`RadioService`) for continuous audio playback and system media controls.
- **Settings:** Customize globe station density/quality, preferred languages, preferred countries, and manage or clear local data (wishlist, history, or all data).

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose, Material 3, Figtree typography
- **Audio & Media:** AndroidX Media3 (`ExoPlayer`, `MediaSessionService`, `MediaController`)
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
