# Laporan Pengujian Integrasi & QA — SIPADU Desktop

* **Proyek:** SIPADU — Sistem Perpustakaan Terpadu (`jamaak/sipadu-desktop`)
* **Branch Pengujian:** `feat/gui-integration` (berbasis commit `80776db` — `fix barcode`)
* **Penguji / Peran:** `weslyy37-cmyk` — Interface & QA (GUI & Integration Testing)
* **Tanggal Pengujian:** 23 Desember 2026
* **Lingkungan Uji:**
  * OS: Windows
  * Git: `2.56.1.2`
  * Java: OpenJDK `26.0.2.1` (Eclipse Temurin)
  * Build Tool: Maven Wrapper (`.\mvnw.cmd`)

---

## 1. Ringkasan Eksekutif

Aplikasi desktop **SIPADU** berhasil dikompilasi (`.\mvnw.cmd compile`), dibungkus menjadi executable JAR (`target\sipadu-0.0.1-SNAPSHOT.jar`, ukuran `24.234.801` bytes), dan seluruh alur fungsional maupun integrasi antar peran (**Pengunjung**, **Admin Operasional**, dan **Kepala Operasional**) berjalan **lulus (PASS)** pada pengujian manual GUI:

* Pendaftaran anggota baru (`AGT006` — Rina Kartika) langsung terintegrasi dengan pembuatan **barcode Code 128** dan memperbarui metrik **Dashboard Pelaporan** (`5 → 6`).
* Pencatatan kunjungan menggunakan `AGT006` langsung memperbarui daftar kehadiran dan menaikkan metrik **Jumlah Kunjungan** di **Dashboard Pelaporan** (`3 → 4`).
* Seluruh notifikasi validasi gagal (form kosong di Keanggotaan & Absensi) serta penolakan transaksi untuk anggota *blacklist* (`AGT005`) berfungsi sesuai harapan.

Satu temuan kritis berada pada pengujian otomatis: `.\mvnw.cmd test` **gagal** (`52 compilation errors`) karena file tes `src/test/java/com/sipadu/BackendDataManagementTest.java` belum diperbarui mengikuti perubahan API sejak commit `c1c5623` (`Ganti GUI dengan desain baru`).

---

## 2. Hasil Build & Pengujian Otomatis

| Perintah | Hasil | Keterangan |
| :--- | :--- | :--- |
| `.\mvnw.cmd compile` | **PASS** | `BUILD SUCCESS` (`9.644 s`) — seluruh kode `src/main` berhasil dikompilasi. |
| `.\mvnw.cmd test` | **FAIL** | `BUILD FAILURE` — 52 error kompilasi di `BackendDataManagementTest.java` (`default-testCompile`). |
| `.\mvnw.cmd package "-Dmaven.test.skip=true"` | **PASS** | `BUILD SUCCESS` — menghasilkan `target\sipadu-0.0.1-SNAPSHOT.jar` (`24.234.801` bytes). |
| `java -jar target\sipadu-0.0.1-SNAPSHOT.jar` | **PASS** | Aplikasi desktop terbuka normal dan menampilkan layar login SIPADU. |

---

## 3. Hasil Pengujian Fungsional, Notifikasi & Integrasi (Manual GUI)

| ID Uji | Modul / Halaman | Skenario Pengujian | Hasil yang Teramati | Status |
| :--- | :--- | :--- | :--- | :--- |
| **TC-01** | Login & Hak Akses | Membuka aplikasi dan masuk ke peran **Admin**, **Kepala Operasional**, dan **Pengunjung** | Layar login menampilkan akses cepat **Pengunjung** (tanpa password), **Admin** (`admin`/`admin123`), dan **Kepala Operasional** (`kepala`/`kepala123`). Semua peran dapat dibuka sesuai hak akses. | **PASS** |
| **TC-02** | Manajemen Buku (`Admin Operasional`) | Memeriksa daftar buku, pencarian, stok, dan aksi Barcode | Tabel koleksi buku (`B001`–`B006+`) tampil rapi dengan status pinjam, filter pencarian, tombol `+ Tambah Buku`, `Barcode`, `Ubah`, dan `Hapus`. | **PASS** |
| **TC-03** | Keanggotaan (`Admin Operasional`) | Melihat daftar anggota awal (`AGT001`–`AGT005`) dan mendaftarkan anggota baru `AGT006` (`Rina Kartika`, `Jl. Diponegoro No. 8`, `081298765432`) | Data anggota baru berhasil ditambahkan sebagai **`AGT006` — `Rina Kartika`** dengan status `Aktif`. Tombol `Cabut Blacklist` tampil pada anggota blacklist `AGT005` (`Rudi Hartanto`). | **PASS** *(catatan DEF-02)* |
| **TC-04** | Integrasi Anggota 1 & 2 (Barcode Code 128) | Membuka pratinjau kartu anggota dari anggota baru `AGT006` | **Pratinjau ID Card** menampilkan `AGT006`, `Rina Kartika`, tanggal daftar `23-12-2026`, alamat, telepon, status `Aktif`, **barcode `AGT006 • CODE 128`**, serta tombol `Download Kartu (PNG)`. | **PASS** |
| **TC-05** | Dashboard Pelaporan (`Kepala Operasional`) | Memeriksa metrik operasional setelah penambahan anggota `AGT006` di menu Admin | Data otomatis ter-update: **Jumlah Anggota Terdaftar: `6`** (`5 aktif`, `1 anggota di-blacklist`), **Jumlah Peminjam Aktif: `4`** (`1 terlambat`, `5 transaksi tercatat`), keterlambatan **`Siti Rahma` / `Laskar Pelangi`** (jatuh tempo `18-12-2026`, `5 hari`, denda `Rp5.000`), dan **Buku Terpopuler** (`Laskar Pelangi` `2x`). | **PASS** |
| **TC-06** | Absensi Kunjungan (`Pengunjung`) | Membuka halaman kios pencatatan kehadiran pengunjung | Halaman **Absensi Kunjungan** (*Kios Pintu Masuk*) menampilkan form `Catat Kehadiran` (Nama atau ID Anggota, mendukung non-anggota) dan daftar `Kehadiran terbaru` (`Andi Pratama`, `Siti Rahma`, `Tamu Umum`). | **PASS** |
| **TC-07** | Validasi & Notifikasi Kosong (`Absensi Kunjungan`) | Menekan tombol `Catat Kehadiran` saat kolom input kosong | Pesan peringatan/notifikasi gagal muncul dan tidak menambah data kosong. | **PASS** |
| **TC-08** | Integrasi Kunjungan → Dashboard | Mencatat kehadiran menggunakan ID anggota baru **`AGT006`**, lalu mengecek **Dashboard Pelaporan** | Kehadiran tercatat dan metrik **Jumlah Kunjungan** di **Dashboard Pelaporan** otomatis naik dari **`3`** menjadi **`4`**. | **PASS** |
| **TC-09** | Validasi & Notifikasi Kosong (`Keanggotaan`) | Menekan tombol `+ Daftarkan Anggota` saat kolom **Nama lengkap** kosong | Pesan peringatan/notifikasi gagal muncul dan jumlah anggota tidak bertambah. | **PASS** |
| **TC-10** | Validasi Blacklist (`Peminjaman & Pengembalian`) | Mencoba meminjamkan buku kepada anggota berstatus *blacklist* (**`AGT005` — Rudi Hartanto**) | Transaksi peminjaman berhasil **ditolak** oleh sistem dengan pesan yang sesuai. | **PASS** |
| **TC-11** | Automated Test (`BackendDataManagementTest`) | Menjalankan `.\mvnw.cmd test` | Gagal di tahap `default-testCompile` dengan **52 error kompilasi** akibat ketidakcocokan API antara file tes dan kelas `src/main`. | **FAIL** *(lihat DEF-01)* |

