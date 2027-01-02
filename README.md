# Topway Mini Launcher

Launcher head unit Android buatan sendiri dengan **Kotlin** dan **Jetpack Compose**, dirancang khusus untuk **Topway TS10S** (`UIS7862` / Android 12, layar lanskap `1280 × 720`) pada **Suzuki Ertiga 2024**.

Aplikasi ini berjalan sebagai launcher Home Android 12 standar tanpa perlu root, *system signature*, atau modifikasi firmware.

---

## Tangkapan Layar (Diambil Langsung dari Topway TS10S)

### Mode Swiss Bento (v1.4.x)
| Dashboard Swiss Bento (Braun) | Pilihan Palet Bento | Pengaturan Jarak Perawatan |
|---|---|---|
| ![Mode Swiss Bento](docs/screenshots/dashboard-swiss-bento.png) | ![Palet Bento](docs/screenshots/settings-bento-palettes.png) | ![Offset Perawatan](docs/screenshots/settings-maintenance-offsets.png) |

### Mode Malam / Gelap (Liquid Glass Obsidian)
| Mode Enthusiast | Mode Minimalist |
|---|---|
| ![Mode Enthusiast](docs/screenshots/dashboard-enthusiast.png) | ![Mode Minimalist](docs/screenshots/dashboard-minimalist.png) |

| Laci Aplikasi | Pengaturan |
|---|---|
| ![Laci Aplikasi](docs/screenshots/app-drawer.png) | ![Pengaturan](docs/screenshots/settings.png) |

### Mode Siang / Terang (Frosted Pearl Liquid Glass)
| Enthusiast Siang | Minimalist Siang | Pengaturan Siang |
|---|---|---|
| ![Enthusiast Siang](docs/screenshots/dashboard-day-enthusiast.png) | ![Minimalist Siang](docs/screenshots/dashboard-day-minimalist.png) | ![Pengaturan Siang](docs/screenshots/settings-day.png) |

---

## Fitur Utama

### 1. Tiga Mode Dashboard Berkendara
- **Mode Enthusiast**: Speedometer busur GPS beranimasi di atas gambar transparan **Suzuki Ertiga 2024 (Putih)** `.png`, arah kompas (`N`, `NE`, `E`, dan seterusnya), **memori Trip ganda (`Trip A ⇄` / `Trip B ⇄`)** yang tetap tersimpan meski ACC dimatikan, pengingat servis berkala, **toleransi kecepatan GPS (`-15` hingga `+15 km/h`)**, tombol cepat **Kamera** dan **Navigasi**, batas peringatan kecepatan, kontrol media universal, serta **Quick Hub** berisi 6 pintasan.
- **Mode Minimalist**: Tampilan minim distraksi dengan angka kecepatan besar, gambar **Suzuki Ertiga 2024 (Putih)** `.png` transparan tanpa bayangan, ketuk untuk membuka pemutar media aktif, tombol cepat **Buka Spotify / Pemutar** saat media tidak aktif, dan daftar antrean lagu langsung dari **Spotify / MediaController**.
- **Mode Swiss Bento (RHD)**: Tata letak blok warna yang dirancang mengikuti ergonomi mobil setir kanan (**Suzuki Ertiga 2024**) dengan **5 palet pilihan** (`Classic Swiss`, `Braun`, `Night Amber`, `Suzuki Pearl`, `Pastel Nordic`) untuk mode malam maupun siang. Tersedia timer `Waktu Jalan`, kartu `Cuaca` yang berubah biru saat ada potensi hujan, `Trip A/B`, kartu perawatan `Oli` & `STNK`, **jam analog Swiss** langsung, pintasan 2×2 di sisi kanan dekat tangan pengemudi, kartu **Spotify** lengkap dengan antrean, serta tampilan navigasi **OSM Heading-Up** saat Maps/Waze aktif.
- **Bilah Status Atas**: Tanggal saja di samping lambang **Suzuki Ertiga** (tanpa jam ganda), chip ringkas **Wi-Fi / Bluetooth**, ringkasan **cuaca Open-Meteo** (ketuk untuk detail peluang hujan 3–12 jam, angin, dan kelembapan), pemantau **RAM real-time** (`RAM XX%`, ketuk untuk melihat detail memori dan membersihkan proses latar belakang secara aman), **Simpan Lokasi Parkir** (`P`), tombol **Dim** (Mode Redup Malam, pengatur kecerahan layar, dan **Mode Jam / Screensaver Malam**), indikator GPS interaktif, dan tombol ganti mode. Semua tombol di bilah atas memenuhi ukuran sentuh minimal `44dp`.

