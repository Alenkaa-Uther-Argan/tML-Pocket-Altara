# Baseline & Device Test Report — Infinix Hot 50 (`Infinix X6882`)

* **Tanggal uji:** 31 Desember 2026
* **Perangkat:** Infinix Hot 50 4G (`Infinix X6882`, serial `133157049G009474`)
* **OS / ABI:** Android 14 (API 34, XOS 14.5), `arm64-v8a`
* **SoC / GPU:** MediaTek `MT6789` (Helio G100) / **ARM Mali-G57 MC2** (`OpenGL ES 3.2 v1.r32p1`, Vulkan 1.1 Level 1, full hardware ASTC LDR/HDR)
* **Layar:** `1080×2460` (`density 480`, override `377`), refresh rate **120 Hz** (alternatif 60 / 90 Hz)
* **Memori Sistem:** `MemTotal = 5,809,348 KB` (**5,673 MiB / 5,54 GiB**), `SwapTotal = 4,357,004 KB` (**4,15 GiB** ZRAM + virtual RAM), `MemAvailable` saat idle **~860–1,019 MiB**
* **Baterai & Suhu Uji:** 63% (USB charging), **41,0–42,0 °C**
* **Storage Kosong:** 102 GB (`/data`)
* **Aset Game Terdeteksi:** `com.and.games505.TerrariaPaid` (Terraria PE legal terpasang)

---

## 1. Verifikasi Instalasi Berdampingan
Kedua APK debug `arm64-v8a` terinstal bersih berdampingan pada `--user 0` tanpa konflik paket maupun crash saat dibuka (`0` `AndroidRuntime:E`, `0` `libc:F`, `0` `ApplicationExitInfo` crash):
* `app.com.tmlpocket` — Baseline Upstream (`34,7 MB`)
* `io.github.alenkaa.tmlpocketaltara` — tML Pocket Altara (`38,1 MB`, commit `9f76fa33`)

---

## 2. Benchmark Launcher Cold-Start & Memori (3× Run Post-Init, Median)

*(Catatan: pengukuran ini adalah fase **Launcher UI idle** sebelum setup runtime `.NET` & tModLoader in-game. Kedua APK adalah build **Debug** — R8 nonaktif.)*

### Upstream Baseline (`app.com.tmlpocket`)
| Run | Cold Start | Total PSS | Java Heap | Native Heap | Graphics | Code | Sys MemAvail | Suhu |
| :---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 1 | 3.236 ms | 282,5 MB | 30,5 MB | 29,2 MB | 122,8 MB | 73,4 MB | 899 MB | 41,0 °C |
| 2 | 2.530 ms | 271,4 MB | 18,5 MB | 27,8 MB | 123,4 MB | 74,5 MB | 891 MB | 41,0 °C |
| 3 | 2.383 ms | 277,2 MB | 16,3 MB | 26,5 MB | 134,2 MB | 72,1 MB | 939 MB | 42,0 °C |
| **Median** | **2.530 ms** | **277,2 MB** | **18,5 MB** | **27,8 MB** | **123,4 MB** | **73,4 MB** | **899 MB** | **41,0 °C** |

### tML Pocket Altara (`io.github.alenkaa.tmlpocketaltara`)
| Run | Cold Start | Total PSS | Java Heap | Native Heap | Graphics | Code | Sys MemAvail | Suhu |
| :---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 1 | 2.348 ms | 278,2 MB | 21,9 MB | 29,6 MB | 125,5 MB | 72,7 MB | 860 MB | 42,0 °C |
| 2 | 2.610 ms | 282,7 MB | 30,5 MB | 29,2 MB | 122,8 MB | 72,2 MB | 960 MB | 42,0 °C |
| 3 | 2.561 ms | 281,8 MB | 30,5 MB | 29,1 MB | 122,8 MB | 71,6 MB | 903 MB | 42,0 °C |
| **Median** | **2.561 ms** | **281,8 MB** | **30,5 MB** | **29,1 MB** | **122,8 MB** | **72,2 MB** | **903 MB** | **42,0 °C** |

* **Verifikasi Cache GPU:** `launcher-device-cache.xml` berhasil mendeteksi & menyimpan `gpu_renderer = Mali-G57 MC2`.
* **First-launch (ekstraksi awal):** ~5,96–6,11 detik; turun menjadi median **~2,53–2,56 detik** setelah inisialisasi awal.

---

## 2b. Perbandingan Build Debug vs Release — tML Pocket Altara (3× Run, Median)

