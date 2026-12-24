# Changelog

All notable changes to **Topway Mini Launcher** (formerly **TS10S Auto Launcher**) are documented in this file.

## [v1.2.1] - 2026-12-24

### Added
- **Heading-Up OpenStreetMap Mini-Map** (`LiveMiniMapBackdrop`): Map tiles now rotate smoothly (`-smoothBearing`, shortest-arc `450ms` animation) so the vehicle's direction of travel always points **up**, while the heading arrow stays fixed pointing upward. Clipped cleanly with `clipToBounds()` and sized at `360px` tiles to avoid blank rotated corners.
- **Unit Tests**: Added `LauncherSafetyAndPrefsTest` covering background-process protection rules and `CandidateTarget` serialization round-trips.

### Fixed
- **P0 — `PackageManager` IPC Off Main Thread** (`HeadunitViewModel`): Moved `TopwayAppRegistry.resolveAll(...)` into a dedicated `Dispatchers.IO` flow triggered only by override or package-list changes instead of every GPS/media tick.
- **P0 — Tile Download Cancellation** (`LiveMiniMapBackdrop`): Keyed `LaunchedEffect` and `tileTimedOut` on integer tile coordinates (`centerTile`) instead of floating-point `lat/lon`, and added in-flight request deduplication (`ConcurrentHashMap`).
- **P0 — Topway Sub-Activity Detection** (`TopwayAppRegistry`): Explicit `com.ts.MainUI` component checks now use `getActivityInfo(component, 0).exported` (fallback `resolveActivity(intent, 0)`) instead of `MATCH_DEFAULT_ONLY`.
- **P0 — Safe RAM Cleanup** (`DashboardQuickTools`): `cleanBackgroundProcesses` now protects active media/navigation packages, Google Maps, Waze, Spotify, YouTube Music, Apple Music, and ZLink/TLink/CarLetter/NavRadio.
- **P1 — Media Progress Interpolation** (`MediaSessionRepository`): Progress bar smoothly interpolates using `elapsedRealtime() - lastPositionUpdateTime` × `playbackSpeed`.
- **P1 — Persistent Trip Tracking in Background** (`HeadunitViewModel`): GPS telemetry stays active during `onStop()` (stopped only in `onCleared()`) so Trip A/B keep accumulating while Maps/Waze/ZLink is in the foreground.
- **P1 — Open Active Navigation App** (`DashboardScreen`, `MainActivity`): Tapping the navigation card or `"Buka Peta Penuh"` now launches `navigation.packageName` (e.g. Waze) before falling back to `TopwaySlot.NAVIGATION`.
- **P1 — `WRITE_SETTINGS` Live Refresh & Driving UX**: Refreshes `WRITE_SETTINGS` permission state on `ON_RESUME` across Quick Dim & Settings, re-syncs MCU brightness on resume, enlarges touch targets (`44–48dp`, `8dp` spacing) with `Role.Button`, improves Light Mode contrast (`success = #047857`, `warning = #B45309`), and guards `InstalledAppsRepository` receiver registration with `RECEIVER_EXPORTED` on API 33+ with `Dispatchers.IO` reloads and `AppIconCache` eviction.
- **P2 — Stability & Efficiency**: Async app icon loading in `AppDrawerScreen` via `produceState` on `Dispatchers.IO`, `remember(bitmap)` for media/navigation bitmaps, speed warning comparisons kept in `km/h` when displaying `mph`, `keepScreenOn` in `NightClockScreensaverOverlay` (removed dead `refreshTick`), filtered offline-download notifications in `HeadunitNotificationListenerService`, weather cooldown updated only after successful fetch, `android:allowBackup="false"`, MCU polling enabled only in `ThemeMode.AUTO_MCU` with system property precedence, 60s ticker for `ThemeMode.AUTO_TIME`, and one-time auto location prompt per launch.

### Changed
- **P3 — Cleanup**: Removed unused `androidx-navigation-compose` and `coil-compose` dependencies, dropped unused `Toast` import, migrated `Locale("id", "ID")` to `Locale.forLanguageTag("id-ID")`, updated `DirectionsWalk` to `Icons.AutoMirrored.Rounded.DirectionsWalk`, and standardized corner radii with `HeadunitRadii` in `SettingsScreen`.

## [v1.2.0] - 2026-12-19

### Added
- **Liquid Glass UI System** (`LiquidGlass.kt`): Lightweight frosted glassmorphism (`LiquidGlassBackdrop` + `Modifier.liquidGlass(...)`) with specular top-left rim highlights and zero per-frame blur overhead, applied across Dashboard, floating rounded **Quick Dock** (`24dp` radius), App Drawer, and Settings in both Dark and Day modes.
- **Realtime RAM Monitor & Background Cleanup** (`RamUsagePill` + `RamDetailDialog`): Polls `ActivityManager.getMemoryInfo()` every `3s` while visible (`STARTED`), displays color-coded `RAM XX%` in the header, and provides a 1-tap **Bersihkan Background** button (`KILL_BACKGROUND_PROCESSES`) with freed-MB feedback.
- **Quick Header Tools** (`DashboardQuickTools.kt`): Compact **Wi-Fi / Bluetooth** connectivity pill (tap to open settings), **Simpan Lokasi Parkir** button (persists GPS coordinates & opens walking directions in Google Maps), **Quick Dim & Brightness Slider** dialog (`WRITE_SETTINGS`), and full-screen pitch-black **Mode Jam / Screensaver Malam**.
- **GPS Speed Tolerance (`-15` to `+15 km/h`)**: Persistent `speedOffsetKmh` setting in **Pengaturan → Berkendara, MCU & Servis Ertiga** (`−` / `0 km/h` / `+`, tap value to reset) applied across Enthusiast, Minimalist, and Active Navigation views while keeping parked speed at `0`.
- **Day Mode Screenshots**: Added `dashboard-day-enthusiast.png`, `dashboard-day-minimalist.png`, and `settings-day.png` captured directly from the Topway TS10S, and refreshed Dark mode captures.