### 2. Panel Navigasi Otomatis & Peta Mini Live
- Memakai `NotificationListenerService` (`HeadunitNotificationListenerService`) untuk membaca notifikasi navigasi aktif dari **Google Maps** (`com.google.android.apps.maps`) dan **Waze** (`com.waze`).
- Saat navigasi berjalan, panel berkendara otomatis beralih ke **`ActiveNavigationPanel`** (atau **`BentoNavigationHeroCard`** di mode Swiss Bento) yang menampilkan **`LiveMiniMapBackdrop`** berbasis ubin **OpenStreetMap** tanpa API key, filter gelap khusus mode malam, cache disk `50 MB`, rotasi **Heading-Up** mengikuti arah mobil, ikon belokan, nama jalan, ETA/jarak, status GPS/offline, serta tombol **Buka Peta Penuh**.

### 3. Kontrol Media Universal & Antrean Lagu
- Terhubung ke `MediaSessionManager` dan `NotificationListenerService`.
- Menyaring notifikasi kosong bawaan Bluetooth Topway (`com.tw.bt` / `com.tw.music` `"Unknown"`), lalu menyinkronkan **Spotify**, **YouTube Music**, dan pemutar lain (judul, artis, album, sampul lagu, bar progres terinterpolasi, Putar/Jeda/Sebelumnya/Berikutnya, tombol bisukan `STREAM_MUSIC`, ketuk untuk membuka aplikasi pemutar, daftar antrean langsung, serta opsi **Auto-Resume Media** saat ACC menyala dengan fallback `KEYCODE_MEDIA_PLAY`).

### 4. Quick Dock & Ikon Aplikasi Monokrom
- Posisi dock dapat diatur di Pengaturan: **Kanan** (bawaan), **Kiri**, atau **Bawah**.
- Mendukung pintasan Topway (`Navigasi`, `Radio FM`, `Bluetooth`, `DSP / EQ`, `ZLink / CarPlay`, `Kamera 360 / AVIN`) ditambah hingga **6 aplikasi pihak ketiga** yang disematkan.
- Ikon aplikasi dimuat secara asinkron lewat `AppIconCache` (`LruCache`) dan dapat ditampilkan dengan gaya **Monokrom** (mengikuti tema) atau **Berwarna** agar tetap jelas di mode terang maupun gelap.

### 5. Integrasi Perangkat Keras Topway TS10S
- Mendeteksi otomatis paket bawaan Topway (`com.tw.radio`, `com.tw.bt`, `com.tw.eq`, `com.tw.rightview`, `com.tw.reverse`, `com.tw.auxin`, `com.tw.car`, `com.ts.MainUI`, `com.zjinnova.zlink`, `NavRadio+`).
- **Sinkronisasi Tema & Kecerahan Lampu Utama (MCU ILL)**: Membaca sinyal lampu kota/utama dari MCU Topway untuk beralih otomatis antara tema siang dan malam, disertai opsi penyesuaian kecerahan layar otomatis (`WRITE_SETTINGS`).
- **App Mapper** di Pengaturan mampu memindai sub-aktivitas `exported` dari APK gabungan seperti `com.ts.MainUI`, lalu otomatis memperbarui label tombol di Quick Hub dan Quick Dock.

