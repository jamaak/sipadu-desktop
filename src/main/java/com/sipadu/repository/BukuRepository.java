package com.sipadu.repository;

import com.sipadu.model.Buku;
import com.sipadu.service.PenyimpananCsv;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Repository data buku dengan dukungan persistensi otomatis ke berkas CSV.
 */
public class BukuRepository {
    public static final String HEADER_CSV = "id,judul,penulis,kategori,stok";

    private final Map<String, Buku> data = new LinkedHashMap<>();
    private final Path csvPath;

    public BukuRepository() {
        this(null);
    }

    public BukuRepository(Path csvPath) {
        this.csvPath = csvPath;
    }

    public Path getCsvPath() {
        return csvPath;
    }

    public void simpan(Buku buku) {
        if (buku == null) {
            throw new IllegalArgumentException("Data buku tidak boleh null.");
        }
        String id = buku.getId() == null ? "" : buku.getId().trim().toUpperCase();
        if (id.isEmpty()) {
            throw new IllegalArgumentException("ID buku tidak boleh kosong.");
        }
        data.put(id, buku);
        sinkronCsvJikaTerikat();
    }

    public Buku cari(String id) {
        return id == null ? null : data.get(id.trim().toUpperCase());
    }

    public List<Buku> semua() {
        return new ArrayList<>(data.values());
    }

    public int jumlah() {
        return data.size();
    }

    public void hapus(String id) {
        if (id == null) {
            return;
        }
        Buku dihapus = data.remove(id.trim().toUpperCase());
        if (dihapus != null) {
            sinkronCsvJikaTerikat();
        }
    }

    /** Menghasilkan ID buku berikutnya yang unik dengan format B###. */
    public String buatIdBerikutnya() {
        int maxUrut = 0;
        for (String id : data.keySet()) {
            if (id.startsWith("B") && id.length() > 1) {
                try {
                    int angka = Integer.parseInt(id.substring(1));
                    if (angka > maxUrut) {
                        maxUrut = angka;
                    }
                } catch (NumberFormatException ignored) {
                    // Abaikan ID dengan format non-angka setelah prefix B
                }
            }
        }
        return String.format("B%03d", maxUrut + 1);
    }

    /** Memuat seluruh data buku dari berkas CSV (mengganti data in-memory saat ini). */
    public void muatDariCsv(Path file) throws IOException {
        List<String> lines = PenyimpananCsv.bacaBaris(file);
        Map<String, Buku> baru = new LinkedHashMap<>();
        for (int i = 0; i < lines.size(); i++) {
            String raw = lines.get(i).trim();
            if (raw.isEmpty()) {
                continue;
            }
            List<String> kolom = PenyimpananCsv.parseBaris(raw);
            if (i == 0 && !kolom.isEmpty() && kolom.get(0).equalsIgnoreCase("id")) {
                continue;
            }
            if (kolom.size() < 2) {
                continue;
            }
            String id = kolom.get(0).trim().toUpperCase();
            String judul = kolom.get(1).trim();
            if (id.isEmpty() || judul.isEmpty()) {
                continue;
            }
            String penulis = kolom.size() > 2 ? kolom.get(2).trim() : "";
            String kategori = kolom.size() > 3 ? kolom.get(3).trim() : "";
            int stok = (kolom.size() > 4 && !kolom.get(4).isBlank())
                    ? Math.max(0, Integer.parseInt(kolom.get(4).trim()))
                    : 0;
            baru.put(id, new Buku(id, judul, penulis, kategori, stok));
        }
        data.clear();
        data.putAll(baru);
    }

    /** Menyimpan seluruh data buku ke berkas CSV dengan header standar. */
    public void simpanKeCsv(Path file) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(HEADER_CSV);
        for (Buku b : data.values()) {
            lines.add(PenyimpananCsv.baris(
                    b.getId(),
                    b.getJudul(),
                    b.getPenulis(),
                    b.getKategori(),
                    String.valueOf(b.getStok())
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
            throw new UncheckedIOException("Gagal menyimpan data buku ke CSV: " + csvPath, e);
        }
    }
}
