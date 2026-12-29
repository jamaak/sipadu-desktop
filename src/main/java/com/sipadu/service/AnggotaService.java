package com.sipadu.service;

import com.sipadu.model.Anggota;
import com.sipadu.model.Anggota.StatusAnggota;
import com.sipadu.repository.AnggotaRepository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;

/**
 * Service manajemen anggota dengan validasi ID, validasi status, CRUD penuh, dan sinkronisasi CSV.
 */
public class AnggotaService {
    private final AnggotaRepository repo;

    private Supplier<Collection<String>> idRiwayat = List::of;

    /** Sumber ID yang masih tercatat di riwayat, agar tidak diberikan ke anggota baru. */
    public void setIdRiwayat(Supplier<Collection<String>> idRiwayat) {
        this.idRiwayat = idRiwayat;
    }

    public AnggotaService(AnggotaRepository repo) {
        this.repo = repo;
    }

    public Anggota daftar(String nama) {
        return daftar(nama, "", "");
    }

    public Anggota daftar(String nama, String alamat, String telepon) {
        if (nama == null || nama.isBlank()) {
            throw new IllegalArgumentException("Nama tidak boleh kosong.");
        }
        String idBaru = repo.buatIdBerikutnya(idRiwayat.get());
        Anggota a = new Anggota(idBaru, nama.trim(), alamat, telepon, LocalDate.now(), StatusAnggota.AKTIF);
        repo.tambah(a);
        return a;
    }

    /** Menambah anggota dengan ID tertentu (memvalidasi format & keunikan ID). */
    public Anggota tambah(Anggota anggota) {
        if (anggota == null) {
            throw new IllegalArgumentException("Data anggota tidak boleh null.");
        }
        validasiId(anggota.getId());
        return repo.tambah(anggota);
    }

    /** Mengubah data lengkap anggota berdasarkan ID. */
    public Anggota ubah(String id, String nama, String alamat, String telepon, StatusAnggota status) {
        Anggota a = wajibAda(id);
        if (nama == null || nama.isBlank()) {
            throw new IllegalArgumentException("Nama tidak boleh kosong.");
        }
        if (status == null) {
            throw new IllegalArgumentException("Status anggota tidak boleh null.");
        }
        a.setNama(nama);
        a.setAlamat(alamat);
        a.setTelepon(telepon);
        a.setStatus(status);
        repo.ubah(a);
        return a;
    }

    /** Menghapus anggota berdasarkan ID. Mengembalikan true jika berhasil dihapus. */
    public boolean hapus(String id) {
        validasiId(id);
        return repo.hapus(id);
    }

    public Anggota cari(String id) {
        return repo.cari(id);
    }

    public List<Anggota> semua() {
        return repo.semua();
    }

    /** Memvalidasi format ID anggota (mis. AGT001) dan mengembalikan versi ternormalisasi. */
    public String validasiId(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("ID anggota tidak boleh kosong.");
        }
        String norm = Anggota.normalisasiId(id);
        if (!Anggota.isIdValid(norm)) {
            throw new IllegalArgumentException(
                    "Format ID anggota tidak valid: '" + id + "'. Gunakan format AGT001.");
        }
        return norm;
    }

    /** Memastikan anggota dengan ID valid ada di repository. */
    public Anggota wajibAda(String id) {
        String norm = validasiId(id);
        Anggota a = repo.cari(norm);
        if (a == null) {
            throw new IllegalArgumentException("Anggota dengan ID " + norm + " tidak ditemukan.");
        }
        return a;
    }

    /** Memvalidasi bahwa anggota ada dan berstatus AKTIF (bukan NONAKTIF atau BLACKLIST). */
    public Anggota validasiStatusAktif(String id) {
        Anggota a = wajibAda(id);
        if (a.getStatus() == StatusAnggota.BLACKLIST) {
            throw new IllegalArgumentException("Anggota " + a.getId() + " (" + a.getNama()
                    + ") sedang dalam status BLACKLIST.");
        }
        if (a.getStatus() == StatusAnggota.NONAKTIF) {
            throw new IllegalArgumentException("Anggota " + a.getId() + " (" + a.getNama()
                    + ") sedang dalam status NONAKTIF.");
        }
        return a;
    }

    public void ubahStatus(String id, StatusAnggota status) {
        Anggota a = wajibAda(id);
        a.setStatus(status);
        repo.ubah(a);
    }

    public void setBlacklist(String id, boolean blacklist) {
        Anggota a = wajibAda(id);
        a.setBlacklist(blacklist);
        repo.ubah(a);
    }

    public void cabutBlacklist(String id) {
        Anggota a = wajibAda(id);
        a.setBlacklist(false);
        repo.ubah(a);
    }
}
