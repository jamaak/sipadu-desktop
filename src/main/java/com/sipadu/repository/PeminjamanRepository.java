package com.sipadu.repository;

import com.sipadu.model.Anggota;
import com.sipadu.model.Buku;
import com.sipadu.model.Peminjaman;
import com.sipadu.service.PeminjamanService;
import com.sipadu.service.PenyimpananCsv;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Repository data peminjaman dengan dukungan persistensi otomatis ke berkas CSV.
 */
public class PeminjamanRepository {
    public static final String HEADER_CSV = "no,id_anggota,nama,id_buku,judul,tgl_pinjam,jatuh_tempo,tgl_kembali,denda";

    private final List<Peminjaman> data = new ArrayList<>();
    private final Path csvPath;

    public PeminjamanRepository() {
        this(null);
    }

    public PeminjamanRepository(Path csvPath) {
        this.csvPath = csvPath;
    }

    public Path getCsvPath() {
        return csvPath;
    }

    public void simpan(Peminjaman p) {
        if (p == null) {
            throw new IllegalArgumentException("Data peminjaman tidak boleh null.");
        }
        data.add(p);
        sinkronCsvJikaTerikat();
    }

    public List<Peminjaman> semua() {
        return new ArrayList<>(data);
    }

    public int jumlah() {
        return data.size();
    }

    /** Menghasilkan nomor ID transaksi peminjaman berikutnya. */
    public int buatIdBerikutnya() {
        int maxId = 0;
        for (Peminjaman p : data) {
            if (p.getId() > maxId) {
                maxId = p.getId();
            }
        }
        return maxId + 1;
    }

    public Peminjaman cariAktif(String idAnggota, String idBuku) {
        for (Peminjaman p : data) {
            if (p.isAktif()
                    && p.getAnggota().getId().equalsIgnoreCase(idAnggota)
                    && p.getBuku().getId().equalsIgnoreCase(idBuku)) {
                return p;
            }
        }
        return null;
    }

    public int jumlahAktif(String idAnggota) {
        int n = 0;
        for (Peminjaman p : data) {
            if (p.isAktif() && p.getAnggota().getId().equalsIgnoreCase(idAnggota)) {
                n++;
            }
        }
        return n;
    }

    public boolean adaAktifUntukBuku(String idBuku) {
        for (Peminjaman p : data) {
            if (p.isAktif() && p.getBuku().getId().equalsIgnoreCase(idBuku)) {
                return true;
            }
        }
        return false;
    }

    /** Memuat seluruh data peminjaman dari berkas CSV dan menautkannya ke anggota & buku. */
    public void muatDariCsv(Path file, AnggotaRepository anggotaRepo, BukuRepository bukuRepo) throws IOException {
        List<String> lines = PenyimpananCsv.bacaBaris(file);
        List<Peminjaman> baru = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            String raw = lines.get(i).trim();
            if (raw.isEmpty()) {
                continue;
            }
            List<String> kolom = PenyimpananCsv.parseBaris(raw);
            if (i == 0 && !kolom.isEmpty() && kolom.get(0).equalsIgnoreCase("no")) {
                continue;
            }
            if (kolom.size() < 7) {
                continue;
            }
            int id = Integer.parseInt(kolom.get(0).trim());
            String idAnggota = Anggota.normalisasiId(kolom.get(1));
            String namaSnapshot = kolom.get(2).trim();
            String idBuku = kolom.get(3).trim().toUpperCase();
            String judulSnapshot = kolom.get(4).trim();
            LocalDate tglPinjam = LocalDate.parse(kolom.get(5).trim(), PenyimpananCsv.TGL);
            LocalDate tglJatuhTempo = LocalDate.parse(kolom.get(6).trim(), PenyimpananCsv.TGL);
            LocalDate tglKembali = (kolom.size() > 7 && !kolom.get(7).isBlank())
                    ? LocalDate.parse(kolom.get(7).trim(), PenyimpananCsv.TGL)
                    : null;
            int denda = (kolom.size() > 8 && !kolom.get(8).isBlank())
                    ? Math.max(0, Integer.parseInt(kolom.get(8).trim()))
                    : 0;

            Anggota anggota = anggotaRepo != null ? anggotaRepo.cari(idAnggota) : null;
            if (anggota == null) {
                anggota = new Anggota(idAnggota, namaSnapshot.isEmpty() ? idAnggota : namaSnapshot);
            }
            Buku buku = bukuRepo != null ? bukuRepo.cari(idBuku) : null;
            if (buku == null) {
                buku = new Buku(idBuku, judulSnapshot.isEmpty() ? idBuku : judulSnapshot, "-", "Umum", 0);
            }
            baru.add(new Peminjaman(id, anggota, buku, tglPinjam, tglJatuhTempo, tglKembali,
                    tglKembali == null ? 0 : denda));
        }
        data.clear();
        data.addAll(baru);
    }

    /** Menyimpan seluruh data peminjaman ke berkas CSV dengan header standar. */
    public void simpanKeCsv(Path file) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(HEADER_CSV);
        for (Peminjaman x : data) {
            lines.add(PenyimpananCsv.baris(
                    String.valueOf(x.getId()),
                    x.getAnggota().getId(),
                    x.getAnggota().getNama(),
                    x.getBuku().getId(),
                    x.getBuku().getJudul(),
                    x.getTglPinjam().format(PenyimpananCsv.TGL),
                    x.getTglJatuhTempo().format(PenyimpananCsv.TGL),
                    x.getTglKembali() == null ? "" : x.getTglKembali().format(PenyimpananCsv.TGL),
                    String.valueOf(PeminjamanService.estimasiDenda(x))
            ));
        }
        PenyimpananCsv.tulis(file, lines);
    }

    public void sinkronCsv() {
        sinkronCsvJikaTerikat();
    }

    private void sinkronCsvJikaTerikat() {
        if (csvPath == null) {
            return;
        }
        try {
            simpanKeCsv(csvPath);
        } catch (IOException e) {
            throw new UncheckedIOException("Gagal menyimpan data peminjaman ke CSV: " + csvPath, e);
        }
    }
}
