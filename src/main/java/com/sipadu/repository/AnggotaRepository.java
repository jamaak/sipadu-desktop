package com.sipadu.repository;

import com.sipadu.model.Anggota;
import com.sipadu.model.Anggota.StatusAnggota;
import com.sipadu.service.PenyimpananCsv;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Repository data anggota dengan dukungan CRUD penuh dan persistensi berkas CSV.
 */
public class AnggotaRepository {
    public static final String HEADER_CSV = "id,nama,alamat,telepon,tanggal_daftar,status";

    private final Map<String, Anggota> data = new LinkedHashMap<>();
    private final Path csvPath;

    public AnggotaRepository() {
        this(null);
    }

    /**
     * Membuat repository yang terikat ke berkas CSV.
     * Setiap operasi tambah/ubah/hapus/simpan akan otomatis menyinkronkan ke berkas CSV tersebut.
     */
    public AnggotaRepository(Path csvPath) {
        this.csvPath = csvPath;
    }

    public Path getCsvPath() {
        return csvPath;
    }

    /** Menyimpan anggota (menambah jika ID belum ada, menimpa jika sudah ada). */
    public void simpan(Anggota anggota) {
        if (anggota == null) {
            throw new IllegalArgumentException("Data anggota tidak boleh null.");
        }
        String id = Anggota.normalisasiId(anggota.getId());
        if (!Anggota.isIdValid(id)) {
            throw new IllegalArgumentException("Format ID anggota tidak valid: '" + anggota.getId()
                    + "'. Gunakan format AGT001.");
        }
        if (anggota.getNama() == null || anggota.getNama().isBlank()) {
            throw new IllegalArgumentException("Nama anggota tidak boleh kosong.");
        }
        anggota.setId(id);
        data.put(id, anggota);
        sinkronCsvJikaTerikat();
    }

    /** Menambah anggota baru. Gagal jika ID sudah terdaftar atau tidak valid. */
    public Anggota tambah(Anggota anggota) {
        if (anggota == null) {
            throw new IllegalArgumentException("Data anggota tidak boleh null.");
        }
        String id = Anggota.normalisasiId(anggota.getId());
        if (!Anggota.isIdValid(id)) {
            throw new IllegalArgumentException("Format ID anggota tidak valid: '" + anggota.getId()
                    + "'. Gunakan format AGT001.");
        }
        if (data.containsKey(id)) {
            throw new IllegalArgumentException("ID anggota sudah terdaftar: " + id);
        }
        if (anggota.getNama() == null || anggota.getNama().isBlank()) {
            throw new IllegalArgumentException("Nama anggota tidak boleh kosong.");
        }
        anggota.setId(id);
        data.put(id, anggota);
        sinkronCsvJikaTerikat();
        return anggota;
    }

    /** Mengubah data anggota yang sudah ada berdasarkan ID. */
    public Anggota ubah(Anggota anggota) {
        if (anggota == null) {
            throw new IllegalArgumentException("Data anggota tidak boleh null.");
        }
        String id = Anggota.normalisasiId(anggota.getId());
        if (!data.containsKey(id)) {
            throw new IllegalArgumentException("Anggota dengan ID " + id + " tidak ditemukan.");
        }
        if (anggota.getNama() == null || anggota.getNama().isBlank()) {
            throw new IllegalArgumentException("Nama anggota tidak boleh kosong.");
        }
        anggota.setId(id);
        data.put(id, anggota);
        sinkronCsvJikaTerikat();
        return anggota;
    }

    /** Menghapus anggota berdasarkan ID. Mengembalikan true jika data ditemukan & dihapus. */
    public boolean hapus(String id) {
        String norm = Anggota.normalisasiId(id);
        Anggota dihapus = data.remove(norm);
        if (dihapus != null) {
            sinkronCsvJikaTerikat();
            return true;
        }
        return false;
    }

    public boolean ada(String id) {
        String norm = Anggota.normalisasiId(id);
        return !norm.isEmpty() && data.containsKey(norm);
    }