Diukur pada **1 Januari 2027** pada Infinix Hot 50 yang sama (baterai 79%, suhu 38,0–39,0 °C, R8 + Rust LTO + C++ ThinLTO + strip aktif):

| Run (Release `14,79 MB`) | Cold Start | Total PSS | Java Heap | Native Heap | Graphics | Code | Sys MemAvail | Suhu |
| :---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 1 | 765 ms | 208,6 MB | 22,4 MB | 29,5 MB | 134,7 MB | 11,7 MB | 1.012 MB | 38,0 °C |
| 2 | 838 ms | 207,2 MB | 20,6 MB | 28,4 MB | 136,4 MB | 12,0 MB | 1.095 MB | 39,0 °C |
| 3 | 798 ms | 214,7 MB | 25,9 MB | 32,8 MB | 134,5 MB | 10,8 MB | 1.155 MB | 39,0 °C |
| **Median Release** | **798 ms** | **208,6 MB** | **22,4 MB** | **29,5 MB** | **134,7 MB** | **11,7 MB** | **1.095 MB** | **39,0 °C** |

| Metrik (Median) | Altara Debug | **Altara Release** | Perubahan |
| :--- | ---: | ---: | ---: |
| **Ukuran APK** | 38,10 MB | **14,79 MB** | **−61,2%** |
| **Cold Start** | 2.561 ms | **798 ms** | **−68,8% (3,2× lebih cepat)** |
| **Code PSS** | 72,2 MB | **11,7 MB** | **−83,8%** |
| **Foreground Total PSS** | 281,8 MB | **208,6 MB** | **−26,0% (−73,2 MB)** |
| **Background Total PSS** *(setelah `surfaceDestroyed`)* | 174,8 MB | **89,3 MB** | **−48,9% (−85,5 MB)** |
| **Error R8 / JNI / Crash** | 0 | **0** | Bersih |

* **Temuan `surfaceDestroyed`:** Saat launcher berpindah ke background (seperti ketika proses `:game` mengambil alih layar), `RustLauncherView` melepas ~109 MB buffer `Graphics` (134,7 MB → 25,9 MB), sehingga proses UI Release hanya menyisakan **89,3 MB PSS** di background.

---

## 3. Temuan Analisis Kritis (Actionable Findings)

1. **RAM Bebas Sistem XOS Sangat Ketat (~900 MB `MemAvailable`) + Launcher Memakan ~275 MB PSS:**
   * Komponen terbesar di menu launcher adalah **`Graphics: ~123 MB`** (rendering UI + `libtml_ui.so` pada layar 1080×2460) dan **`Code: ~72 MB`** (karena build Debug tanpa R8/AOT).
   * Saat bermain, perlu dipastikan permukaan OpenGL UI launcher dilepas / di-trim ketika proses `:game` berjalan, dan pengujian berikutnya wajib menggunakan **build Release** agar ukuran `Code` dan waktu startup lebih realistis.
2. **Ketidaksesuaian `gameFrameRateCap = 45` dengan Layar 120 Hz Infinix Hot 50:**
   * Layar HP ini berjalan pada **120 Hz** (alternatif 60 / 90 Hz). Di `GameRuntime.kt:190`, `45 FPS` bukan pembagi 120 Hz sehingga **Swappy otomatis di-bypass**.
   * **Perbaikan untuk `AltaraDeviceProfile`:** Pilih cap FPS berdasarkan pembagi refresh rate layar (mis. **60 FPS** atau **40 FPS** pada 120 Hz, **45 FPS** hanya pada 90 Hz, **30/60 FPS** pada 60 Hz).
3. **SoC `MT6789` Belum Tercatat Eksplisit di Regex SoC Low-Tier:**
   * Perangkat melaporkan `ro.soc.model = MT6789`. Saat ini klasifikasi `low` bergantung pada EGL probe `Mali-G57 MC2`. Menambahkan `mt6789` ke `AltaraDeviceProfile` menjamin klasifikasi `LOW` deterministik bahkan sebelum cache GPU terbentuk.
4. **Tahap Uji In-Game (`:game`) Berikutnya:**
   * `com.and.games505.TerrariaPaid` sudah terpasang di HP. Begitu kamu mengunduh runtime `.NET 10` & `tModLoader` lewat tombol **Set up game** di kedua aplikasi, kita bisa menjalankan benchmark **in-game `:game`** (Modpack A: Vanilla tML, B: Magic Storage, C: Calamity) untuk mengukur perbedaan nyata `AltaraDeviceProfile` (GC balanced + `shaderLowPrecision` FP16 + `dynamicResolutionScale`) terhadap baseline.
