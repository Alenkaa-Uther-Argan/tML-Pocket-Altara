# Dokumentasi tML Pocket Altara

Selamat datang di pusat dokumentasi **tML Pocket Altara** (`io.github.alenkaa.tmlpocketaltara`) — fork ringan berbasis [FireworkSky/tML-Pocket-Launcher](https://github.com/FireworkSky/tML-Pocket-Launcher) (GPL-3.0) yang dioptimalkan untuk HP Android **RAM 4–6 GB** dan GPU kelas menengah-bawah (**ARM Mali-G57 / MediaTek MT6789**).

---

## Panduan Pengguna (Bahasa Indonesia)

| Dokumen | Isi |
| :--- | :--- |
| **[Panduan Instalasi & Penggunaan](guide-id.md)** | Syarat HP, instal APK, setup Terraria legal (PE/GOG/Steam), pasang tModLoader & mod |
| **[Fitur Altara & Safe Mode](altara-features.md)** | Cara kerja `AltaraDeviceProfile`, deteksi `MT6789`/Mali-G57, Swappy FPS, & Safe Mode auto-rollback |
| **[Panduan Optimasi HP 4–6 GB & Mod Berat](mod-optimization-id.md)** | Rekomendasi setting untuk Mali-G57, XOS/MIUI, Calamity, & Magic Storage |
| **[FAQ & Pemecahan Masalah](faq-id.md)** | Solusi crash OOM, Play Protect, peringatan heap, upgrade APK, & cara lapor bug |

---

## Benchmark, Audit, & Build

| Dokumen | Isi |
| :--- | :--- |
| **[Benchmark Before vs After](benchmark_before_after.md)** | Perbandingan nyata in-world *Paintbrush of Frost* di Infinix Hot 50 (`+59,4%` 1% Low FPS, `−37,1%` lonjakan frametime) |
| **[Baseline & Debug vs Release](baseline_metrics.md)** | Pengukuran 3× run median: APK `14,8 MB`, cold start `798 ms`, background PSS `89,3 MB` |
| **[Audit Kode Upstream](upstream_audit.md)** | Pemetaan arsitektur upstream (`CoreCLR`, ASTC Rust, `vorbis_shim`, `EngineEffectsConfig`, CMake) |
| **[Lingkungan Build Lokal](environment.md)** | Daftar versi JDK, Rust, Android SDK 37, NDK 30, & referensi kompilasi tML |
| **[Skrip Benchmark ADB](../scripts/measure.ps1)** | Skrip PowerShell untuk mengukur PSS UI/`:game`, `gfxinfo`, suhu, & `ApplicationExitInfo` |

---

## Dokumentasi Referensi Upstream

| Dokumen | Isi |
| :--- | :--- |
| [Getting Started (EN)](getting-started.md) | Panduan setup & backup upstream |
| [Terraria PE Support](terraria-pe.md) | Detail konversi aset Terraria Mobile (PE) |
| [Android Launcher Status](android-launcher.md) | Fitur terimplementasi & batasan Android |
| [Architecture](architecture.md) | Lapisan kode, proses terpisah, bridge JNI/SDL3 |
| [Development](development.md) | Instruksi build Windows & Linux lengkap |
| [Troubleshooting (EN)](troubleshooting.md) | Pemecahan masalah umum upstream |
| [Security Policy](../SECURITY.md) | Pelaporan celah keamanan & sanitasi log |
| [License (GPL-3.0)](../LICENSE) · [Third-Party Notices](../THIRD_PARTY_NOTICES.md) | Lisensi open-source & atribusi pustaka pihak ketiga |
