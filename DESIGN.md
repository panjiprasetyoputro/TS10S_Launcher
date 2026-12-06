# DESIGN.md — TS10S Auto Launcher (Suzuki Ertiga 2024)

## Direction & Identity
- **Vehicle & Hardware Context:** Suzuki Ertiga 2024 (Putih) dengan Head Unit Topway TS10S (`1280 × 720`, QLED `160 dpi`, Android 12).
- **Visual Direction:** Terinspirasi tata letak kokpit otomotif modern DUDU Auto UI (mode ganda *Enthusiast* & *Minimalist*, *Quick Dock* persisten di sisi kanan) dengan identitas OEM Suzuki Ertiga.

## Liveliness Dials
- **ENERGY: 2 (Balanced)** — Kontras tajam hitam pekat `#000000` untuk berkendara malam, dipadukan satu warna aksen pilihan pengemudi tanpa dekorasi berlebih.
- **RHYTHM: 2 (Consistent with purposeful variation)** — Panel speedometer/kokpit utama lebih besar (`52%`) dibanding kartu media & *Topway Quick Hub* (`48%`) untuk mencerminkan hierarki informasi saat mengemudi.
- **MOTION: 1 (Calm)** — Hanya animasi fungsional pada jarum/busur speedometer (`animateFloatAsState`) dan transisi mode; tanpa animasi loop terus-menerus yang mengganggu konsentrasi pengemudi.

## Color & Contrast Decisions (R-25, R-29, R-34)
- **Dark Mode (Default Kokpit Malam):** Latar `#000000`, dock `#050507`, kartu `#0B0C10` — meminimalkan silau pada layar QLED saat berkendara malam.
- **Light Mode:** Latar `#E0E6EE`, dock `#D7DADB`, kartu `#F4F7FB` — seluruh warna aksen otomatis digelapkan di Light Mode agar teks & ikon selalu memenuhi standar kontras WCAG AA `>= 4.5:1`.
- **Single Accent System:** Pengguna memilih 1 aksen (`Electric Cyan`, `EV Emerald`, `Sport Amber`, `Crimson Red`, atau `Pure White`) yang dipakai konsisten pada busur speedometer, tombol aksi utama, dan indikator aktif.

## Typography & Radii (R-06, R-11)
- **Plus Jakarta Sans** (`Regular`, `Medium`, `SemiBold`, `Bold`) dengan angka tabular (`tnum`) pada speedometer dan jam agar angka tidak bergeser saat berubah.
- **Radius Scale (`HeadunitRadii`):** `small = 12.dp` (chip/badge), `medium = 18.dp` (tombol/tile/dock), `large = 24.dp` (kartu utama dashboard).
