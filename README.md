# Topway Mini Launcher

Custom Android Head Unit Launcher built with **Kotlin** and **Jetpack Compose**, tailored for **Topway TS10S** (`UIS7862` / Android 12, `1280 × 720` landscape) and **Suzuki Ertiga 2024**.

Runs as a standard Android 12 Home app without requiring root, system signatures, or firmware modification.

---

## Screenshots (Captured on Topway TS10S)

### Swiss Bento Mode (v1.4.x — Captured on Topway TS10S)
| Swiss Bento Dashboard (Braun) | Bento Palette Picker | Maintenance Offsets |
|---|---|---|
| ![Swiss Bento Mode](docs/screenshots/dashboard-swiss-bento.png) | ![Bento Palettes](docs/screenshots/settings-bento-palettes.png) | ![Maintenance Offsets](docs/screenshots/settings-maintenance-offsets.png) |

### Night / Dark Mode (Liquid Glass Obsidian)
| Enthusiast Mode | Minimalist Mode |
|---|---|
| ![Enthusiast Mode](docs/screenshots/dashboard-enthusiast.png) | ![Minimalist Mode](docs/screenshots/dashboard-minimalist.png) |

| App Drawer | Settings |
|---|---|
| ![App Drawer](docs/screenshots/app-drawer.png) | ![Settings](docs/screenshots/settings.png) |

### Day / Light Mode (Frosted Pearl Liquid Glass)
| Enthusiast Day | Minimalist Day | Settings Day |
|---|---|---|
| ![Enthusiast Day](docs/screenshots/dashboard-day-enthusiast.png) | ![Minimalist Day](docs/screenshots/dashboard-day-minimalist.png) | ![Settings Day](docs/screenshots/settings-day.png) |

---

## Key Features

### 1. Triple Driving Dashboard Modes
- **Enthusiast Mode**: Animated GPS speedometer arc gauge cleanly separated above the transparent **Suzuki Ertiga 2024 (White)** `.png`, compass heading (`N`, `NE`, `E`, ...), **Dual Trip Memory (`Trip A ⇄` / `Trip B ⇄`)** persistent across ACC off/on, Suzuki Ertiga service interval reminder, **GPS Speed Tolerance (`-15` to `+15 km/h`)**, quick **Kamera** & **Navigasi** buttons, speed warning threshold, Universal Media Controller, and 6-tile **Quick Hub**.
- **Minimalist Mode**: Distraction-free driving layout with large digital speed readout, clean shadow-free transparent **Suzuki Ertiga 2024 (White)** `.png`, tap-to-open active media player, **Buka Spotify / Pemutar** quick-launch button when idle, and live **Spotify / MediaController queue list**.
- **Swiss Bento Mode (RHD)**: Color-blocked automotive bento layout designed for right-hand-drive ergonomics — **5 selectable palettes** (`Classic Swiss`, `Braun`, `Night Amber`, `Suzuki Pearl`, `Pastel Nordic`) tuned for Night & Day modes, `Waktu Jalan` rest timer, rain-aware `Cuaca`, `Trip A/B`, `Suzuki Ertiga 2024` oil/STNK card, live **Swiss Analog Clock**, 2×2 right-side shortcuts, expanded **Spotify** queue card, and expanded real **OSM Heading-Up** navigation view when Maps/Waze is active.
- **Status Header Bar**: Date-only beside the **Suzuki Ertiga** emblem badge (no duplicate clock), compact **Wi-Fi / Bluetooth** connectivity pill, **Weather Summary Pill** (Open-Meteo current weather + tap for 3h rain/wind/humidity dialog), **Realtime RAM Usage** (`RAM XX%`, tap for memory detail + **Bersihkan Background**), **Simpan Lokasi Parkir** (`P`), **Dim** (opens Night Dim toggle + system brightness slider + **Mode Jam / Screensaver Malam**), clickable GPS status indicator, and mode switcher. All header controls meet `≥ 44dp` touch targets.

### 2. Automatic Google Maps / Waze Navigation Overlay & Live Mini-Map
- Uses `NotificationListenerService` (`HeadunitNotificationListenerService`) to detect active ongoing turn-by-turn navigation notifications from **Google Maps** (`com.google.android.apps.maps`) and **Waze** (`com.waze`).
- Automatically switches the driving panel to **`ActiveNavigationPanel`** with a **`LiveMiniMapBackdrop`** (live **OpenStreetMap** road tiles with zero API key required, Dark Mode invert + hue-rotate filter, unified Light/Dark cache, GPS position & heading arrow, offline/GPS status hint, turn-by-turn maneuver icon, street instruction, ETA/distance, high-contrast telemetry bar, and **Buka Peta Penuh** button).

