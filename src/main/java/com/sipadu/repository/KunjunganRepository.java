package com.sipadu.repository;

import com.sipadu.model.Kunjungan;
import com.sipadu.service.PenyimpananCsv;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Repository pencatatan kunjungan dengan deteksi duplikasi harian dan persistensi CSV.
 */
public class KunjunganRepository {
    public static final String HEADER_CSV = "waktu,nama,id_anggota";

    private final List<Kunjungan> data = new ArrayList<>();
    private final Set<String> indeksHarian = new HashSet<>();
    private final Path csvPath;

    public KunjunganRepository() {
        this(null);
    }

    /**
     * Membuat repository yang terikat ke berkas CSV.
     * Setiap pencatatan/penghapusan akan otomatis menyinkronkan ke berkas CSV tersebut.
     */
    public KunjunganRepository(Path csvPath) {
        this.csvPath = csvPath;
    }

    public Path getCsvPath() {
        return csvPath;
    }

    /** Menambahkan kunjungan baru. Melempar exception jika kunjungan duplikat di hari yang sama. */
    public void simpan(Kunjungan k) {
        if (k == null) {
            throw new IllegalArgumentException("Data kunjungan tidak boleh null.");
        }
        String kunci = k.getKunciHarian();
        if (indeksHarian.contains(kunci)) {
            String label = k.isAnggota()
                    ? k.getNama() + " (" + k.getIdAnggota() + ")"
                    : k.getNama() + " (Non-Anggota)";
            throw new IllegalArgumentException(
                    "Kunjungan duplikat: " + label + " sudah tercatat pada " + k.getTanggal() + ".");
        }
        data.add(k);
        indeksHarian.add(kunci);
        sinkronCsvJikaTerikat();
    }

    public boolean sudahBerkunjungPadaTanggal(String idAnggota, String nama, LocalDate tanggal) {
        if (tanggal == null) {
            return false;
        }
        String kunci = Kunjungan.buatKunciHarian(idAnggota, nama, tanggal);
        return indeksHarian.contains(kunci);
    }

    public List<Kunjungan> semua() {
        return new ArrayList<>(data);
    }

    public List<Kunjungan> cariBerdasarkanTanggal(LocalDate tanggal) {
        List<Kunjungan> hasil = new ArrayList<>();
        if (tanggal == null) {
            return hasil;
        }
        for (Kunjungan k : data) {
            if (k.getTanggal().equals(tanggal)) {
                hasil.add(k);
            }
        }
        return hasil;
    }

    public List<Kunjungan> cariBerdasarkanIdAnggota(String idAnggota) {
        List<Kunjungan> hasil = new ArrayList<>();
        if (idAnggota == null || idAnggota.isBlank()) {
            return hasil;
        }
        String norm = idAnggota.trim().toUpperCase();
        for (Kunjungan k : data) {
            if (k.isAnggota() && norm.equals(k.getIdAnggota())) {
                hasil.add(k);
            }
        }
        return hasil;
    }

    public boolean hapus(Kunjungan k) {
        if (k == null) {
            return false;
        }
        boolean removed = data.remove(k);
        if (removed) {
            bangunUlangIndeks();
            sinkronCsvJikaTerikat();
        }
        return removed;
    }

    public void hapusSemua() {
        data.clear();
        indeksHarian.clear();
        sinkronCsvJikaTerikat();
    }

    public int jumlah() {
        return data.size();
    }

    /** Memuat seluruh data kunjungan dari berkas CSV (mengabaikan baris duplikat pada hari yang sama). */
    public void muatDariCsv(Path file) throws IOException {
        List<String> lines = PenyimpananCsv.bacaBaris(file);
        List<Kunjungan> baru = new ArrayList<>();
        Set<String> indeksBaru = new HashSet<>();

        for (int i = 0; i < lines.size(); i++) {
            String raw = lines.get(i).trim();
            if (raw.isEmpty()) {
                continue;
            }
            List<String> kolom = PenyimpananCsv.parseBaris(raw);
            if (i == 0 && !kolom.isEmpty() && kolom.get(0).equalsIgnoreCase("waktu")) {
                continue;
            }
            if (kolom.size() < 2) {
                continue;
            }
            LocalDateTime waktu = LocalDateTime.parse(kolom.get(0).trim(), PenyimpananCsv.WAKTU);
            String nama = kolom.get(1).trim();
            String idAnggota = (kolom.size() > 2 && !kolom.get(2).isBlank()) ? kolom.get(2).trim() : null;
            Kunjungan k = new Kunjungan(nama, idAnggota, waktu);
            if (indeksBaru.add(k.getKunciHarian())) {
                baru.add(k);
            }
        }

        data.clear();
        data.addAll(baru);
        indeksHarian.clear();
        indeksHarian.addAll(indeksBaru);
    }

    /** Menyimpan seluruh data kunjungan ke berkas CSV dengan header standar. */
    public void simpanKeCsv(Path file) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(HEADER_CSV);
        for (Kunjungan k : data) {
            lines.add(PenyimpananCsv.baris(
                    k.getWaktu().format(PenyimpananCsv.WAKTU),
                    k.getNama(),
                    k.isAnggota() ? k.getIdAnggota() : ""
            ));
        }
        PenyimpananCsv.tulis(file, lines);
    }

    public void sinkronCsv() {
        sinkronCsvJikaTerikat();
    }

    private void bangunUlangIndeks() {
        indeksHarian.clear();
        for (Kunjungan k : data) {
            indeksHarian.add(k.getKunciHarian());
        }
    }

    private void sinkronCsvJikaTerikat() {
        if (csvPath == null) {
            return;
        }
        try {
            simpanKeCsv(csvPath);
        } catch (IOException e) {
            throw new UncheckedIOException("Gagal menyimpan data kunjungan ke CSV: " + csvPath, e);
        }
    }
}
