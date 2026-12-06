# TS10S Auto Launcher

Custom Android Head Unit Launcher built with **Kotlin** and **Jetpack Compose**, tailored for **Topway TS10S** (`UIS7862` / Android 12, `1280 × 720` landscape) and **Suzuki Ertiga 2024**.

Inspired by modern automotive cockpit ergonomics (DUDU Auto UI), the launcher runs as a standard Android 12 Home app without requiring root, system signatures, or firmware modification.

---

## Screenshots (Captured on Topway TS10S)

| Enthusiast Mode | Minimalist Mode |
|---|---|
| ![Enthusiast Mode](docs/screenshots/dashboard-enthusiast.png) | ![Minimalist Mode](docs/screenshots/dashboard-minimalist.png) |

| App Drawer | Settings & Quick Dock Mapper |
|---|---|
| ![App Drawer](docs/screenshots/app-drawer.png) | ![Settings](docs/screenshots/settings.png) |

---

## Key Features

### 1. Dual Driving Dashboard Modes
- **Enthusiast Mode**: Animated GPS speedometer arc gauge, compass heading (`N`, `NE`, `E`, ...), trip telemetry (distance, duration, max speed, reset), Universal Media Controller, and 6-tile **Topway TS10S Quick Hub**.
- **Minimalist Mode**: Distraction-free night driving layout with large digital speed readout, clock, **Suzuki Ertiga 2024 (White)** visual overlay, and media card.
- **Status Header Bar**: Live clock, date, clickable GPS status indicator (`GPS Locked` / `Mencari GPS` / `GPS Off` -> opens Location Settings), mode switcher, and **Suzuki Ertiga** emblem badge.

### 2. Automatic Google Maps / Waze Navigation Overlay
- Uses `NotificationListenerService` (`HeadunitNotificationListenerService`) to detect active ongoing turn-by-turn navigation notifications from **Google Maps** (`com.google.android.apps.maps`) and **Waze** (`com.waze`).
- Automatically switches the driving panel to **`ActiveNavigationPanel`** (turn-by-turn maneuver icon, street instruction, ETA/distance, compact live speed, and **Buka Peta Penuh** button) when a route starts, and automatically reverts to the Speedometer + Ertiga view when navigation ends.

### 3. Universal Media Controller
- Powered by Android `MediaSessionManager` + `NotificationListenerService`.
- Monitors all active media sessions simultaneously, filters out Topway's idle Bluetooth stub (`com.tw.bt` / `com.tw.music` `"Unknown"`), and syncs with **Spotify**, **YouTube Music**, and other players (title, artist, blurred/scrimmed album art, progress bar, Play/Pause/Prev/Next).

### 4. Customizable Quick Dock & Monotone App Icons
- Dock position configurable in Settings: **Right** (default), **Left**, or **Bottom**.
- Toggleable Topway shortcuts (`Navigasi`, `Radio FM`, `Bluetooth`, `DSP / EQ`, `ZLink / CarPlay`, `Kamera 360 / AVIN`) plus up to **6 pinned third-party apps**.
- Pinned app icons are rendered with a **monotone color-matrix filter** matched to the active accent palette, with app labels displayed automatically.

### 5. Topway TS10S Hardware Integration
- Auto-discovers native Topway packages (`com.tw.radio`, `com.tw.bt`, `com.tw.eq`, `com.tw.rightview`, `com.tw.reverse`, `com.tw.auxin`, `com.tw.car`, `com.ts.MainUI`, `com.zjinnova.zlink`, `NavRadio+`).
- Built-in **Topway App & Activity Mapper** in Settings (including exported sub-activity discovery for monolithic APKs like `com.ts.MainUI`) automatically updates custom app names on Quick Hub and Quick Dock.

### 6. Theme Engine & Typography
- **Pitch-black `#000000`** Dark Mode for QLED night driving, **Light Mode** with WCAG AA-adjusted accent contrast, and **Auto (Time-based)** switching.
- 5 accent color presets: `Electric Cyan`, `EV Emerald`, `Sport Amber`, `Crimson Red`, and `Pure White`.
- Bundled **Plus Jakarta Sans** (`Regular`, `Medium`, `SemiBold`, `Bold`) with tabular numerals (`tnum`).