### 6. Tema, Bilah Status Dinamis & Tipografi
- Mode gelap **hitam pekat `#000000`** untuk layar QLED saat berkendara malam, mode terang anti-silau berstandar kontras WCAG AA, **Otomatis (MCU)**, dan **Otomatis (Waktu / Matahari Terbit-Terbenam berbasis GPS)**.
- Latar dan ikon bilah status sistem (`isAppearanceLightStatusBars`) mengikuti tema yang sedang aktif.
- Tersedia 5 pilihan warna aksen (`Electric Cyan`, `EV Emerald`, `Sport Amber`, `Crimson Red`, `Pure White`) dengan font **Plus Jakarta Sans** bawaan berangka tabular (`tnum`).

### 7. Perawatan Ertiga 2024 Independen & Backup Pengaturan
- Empat pengingat perawatan (**Oli Mesin**, **Servis Berkala**, **Rotasi Ban**, **Filter AC**) memiliki offset jarak Trip B masing-masing, dilengkapi dialog **`Atur km`** (input jarak yang sudah ditempuh `0..999.999 km`) dan tombol **`Reset`** per item.
- Menekan **`Reset Trip B`** otomatis menyesuaikan ulang keempat offset agar hitungan sisa kilometer perawatan tidak berubah.
- Seluruh konfigurasi launcher (susunan dock, App Mapper, palet Bento, toleransi GPS, jadwal perawatan, dan preferensi OTA) dapat diekspor atau dipulihkan lewat berkas `.json`.

### 8. Pembaruan Aplikasi OTA (GitHub Releases)
- Memeriksa rilis terbaru di `panjiprasetyoputro/TS10S_Launcher` (`releases/latest`) secara otomatis maksimal 1× setiap 24 jam saat ada internet (bisa dimatikan di **Pengaturan → Sistem & Backup**), tanpa library tambahan.
- Menampilkan titik indikator halus pada tombol **Atur** (Quick Dock) dan tab **Sistem & Backup** jika ada versi baru, lengkap dengan catatan rilis, ukuran APK, bar progres unduhan, verifikasi **SHA-256**, dan pemasangan *in-place* lewat `FileProvider` sehingga data Trip A/B dan offset perawatan tetap aman.

---

## Arsitektur

```mermaid
flowchart TB
    subgraph UI["UI Jetpack Compose (Lanskap 1280x720)"]
        Dock["QuickDock (Kanan / Kiri / Bawah)"]
        Dash["DashboardScreen (Enthusiast / Minimalist / Swiss Bento / Navigasi Aktif)"]
        Drawer["AppDrawerScreen (Grid 5 Kolom, Pencarian, Favorit, Tersembunyi)"]
        Settings["SettingsScreen (Tampilan, Quick Dock, App Mapper, Ertiga & MCU, Sistem & Backup)"]
    end

    VM["HeadunitViewModel (StateFlow)"]

    subgraph Data["Repositori Data & Sistem"]
        Gps["GpsTelemetryRepository (GPS + Trip A/B Persisten)"]
        Weather["WeatherRepository (Open-Meteo + Cache)"]
        Mcu["McuIlluminationRepository (Sinyal Lampu MCU Topway)"]
        Media["MediaSessionRepository (MediaSessionManager + Antrean)"]
        Nav["NavigationStateRepository (Notifikasi Maps / Waze)"]
        Apps["InstalledAppsRepository (PackageManager + AppIconCache)"]
        Topway["TopwayAppRegistry (com.tw.* / com.ts.* / Override)"]
        Update["AppUpdateRepository (GitHub Releases OTA + SHA-256)"]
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
    VM --> Update
    VM --> Prefs
```

### Struktur Proyek
```text
├── CHANGELOG.md                                 # Riwayat rilis (v1.0.0 – v1.4.2)
├── DESIGN.md                                    # Arah desain, tipografi, warna, dan token radius
├── anti-slop/audit-001-2026-12-06.md            # Laporan audit aksesibilitas & kualitas UI
├── app/src/main/
│   ├── AndroidManifest.xml                      # Intent-filter HOME, izin, NotificationListener, FileProvider
│   ├── res/
│   │   ├── drawable/ic_suzuki_emblem.xml        # Lambang vektor "S" Suzuki
│   │   ├── drawable-nodpi/ertiga_2024_white.png # Gambar transparan Suzuki Ertiga 2024 putih
│   │   ├── font/plus_jakarta_sans_*.ttf         # Font bawaan Plus Jakarta Sans
│   │   └── xml/update_file_paths.xml            # Path cache FileProvider untuk APK OTA
│   └── java/com/panji/headunitlauncher/
│       ├── MainActivity.kt                      # Layar penuh, sinkronisasi bilah status, kerangka navigasi
│       ├── HeadunitLauncherApp.kt               # Wadah dependensi level aplikasi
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
    └── data/                                    # Unit test GPS, Media, Navigasi, Topway, Cuaca, & OTA
```

