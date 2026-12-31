# Audit Kode Upstream: FireworkSky/tML-Pocket-Launcher

* **Commit yang diaudit:** `40ed3e37` (`Merge pull request #243 from Khuraie/pr/mod-ui-compatibility`)
* **Tanggal audit:** 31 Desember 2026
* **Tujuan:** Menjawab 6 pertanyaan Task 2 untuk **Gerbang Re-plan** tML Pocket Altara.

---

## Ringkasan Temuan Utama

**Hampir seluruh optimasi yang direncanakan pada v1/v2 sudah diimplementasikan secara matang di upstream.** Upstream bukan launcher sederhana berbasis Java/Kotlin saja, melainkan sudah menggunakan:
* Isolasi multi-proses (`:game`, `:server`, `:deck`, `:studioanalysis`, `:modbuild`)
* Tuning `.NET CoreCLR` GC yang lengkap dan benar dalam format hex
* Kompresi tekstur ASTC 6x6 berbasis **Rust + ARM NEON `astc-encoder`** yang otomatis aktif di perangkat `<= 6 GiB` / tier `low`
* Native streaming audio `libvorbisfile` + `LazyMusic`
* Deteksi hardware yang **sudah secara eksplisit mengenali GPU Mali-G57** (Infinix Hot 50) sebagai tier `low`
* Build release `arm64-v8a` only, R8 (`minifyEnabled` + `shrinkResources`), dan CMake `-O3`/`-Os`/`-Oz` + ThinLTO + `--gc-sections` + `--icf=safe`

---

## Jawaban 6 Pertanyaan Audit

### 1. Model Proses
* **Status:** **Sudah terpisah.**
* **Bukti:** `android/app/src/main/AndroidManifest.xml`:
  * `GameActivity` (`L121`), `ModLoadingService` (`L65`), `ControlPropertiesActivity` (`L111`) berjalan di `android:process=":game"`.
  * `DedicatedServerService` (`:server`), `DeckActivity`/`DeckOnlineService` (`:deck`), `StudioAnalysisService` (`:studioanalysis`), `ModBuildService` (`:modbuild`) juga terpisah.

### 2. GC `.NET CoreCLR`
* **Status:** **Sudah sangat lengkap (format hex sudah benar).**
* **Bukti:** `android/app/src/main/java/app/com/tmlpocket/core/runtime/GameRuntime.kt`:
  * `L211–240`: Menyetel `DOTNET_GCConserveMemory` (`0`/`3`/`5`/`7`), `DOTNET_Thread_DefaultStackSize` (`2 MiB` dalam hex), `DOTNET_GCDynamicAdaptationMode=0`, `DOTNET_gcServer=0`, `DOTNET_gcConcurrent=1`, `DOTNET_TieredCompilation=1`, `DOTNET_TC_QuickJitForLoops=0`, `DOTNET_TieredPGO=1`.
  * `L444–573`: `autoManagedHeapLimitMiB()` sudah memperhitungkan reporting RAM 4 GB (~3,5–3,85 GiB) dan 6 GB (~5,4–5,85 GiB), menyetel `DOTNET_GCHeapHardLimit` (hex), `DOTNET_GCHighMemPercent` (`0x5a`/`0x5f`/`0x62`/`0x63`), dan `DOTNET_GCgen0size` (`0x200000`–`0x2000000`) serta mencatat nilai efektifnya ke Logcat (`L572`).
  * `android/native/src/dotnet/dotnet_launcher.cpp` (`L47–96`): Memuat `libcoreclr.so` secara langsung untuk runtime pack Android `.NET 10`/`.NET 11` (fallback ke `hostfxr`).
* **Celah kecil yang tersisa:** Default `managedMemoryMode` adalah `"default"` (`DOTNET_GCConserveMemory=0`, `GameRuntime.kt:211–216`), belum otomatis `"balanced"` (`5`) di perangkat 4–6 GB.

### 3. ASTC Texture Compression
* **Status:** **Sudah ada (6x6 + NEON + Rust + auto-enable di `<= 6 GiB`).**
* **Bukti:**
  * `android/native/perf-rs/crates/astc/src/lib.rs`: `BLOCK_DIM = 6` (`L25`), `CACHE_BUDGET = 384 MiB` (`L27`), `SPOOL_BUDGET = 384 MiB` (`L28`), magic header `TA62` (`L31`), menggunakan `arm-astc-encoder` NEON (`android/native/cmake/Fna3dOptions.cmake:127–133`).
  * `GameRuntime.kt:425–441`: `resolveTextureMemorySaving()` otomatis mengaktifkan ASTC saat `recommendedTier == "low"` atau `totalRamMiB in 1L..6144L` (Infinix Hot 50 otomatis aktif).

### 4. Audio Musik
* **Status:** **Sudah streaming.**
* **Bukti:**
  * `android/native/src/vorbis_shim.c`: Shim native `libvorbisfile` (`tml_vf_open`, `tml_vf_read_pcm16`, `tml_vf_pcm_seek`) untuk `OGGAudioTrack`.
  * `EngineEffectsConfig.kt:197`: Preset tier `low` mengaktifkan `LazyMusic = true`.
