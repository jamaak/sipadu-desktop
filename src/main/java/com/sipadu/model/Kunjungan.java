package com.sipadu.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

public class Kunjungan {
    private final String nama;
    private final String idAnggota; // null jika non-anggota
    private final LocalDateTime waktu;

    public Kunjungan(String nama, String idAnggota, LocalDateTime waktu) {
        if (nama == null || nama.isBlank()) {
            throw new IllegalArgumentException("Nama pengunjung tidak boleh kosong.");
        }
        if (waktu == null) {
            throw new IllegalArgumentException("Waktu kunjungan tidak boleh null.");
        }
        this.nama = nama.trim();
        this.idAnggota = (idAnggota == null || idAnggota.isBlank())
                ? null
                : Anggota.normalisasiId(idAnggota);
        this.waktu = waktu;
    }

    public String getNama() {
        return nama;
    }

    public String getIdAnggota() {
        return idAnggota;
    }

    public LocalDateTime getWaktu() {
        return waktu;
    }

    public LocalDate getTanggal() {
        return waktu.toLocalDate();
    }

    public boolean isAnggota() {
        return idAnggota != null;
    }

    /**
     * Kunci unik harian untuk mendeteksi duplikasi kunjungan pada tanggal yang sama.
     * Anggota dibedakan berdasarkan ID anggota; non-anggota berdasarkan nama (case-insensitive).
     */
    public String getKunciHarian() {
        return buatKunciHarian(idAnggota, nama, getTanggal());
    }

    public static String buatKunciHarian(String idAnggota, String nama, LocalDate tanggal) {
        String idNorm = (idAnggota == null || idAnggota.isBlank()) ? null : Anggota.normalisasiId(idAnggota);
        String identitas = idNorm != null
                ? "AGT:" + idNorm
                : "NON:" + (nama == null ? "" : nama.trim().toLowerCase());
        return tanggal + "|" + identitas;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Kunjungan other)) return false;
        return Objects.equals(nama, other.nama)
                && Objects.equals(idAnggota, other.idAnggota)
                && Objects.equals(waktu, other.waktu);
    }

    @Override
    public int hashCode() {
        return Objects.hash(nama, idAnggota, waktu);
    }

    @Override
    public String toString() {
        return "Kunjungan{nama='" + nama + "', idAnggota='" + (idAnggota == null ? "NON-ANGGOTA" : idAnggota)
                + "', waktu=" + waktu + '}';
    }
}