**Ringkasan Hasil:** **10 PASS** (seluruh uji fungsional, integrasi GUI, notifikasi, & build JAR) | **1 FAIL** (automated test `BackendDataManagementTest.java`).

---

## 4. Daftar Temuan (Defects)

| ID | Tingkat | Modul / File | Deskripsi Temuan | Rekomendasi Perbaikan |
| :--- | :--- | :--- | :--- | :--- |
| **DEF-01** | **High** | `src/test/java/com/sipadu/BackendDataManagementTest.java` | File tes tidak sinkron dengan `src/main/java` pasca-commit `c1c5623` (`Ganti GUI dengan desain baru`). Simbol/metode yang tidak ditemukan antara lain: `StatusAnggota`, `isIdValid`, `getStatus`, `isAktif`, `AnggotaRepository(Path)`, `tambah`, `muatDariCsv`, `jumlah`, `hapus`, `buatIdBerikutnya`, `setBlacklist(String, boolean)`, `validasiStatusAktif`, `validasiId`, `KunjunganRepository(Path)`, `catat(String, LocalDateTime)`, `sudahBerkunjungPadaTanggal`, `cariBerdasarkanIdAnggota`, dan `parseBaris`. | Perbarui `BackendDataManagementTest.java` agar mengikuti tanda tangan metode API terbaru pada `Anggota`, `AnggotaRepository`, `AnggotaService`, `KunjunganRepository`, `KunjunganService`, dan `PenyimpananCsv`. |
| **DEF-02** | **Medium** | `AnggotaPanel.java` (Halaman Keanggotaan) | Belum tersedia kolom pencarian anggota, tombol edit/hapus anggota, serta tombol untuk mem-blacklist anggota yang masih berstatus `Aktif` (saat ini hanya tersedia tombol `Cabut Blacklist` untuk anggota yang sudah di-blacklist). | Tambahkan kontrol pencarian, edit/hapus data anggota, dan aksi *toggle* blacklist manual jika diperlukan oleh alur admin. |
| **DEF-03** | **Low** | Navigasi Peran (`Shell.java` / `Halaman.java`) | Halaman **Dashboard Pelaporan** hanya tampil di peran `Kepala Operasional`, sedangkan **Absensi Kunjungan** hanya tampil di peran `Pengunjung` (tidak muncul di sidebar `Admin Operasional`). | Pastikan pembagian menu antar peran sesuai kebutuhan akhir tim/dokumen spesifikasi. |
| **DEF-04** | **Medium** | `AppContext.java` & `PenyimpananCsv.java` | Saat startup, `AppContext` memanggil `isiDataContoh()` di memori. Perlu dipastikan apakah pemuatan dan penyimpanan otomatis ke CSV di folder `data/` sudah terpasang agar data baru tidak hilang setelah aplikasi ditutup. | Integrasikan mekanisme *auto-load* saat aplikasi dibuka dan *auto-save* saat data diubah/aplikasi ditutup bila persistensi permanen diwajibkan. |

---

## 5. Pengujian Lanjutan yang Disarankan

1. Perbaiki **`DEF-01`** pada `BackendDataManagementTest.java` agar perintah `.\mvnw.cmd test` menghasilkan **`BUILD SUCCESS`**.
2. Uji **persistensi CSV** setelah menutup dan membuka ulang aplikasi (`DEF-04`).
3. Uji hasil *packaging* executable Windows menggunakan skrip **`buat-exe.bat`**.