---

## Teknologi & Kebutuhan Sistem

- **Bahasa**: Kotlin `2.0.21`
- **Antarmuka**: Jetpack Compose (`BOM 2024.10.01`), Material 3, Material Icons Extended
- **Penyimpanan**: Jetpack DataStore Preferences `1.1.1`
- **SDK**: `minSdk = 28` (Android 9), `targetSdk = 34`, `compileSdk = 34`
- **Build Tools**: Android Gradle Plugin `8.7.3`, Gradle `8.10.2`, JDK `17` atau `21`

---

## Build, Pengujian & Instalasi

### 1. Jalankan Unit Test
```bash
./gradlew testDebugUnitTest
```

### 2. Build APK Release
APK rilis siap pasang tersedia di [`releases/Topway_Mini_Launcher-v1.4.2.apk`](releases/Topway_Mini_Launcher-v1.4.2.apk) atau melalui halaman [GitHub Releases](https://github.com/panjiprasetyoputro/TS10S_Launcher/releases/tag/v1.4.2).

```bash
./gradlew assembleRelease
# Hasil build: app/build/outputs/apk/release/app-release.apk
```

### 3. Pasang ke Topway TS10S lewat ADB
Untuk ADB nirkabel, opsi `--no-streaming` disarankan agar proses transfer lebih stabil:
```bash
adb install --no-streaming -r -g releases/Topway_Mini_Launcher-v1.4.2.apk
```

> **Catatan OTA**: Setelah `v1.4.2` terpasang, pembaruan berikutnya (`v1.4.3+`) dapat langsung dicek, diunduh, dan dipasang dari **Pengaturan → Sistem & Backup → Pembaruan Aplikasi (OTA)** tanpa menghapus data Trip A/B maupun jadwal perawatan.

### 4. Pengaturan Awal di Head Unit
1. **Izin Lokasi**: Berikan izin lokasi presisi agar speedometer GPS dan kompas bekerja.
2. **Akses Notifikasi**: Buka **Pengaturan → Sistem & Backup → Aktifkan Notifikasi**, atau jalankan lewat ADB:
   ```bash
   adb shell cmd notification allow_listener com.panji.headunitlauncher/com.panji.headunitlauncher.media.HeadunitNotificationListenerService
   ```
3. **Launcher Home Bawaan**: Tekan **Set Default Home** di Pengaturan, atau jalankan lewat ADB:
   ```bash
   adb shell cmd package set-home-activity com.panji.headunitlauncher/.MainActivity
   ```

---

## Dokumentasi Terkait
- [CHANGELOG.md](CHANGELOG.md) — Riwayat versi dan catatan fitur.
- [DESIGN.md](DESIGN.md) — Identitas visual, keputusan kontras warna, tipografi, dan token sudut lengkung.
- [anti-slop/audit-001-2026-12-06.md](anti-slop/audit-001-2026-12-06.md) — Temuan audit antarmuka dan aksesibilitas beserta perbaikannya.

---

## Kontributor
- **Panji Prasetyo Putro** ([@panjiprasetyoputro](https://github.com/panjiprasetyoputro)) — Pemilik Proyek, Arah Produk, dan Pengujian Perangkat (Topway TS10S / Suzuki Ertiga 2024)
- **Antigravity (Google DeepMind)** — Asisten Rekayasa AI (Arsitektur, UI Jetpack Compose, Integrasi MCU/Media/Cuaca/Peta Mini/OTA, dan Audit UI)
