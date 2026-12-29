package com.sipadu.service;

import com.sipadu.repository.AnggotaRepository;
import com.sipadu.repository.BukuRepository;
import com.sipadu.repository.KunjunganRepository;
import com.sipadu.repository.PeminjamanRepository;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Pengelola ekspor dan impor berkas CSV (UTF-8, kompatibel RFC 4180).
 * Mendukung penyimpanan persisten untuk data anggota, kunjungan, buku, dan peminjaman.
 */
public class PenyimpananCsv {
    public static final DateTimeFormatter TGL = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    public static final DateTimeFormatter WAKTU = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final BukuRepository buku;
    private final AnggotaRepository anggota;
    private final PeminjamanRepository peminjaman;
    private final KunjunganRepository kunjungan;

    public PenyimpananCsv(BukuRepository buku, AnggotaRepository anggota,
                          PeminjamanRepository peminjaman, KunjunganRepository kunjungan) {
        this.buku = buku;
        this.anggota = anggota;
        this.peminjaman = peminjaman;
        this.kunjungan = kunjungan;
    }

    /** Menulis buku.csv, anggota.csv, peminjaman.csv, kunjungan.csv ke folder yang dipilih. */
    public void eksporSemua(Path folder) throws IOException {
        Files.createDirectories(folder);
        buku.simpanKeCsv(folder.resolve("buku.csv"));
        anggota.simpanKeCsv(folder.resolve("anggota.csv"));
        peminjaman.simpanKeCsv(folder.resolve("peminjaman.csv"));
        kunjungan.simpanKeCsv(folder.resolve("kunjungan.csv"));
    }

    /** Memuat seluruh berkas CSV (buku, anggota, peminjaman, kunjungan) dari folder jika tersedia. */
    public void muatSemua(Path folder) throws IOException {
        Path fileBuku = folder.resolve("buku.csv");
        if (Files.exists(fileBuku)) {
            buku.muatDariCsv(fileBuku);
        }
        Path fileAnggota = folder.resolve("anggota.csv");
        if (Files.exists(fileAnggota)) {
            anggota.muatDariCsv(fileAnggota);
        }
        Path filePeminjaman = folder.resolve("peminjaman.csv");
        if (Files.exists(filePeminjaman)) {
            peminjaman.muatDariCsv(filePeminjaman, anggota, buku);
        }
        Path fileKunjungan = folder.resolve("kunjungan.csv");
        if (Files.exists(fileKunjungan)) {
            kunjungan.muatDariCsv(fileKunjungan);
        }
    }

    /** Memuat anggota.csv dan kunjungan.csv dari folder jika berkas tersedia. */
    public void muatAnggotaDanKunjungan(Path folder) throws IOException {
        Path fileAnggota = folder.resolve("anggota.csv");
        if (Files.exists(fileAnggota)) {
            anggota.muatDariCsv(fileAnggota);
        }
        Path fileKunjungan = folder.resolve("kunjungan.csv");
        if (Files.exists(fileKunjungan)) {
            kunjungan.muatDariCsv(fileKunjungan);
        }
    }

    public void simpanBuku(Path berkas) throws IOException {
        buku.simpanKeCsv(berkas);
    }

    public void muatBuku(Path berkas) throws IOException {
        buku.muatDariCsv(berkas);
    }

    public void simpanAnggota(Path berkas) throws IOException {
        anggota.simpanKeCsv(berkas);
    }

    public void muatAnggota(Path berkas) throws IOException {
        anggota.muatDariCsv(berkas);
    }

    public void simpanPeminjaman(Path berkas) throws IOException {
        peminjaman.simpanKeCsv(berkas);
    }

    public void muatPeminjaman(Path berkas) throws IOException {
        peminjaman.muatDariCsv(berkas, anggota, buku);
    }

    public void simpanKunjungan(Path berkas) throws IOException {
        kunjungan.simpanKeCsv(berkas);
    }

    public void muatKunjungan(Path berkas) throws IOException {
        kunjungan.muatDariCsv(berkas);
    }

    public void eksporPeminjaman(Path berkas) throws IOException {
        peminjaman.simpanKeCsv(berkas);
    }

    public void tulisBaris(Path berkas, List<String> baris) throws IOException {
        tulis(berkas, baris);
    }

    /** Memformat array nilai menjadi satu baris CSV yang aman (quoting RFC 4180). */
    public static String baris(String... nilai) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < nilai.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            String v = nilai[i] == null ? "" : nilai[i];
            if (v.contains(",") || v.contains("\"") || v.contains("\n") || v.contains("\r")) {
                v = "\"" + v.replace("\"", "\"\"") + "\"";
            }
            sb.append(v);
        }
        return sb.toString();
    }

    /** Mem-parse satu baris CSV menjadi daftar kolom (mendukung tanda kutip ganda & koma di dalam field). */
    public static List<String> parseBaris(String line) {
        List<String> hasil = new ArrayList<>();
        if (line == null) {
            return hasil;
        }
        StringBuilder saatIni = new StringBuilder();
        boolean dalamKutip = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (dalamKutip) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        saatIni.append('"');
                        i++;
                    } else {
                        dalamKutip = false;
                    }
                } else {
                    saatIni.append(c);
                }
            } else {
                if (c == '"') {
                    dalamKutip = true;
                } else if (c == ',') {
                    hasil.add(saatIni.toString());
                    saatIni.setLength(0);
                } else {
                    saatIni.append(c);
                }
            }
        }
        hasil.add(saatIni.toString());
        return hasil;
    }

    public static void tulis(Path berkas, List<String> baris) throws IOException {
        Path parent = berkas.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.write(berkas, baris, StandardCharsets.UTF_8);
    }

    public static List<String> bacaBaris(Path berkas) throws IOException {
        if (!Files.exists(berkas)) {
            return new ArrayList<>();
        }
        return Files.readAllLines(berkas, StandardCharsets.UTF_8);
    }
}
