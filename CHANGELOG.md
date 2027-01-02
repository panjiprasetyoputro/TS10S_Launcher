# Changelog

All notable changes to **Topway Mini Launcher** (formerly **TS10S Auto Launcher**) are documented in this file.

## [v1.4.2] - 2027-01-02

### Added
- **In-App OTA Auto-Check & Update** (`AppUpdateRepository`, `SettingsScreen`, `QuickDock`, `HeadunitViewModel`): Automatically checks GitHub Releases (`releases/latest`) up to once every 24 hours when online (toggleable in **Settings → Sistem & Backup**, saved in `.json` backups). Shows a subtle badge dot on the **Atur** dock button and **Sistem & Backup** tab when a newer release exists, displays release notes and APK size, downloads with a live progress bar, verifies **SHA-256** checksum (from GitHub API `assets[].digest` or release notes), enforces HTTPS GitHub download hosts + sanitized filenames, cleans up stale cached APKs, and installs in-place via `FileProvider` + `REQUEST_INSTALL_PACKAGES` without losing Trip A/B or maintenance offsets.
- **Documentation & Real-Device Screenshots**: Added real Topway TS10S captures for **Swiss Bento Mode**, **Bento Palette Picker**, and **Independent Maintenance Distance Offsets** under `docs/screenshots/` and embedded them in `README.md`.
- **Unit Tests** (`AppUpdateRepositoryTest`): Added coverage for semver comparison, SHA-256 digest & release-notes extraction, GitHub HTTPS allowlist validation, filename traversal sanitization, and `UpdateUiState.hasUpdateAvailable`.

## [v1.4.1] - 2027-01-01

### Added
- **Independent Maintenance Distance Offsets** (`LauncherPreferencesRepository`, `HeadunitViewModel`, `SettingsScreen`, `DashboardScreen`, `SwissBentoDashboard`): All 4 Ertiga maintenance items (**Oli Mesin**, **Servis Berkala**, **Rotasi Ban**, **Filter AC**) now store independent Trip B baseline offsets (`*_baseline_trip_b_km`, default `0f` for backward compatibility) with JSON backup/restore support, per-item **`Atur km`** manual distance dialog (`0..999.999 km` + `0 km (Baru ganti)` shortcut), per-item **`Reset`**, and automatic baseline re-anchoring whenever **`Reset Trip B`** is pressed.
- **Unit Tests** (`LauncherSafetyAndPrefsTest`): Added coverage for manual maintenance offsets, Trip B reset re-anchoring, single-item reset, disabled interval handling, non-finite sanitization, and `WeatherState.hasRainAlert`.

### Changed
- **Quick Dock Settings Label** (`QuickDock`): Shortened `"Launcher"` to **`"Atur"`** across vertical and horizontal docks to prevent text truncation on `1280 × 720` screens.
- **Rain Alert Threshold** (`WeatherRepository`): `hasRainAlert` now activates on `DRIZZLE`, `RAIN`, `STORM`, or precipitation probability `>= 60%` (tinting the `Cuaca` card rain-blue and showing the header indicator dot).
- **Suzuki Ertiga Clean Cutout** (`DashboardScreen`, `SwissBentoDashboard`): Removed the radial ground shadow oval beneath `ertiga_2024_white.png` across **Enthusiast**, **Minimalist**, and **Swiss Bento** modes.

### Fixed
- **Bento Palette Swatch Contrast** (`SettingsScreen`): Updated swatch preview dots for **Night Amber** (amber, teal, cream, obsidian) and **Suzuki Pearl** (pearl white, red, sky blue, slate) with crisper borders so every preset is clearly distinguishable on Dark Mode backgrounds.

## [v1.4.0] - 2026-12-31

