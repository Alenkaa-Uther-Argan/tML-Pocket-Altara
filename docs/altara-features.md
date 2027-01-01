# tML Pocket Altara — Fitur, Arsitektur Fork, & Panduan Benchmark

**tML Pocket Altara** (`io.github.alenkaa.tmlpocketaltara`) adalah fork komunitas berlisensi **GNU GPL-3.0-only** dari [FireworkSky/tML-Pocket-Launcher](https://github.com/FireworkSky/tML-Pocket-Launcher) yang berfokus pada stabilitas dan kelancaran di perangkat Android **RAM 4–6 GB** dan **GPU kelas menengah-bawah (seperti ARM Mali-G57 MC2 / MediaTek MT6789)**.

---

## 1. Filosofi & Struktur Fork
* **Pertahankan fondasi native upstream:** seluruh stack berat upstream (`SDL3`, `FNA3D`, `FAudio`, `.NET CoreCLR` ARM64, ASTC 6x6 NEON Rust, streaming `libvorbisfile`, konverter Terraria PE, dan `tML-Pocket-Patches`) tetap dipakai utuh.
* **Isolasi kode di `lite/`:** seluruh kode khusus Altara diletakkan di `android/app/src/main/java/app/com/tmlpocket/lite/` dengan hook seminimal mungkin ke kode upstream agar mudah di-rebase saat upstream merilis pembaruan.
* **Strategi branch:**
  * `upstream-main` — cermin murni `FireworkSky/tML-Pocket-Launcher` (tidak pernah diedit).
  * `lightweight` — branch kerja utama tML Pocket Altara.
* **Identitas terpisah:** `applicationId = io.github.alenkaa.tmlpocketaltara` dan nama aplikasi **tML Pocket Altara**, sehingga bisa dipasang berdampingan dengan launcher upstream (`app.com.tmlpocket`) tanpa konflik.

---

## 2. Fitur Khusus Altara

### A. `AltaraDeviceProfile` — Default Cerdas untuk RAM 4–6 GB & GPU Mali-G57
Lokasi: `android/app/src/main/java/app/com/tmlpocket/lite/AltaraDeviceProfile.kt`

#### Klasifikasi Perangkat (`classify`)
| Tier | Kriteria |
| :--- | :--- |
| **`LOW`** | Tier upstream `"low"`, **atau** SoC/GPU cocok `mt6789` / `helio g99` / `helio g100` / `mali-g57`, **atau** `totalRamMiB <= 4608` (≤ 4,5 GiB — mencakup HP 4 GB yang melaporkan ~3,5–3,85 GiB) |
| **`MID`** | `4609..6656 MiB` (≤ 6,5 GiB — mencakup HP 6 GB dengan GPU kelas menengah/atas) |
| **`HIGH`** | `> 6656 MiB` (HP 8 GB+ dengan GPU menengah/atas) |

#### Default yang Diterapkan Saat Launch (Tanpa Menimpa Pilihan Manual User)
* **`LOW`:**
  * `managedMemoryMode = "balanced"` (`DOTNET_GCConserveMemory=5`) — **hanya jika user belum pernah memilih mode memori secara eksplisit**. Jika user secara eksplisit memilih *Follow profile* (`"default"`), Altara menghormati pilihan tersebut.
  * `shaderLowPrecision = true` — mengaktifkan shader `mediump` (FP16), yang pada GPU ARM Valhall (Mali-G57) memiliki throughput 2× FP32.
  * `dynamicResolutionScale = true` — mengaktifkan penskalaan resolusi dunia dinamis saat beban GPU naik.
  * `gameFrameRateCap` ramah Swappy — hanya jika cap saat ini belum diset (`0` / Unlimited): memilih **45 FPS** bila layar mendukung `90 Hz` dan `highRefreshRate` aktif, atau **60 FPS** pada layar `60/120 Hz` agar Swappy tidak mengalami *auto-bypass*.
* **`MID`:** hanya `managedMemoryMode = "balanced"` (bila belum dipilih eksplisit oleh user).
* **`HIGH`:** **nol override** — berperilaku 100% identik dengan upstream.

### B. `AltaraSafeMode` — Auto-Rollback ke Upstream Default
Lokasi: `android/app/src/main/java/app/com/tmlpocket/lite/AltaraSafeMode.kt`

* Menyimpan state di `filesDir/altara/safe-mode.json` (aman dibaca lintas proses utama dan `:game` tanpa masalah `SharedPreferences` multi-proses).
* Jika terjadi **2× crash awal beruntun** (sebelum frame pertama tampil atau dalam **60 detik pertama** setelah launch) ketika override Altara aktif, **Safe Mode otomatis aktif** sehingga launch berikutnya berjalan dengan **Upstream Default** (0 override) dan informasi rollback tampil di laporan crash.
* Keluar normal (`normalExit` / `userExit`) atau crash setelah > 60 detik mereset penghitung crash beruntun ke `0`.

### C. Kejelasan Peringatan `.NET Heap Limit` pada Mode Auto
Lokasi: `android/app/src/main/java/app/com/tmlpocket/feature/launcher/ui/RustSettingsPacker.kt`

* Pada HP RAM 6 GB dengan RAM kosong sementara ketat (mis. ~1–1,8 GB karena aplikasi background di-cache OS), `autoManagedHeapLimitMiB` (`3328 MB`) tetap dipertahankan agar mod besar tidak mudah terkena `OutOfMemoryException`, tetapi pesan di menu **Settings → Performance** kini dibedakan:
  * **Mode Auto (`savedHeapMiB == 0`):** menampilkan catatan informatif bahwa batas Auto mengandalkan Android melepas cache background (tidak lagi menampilkan peringatan kontradiktif *"exceeds currently available memory"* saat badge bertuliskan *"Already optimal"*).
  * **Mode Manual (`savedHeapMiB > 0`):** tetap menampilkan peringatan penuh bila pilihan manual melebihi RAM kosong atau 65% total RAM.

---

## 3. Verifikasi & Benchmark (Infinix Hot 50 — `Infinix X6882`)

Detail lengkap tersedia di:
* [docs/upstream_audit.md](upstream_audit.md) — audit kode upstream sebelum modifikasi.
* [docs/environment.md](environment.md) — rincian toolchain build lokal.
* [docs/baseline_metrics.md](baseline_metrics.md) — hasil 3× run median Debug vs Release (APK **38,1 MB → 14,79 MB**, Cold Start **2.561 ms → 798 ms**, Background PSS **174,8 MB → 89,3 MB**).
* [docs/benchmark_before_after.md](benchmark_before_after.md) — hasil in-world *Paintbrush of Frost* (`6400×1800`): **1% Low FPS +59,4%** (`34,0 → 54,2 FPS`) dan penurunan lonjakan frametime **−37,1%** (`29,4 → 18,5 ms`).

### Cara Menjalankan Benchmark ADB Sendiri
Sambungkan HP Android (`USB debugging` aktif), jalankan game, lalu jalankan dari PowerShell di root repository:

```powershell
.\scripts\measure.ps1 -Package io.github.alenkaa.tmlpocketaltara -DurationSeconds 60 -IntervalSeconds 5 -Label my-test
```

Skrip akan merekam PSS proses UI & `:game` (Java/Native/Graphics/Code), `MemAvailable`, `SwapFree`, suhu baterai, `gfxinfo`, `ApplicationExitInfo`, serta log `tMLAltaraProfile` dan `CoreCLR GC` ke `build/benchmarks/`.

---

## 4. Menjalankan Unit Test Altara

```powershell
# Contoh menjalankan unit test Altara & runtime dari folder android/
.\gradlew.bat :app:testDebugUnitTest --tests "app.com.tmlpocket.lite.*" --tests "app.com.tmlpocket.core.config.EngineEffectsConfigTest" --tests "app.com.tmlpocket.core.runtime.GameRuntimeHeapLimitTest"
```

---

## 5. Lisensi & Atribusi
Seluruh perubahan pada fork ini dirilis di bawah **GNU GPL-3.0-only** sesuai [LICENSE](../LICENSE) dan [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md). **tML Pocket Altara** tidak berafiliasi dengan Re-Logic, tim tModLoader, maupun pengelola upstream `FireworkSky/tML-Pocket-Launcher`.