### Changed
- **Rebranded App Name**: Renamed launcher to **Topway Mini Launcher** in `strings.xml` and removed redundant `"Topway TS10S"` / `"TS10S Launcher"` / `"(Gaya DUDU UI)"` text from inside the UI (`Quick Hub`, `Pengaturan`, `Tata Letak & Tampilan`, `Shortcut Sistem`, `App & Activity Mapper`).
- **Mini-Map Provider Fix**: Switched `LiveMiniMapBackdrop` from CartoDB (which began enforcing API keys with an **`API KEY REQUIRED`** watermark) to **OpenStreetMap** raster tiles (`tile.openstreetmap.org`) with a unified cache key and a Dark Mode invert + 180° hue-rotate `ColorMatrix` filter.
- **Header & Layout Polish**: Removed duplicate clock from the top header bar (leaving date only beside `ERTIGA`), tightened Trip toggle label to **`Trip A ⇄`** / **`Trip B ⇄`**, separated the Enthusiast speedometer arc cleanly above the white 2024 Suzuki Ertiga, fixed Light-mode monochrome pinned dock icons (`CircleShape` grayscale with zero dark-box artifacts), and sized dock labels to `10.sp` so `Play Store` displays without truncation.

## [v1.1.0] - 2026-12-16

### Added
- **Weather Summary & Detail Dialog** (`WeatherRepository`): Live temperature and weather condition pill in the top header bar powered by Open-Meteo with local caching, plus tap-to-open detail dialog (feels-like temperature, humidity, wind speed, and 3-hour rain probability).
- **Topway MCU Headlight Day/Night Sync** (`McuIlluminationRepository`): `ThemeMode.AUTO_MCU` automatically switches between Light and pitch-black Dark themes when vehicle headlights turn on/off, with optional Day/Night screen brightness sync (`WRITE_SETTINGS`).
- **Dynamic Status & Navigation Bar**: System status bar and navigation bar colors plus icon appearance (`isAppearanceLightStatusBars`) now automatically adapt to the active Dark or Light theme.
- **Persistent Dual Trip Memory & Service Reminder**: Trip A and Trip B distances persist across ACC off/on cycles, paired with a Suzuki Ertiga service interval reminder (`5,000` / `10,000 km`).
- **Live Mini-Map Overlay** (`LiveMiniMapBackdrop`): Renders live CartoDB road tiles (matching Dark/Light theme) with GPS position, heading arrow, and GPS/offline status hints behind active Google Maps / Waze navigation.
- **Minimalist Media Queue & Tap-to-Open**: Tapping the media card opens the active player (e.g., Spotify), and Minimalist mode displays the live `MediaController` queue (`DAFTAR PUTAR`) with tap-to-skip, a **Buka Spotify / Pemutar** quick-launch button when idle, and optional Auto-Resume Media on ACC On (with `KEYCODE_MEDIA_PLAY` cold-boot fallback).
- **Driving Shortcuts & Safety**: Added 1-tap **Highway Night Dim** (`Dim`), configurable **Speed Warning** threshold (`Mati / 80 / 100 / 120 km/h`), and quick **Kamera** cockpit shortcut.
- **Real Device Screenshots**: Updated `docs/screenshots/` with `v1.1.0` captures directly from the Topway TS10S (`uis7862a_1h10_Natv`).

### Changed
- **Transparent 2024 Suzuki Ertiga Visual**: Replaced `ertiga_2024_white.jpg` with a background-free transparent `ertiga_2024_white.png` (`720×423`) and soft Canvas ground shadow.
- **UI & Accessibility Polish**: Enlarged header touch targets (`≥ 44dp`), tightened Quick Dock tile sizing (`72dp` / `8dp` spacing) and renamed launcher settings button to `Atur` to prevent clipping and duplicate `Settings` confusion, improved monotone Quick Dock icon contrast across both Dark and Light themes, strengthened HUD legibility over live mini-map tiles, and dimmed mini-map tiles when `Night Dim` is active.
- **RAM Optimization**: Removed unused `coil-compose` dependency and `android:largeHeap="true"`, and switched app icon loading to lazy-loaded `AppIconCache` (`LruCache(48)`).

## [v1.0.0] - 2026-12-06

### Added
- Initial release of **TS10S Auto Launcher** for Topway TS10S (`1280 × 720` landscape, Android 12).
- Dual dashboard modes (**Enthusiast** & **Minimalist**), **Plus Jakarta Sans** typography, pitch-black `#000000` Dark Mode, Light Mode, and 5 accent presets.
- Automatic Google Maps / Waze turn-by-turn navigation overlay via `NotificationListenerService`.
- Universal `MediaSessionManager` controller with Topway Bluetooth stub filtering.
- Customizable **Quick Dock** (Right / Left / Bottom) with Topway hardware shortcuts and up to 6 pinned monotone apps, plus **Topway App & Activity Mapper**.
