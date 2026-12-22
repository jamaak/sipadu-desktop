package com.sipadu.service;

import com.sipadu.model.Anggota;
import com.sipadu.model.Buku;
import com.sipadu.model.Kunjungan;
import com.sipadu.model.Peminjaman;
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
 * BONUS: menyimpan data in-memory ke berkas CSV. Data utama tetap berada di List/Map
 * (repository) dan boleh hilang saat aplikasi ditutup; ekspor ini bersifat opsional.
 */
public class PenyimpananCsv {
    private static final DateTimeFormatter TGL = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter WAKTU = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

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
        List<String> b = new ArrayList<>();
        b.add("id,judul,penulis,kategori,stok");
        for (Buku x : buku.semua()) {
            b.add(baris(x.getId(), x.getJudul(), x.getPenulis(), x.getKategori(), String.valueOf(x.getStok())));
        }
        tulis(folder.resolve("buku.csv"), b);

        List<String> a = new ArrayList<>();
        a.add("id,nama,alamat,telepon,tanggal_daftar,status");
        for (Anggota x : anggota.semua()) {
            a.add(baris(x.getId(), x.getNama(), x.getAlamat(), x.getTelepon(),
                    x.getTanggalDaftar().format(TGL), x.isBlacklist() ? "BLACKLIST" : "AKTIF"));
        }
        tulis(folder.resolve("anggota.csv"), a);

        tulis(folder.resolve("peminjaman.csv"), peminjamanCsv());

        List<String> k = new ArrayList<>();
        k.add("waktu,nama,id_anggota");
        for (Kunjungan x : kunjungan.semua()) {
            k.add(baris(x.getWaktu().format(WAKTU), x.getNama(), x.isAnggota() ? x.getIdAnggota() : ""));
        }
        tulis(folder.resolve("kunjungan.csv"), k);
    }

    public void eksporPeminjaman(Path berkas) throws IOException {
        tulis(berkas, peminjamanCsv());
    }

    public void tulisBaris(Path berkas, List<String> baris) throws IOException {
        tulis(berkas, baris);
    }

    private List<String> peminjamanCsv() {
        List<String> p = new ArrayList<>();
        p.add("no,id_anggota,nama,id_buku,judul,tgl_pinjam,jatuh_tempo,tgl_kembali,denda");
        for (Peminjaman x : peminjaman.semua()) {
            p.add(baris(String.valueOf(x.getId()), x.getAnggota().getId(), x.getAnggota().getNama(),
                    x.getBuku().getId(), x.getBuku().getJudul(), x.getTglPinjam().format(TGL),
                    x.getTglJatuhTempo().format(TGL),
                    x.getTglKembali() == null ? "" : x.getTglKembali().format(TGL),
                    String.valueOf(PeminjamanService.estimasiDenda(x))));
        }
        return p;
    }

    public static String baris(String... nilai) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < nilai.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            String v = nilai[i] == null ? "" : nilai[i];
            if (v.contains(",") || v.contains("\"") || v.contains("\n")) {
                v = "\"" + v.replace("\"", "\"\"") + "\"";
            }
            sb.append(v);
        }
        return sb.toString();
    }

    private static void tulis(Path berkas, List<String> baris) throws IOException {
        Files.write(berkas, baris, StandardCharsets.UTF_8);
    }
}