### 3. Universal Media Controller & Queue
- Powered by Android `MediaSessionManager` + `NotificationListenerService`.
- Filters out Topway's idle Bluetooth stub (`com.tw.bt` / `com.tw.music` `"Unknown"`), syncs with **Spotify**, **YouTube Music**, and other players (title, artist, album art, progress bar, Play/Pause/Prev/Next, **tap-to-open active player**, **live queue list** in Minimalist mode, and optional **Auto-Resume Media** on ACC On with `KEYCODE_MEDIA_PLAY` cold-boot fallback).

### 4. Customizable Quick Dock & Monotone App Icons
- Dock position configurable in Settings: **Right** (default), **Left**, or **Bottom**.
- Toggleable Topway shortcuts (`Navigasi`, `Radio FM`, `Bluetooth`, `DSP / EQ`, `ZLink / CarPlay`, `Kamera 360 / AVIN`) plus up to **6 pinned third-party apps**.
- Pinned app icons are lazy-loaded via `AppIconCache` (`LruCache`) and rendered with a **theme-aware monotone color-matrix filter** so both dark and light app icons stay legible in Dark and Light modes.

### 5. Topway TS10S Hardware Integration
- Auto-discovers native Topway packages (`com.tw.radio`, `com.tw.bt`, `com.tw.eq`, `com.tw.rightview`, `com.tw.reverse`, `com.tw.auxin`, `com.tw.car`, `com.ts.MainUI`, `com.zjinnova.zlink`, `NavRadio+`).
- **Auto MCU Headlight Theme & Brightness Sync**: Listens to Topway MCU `ILL` (headlight) signals to switch between Day and Night themes automatically, with optional Day/Night screen brightness sync (`WRITE_SETTINGS`).
- Built-in **Topway App & Activity Mapper** in Settings (including exported sub-activity discovery for monolithic APKs like `com.ts.MainUI`) automatically updates custom app names on Quick Hub and Quick Dock.

### 6. Theme Engine, Dynamic Status Bar & Typography
- **Pitch-black `#000000`** Dark Mode for QLED night driving, **Light Mode** with WCAG AA-adjusted accent contrast, **Auto (MCU)**, and **Auto (Time-based)** switching.
- **Dynamic Status & Navigation Bar**: System status bar background and icon appearance (`isAppearanceLightStatusBars`) automatically follow the active Dark/Light theme.
- 5 accent color presets: `Electric Cyan`, `EV Emerald`, `Sport Amber`, `Crimson Red`, and `Pure White`.
- Bundled **Plus Jakarta Sans** (`Regular`, `Medium`, `SemiBold`, `Bold`) with tabular numerals (`tnum`).

### 7. In-App OTA Auto-Check & Update (GitHub Releases)
- Checks `panjiprasetyoputro/TS10S_Launcher` `releases/latest` automatically (max 1×/24h, toggleable in **Settings → Sistem & Backup**) with zero extra dependencies.
- Displays a subtle indicator dot on **Atur** (Quick Dock) and **Sistem & Backup** tab when an update is available, downloads the `.apk` with live progress, verifies **SHA-256**, and launches Android's in-place installer via `FileProvider` so all Trip A/B and maintenance offset data stays intact.

---

## Architecture

```mermaid
flowchart TB
    subgraph UI["Jetpack Compose UI (1280x720 Landscape)"]
        Dock["QuickDock (Right / Left / Bottom)"]
        Dash["DashboardScreen (Enthusiast / Minimalist / Active Nav)"]
        Drawer["AppDrawerScreen (5-Column Grid, Search, Favorites, Hidden)"]
        Settings["SettingsScreen (Layout, Theme, MCU Sync, Dock Apps, Topway Mapper)"]
    end

    VM["HeadunitViewModel (StateFlow)"]

    subgraph Data["Data & System Repositories"]
        Gps["GpsTelemetryRepository (GPS + Persistent Trip A/B)"]
        Weather["WeatherRepository (Open-Meteo + Cache)"]
        Mcu["McuIlluminationRepository (Topway Headlight ILL)"]
        Media["MediaSessionRepository (MediaSessionManager + Queue)"]
        Nav["NavigationStateRepository (Maps / Waze Notifications)"]
        Apps["InstalledAppsRepository (PackageManager + AppIconCache)"]
        Topway["TopwayAppRegistry (com.tw.* / com.ts.* / Overrides)"]
        Prefs["LauncherPreferencesRepository (DataStore Preferences)"]
    end

    UI --> VM
    VM --> Gps
    VM --> Weather
    VM --> Mcu
    VM --> Media
    VM --> Nav
    VM --> Apps
    VM --> Topway
    VM --> Prefs
```

