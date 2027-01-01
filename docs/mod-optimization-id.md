# Panduan Optimasi HP RAM 4–6 GB & Mod Berat

Panduan praktis menyetel **tML Pocket Altara** agar stabil (anti-stutter & anti-OOM) pada perangkat **RAM 4–6 GB** dan GPU kelas menengah-bawah seperti **ARM Mali-G57 MC2 (Helio G99/G100)**, Mali-G52, atau Adreno 610–618.

---

## 1. Pengaturan Otomatis Altara (Sudah Aktif Secara Default)
Pada HP RAM ≤ 4,5 GiB atau GPU/SoC `Mali-G57` / `MT6789` / Helio G99–G100, **tML Pocket Altara** otomatis menyetel konfigurasi berikut saat launch (tanpa menimpa pilihan manualmu):

| Setting | Nilai Default Altara | Dampak di HP Mali-G57 / 6 GB |
| :--- | :--- | :--- |
| **Low-Precision Shaders (FP16)** | **ON** | Memanfaatkan throughput FP16 2× lipat pada GPU ARM Valhall → **1% Low FPS naik +59%** |
| **Dynamic Resolution Scaling** | **ON** | Menurunkan resolusi dunia sementara saat adegan berat agar FPS tidak anjlok |
| **Managed Memory Mode (GC)** | **Balanced** (`conserve=5`) | Menekan fragmentasi heap `.NET` tanpa memicu badai Gen0 GC |
| **Save Texture Memory (ASTC 6x6)** | **ON** *(auto ≤ 6 GiB)* | Mengompres tekstur sprite langsung di GPU → hemat ratusan MB RAM |
| **GLES Offscreen Target Discard** | **ON** | Mengurangi beban bandwidth tile-based rendering (TBDR) pada GPU Mali |
| **Frame Rate Cap** | **45 FPS** (layar 90 Hz) / **60 FPS** (60/120 Hz) | Selalu cocok dengan pembagi *SwappyGL* agar frametime halus |

---

## 2. Setting Tambahan untuk Mod Berat (Calamity, Infernum, Fargo's)
Jika kamu memasang mod konten besar di HP RAM 4–6 GB:

1. **Resolusi Internal (`Settings → Game Rendering`):**
   * Vanilla / mod ringan: **`1600×720`** sudah mulus di 60 FPS pada Mali-G57.
   * Calamity / pertarungan bos ramai partikel: turunkan ke **`70%`** atau **`1280×576`** agar beban fragment shader lebih ringan dan suhu tetap terjaga.
2. **Manajemen Memori (`Settings → Performance and runtime`):**
   * Jika sering keluar sendiri (*OOM kill*) saat loading Calamity, naikkan **Managed Memory** dari *Balanced* ke **Save more memory (`Aggressive`, `conserve=7`)**.
   * Biarkan **.NET Heap Limit** pada **Auto** terlebih dahulu. Hanya turunkan manual ke **2 GB** jika Android LMK menutup game sebelum GC membersihkan heap.
3. **Pengaturan Grafis di Dalam Game Terraria:**
   * **Lighting:** gunakan **Color** atau **Retro** jika terjadi drop FPS saat hujan/bos.
   * **Backgrounds:** **Off** saat pertarungan bos berat.
   * **Blood & Gore:** **Off** (mengurangi alokasi partikel & objek).
4. **Renderer Backend:**
   * Untuk **GPU Mali** (Infinix, Tecno, Samsung Exynos/MediaTek, Poco/Redmi MediaTek): gunakan **Native OpenGL ES** (default) — paling stabil dan sudah mendukung ASTC + FP16 + target discard.
   * Driver **Mesa Turnip** hanya untuk **GPU Qualcomm Adreno**, tidak berlaku di Mali.

---

## 3. Tips Khusus OS Android Agresif (XOS, MIUI/HyperOS, ColorOS, FunTouch)
Sistem seperti **Infinix XOS 14.5** sering hanya menyisakan **~900 MB–1,1 GB `MemAvailable`** karena banyak aplikasi background di-cache dan memiliki manajemen daya ketat:

* **Tutup aplikasi berat** (browser dengan banyak tab, game lain, media sosial) dari *Recent Apps* sebelum mengetuk **Launch game**.
* **Matikan penghemat baterai / optimasi baterai** khusus untuk **tML Pocket Altara** agar OS tidak mematikan proses `:game` saat sedang loading mod di background.
* **RAM Virtual (MemFusion / Extended RAM):** Tetap jaga storage kosong minimal 10–15 GB agar swap tidak melambat, dan jangan terlalu mengandalkan RAM virtual sebagai pengganti RAM fisik untuk modpack ekstrem.
* **Suhu perangkat:** Hindari bermain sambil fast-charging untuk mencegah *thermal throttling* CPU/GPU.

---

## 4. Mengukur Performa Sendiri via ADB
Jika ingin menguji pengaruh perubahan setting secara objektif di HP kamu, jalankan dari PC saat game aktif:

```powershell
.\scripts\measure.ps1 -Package io.github.alenkaa.tmlpocketaltara -DurationSeconds 60 -IntervalSeconds 5 -Label uji-modpack
```

Hasil CSV & log (`PSS`, `Graphics`, `MemAvailable`, suhu, `MobilePerfStats`, `gfxinfo`, dan `ApplicationExitInfo`) akan tersimpan di `build/benchmarks/`.
