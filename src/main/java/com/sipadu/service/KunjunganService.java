package com.sipadu.service;

import com.sipadu.model.Anggota;
import com.sipadu.model.Anggota.StatusAnggota;
import com.sipadu.model.Kunjungan;
import com.sipadu.repository.AnggotaRepository;
import com.sipadu.repository.KunjunganRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Service pencatatan kunjungan dengan validasi status anggota dan pencegahan duplikasi harian.
 */
public class KunjunganService {
    private final KunjunganRepository repo;
    private final AnggotaRepository anggotaRepo;

    public KunjunganService(KunjunganRepository repo, AnggotaRepository anggotaRepo) {
        this.repo = repo;
        this.anggotaRepo = anggotaRepo;
    }

    /** Input bisa ID Anggota atau nama. Jika tidak cocok dengan anggota, dicatat sebagai non-anggota. */
    public Kunjungan catat(String input) {
        return catat(input, LocalDateTime.now());
    }

    /** Mencatat kunjungan pada waktu tertentu (berguna untuk pengujian & impor). */
    public Kunjungan catat(String input, LocalDateTime waktu) {
        if (input == null || input.isBlank()) {
            throw new IllegalArgumentException("Nama/ID tidak boleh kosong.");
        }
        if (waktu == null) {
            throw new IllegalArgumentException("Waktu kunjungan tidak boleh null.");
        }
        String bersih = input.trim();
        Anggota a = anggotaRepo.cari(bersih);
        if (a == null) {
            a = anggotaRepo.cariByNama(bersih);
        }

        if (a != null && a.getStatus() == StatusAnggota.NONAKTIF) {
            throw new IllegalArgumentException("Anggota " + a.getId() + " (" + a.getNama()
                    + ") berstatus NONAKTIF dan tidak dapat mencatat kunjungan.");
        }

        Kunjungan k = (a != null)
                ? new Kunjungan(a.getNama(), a.getId(), waktu)
                : new Kunjungan(bersih, null, waktu);

        repo.simpan(k);
        return k;
    }

    public boolean sudahBerkunjungHariIni(String input) {
        return sudahBerkunjungPadaTanggal(input, LocalDate.now());
    }

    public boolean sudahBerkunjungPadaTanggal(String input, LocalDate tanggal) {
        if (input == null || input.isBlank() || tanggal == null) {
            return false;
        }
        String bersih = input.trim();
        Anggota a = anggotaRepo.cari(bersih);
        if (a == null) {
            a = anggotaRepo.cariByNama(bersih);
        }
        return (a != null)
                ? repo.sudahBerkunjungPadaTanggal(a.getId(), a.getNama(), tanggal)
                : repo.sudahBerkunjungPadaTanggal(null, bersih, tanggal);
    }

    public List<Kunjungan> semua() {
        return repo.semua();
    }

    public List<Kunjungan> kunjunganHariIni() {
        return repo.cariBerdasarkanTanggal(LocalDate.now());
    }
}