* **Keputusan Task 8:** **Dibatalkan (Skipped)** — sudah ditangani upstream.

### 5. Pengaturan Grafis/Performa & Deteksi Infinix Hot 50
* **Status:** **Sudah sangat lengkap, termasuk deteksi Mali-G57.**
* **Bukti:**
  * `EngineEffectsConfig.kt:151`: Regex `mali[- ]*(g31|g52|g57|...)` langsung mengklasifikasikan **Infinix Hot 50 (Mali-G57 MC2)** ke tier **`"low"`**.
  * `EngineEffectsConfig.kt:178–215`: Tier `"low"` otomatis mengaktifkan `OffscreenDustCulling`, `OffscreenGoreCulling`, `MaxActiveDustBudget = 600`, `LightingUpdateBudget = 2`, `RenderTargetCadence = 3`, `TileBatching`, `SimdLightBlur`, `OffscreenVisualDrawCulling`, `LowEndCullMargins`, `ThermalAutoStepDown`, `CompactMemory`, `PoolAssetBuffers`, `LazyMusic`, `TrimHookMemory`, `LazyTextures`, `TileStreaming`, dan `WeakPcMode`.
  * `GameRuntime.kt:255–290`: Sudah mendukung `renderResolutionPercent`, `decoupledWorldScale`, `dynamicResolutionScale`, `uiResolutionPercent`, `worldUpscaleFilter` (`cas`/`crisp`/`smooth`), Swappy auto-bypass, ADPF, dan `FNA3D_OPENGL_FORCE_ES3=1` sebagai default.
* **Celah kecil yang tersisa:** Untuk perangkat tier `low` (seperti Mali-G57 MC2), `renderResolutionPercent` default-nya masih `100%` (`L255`) dan `dynamicResolutionScale` default-nya `false` (`L266`).

### 6. Build, ABI, R8, & Toolchain Upstream
* **Status:** **Sudah optimal, tapi butuh toolchain tambahan dibanding cek awal.**
* **Bukti:**
  * `android/app/build.gradle.kts`:
    * `compileSdk = 37`, `ndkVersion = "30.0.14904198 rc1"` (`L135–137`).
    * Default ABI split hanya `arm64-v8a` (`L230–236`); `isMinifyEnabled = true`, `isShrinkResources = true` di release (`L258–264`).
    * `proguard-rules.pro` sudah menjaga SDL, CoreCLR crypto, dan seluruh bridge JNI.
  * `android/native/CMakeLists.txt`:
    * **Membutuhkan Rust (`cargo` + `rustc` target `aarch64-linux-android`)** untuk `android/native/perf-rs` (`tml-perf-core`, `tml-astc-rs`) dan `launcher-ui` (`L4–39`).
    * Sudah menerapkan `-O3` + `-flto=thin` + `-ffunction-sections` + `-fdata-sections` + `-Wl,--gc-sections` + `-Wl,--icf=safe` + `-fno-exceptions -fno-rtti` (`L290–332`).
  * `.gitmodules`: Membutuhkan 4 submodule (`external/SDL`, `external/FNA3D`, `external/FAudio`, `external/tML-Pocket-Patches`).

---

## Status Ulang Task 4–9 (Masukan untuk Gerbang Re-plan)

| Task di Plan v2 | Status Hasil Audit |
| :--- | :--- |
| **Task 4 (Profil RAM & Mode Aman)** | **Sebagian sudah ada** — tier `low` & deteksi Mali-G57 sudah ada; yang belum ada: auto-tune default `renderResolutionPercent`/`dynamicResolutionScale`/`managedMemoryMode` untuk GPU `low`, serta **mode aman (auto-rollback crash)**. |
| **Task 5 (Tuning GC `.NET`)** | **Sudah ada** — hanya perlu diuji apakah mengubah default `managedMemoryMode` dari `"default"` ke `"balanced"` membantu di Infinix Hot 50. |
| **Task 6 (ASTC 6x6)** | **Sudah ada** — `BLOCK_DIM = 6` sudah aktif otomatis di `<= 6 GiB`. Hanya relevan jika benchmark menunjukkan `CACHE_BUDGET` 384 MiB perlu diturunkan. |
| **Task 7 (Render Budget)** | **Sebagian sudah ada** — semua kontrol sudah ada di upstream, tinggal menyetel default yang lebih ramah Mali-G57 (`renderResolutionPercent` 75–85% / `dynamicResolutionScale = true`) jika benchmark mendukung. |
| **Task 8 (Streaming Musik)** | **Sudah ada (Batalkan)** — `vorbis_shim.c` + `LazyMusic` sudah aktif. |
| **Task 9 (Rampingkan APK)** | **Sudah ada (Batalkan / Opsional kecil)** — `arm64-v8a`, R8, LTO, dan strip sudah aktif. Pemangkasan lebih lanjut hanya lewat membuang fitur opsional (mis. Studio / Deck) yang dampaknya kecil terhadap RAM in-game. |
