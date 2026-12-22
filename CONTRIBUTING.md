# Panduan Kontribusi (Contributing Guidelines)

Terima kasih telah berkontribusi pada proyek **SIPADU — Sistem Perpustakaan Terpadu**. Ikuti panduan di bawah ini agar kolaborasi tim tetap rapi, aman, dan konsisten.

---

## 1. Alur Memulai Kontribusi

### Langkah 1: Clone Repositori
Lakukan *fork* (jika berkontribusi dari luar) lalu *clone* repositori ke komputer lokal:
```bash
git clone <url-repositori>
cd sipadu
```

### Langkah 2: Siapkan Lingkungan Pengembangan (`env`)
1. Pastikan **JDK 17 atau lebih baru** terpasang dan variabel lingkungan (`JAVA_HOME` & `PATH`) sudah dikonfigurasi dengan benar.
2. Jika terdapat konfigurasi lokal atau file `.env` (misalnya kredensial/pengaturan lokal), salin dari template (`.env.example` jika tersedia) ke `.env` dan **jangan pernah meng-commit file `.env`**.
3. Pastikan proyek dapat dikompilasi dengan lancar di lingkungan lokal sebelum mulai mengubah kode:
   ```bat
   buat-jar.bat
   ```

### Langkah 3: Sinkronkan `main` & Buat Branch Lokal
Sebelum membuat perubahan baru, pastikan branch `main` lokal dalam kondisi terbaru, lalu buat **branch lokal baru**:
```bash
git checkout main
git pull origin main
git checkout -b feat/nama-fitur
```
Gunakan prefiks nama branch yang deskriptif:
- `feat/<nama-fitur>` — untuk penambahan fitur baru
- `fix/<nama-perbaikan>` — untuk perbaikan bug
- `docs/<nama-dokumen>` — untuk pembaruan dokumentasi
- `refactor/<bagian>` — untuk perapihan struktur kode

### Langkah 4: Kembangkan & Uji Perubahan
- Kerjakan perubahan hanya pada branch lokal yang sudah dibuat.
- Uji aplikasi dan pastikan `buat-jar.bat` berjalan tanpa error sebelum melakukan *commit*.

### Langkah 5: Sinkronisasi & Pull Request
1. Jika branch `main` di remote sudah memiliki pembaruan, tarik terlebih dahulu ke branch lokal untuk menghindari konflik:
   ```bash
   git pull origin main
   ```
2. *Stage* dan *commit* perubahan sesuai **Template Commit** di bawah.
3. *Push* branch lokal ke remote:
   ```bash
   git push -u origin <nama-branch>
   ```
4. Buat **Pull Request (PR)** ke branch `main` dengan menjelaskan ringkasan perubahan dan hasil pengujian.

---

## 2. Aturan yang Tidak Boleh Dilakukan (Rules)

- **DILARANG melakukan `git push --force` (`-f`) ke branch `main`**.
- **DILARANG melakukan *commit* atau *push* langsung ke branch `main`** — seluruh perubahan wajib melalui branch lokal dan Pull Request.
- **DILARANG meng-commit file sensitif atau hasil build sementara**, seperti `.env`, data pribadi/kredensial, folder `build/`, `target/`, atau `dist/`.
- **DILARANG menggabungkan (merge) kode yang belum terkompilasi atau merusak fitur yang sudah berjalan**.
- Hindari mengubah banyak fitur yang tidak berkaitan dalam satu branch/PR yang sama.

---

## 3. Template Pesan Commit

Gunakan format pesan commit berikut:

```text
<type> (<username>): <Deskripsi singkat yang dilakukan>

- <Hal yang dilakukan 1>
- <Hal yang dilakukan 2>
```

### Daftar `<type>` yang Digunakan
- `feat` : Penambahan fitur baru
- `fix` : Perbaikan bug/error
- `docs` : Perubahan atau penambahan dokumentasi (`README.md`, `CONTRIBUTING.md`, dll.)
- `refactor` : Perapihan atau restrukturisasi kode tanpa mengubah perilaku utama
- `style` : Perubahan tampilan UI, *formatting*, atau spasi
- `test` : Penambahan atau pembaruan pengujian
- `chore` : Pembaruan konfigurasi build, dependensi, atau skrip

### Contoh Commit
```text
feat (budi): Menambahkan validasi denda keterlambatan pengembalian buku

- Menambahkan perhitungan selisih hari jatuh tempo pada PeminjamanService
- Menampilkan peringatan nominal denda di PeminjamanPanel saat buku dikembalikan terlambat
- Memperbarui stok buku otomatis setelah transaksi pengembalian selesai
```

---

## 4. Standar Kode & Checklist Pull Request

### Standar Kode
- Gunakan encoding **UTF-8** untuk seluruh file Java (sesuai konfigurasi `-encoding UTF-8` pada `buat-jar.bat`).
- Ikuti konvensi penamaan Java: `PascalCase` untuk class dan `camelCase` untuk method/variabel.
- Jaga konsistensi komponen tampilan dengan memanfaatkan helper yang tersedia di `Ui.java`.

### Checklist Sebelum Mengajukan PR
- [ ] Kode terkompilasi bersih tanpa error melalui `buat-jar.bat`.
- [ ] Fitur yang ditambah atau diubah sudah diuji langsung di aplikasi sesuai perannya.
- [ ] Branch lokal sudah disinkronkan dengan `main` terbaru dan bebas konflik.
- [ ] Pesan commit sudah mengikuti format `<type> (<username>): <Deskripsi>`.
- [ ] Tidak ada file `.env`, `build/`, `target/`, atau `dist/` yang ikut ter-commit.
