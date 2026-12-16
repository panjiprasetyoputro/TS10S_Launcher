# Changelog

All notable changes to **TS10S Auto Launcher** are documented in this file.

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