### Project Structure
```text
├── CHANGELOG.md                               # Release history (v1.0.0 – v1.4.2)
├── DESIGN.md                                  # Design direction, dials (ENERGY/RHYTHM/MOTION), color & radii specs
├── anti-slop/audit-001-2026-12-06.md          # UI accessibility & quality audit report
├── app/src/main/
│   ├── AndroidManifest.xml                    # HOME launcher intent-filter, permissions, NotificationListener
│   ├── res/
│   │   ├── drawable/ic_suzuki_emblem.xml      # Official Suzuki "S" vector emblem
│   │   ├── drawable-nodpi/ertiga_2024_white.png # Transparent white 2024 Suzuki Ertiga visual
│   │   ├── font/plus_jakarta_sans_*.ttf       # Bundled Plus Jakarta Sans font family
│   │   └── xml/update_file_paths.xml          # FileProvider cache path for OTA APK installs
│   └── java/com/panji/headunitlauncher/
│       ├── MainActivity.kt                    # Immersive window, theme-synced status bar, navigation shell
│       ├── HeadunitLauncherApp.kt             # App-level dependency container
│       ├── data/
│       │   ├── apps/InstalledAppsRepository.kt
│       │   ├── media/MediaSessionRepository.kt
│       │   ├── navigation/NavigationStateRepository.kt
│       │   ├── prefs/LauncherPreferencesRepository.kt
│       │   ├── telemetry/GpsTelemetryRepository.kt
│       │   ├── theme/McuIlluminationRepository.kt
│       │   ├── topway/{TopwayAppRegistry,TopwaySlot}.kt
│       │   ├── update/AppUpdateRepository.kt
│       │   └── weather/WeatherRepository.kt
│       ├── media/HeadunitNotificationListenerService.kt
│       └── ui/
│           ├── HeadunitViewModel.kt
│           ├── components/QuickDock.kt
│           ├── dashboard/{DashboardScreen,DashboardQuickTools,LiveMiniMapBackdrop,SwissBentoDashboard}.kt
│           ├── drawer/AppDrawerScreen.kt
│           ├── settings/SettingsScreen.kt
│           └── theme/{LiquidGlass,Theme}.kt
└── app/src/test/java/com/panji/headunitlauncher/
    └── data/                                  # Unit tests for GPS, MediaSession, Navigation, Topway, Weather
```

---

## Tech Stack & Requirements

- **Language**: Kotlin `2.0.21`
- **UI**: Jetpack Compose (`BOM 2024.10.01`), Material 3, Material Icons Extended
- **Persistence**: Jetpack DataStore Preferences `1.1.1`
- **SDK**: `minSdk = 28` (Android 9), `targetSdk = 34`, `compileSdk = 34`
- **Build Tools**: Android Gradle Plugin `8.7.3`, Gradle `8.10.2`, JDK `17` or `21`

---

## Build, Test & Install

### 1. Run Unit Tests
```bash
./gradlew testDebugUnitTest
```

### 2. Build Debug / Release APK
Prebuilt signed Release APK is available at [`releases/Topway_Mini_Launcher-v1.4.2.apk`](releases/Topway_Mini_Launcher-v1.4.2.apk) (or via [GitHub Releases](https://github.com/panjiprasetyoputro/TS10S_Launcher/releases/tag/v1.4.2) / GitHub Actions).

```bash
./gradlew assembleRelease
# Output: app/build/outputs/apk/release/app-release.apk
```

### 3. Install to Topway TS10S via ADB
For Wireless ADB, `--no-streaming` is recommended for reliability:
```bash
adb install --no-streaming -r -g releases/Topway_Mini_Launcher-v1.4.2.apk
```

### 4. Post-Install Setup on Head Unit
1. **Location Permission**: Grant fine location so GPS Speedometer & Compass work.
2. **Notification Access**: Open **Settings → Aktifkan Media Access** (or via ADB):
   ```bash
   adb shell cmd notification allow_listener com.panji.headunitlauncher/com.panji.headunitlauncher.media.HeadunitNotificationListenerService
   ```
3. **Default Home Launcher**: Tap **Set Default Home Launcher** in Settings (or via ADB):
   ```bash
   adb shell cmd package set-home-activity com.panji.headunitlauncher/.MainActivity
   ```

---

## Related Documentation
- [CHANGELOG.md](CHANGELOG.md) — Version history and feature release notes.
- [DESIGN.md](DESIGN.md) — Visual identity, color contrast decisions, typography, and radius tokens.
- [anti-slop/audit-001-2026-12-06.md](anti-slop/audit-001-2026-12-06.md) — UI & accessibility audit findings and resolutions.

---

## Contributors
- **Panji Prasetyo Putro** ([@panjiprasetyoputro](https://github.com/panjiprasetyoputro)) — Project Owner, Product Direction & Hardware Verification (Topway TS10S / Suzuki Ertiga 2024)
- **Antigravity (Google DeepMind)** — AI Engineering Assistant (Architecture, Jetpack Compose UI, Topway MCU/Media/Weather/Mini-Map Integration & UI Audits)
