package com.sipadu.gui;

import com.sipadu.model.Admin;
import com.sipadu.model.Anggota;
import com.sipadu.model.KepalaOperasional;
import com.sipadu.repository.AnggotaRepository;
import com.sipadu.repository.BukuRepository;
import com.sipadu.repository.KunjunganRepository;
import com.sipadu.repository.PeminjamanRepository;
import com.sipadu.service.AnggotaService;
import com.sipadu.service.BukuService;
import com.sipadu.service.KunjunganService;
import com.sipadu.service.LaporanService;
import com.sipadu.service.PeminjamanService;
import com.sipadu.service.PenyimpananCsv;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

/** Menyatukan repository dan service, dengan penyimpanan CSV otomatis untuk anggota dan kunjungan. */
final class AppContext {
    private static final Path DATA_DIR = Path.of("data");
    private static final Path ANGGOTA_CSV = DATA_DIR.resolve("anggota.csv");
    private static final Path KUNJUNGAN_CSV = DATA_DIR.resolve("kunjungan.csv");

    final BukuService buku;
    final AnggotaService anggota;
    final KunjunganService kunjungan;
    final PeminjamanService peminjaman;
    final LaporanService laporan;
    final PenyimpananCsv csv;

    final Admin admin = new Admin("ADM01", "Petugas Perpustakaan", "admin", "admin123");
    final KepalaOperasional kepala = new KepalaOperasional("KOP01", "Kepala Operasional", "kepala", "kepala123");

    AppContext() {
        BukuRepository bukuRepo = new BukuRepository();
        AnggotaRepository anggotaRepo = new AnggotaRepository(ANGGOTA_CSV);
        PeminjamanRepository pinjamRepo = new PeminjamanRepository();
        KunjunganRepository kunjunganRepo = new KunjunganRepository(KUNJUNGAN_CSV);

        buku = new BukuService(bukuRepo, pinjamRepo);
        anggota = new AnggotaService(anggotaRepo);
        kunjungan = new KunjunganService(kunjunganRepo, anggotaRepo);
        peminjaman = new PeminjamanService(pinjamRepo, anggotaRepo, bukuRepo);
        laporan = new LaporanService(pinjamRepo, kunjunganRepo, anggotaRepo);

        csv = new PenyimpananCsv(bukuRepo, anggotaRepo, pinjamRepo, kunjunganRepo);

        isiDataAwal(anggotaRepo, kunjunganRepo);
    }

    private void isiDataAwal(AnggotaRepository anggotaRepo, KunjunganRepository kunjunganRepo) {
        buku.tambah("Pemrograman Java Dasar", "Budi Santoso", "Teknologi", 5);
        buku.tambah("Algoritma dan Struktur Data", "Rinaldi Munir", "Teknologi", 3);
        buku.tambah("Laskar Pelangi", "Andrea Hirata", "Novel", 4);
        buku.tambah("Bumi Manusia", "Pramoedya Ananta Toer", "Novel", 2);
        buku.tambah("Sejarah Indonesia Modern", "M.C. Ricklefs", "Sejarah", 2);
        buku.tambah("Basis Data untuk Pemula", "Fathansyah", "Teknologi", 3);
        buku.tambah("Negeri 5 Menara", "Ahmad Fuadi", "Novel", 3);
        buku.tambah("Ekonomi Dasar", "N. Gregory Mankiw", "Ekonomi", 2);

        boolean muatAnggota = false;
        if (Files.exists(ANGGOTA_CSV)) {
            try {
                anggotaRepo.muatDariCsv(ANGGOTA_CSV);
                muatAnggota = anggotaRepo.jumlah() > 0;
            } catch (IOException | IllegalArgumentException ignored) {
                muatAnggota = false;
            }
        }
        if (!muatAnggota) {
            anggota.daftar("Andi Pratama", "Jl. Melati No. 12, Denpasar", "081234567801");
            anggota.daftar("Siti Rahma", "Jl. Kenanga No. 5, Denpasar", "081234567802");
            anggota.daftar("Budi Hartono");
            anggota.daftar("Dewi Lestari");
            Anggota rudi = anggota.daftar("Rudi Hartanto");
            anggota.setBlacklist(rudi.getId(), true);
        }

        Anggota andi = anggota.cari("AGT001");
        Anggota siti = anggota.cari("AGT002");
        Anggota budi = anggota.cari("AGT003");
        Anggota dewi = anggota.cari("AGT004");
        LocalDate hariIni = LocalDate.now();
        if (andi != null) {
            peminjaman.pinjam(andi.getId(), "B001", hariIni.minusDays(3));
            peminjaman.pinjam(andi.getId(), "B003", hariIni.minusDays(1));
        }
        if (siti != null) {
            peminjaman.pinjam(siti.getId(), "B003", hariIni.minusDays(12)); // terlambat 5 hari
        }
        if (budi != null) {
            peminjaman.pinjam(budi.getId(), "B002", hariIni.minusDays(2));
        }
        if (dewi != null) {
            peminjaman.pinjam(dewi.getId(), "B004", hariIni.minusDays(1));
            peminjaman.kembalikan(dewi.getId(), "B004");
        }

        boolean muatKunjungan = false;
        if (Files.exists(KUNJUNGAN_CSV)) {
            try {
                kunjunganRepo.muatDariCsv(KUNJUNGAN_CSV);
                muatKunjungan = kunjunganRepo.jumlah() > 0;
            } catch (IOException | IllegalArgumentException ignored) {
                muatKunjungan = false;
            }
        }
        if (!muatKunjungan) {
            kunjungan.catat("Andi Pratama");
            kunjungan.catat("Siti Rahma");
            kunjungan.catat("Tamu Umum");
        }
    }
}
