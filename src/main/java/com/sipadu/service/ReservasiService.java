package com.sipadu.service;

import com.sipadu.model.Anggota;
import com.sipadu.model.Buku;
import com.sipadu.repository.AnggotaRepository;
import com.sipadu.repository.BukuRepository;
import com.sipadu.repository.PeminjamanRepository;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Antrean reservasi buku (siapa cepat dia dapat), disimpan di reservasi.csv. */
public class ReservasiService {
    public record Reservasi(String idAnggota, String idBuku, LocalDate tanggal) {
    }

    private final Path berkas;
    private final AnggotaRepository anggotaRepo;
    private final BukuRepository bukuRepo;
    private final PeminjamanRepository pinjamRepo;
    private final List<Reservasi> data = new ArrayList<>();

    public ReservasiService(Path berkas, AnggotaRepository anggotaRepo, BukuRepository bukuRepo,
                            PeminjamanRepository pinjamRepo) {
        this.berkas = berkas;
        this.anggotaRepo = anggotaRepo;
        this.bukuRepo = bukuRepo;
        this.pinjamRepo = pinjamRepo;
        muat();
    }

    public List<Reservasi> semua() {
        data.removeIf(r -> anggotaRepo.cari(r.idAnggota()) == null || bukuRepo.cari(r.idBuku()) == null);
        return List.copyOf(data);
    }

    public List<Reservasi> antrean(String idBuku) {
        return semua().stream().filter(r -> r.idBuku().equalsIgnoreCase(idBuku)).toList();
    }

    /** Benar jika semua stok sudah habis atau sudah menjadi jatah antrean. */
    public boolean perluReservasi(Buku b) {
        return b.getStok() <= antrean(b.getId()).size();
    }

    /** Menambah ke antrean dan mengembalikan nomor urutnya. */
    public int reservasi(String idAnggota, String idBuku) {
        Anggota a = anggotaRepo.cari(idAnggota == null ? "" : idAnggota.trim());
        if (a == null) {
            throw new IllegalArgumentException("ID anggota tidak ditemukan.");
        }
        Buku b = bukuRepo.cari(idBuku);
        if (b == null) {
            throw new IllegalArgumentException("Buku tidak ditemukan.");
        }
        if (a.isBlacklist() || !a.isAktif()) {
            throw new IllegalStateException("Anggota blacklist atau nonaktif tidak bisa reservasi.");
        }
        if (pinjamRepo.cariAktif(a.getId(), b.getId()) != null) {
            throw new IllegalStateException("Anggota sedang meminjam buku ini.");
        }
        if (antrean(b.getId()).stream().anyMatch(r -> r.idAnggota().equals(a.getId()))) {
            throw new IllegalStateException("Anggota sudah ada di antrean buku ini.");
        }
        if (!perluReservasi(b)) {
            throw new IllegalStateException("Stok masih tersedia, silakan pinjam lewat Admin.");
        }
        data.add(new Reservasi(a.getId(), b.getId(), LocalDate.now()));
        simpan();
        return antrean(b.getId()).size();
    }

    public void hapus(String idAnggota, String idBuku) {
        if (data.removeIf(r -> r.idAnggota().equals(idAnggota) && r.idBuku().equals(idBuku))) {
            simpan();
        }
    }

    /** Anggota boleh meminjam bila stok mencukupi setelah jatah antrean di depannya. */
    boolean bolehPinjam(String idAnggota, Buku b) {
        List<Reservasi> q = antrean(b.getId());
        int posisi = q.size();
        for (int i = 0; i < q.size(); i++) {
            if (q.get(i).idAnggota().equals(idAnggota)) {
                posisi = i;
            }
        }
        return b.getStok() > posisi;
    }

    private void muat() {
        if (!Files.exists(berkas)) {
            return;
        }
        try {
            for (String baris : Files.readAllLines(berkas, StandardCharsets.UTF_8)) {
                String[] k = baris.split(",");
                if (k.length == 3 && !k[0].equals("id_anggota")) {
                    data.add(new Reservasi(k[0], k[1], LocalDate.parse(k[2])));
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void simpan() {
        List<String> baris = new ArrayList<>(List.of("id_anggota,id_buku,tanggal"));
        data.forEach(r -> baris.add(r.idAnggota() + "," + r.idBuku() + "," + r.tanggal()));
        try {
            if (berkas.getParent() != null) {
                Files.createDirectories(berkas.getParent());
            }
            Files.write(berkas, baris, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
