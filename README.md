# SIPADU — Sistem Perpustakaan Terpadu

**SIPADU (Sistem Perpustakaan Terpadu)** adalah aplikasi desktop berbasis Java Swing untuk mengelola operasional perpustakaan secara terdigitalisasi—mulai dari absensi kunjungan, katalog & manajemen buku, pendaftaran keanggotaan, transaksi peminjaman dan pengembalian, hingga pelaporan operasional.

---

## Aktor & Hak Akses

1. **Non-Anggota / Anggota (Pengunjung)**
   - Mencatat absensi kunjungan di terminal masuk.
   - Mencari dan melihat ketersediaan buku melalui katalog digital (berdasarkan judul, penulis, atau kategori).
   - Anggota memiliki hak akses peminjaman buku melalui Admin.
2. **Admin (Petugas Perpustakaan)**
   - Mengelola data buku (Tambah, Ubah, Hapus, dan perbarui stok).
   - Mendaftarkan Non-Anggota menjadi Anggota dengan *ID Anggota* otomatis.
   - Memproses transaksi peminjaman (verifikasi limit pinjaman, jatuh tempo +7 hari, pengurangan stok otomatis) dan pengembalian buku (perhitungan keterlambatan, peringatan denda, serta pengembalian stok otomatis).
3. **Kepala Operasional**
   - Memantau ringkasan operasional perpustakaan melalui *Dashboard*.
   - Melihat laporan jumlah pengunjung, buku paling sering dipinjam, serta daftar peminjam yang terlambat atau masuk daftar *blacklist*.

---

## Fitur Utama

- **Absensi Kunjungan**: Pencatatan otomatis identitas pengunjung/anggota beserta *timestamp* kedatangan.
- **Katalog & Pencarian Buku**: Pencarian buku berdasarkan judul, penulis, atau kategori.
- **Manajemen Buku (CRUD)**: Pengelolaan koleksi dan stok buku oleh Admin.
- **Penambahan Keanggotaan**: Konversi Non-Anggota menjadi Anggota dengan *ID Anggota* unik otomatis.
- **Peminjaman & Pengembalian Buku**: Transaksi khusus Anggota dengan batas pinjaman, jatuh tempo (+7 hari), kalkulasi denda keterlambatan, dan status *blacklist*.
- **Dashboard & Laporan**: Rekapitulasi pengunjung, buku terpopuler, dan pelacakan keterlambatan.

### Aturan Bisnis Utama
- **Lama Peminjaman**: 7 hari sejak tanggal pinjam.
- **Denda Keterlambatan**: Rp1.000 per hari keterlambatan.
- **Blacklist Otomatis**: Keterlambatan lebih dari 7 hari akan memasukkan anggota ke status *blacklist* hingga diselesaikan.
- **Penyimpanan Data**: Data dikelola secara persisten melalui format CSV (`PenyimpananCsv`) serta dilengkapi data contoh awal saat aplikasi dijalankan.

---

## Struktur Proyek

```text
src/main/
├── java/com/sipadu/
│   ├── model/       # Entitas & aktor (Pengguna, Admin, KepalaOperasional, Anggota, Buku, Kunjungan, Peminjaman)
│   ├── repository/  # Penyimpanan & akses data in-memory
│   ├── service/     # Logika bisnis, pelaporan, dan ekspor/impor CSV
│   └── gui/         # Antarmuka Java Swing, theme (Ui.java), dan panel tiap fitur
└── resources/       # Font (Inter, Jakarta-Bold) dan ikon aplikasi
```

---

## Cara Menggunakan

### Prasyarat
- **Java (JDK 17 atau lebih baru)** sudah terpasang di komputer.

### Menjalankan Aplikasi
1. Jalankan file **`jalankan.bat`** (klik dua kali), atau jalankan langsung via terminal:
   ```bash
   java -jar SIPADU.jar
   ```
2. Jika ingin membangun ulang `SIPADU.jar` dari source code:
   ```bat
   buat-jar.bat
   ```
3. Jika ingin membuat aplikasi mandiri (`.exe` via `jpackage`):
   ```bat
   buat-exe.bat
   ```

### Panduan Masuk (Login)
Pada layar awal aplikasi, pilih peran sesuai kebutuhan:

| Peran | Username | Password | Keterangan |
| :--- | :--- | :--- | :--- |
| **Pengunjung / Anggota** | *(tanpa login)* | *(tanpa login)* | Akses langsung ke Absensi Kunjungan & Katalog Buku |
| **Admin** | `admin` | `admin123` | Akses manajemen buku, pendaftaran anggota, peminjaman & pengembalian |
| **Kepala Operasional** | `kepala` | `kepala123` | Akses dashboard monitoring & laporan keterlambatan/blacklist |

---

## Contributor

- `jamaak` (Owner)
- `Raditya-web` (Contributor)
- `GungYogaPrasetya` (Contributor)
- `raihanjoeliansyah` (Contributor)
- `weslyy37-cmyk` (Contributor)

---

## Lisensi

Proyek ini digunakan untuk keperluan pengembangan dan pembelajaran sistem **SIPADU**.