### Added
- **Swiss Bento Dashboard Mode (RHD Layout)** (`SwissBentoDashboard`, `DashboardScreen`, `SettingsScreen`): Adds a 3rd driving dashboard mode tailored for right-hand-drive **Suzuki Ertiga 2024** ergonomics on `1280 × 720` landscape displays.
  - **Left (Info & Status)**: `Waktu Jalan` driving timer with 2-hour rest progress bar, `Cuaca` (auto rain-blue tint when `hasRainAlert`), toggleable `Trip A ⇄ / Trip B`, `Avg / Max` summary, and `Suzuki Ertiga 2024` card (`ertiga_2024_white.png` + `Oli` & `STNK` pills turning alert-red when due soon, tap opens `TripLogDialog`).
  - **Center (Hero)**: Bold tabular `Road speed` readout + compass heading + 20-pill segmented bar (`> limit` highlights crimson). Automatically expands into a real **OpenStreetMap Heading-Up** navigation view with top turn-by-turn notification banner, `Split Spotify`, and `Buka Peta` when Maps/Waze navigation is active (bitmap safety guards included).
  - **Right (RHD Driver's Reach)**: Live **Swiss Analog Clock** (`repeatOnLifecycle`), 2×2 tactile shortcuts (`Navigasi`, `Kamera`, `Radio FM`, `ZLink`), and split **Media / Spotify** card (`Kontrol` | `Daftar Putar` 3-row interactive queue).
- **5 Selectable Bento Color Palettes** (`BentoPalette`, `SettingsScreen`, `LauncherPreferencesRepository`): Choose between **Classic Swiss**, **Braun**, **Night Amber**, **Suzuki Pearl**, and **Pastel Nordic** directly in **Settings → Tampilan**, each tuned for both Night and Day (anti-glare) themes with DataStore persistence and JSON backup/restore support.
- **Map Rendering Hardening & Zoom Hysteresis** (`LiveMiniMapBackdrop`, `NavigationStateRepositoryTest`): Added `±3 km/h` hysteresis to `computeAdaptiveMapZoom`, guarded coordinate math (`isFinite` and Web Mercator latitude bounds), included `zoom` in tile-availability key, switched disk cache writes to atomic `.tmp` rename with corrupt-file cleanup, and added unit tests.
- **Unit Tests** (`LauncherSafetyAndPrefsTest`): Verified all 5 `BentoPalette` entries resolve distinct, valid Dark and Light token sets.

### Changed
- **Dashboard Mode Switcher** (`DashboardScreen`): Cycles cleanly through `Enthusiast` → `Minimalist` → `Bento`.

## [v1.3.1] - 2026-12-31

### Fixed
- **Maps Direction Mode Crash & Flicker** (`HeadunitNotificationListenerService`): Fixed uncaught `IllegalStateException` caused by calling `Icon.getResId()` on non-resource navigation icons (e.g., Google Maps `Icon.TYPE_BITMAP` turn-by-turn arrows). Resource keys (`resPackage`/`resId`) are now only read for `Icon.TYPE_RESOURCE`, bitmap icons are decoded safely as `ARGB_8888` with `sameAs(...)` reuse, icon cache access is synchronized, navigation payloads are validated before decoding icons, and `onNotificationPosted` / `onNotificationRemoved` guard against unexpected notification exceptions.
- **Recycled Maneuver Icon Guard** (`DashboardScreen`): Checks `!maneuverIcon.isRecycled` before calling `asImageBitmap()` in `ActiveNavigationPanel`.

### Added
- **Regression Unit Tests** (`HeadunitNotificationListenerServiceTest`): Verifies `resId` and `resPackage` are never accessed for non-resource icon types and handles resource lookup errors safely.
- **GitHub Actions APK CI** (`.github/workflows/build-apk.yml`): Automatically runs `./gradlew testDebugUnitTest assembleRelease` and uploads the release APK artifact.

## [v1.3.0] - 2026-12-25

### Added
- **Speed-Adaptive Mini-Map Zoom & Disk Cache** (`LiveMiniMapBackdrop`): Automatically switches OpenStreetMap zoom between `17` (`< 30 km/h`), `16` (`30–70 km/h`), and `15` (`> 70 km/h`), backed by a `50 MB` LRU disk cache (`cacheDir/osm_tiles`).
- **Quick Media Volume/Mute & Audio Source Shortcuts** (`MediaSessionRepository`, `DashboardScreen`): Adds 1-tap `STREAM_MUSIC` mute toggle inside media controls and Quick Hub, plus `Putar Radio FM` / `Buka ZLink` chips when media is idle.
- **Moving Average Speed, Trip Log & Auto-Reset Trip A** (`GpsTelemetryRepository`, `DashboardQuickTools`): Computes moving average speed, records up to 25 completed trips in a local `TripLogDialog`, and supports optional Auto-Reset Trip A after `> 4h` parked or day change.
- **Multi-Item Ertiga 2024 Maintenance & Tax Tracker** (`SettingsScreen`, `DashboardScreen`): Tracks Oil, Periodic Service, Tire Rotation, AC Filter (Trip B), plus STNK Tax and Insurance due dates with stationary `H-14` header badges.
- **Driver Notification Banner & Focus Mode** (`DriverNotificationRepository`, `HeadunitNotificationListenerService`): Opt-in 4-second compact notification banner reusing existing Notification Access, automatically hidden above `60 km/h` when Focus Mode is active.
- **GPS Sunrise/Sunset & 12h Rain Alerts** (`Theme.kt`, `WeatherRepository`): Offline solar sunrise/sunset calculation for `ThemeMode.AUTO_TIME` when GPS coords are available, plus 3/6/12-hour Open-Meteo rain probability and header rain alert indicator.
- **Speed Warning Chime & Rest Reminder** (`DashboardQuickTools`, `DashboardScreen`): Optional gentle `ToneGenerator` chime (20s cooldown) when exceeding `speedWarningKmh`, plus continuous driving rest badge after `>= 2 hours`.
- **Indoor Parking Zone & Duration Timer** (`ParkingLocationDialog`): Floor/zone chips (`B1`–`B3`, `L1`–`L5`), optional note (`"Pilar C4"`), and live parking duration readout on the header `P` button.
- **1-Tap Split-Screen Presets** (`TopwayAppRegistry`, `DashboardScreen`, `AppDrawerScreen`): Launches adjacent split-screen pairs (`Google Maps + Spotify`, or Maps + any app from App Drawer long-press) using `FLAG_ACTIVITY_LAUNCH_ADJACENT`.
- **Settings Backup & Restore (`.json`)** (`LauncherPreferencesRepository`, `SettingsScreen`): Export/import launcher configuration via Storage Access Framework (`CreateDocument` / `OpenDocument`) without extra storage permissions.

### Changed
- **2-Panel Landscape Settings** (`SettingsScreen`): Reorganized into a `230dp` category sidebar (`Tampilan`, `Quick Dock`, `App Mapper`, `Ertiga & MCU`, `Sistem & Backup`) with right content panel, plus checkmark + outer ring on active accent color swatches.
- **Anti-Glare Day Mode & Ertiga Contrast** (`Theme.kt`, `DashboardScreen`): Softened Light Mode surfaces (`#DCE3EC` / `#EBF0F6` / `#F3F6FA` / `#B8C5D6`), strengthened asphalt ground shadow under the white 2024 Suzuki Ertiga, and standardized speed unit labels.
- **Dashboard & Navigation Polish**: Compacted `StatusHeaderBar` (`EEE, dd MMM`, flat passive status chips, uniform `48dp` action buttons), added frosted top banner in `ActiveNavigationPanel`, deduplicated `Enthusiast` Quick Hub tiles, enriched `UniversalMediaCard` (album, player badge, `tnum` timestamps, Light Mode button contrast), removed duplicate Minimalist compass text, and highlighted the active row in `DAFTAR PUTAR`.
- **Quick Dock & App Drawer Ergonomics** (`QuickDock`, `AppDrawerScreen`): Added `Monokrom` / `Berwarna` dock icon style option, Light Mode circular icon backing badge, overflow scroll indicator, renamed `"Atur"` to `"Launcher"` (`Tune`), and added category chips, `"Kelola Dock"`, A–Z jump bar, and all-6-slot long-press mapping in App Drawer.

## [v1.2.2] - 2026-12-25

### Fixed
- **P0 — Physical HOME Button Navigation** (`MainActivity`): Overrode `onNewIntent` so pressing Home while on Settings/App Drawer returns the `singleTask` activity straight to the Dashboard.
- **P0 — Monotonic Trip Duration** (`GpsTelemetryRepository`): Switched Trip A/B duration tracking from `System.currentTimeMillis()` to `SystemClock.elapsedRealtime()` so RTC/NTP/GPS clock jumps cannot corrupt recorded durations.
- **P1 — Stale GPS Timeout** (`GpsTelemetryRepository`): Automatically resets `speedKmh` to `0` and status to `SEARCHING` when no GPS fix arrives for > 6 seconds (tunnels/basements).
- **P1 — Android 12 Location Permission Sync** (`MainActivity`, `DashboardScreen`): Distinguishes `GPS Kasar` (`COARSE`-only) from `Izinkan GPS` and opens App Info when permission is permanently denied.
- **P1 — Navigation Notification Filtering** (`HeadunitNotificationListenerService`, `NavigationStateRepository`): Filters `FLAG_GROUP_SUMMARY` and routes `onNotificationPosted` through `selectBestNavigationNotification`; blocks Indonesian `"mengunduh"` / `"offline"` / `"download"` noise in both title and text.
- **P1 — Honest & Safe RAM Cleanup** (`DashboardQuickTools`): Excludes `FLAG_SYSTEM`, `com.android.bluetooth`, `com.android.phone`, `com.android.providers.*`, `com.sprd.*`, `com.unisoc.*`, and the active IME; uses `IMPORTANCE_CACHED` and reports actual background-process / freed-MB metrics.
- **P1 — Async Quick Dock Icons & Cache Invalidation** (`QuickDock`, `InstalledAppsRepository`, `AppDrawerScreen`): Loads Quick Dock icons via `produceState` on `Dispatchers.IO` at unified `128px`, adds `iconRevision` invalidation, and guards `loadApps()` with a `Mutex`.
- **P1 — Brightness Slider Throttling** (`DashboardQuickTools`, `SettingsScreen`): Throttles `Settings.System.putInt` (~65ms) while dragging and commits DataStore preferences only on `onValueChangeFinished`.
- **P1 — Topway Hidden Package Discovery** (`InstalledAppsRepository`, `SettingsScreen`): Added `mappableApps` including Topway/Unisoc system packages without `CATEGORY_LAUNCHER` (`Topway: ON/OFF` toggle) and filters sub-activities by `exported && permission == null`.
- **P1 — Bottom Dock Speedometer Overlap** (`DashboardScreen`): Uses `BoxWithConstraints` to scale the arc gauge (`172dp`) and Suzuki Ertiga silhouette (`116dp`) when `maxHeight < 370dp` on `1280 × 720` with `DockPosition.BOTTOM`.
- **P2 — Polish, Efficiency & Accuracy**: Weather cooldown bypass on > 5 km GPS jumps and null-key cache cleanup (`WeatherRepository`); cached `SystemProperties.get` method and `Dispatchers.IO` polling (`McuIlluminationRepository`); initial `positionMs` interpolation (`MediaSessionRepository`); cached target launch in `launchTopwaySlot` (`HeadunitViewModel`); maneuver icon bitmap reuse; `remember(media.artwork)` for background artwork; `speedOffsetKmh` applied to Trip `"Maks"`; `"Peringatan Kecepatan (km/h)"` label fix; MCU brightness sync UI guard with `"Pakai MCU"` action; immersive system bars on Night Clock Screensaver dialog; flexible `StatusHeaderBar` (`heightIn(min = 56.dp)`, `Ellipsis`); enlarged `44dp` touch targets, `Role.Button`, accent swatch `semantics`, and duplicate click removal on `ActiveNavigationPanel`.

### Added
- **Unit & Compose UI Tests**: Added `McuIlluminationAndThemeTest`, extended `GpsTelemetryRepositoryTest`, `NavigationStateRepositoryTest`, `WeatherRepositoryTest`, and `LauncherSafetyAndPrefsTest`, and added `DashboardLayoutTest` (`androidTest` with `ui-test-junit4` & `ui-test-manifest`).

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