    public Anggota cari(String id) {
        String norm = Anggota.normalisasiId(id);
        return norm.isEmpty() ? null : data.get(norm);
    }

    public Anggota cariByNama(String nama) {
        if (nama == null || nama.isBlank()) {
            return null;
        }
        String target = nama.trim();
        for (Anggota a : data.values()) {
            if (a.getNama().equalsIgnoreCase(target)) {
                return a;
            }
        }
        return null;
    }

    public List<Anggota> semua() {
        return new ArrayList<>(data.values());
    }

    public int jumlah() {
        return data.size();
    }

    public void hapusSemua() {
        data.clear();
        sinkronCsvJikaTerikat();
    }

    /** Menghasilkan ID anggota berikutnya yang unik dengan format AGT###. */
    public String buatIdBerikutnya() {
        return buatIdBerikutnya(List.of());
    }

    /** Sama seperti di atas, tetapi juga melewati ID lama yang masih tercatat di riwayat. */
    public String buatIdBerikutnya(Collection<String> idRiwayat) {
        List<String> terpakai = new ArrayList<>(data.keySet());
        for (String id : idRiwayat) {
            terpakai.add(Anggota.normalisasiId(id));
        }
        int maxUrut = 0;
        for (String id : terpakai) {
            if (id.startsWith("AGT") && id.length() > 3) {
                try {
                    int angka = Integer.parseInt(id.substring(3));
                    if (angka > maxUrut) {
                        maxUrut = angka;
                    }
                } catch (NumberFormatException ignored) {
                    // Abaikan ID dengan format non-angka setelah prefix AGT
                }
            }
        }
        return String.format("AGT%03d", maxUrut + 1);
    }

    /** Memuat seluruh data anggota dari berkas CSV (mengganti data in-memory saat ini). */
    public void muatDariCsv(Path file) throws IOException {
        List<String> lines = PenyimpananCsv.bacaBaris(file);
        Map<String, Anggota> baru = new LinkedHashMap<>();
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
            String id = Anggota.normalisasiId(kolom.get(0));
            if (!Anggota.isIdValid(id)) {
                throw new IllegalArgumentException(
                        "Baris " + (i + 1) + " pada CSV anggota memiliki ID tidak valid: '" + kolom.get(0) + "'.");
            }
            String nama = kolom.get(1).trim();
            if (nama.isEmpty()) {
                throw new IllegalArgumentException(
                        "Baris " + (i + 1) + " pada CSV anggota memiliki nama kosong.");
            }
            String alamat = kolom.size() > 2 ? kolom.get(2).trim() : "";
            String telepon = kolom.size() > 3 ? kolom.get(3).trim() : "";
            LocalDate tanggalDaftar = (kolom.size() > 4 && !kolom.get(4).isBlank())
                    ? LocalDate.parse(kolom.get(4).trim(), PenyimpananCsv.TGL)
                    : LocalDate.now();
            StatusAnggota status = (kolom.size() > 5 && !kolom.get(5).isBlank())
                    ? StatusAnggota.dariString(kolom.get(5))
                    : StatusAnggota.AKTIF;

            Anggota a = new Anggota(id, nama, alamat, telepon, tanggalDaftar, status);
            baru.put(id, a);
        }
        data.clear();
        data.putAll(baru);
    }

    /** Menyimpan seluruh data anggota ke berkas CSV dengan header standar. */
    public void simpanKeCsv(Path file) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(HEADER_CSV);
        for (Anggota a : data.values()) {
            lines.add(PenyimpananCsv.baris(
                    a.getId(),
                    a.getNama(),
                    a.getAlamat(),
                    a.getTelepon(),
                    a.getTanggalDaftar().format(PenyimpananCsv.TGL),
                    a.getStatus().name()
            ));
        }
        PenyimpananCsv.tulis(file, lines);
    }

    /** Menyinkronkan perubahan ke csvPath apabila repository dibuat dengan berkas CSV terikat. */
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
            throw new UncheckedIOException("Gagal menyimpan data anggota ke CSV: " + csvPath, e);
        }
    }
}