---

## Architecture

```mermaid
flowchart TB
    subgraph UI["Jetpack Compose UI (1280x720 Landscape)"]
        Dock["QuickDock (Right / Left / Bottom)"]
        Dash["DashboardScreen (Enthusiast / Minimalist / Active Nav)"]
        Drawer["AppDrawerScreen (5-Column Grid, Search, Favorites, Hidden)"]
        Settings["SettingsScreen (Layout, Theme, Dock Apps, Topway Mapper)"]
    end

    VM["HeadunitViewModel (StateFlow)"]

    subgraph Data["Data & System Repositories"]
        Gps["GpsTelemetryRepository (LocationManager.GPS_PROVIDER)"]
        Media["MediaSessionRepository (MediaSessionManager)"]
        Nav["NavigationStateRepository (Maps / Waze Notifications)"]
        Apps["InstalledAppsRepository (PackageManager + QUERY_ALL_PACKAGES)"]
        Topway["TopwayAppRegistry (com.tw.* / com.ts.* / Overrides)"]
        Prefs["LauncherPreferencesRepository (DataStore Preferences)"]
    end

    UI --> VM
    VM --> Gps
    VM --> Media
    VM --> Nav
    VM --> Apps
    VM --> Topway
    VM --> Prefs
```

### Project Structure
```text
├── DESIGN.md                                  # Design direction, dials (ENERGY/RHYTHM/MOTION), color & radii specs
├── anti-slop/audit-001-2026-12-06.md          # UI accessibility & quality audit report
├── app/src/main/
│   ├── AndroidManifest.xml                    # HOME launcher intent-filter, permissions, NotificationListener
│   ├── res/
│   │   ├── drawable/ic_suzuki_emblem.xml      # Official Suzuki "S" vector emblem
│   │   ├── drawable-nodpi/ertiga_2024_white.jpg
│   │   └── font/plus_jakarta_sans_*.ttf       # Bundled Plus Jakarta Sans font family
│   └── java/com/panji/headunitlauncher/
│       ├── MainActivity.kt                    # Immersive window (status bar kept visible), navigation shell
│       ├── HeadunitLauncherApp.kt             # App-level dependency container
│       ├── data/
│       │   ├── apps/InstalledAppsRepository.kt
│       │   ├── media/MediaSessionRepository.kt
│       │   ├── navigation/NavigationStateRepository.kt
│       │   ├── prefs/LauncherPreferencesRepository.kt
│       │   ├── telemetry/GpsTelemetryRepository.kt
│       │   └── topway/{TopwayAppRegistry,TopwaySlot}.kt
│       ├── media/HeadunitNotificationListenerService.kt
│       └── ui/
│           ├── HeadunitViewModel.kt
│           ├── components/QuickDock.kt
│           ├── dashboard/DashboardScreen.kt
│           ├── drawer/AppDrawerScreen.kt
│           ├── settings/SettingsScreen.kt
│           └── theme/Theme.kt
└── app/src/test/java/com/panji/headunitlauncher/
    └── data/                                  # Unit tests for GPS, MediaSession, Navigation, Topway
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
Prebuilt signed Release APK is available at [`releases/TS10S_Launcher-v1.0.0.apk`](releases/TS10S_Launcher-v1.0.0.apk).

```bash
./gradlew assembleRelease
# Output: app/build/outputs/apk/release/app-release.apk
```

### 3. Install to Topway TS10S via ADB
For Wireless ADB, `--no-streaming` is recommended for reliability:
```bash
adb install --no-streaming -r -g releases/TS10S_Launcher-v1.0.0.apk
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
- [DESIGN.md](DESIGN.md) — Visual identity, color contrast decisions, typography, and radius tokens.
- [anti-slop/audit-001-2026-12-06.md](anti-slop/audit-001-2026-12-06.md) — UI & accessibility audit findings and resolutions.
