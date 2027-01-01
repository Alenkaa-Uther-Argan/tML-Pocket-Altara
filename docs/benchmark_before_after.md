# Benchmark Before vs After — Infinix Hot 50 (`Infinix X6882`)

* **Tanggal:** 1 Januari 2027
* **Perangkat:** Infinix Hot 50 4G (`Infinix X6882`), Android 14 (API 34, XOS 14.5), MediaTek `MT6789` (Helio G100), GPU **ARM Mali-G57 MC2** (GLES 3.2), RAM `5,54 GiB` (`5.673 MiB`) + Swap `4,15 GiB`, Layar `1080×2460 @ 120 Hz`
* **Build:** Release `arm64-v8a` (`14,79 MB`, commit `a5c7063f`, R8 + Rust LTO + C++ ThinLTO + strip)
* **Skenario:** `tModLoader 1.4.4.9+2026.10.3.1` (vanilla, 0 mod, Terraria PE 1.4.6), resolusi internal `1600×720`, ASTC 6x6 aktif, SwappyGL 60 FPS, World Medium Expert **Paintbrush of Frost** (`6400×1800`, seed `1322699656`), Player `jiks`, suhu baterai `39 °C`.

---

## 1. Perbandingan Launcher: Debug vs Release (3× Run Median)

| Metrik | Altara Debug | **Altara Release** | Perubahan |
| :--- | ---: | ---: | ---: |
| **Ukuran APK** | 38,10 MB | **14,79 MB** | **−61,2%** |
| **Cold Start** | 2.561 ms | **798 ms** | **−68,8% (3,2× lebih cepat)** |
| **Code PSS** | 72,2 MB | **11,7 MB** | **−83,8%** |
| **Foreground Total PSS** | 281,8 MB | **208,6 MB** | **−26,0%** |
| **Background Total PSS** | 174,8 MB | **89,3 MB** | **−48,9%** |

---

## 2. Perbandingan In-World (`Paintbrush of Frost`): Upstream Graphics Default vs Altara Smart Defaults

*(Catatan metodologi: keduanya dijalankan pada binary Release yang sama, world & player identik, serta `managedMemoryMode=balanced` aktif pada kedua run — sehingga tabel ini mengisolasi dampak murni default grafis Altara: `Low-Precision Shaders (FP16)` + `Dynamic Resolution Scaling` pada GPU Mali-G57 MC2.)*

| Metrik In-World | Upstream Graphics Default (`FP32`, `DRS=OFF`) | **Altara Smart Defaults (`FP16`, `DRS=ON`)** | Perubahan |
| :--- | ---: | ---: | :--- |
| **FPS In-World (median)** | 57,7 FPS *(rentang 56,7–59,7)* | **59,7 FPS** *(rentang 59,6–59,7)* | **+2,0 FPS (terkunci 60)** |
| **1% Low FPS (median)** | 34,0 FPS *(rentang 29,6–48,6)* | **54,2 FPS** *(rentang 52,6–55,7)* | **+59,4% (+20,2 FPS)** |
| **Frametime `p95` (median)** | 21,1 ms *(rentang 18,0–27,5)* | **17,6 ms** *(rentang 17,5–17,6)* | **−16,6% (−3,5 ms)** |
| **Frametime `max` (median)** | 29,4 ms *(rentang 20,6–33,8)* | **18,5 ms** *(rentang 18,0–19,0)* | **−37,1% lonjakan frame** |
| **Present time `pres` (median)** | 7,4 ms | **6,8 ms** | **−8,1%** |
| **Janky Frames (`gfxinfo`)** | 1,65% (`p95=18ms`, `p99=31ms`) | **1,52%** (`p95=17ms`, `p99=30ms`) | Lebih stabil |
| **Puncak PSS `:game` in-world** | 1.377,3 MB *(Gfx puncak 495 MB)* | **1.348,2 MB** *(Gfx puncak 480,8 MB)* | **−29,1 MB** |
| **Managed `.NET` Heap** | 688–692 MiB | **681–684 MiB** | **−8 MiB** |
| **Suhu Baterai / Kill LMK** | 39 °C / 0 kill | **39 °C / 0 kill** | Stabil |
| **Warm Boot tML (cache ASTC/shader hangat)** | 34,7 detik *(vs cold boot 66,5 detik)* | — | **−47,8% waktu boot** |

---

## 3. Analisis & Tindak Lanjut
1. **Dampak terbesar pada Mali-G57 MC2 datang dari `Low-Precision Shaders (FP16)` + `DRS`:** Arsitektur ARM Valhall memiliki throughput FP16 dua kali lipat FP32. Di pengujian nyata, lonjakan frametime turun dari ~29–34 ms menjadi ~18–19 ms dan **1% Low FPS melonjak +59%** (dari 34 FPS ke 54 FPS).
2. **Temuan UX (`managedMemoryMode`):** Karena `"default"` dipakai baik untuk "belum diatur" maupun "user memilih Follow profile", `AltaraDeviceProfile` tetap memaksa `"balanced"`. Perlu perbaikan agar pilihan eksplisit user tetap dihormati.
3. **Peringatan `.NET Heap Limit` (3.328 MiB):** Di HP 6 GB XOS (`MemAvailable` saat in-world vanilla tersisa 215–508 MB), batas auto 3.328 MiB memicu peringatan kuning di menu Settings. Perlu diuji dengan mod berat (Magic Storage / Calamity) untuk menentukan batas aman tanpa memicu `OutOfMemoryException`.
4. **Sumber data mentah:**
   * `build/benchmarks/altara-inworld-medium_20270101-113902.{csv,log}`
   * `build/benchmarks/upstream-gfx-default-inworld_20270101-114745.{csv,log}`
