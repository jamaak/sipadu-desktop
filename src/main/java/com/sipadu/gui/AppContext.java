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
import com.sipadu.service.KonfigurasiSipadu;
import com.sipadu.service.KunjunganService;
import com.sipadu.service.LaporanService;
import com.sipadu.service.PeminjamanService;
import com.sipadu.service.PenyimpananCsv;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.stream.Stream;

/**
 * Menyatukan konfigurasi, repository, dan service SIPADU dengan penyimpanan CSV otomatis
 * untuk buku, anggota, peminjaman, dan kunjungan.
 */
final class AppContext {
    final KonfigurasiSipadu config;
    final BukuService buku;
    final AnggotaService anggota;
    final KunjunganService kunjungan;
    final PeminjamanService peminjaman;
    final com.sipadu.service.ReservasiService reservasi;
    final LaporanService laporan;
    final PenyimpananCsv csv;

    final Admin admin = new Admin("ADM01", "Petugas Perpustakaan", "admin", "admin123");
    final KepalaOperasional kepala = new KepalaOperasional("KOP01", "Kepala Operasional", "kepala", "kepala123");

    AppContext() {
        this(KonfigurasiSipadu.muatDefault());
    }

    AppContext(KonfigurasiSipadu config) {
        this.config = config;

        BukuRepository bukuRepo = new BukuRepository(config.getBukuCsv());
        AnggotaRepository anggotaRepo = new AnggotaRepository(config.getAnggotaCsv());
        PeminjamanRepository pinjamRepo = new PeminjamanRepository(config.getPeminjamanCsv());
        KunjunganRepository kunjunganRepo = new KunjunganRepository(config.getKunjunganCsv());

        buku = new BukuService(bukuRepo, pinjamRepo);
        anggota = new AnggotaService(anggotaRepo);
        kunjungan = new KunjunganService(kunjunganRepo, anggotaRepo);
        peminjaman = new PeminjamanService(pinjamRepo, anggotaRepo, bukuRepo);
        laporan = new LaporanService(pinjamRepo, kunjunganRepo, anggotaRepo);

        csv = new PenyimpananCsv(bukuRepo, anggotaRepo, pinjamRepo, kunjunganRepo);

        anggota.setIdRiwayat(() -> Stream.concat(
                pinjamRepo.semua().stream().map(p -> p.getAnggota().getId()),
                kunjunganRepo.semua().stream().filter(k -> k.isAnggota()).map(k -> k.getIdAnggota())
        ).toList());

        isiDataAwal(bukuRepo, anggotaRepo, pinjamRepo, kunjunganRepo);

        reservasi = new com.sipadu.service.ReservasiService(
                config.getPeminjamanCsv().resolveSibling("reservasi.csv"), anggotaRepo, bukuRepo, pinjamRepo);
        peminjaman.setReservasi(reservasi);
    }

    private void isiDataAwal(BukuRepository bukuRepo, AnggotaRepository anggotaRepo,
                             PeminjamanRepository pinjamRepo, KunjunganRepository kunjunganRepo) {
        boolean muatBuku = false;
        Path bukuCsv = config.getBukuCsv();
        if (Files.exists(bukuCsv)) {
            try {
                bukuRepo.muatDariCsv(bukuCsv);
                muatBuku = true;
            } catch (IOException | IllegalArgumentException ignored) {
                muatBuku = false;
            }
        }
        if (!muatBuku) {
            buku.tambah("Pemrograman Java Dasar", "Budi Santoso", "Teknologi", 5);
            buku.tambah("Algoritma dan Struktur Data", "Rinaldi Munir", "Teknologi", 3);
            buku.tambah("Laskar Pelangi", "Andrea Hirata", "Novel", 4);
            buku.tambah("Bumi Manusia", "Pramoedya Ananta Toer", "Novel", 2);
            buku.tambah("Sejarah Indonesia Modern", "M.C. Ricklefs", "Sejarah", 2);
            buku.tambah("Basis Data untuk Pemula", "Fathansyah", "Teknologi", 3);
            buku.tambah("Negeri 5 Menara", "Ahmad Fuadi", "Novel", 3);
            buku.tambah("Ekonomi Dasar", "N. Gregory Mankiw", "Ekonomi", 2);
        }

        boolean muatAnggota = false;
        Path anggotaCsv = config.getAnggotaCsv();
        if (Files.exists(anggotaCsv)) {
            try {
                anggotaRepo.muatDariCsv(anggotaCsv);
                muatAnggota = true; // daftar kosong tetap sah (semua anggota dihapus)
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

        boolean muatPinjam = false;
        Path pinjamCsv = config.getPeminjamanCsv();
        if (Files.exists(pinjamCsv)) {
            try {
                pinjamRepo.muatDariCsv(pinjamCsv, anggotaRepo, bukuRepo);
                muatPinjam = true;
            } catch (IOException | IllegalArgumentException ignored) {
                muatPinjam = false;
            }
        }
        if (!muatPinjam) {
            Anggota andi = anggota.cari("AGT001");
            Anggota siti = anggota.cari("AGT002");
            Anggota budi = anggota.cari("AGT003");
            Anggota dewi = anggota.cari("AGT004");
            LocalDate hariIni = LocalDate.now();
            if (andi != null && buku.cari("B001") != null) {
                peminjaman.pinjam(andi.getId(), "B001", hariIni.minusDays(3));
            }
            if (andi != null && buku.cari("B003") != null) {
                peminjaman.pinjam(andi.getId(), "B003", hariIni.minusDays(1));
            }
            if (siti != null && buku.cari("B003") != null) {
                peminjaman.pinjam(siti.getId(), "B003", hariIni.minusDays(12)); // terlambat 5 hari
            }
            if (budi != null && buku.cari("B002") != null) {
                peminjaman.pinjam(budi.getId(), "B002", hariIni.minusDays(2));
            }
            if (dewi != null && buku.cari("B004") != null) {
                peminjaman.pinjam(dewi.getId(), "B004", hariIni.minusDays(1));
                peminjaman.kembalikan(dewi.getId(), "B004");
            }
        }

        boolean muatKunjungan = false;
        Path kunjunganCsv = config.getKunjunganCsv();
        if (Files.exists(kunjunganCsv)) {
            try {
                kunjunganRepo.muatDariCsv(kunjunganCsv);
                muatKunjungan = true;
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
