# Panduan Instalasi & Penggunaan — tML Pocket Altara

Panduan langkah demi langkah memasang dan menjalankan **tML Pocket Altara** di perangkat Android.

---

## 1. Syarat Perangkat
* **OS:** Android 9.0 (Pie) atau lebih baru.
* **Arsitektur CPU:** **ARM64 (`arm64-v8a`)** — perangkat 32-bit (`armeabi-v7a`) tidak didukung pada rilis ini.
* **RAM:** Minimal **4 GB** (disarankan **6 GB+** untuk mod besar).
* **Storage kosong:** Minimal **2–3 GB** untuk runtime `.NET`, `tModLoader`, konversi aset Terraria, dan cache tekstur ASTC.
* **Salinan legal Terraria:** Salah satu dari:
  * **Terraria Mobile (PE)** dari Google Play (`com.and.games505.TerrariaPaid` atau edisi Jepang) — *paling praktis karena tidak perlu PC*.
  * **Terraria GOG** (installer Linux satu file `.sh`).
  * **Terraria Steam** (melalui impor folder PC atau Steam client bawaan).

> **Catatan Legal (BYOT):** APK **tML Pocket Altara** (`14,8 MB`) **tidak** berisi file game Terraria, tModLoader, maupun runtime `.NET`. Semua komponen runtime open-source diunduh *on-demand* saat setup pertama.

---

## 2. Instalasi APK
1. Unduh file `tML-Pocket-Altara-v*-arm64-v8a.apk` dari halaman **[Releases](https://github.com/Alenkaa-Uther-Argan/tML-Pocket-Altara/releases/latest)**.
2. *(Opsional tapi disarankan)* Cocokkan checksum **SHA-256** file yang diunduh dengan nilai SHA-256 pada catatan rilis.
3. Instal APK di HP (izinkan *Install unknown apps* jika diminta).
4. **Dapat dipasang berdampingan:** Karena `applicationId`-nya adalah `io.github.alenkaa.tmlpocketaltara`, kamu bisa menginstalnya bersamaan dengan launcher upstream (`app.com.tmlpocket`) tanpa menghapus salah satunya.

---

## 3. Setup Pertama (Aset Terraria, Runtime, & tModLoader)
1. Buka **tML Pocket Altara** dan setujui izin penyimpanan yang diminta (diperlukan untuk menyimpan world, player, dan mod di `/storage/emulated/0/tML Pocket Launcher/userdata/`).
2. **Sumber Aset Terraria:**
   * Jika **Terraria PE** sudah terpasang di HP, Altara akan otomatis mendeteksinya.
   * Jika memakai **GOG** atau **Steam**, buka menu **Games → Add game** lalu pilih sumber asetmu.
3. Pada layar **Home**, ketuk **Set up game** untuk mengunduh:
   * **Runtime `.NET 10`** (unduhan sekali saja, dibagikan antar instance).
   * **tModLoader** (misalnya `v2026.10.3.1`).
4. Pastikan di kartu **Game setup** status menunjukkan **`3 / 3 ready`**.

---

## 4. Menjalankan Game & Memasang Mod
1. Ketuk **Launch game** di pojok kanan bawah.
   * *Launch pertama* akan mengonversi aset Terraria PE dan membangun cache ASTC + shader (~1 menit di Infinix Hot 50).
   * *Launch kedua dan seterusnya* jauh lebih cepat (~35 detik di Infinix Hot 50) karena cache sudah tersimpan.
2. Untuk memasang mod dari Steam Workshop:
   * Buka **Home → Get mods**, cari mod (mis. *Magic Storage*, *Recipe Browser*, *Calamity*), lalu unduh beserta dependensinya.
   * Aktifkan mod di **Mod management**, lalu jalankan **Launch game**.

---

## 5. Kontrol & Tombol Tools In-Game
* Gunakan tombol mengambang **Tools** di pojok kanan atas saat berada di dalam game untuk:
  * Mengatur ulang posisi/ukuran tombol sentuh (**Edit layout**).
  * Membuka keyboard untuk mengetik nama world/karakter atau pencarian di *Magic Storage*.
  * Menyembunyikan sementara tombol sentuh atau membagikan log diagnostik jika terjadi masalah.

---

## Lanjut Membaca
* [Fitur Khusus Altara & Safe Mode](altara-features.md)
* [Panduan Optimasi HP 4–6 GB & Mod Berat](mod-optimization-id.md)
* [FAQ & Pemecahan Masalah](faq-id.md)
