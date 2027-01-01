# FAQ & Pemecahan Masalah (Troubleshooting)

---

### 1. Apakah APK ini aman? Kenapa Play Protect / antivirus kadang memberi peringatan?
APK resmi **tML Pocket Altara** dibangun 100% dari source code terbuka di [repository GitHub ini](https://github.com/Alenkaa-Uther-Argan/tML-Pocket-Altara) (lisensi **GPL-3.0**) dan ditandatangani dengan sertifikat rilis RSA 4096-bit khusus.

Karena aplikasi ini memuat runtime `.NET CoreCLR` dan library native (`SDL3`, `FNA3D`, `FAudio`) secara dinamis dari luar Play Store, pemindai heuristik kadang memunculkan peringatan *false positive*. Selalu:
* Unduh **hanya** dari [GitHub Releases resmi](https://github.com/Alenkaa-Uther-Argan/tML-Pocket-Altara/releases).
* Verifikasi **SHA-256 APK** sesuai dengan yang tercantum di catatan rilis.

---

### 2. Gagal instal dengan error `App not installed as package conflicts with an existing package`
Ini terjadi jika kamu sebelumnya menginstal build uji lokal (bertanda tangan *debug keystore*) lalu mencoba menimpanya dengan **APK rilis publik** (bertanda tangan *release keystore*).

**Solusi:**
1. **Uninstall** dulu aplikasi **tML Pocket Altara** versi uji lama.
2. **Save aman:** World, karakter, dan mod tersimpan di `/storage/emulated/0/tML Pocket Launcher/userdata/` sehingga tidak hilang saat uninstall.
3. Instal APK rilis publik terbaru.

---

### 3. Apa itu Altara Safe Mode dan kenapa aktif?
Jika game mengalami **2× crash awal beruntun** (sebelum frame pertama tampil atau dalam 60 detik pertama setelah launch) saat default pintar Altara aktif, **Altara Safe Mode** akan otomatis aktif pada peluncuran berikutnya.

Saat Safe Mode aktif:
* Seluruh override otomatis Altara dinonaktifkan sementara (game berjalan dengan **Upstream Default**).
* Pesan `Altara Safe Mode: Auto-reverted to Upstream Default...` ditampilkan di laporan crash.
* Setelah kamu berhasil masuk game dan keluar secara normal, penghitung crash otomatis kembali ke `0`.

---

### 4. Di menu Settings → Performance muncul catatan tentang `.NET Heap Limit` Auto di HP 6 GB
Pada HP RAM 6 GB, OS seperti XOS sering menahan banyak aplikasi background di cache sehingga RAM kosong sesaat (`MemAvailable`) terlihat kecil (~1–1,8 GB) walau total RAM 6 GB.

Batas **Auto (`~3328 MB`)** mengandalkan Android untuk melepaskan cache aplikasi background secara otomatis saat game membutuhkan memori. Catatan di menu Settings hanyalah pengingat informatif — tutup aplikasi berat di background sebelum bermain, atau turunkan manual ke **2 GB** jika game tertutup mendadak tanpa crash log.

---

### 5. Apakah save world & mod dibagi dengan launcher upstream (`app.com.tmlpocket`)?
Ya, keduanya secara default mengakses direktori penyimpanan bersama `/storage/emulated/0/tML Pocket Launcher/userdata/` (Players, Worlds, Mods), namun **package ID dan runtime internalnya terpisah**, sehingga aman dipasang berdampingan. Tetap disarankan menyalakan **Auto Backup** untuk menjaga save world penting.

---

### 6. Game tiba-tiba keluar tanpa pesan error saat memuat mod besar
Kemungkinan besar proses `:game` dihentikan oleh **Android Low Memory Killer (LMK)** karena RAM fisik + swap penuh.

**Langkah perbaikan:**
1. Tutup semua aplikasi di *Recent Apps*.
2. Di **Settings → Game Rendering**, pastikan **Save texture memory (ASTC)** aktif (**ON**).
3. Di **Settings → Performance and runtime**, ubah **Managed Memory** ke **Save more memory (`Aggressive`)**.
4. Kurangi jumlah mod besar yang aktif bersamaan (terutama kombinasi beberapa overhaul besar sekaligus di HP 4–6 GB).

---

### 7. Cara Melaporkan Bug di GitHub Issues
Buka [GitHub Issues](https://github.com/Alenkaa-Uther-Argan/tML-Pocket-Altara/issues) dan sertakan informasi berikut (hapus token/info pribadi dari log):
* **Model HP, RAM, SoC/GPU, & versi Android** (mis. *Infinix Hot 50, 6 GB, MT6789/Mali-G57, Android 14*).
* **Versi tML Pocket Altara** (mis. `v0.2.2.1-altara.1`) dan **versi tModLoader**.
* **Daftar mod** yang aktif.
* **Langkah reproduksi** dan **file laporan crash** (dari tombol *Share diagnostics* / *View logs*).
