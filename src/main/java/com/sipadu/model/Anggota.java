package com.sipadu.model;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.regex.Pattern;

public class Anggota extends Pengguna {
    public static final int MAX_PINJAM = 3;
    private static final Pattern POLA_ID = Pattern.compile("^AGT\\d{3,}$");

    public enum StatusAnggota {
        AKTIF,
        NONAKTIF,
        BLACKLIST;

        public static StatusAnggota dariString(String nilai) {
            if (nilai == null || nilai.isBlank()) {
                return AKTIF;
            }
            String norm = nilai.trim().toUpperCase();
            return switch (norm) {
                case "AKTIF", "ACTIVE" -> AKTIF;
                case "NONAKTIF", "NON-AKTIF", "NON_AKTIF", "INACTIVE" -> NONAKTIF;
                case "BLACKLIST", "BLACKLISTED", "BLOKIR" -> BLACKLIST;
                default -> throw new IllegalArgumentException(
                        "Status anggota tidak valid: '" + nilai + "'. Gunakan AKTIF, NONAKTIF, atau BLACKLIST.");
            };
        }
    }

    private LocalDate tanggalDaftar;
    private StatusAnggota status;
    private String alamat = "";
    private String telepon = "";

    public Anggota(String id, String nama) {
        this(id, nama, "", "", LocalDate.now(), StatusAnggota.AKTIF);
    }

    public Anggota(String id, String nama, String alamat, String telepon,
                   LocalDate tanggalDaftar, StatusAnggota status) {
        super(normalisasiId(id), nama == null ? "" : nama.trim());
        this.alamat = alamat == null ? "" : alamat.trim();
        this.telepon = telepon == null ? "" : telepon.trim();
        this.tanggalDaftar = tanggalDaftar == null ? LocalDate.now() : tanggalDaftar;
        this.status = status == null ? StatusAnggota.AKTIF : status;
    }

    public static String normalisasiId(String id) {
        return id == null ? "" : id.trim().toUpperCase();
    }

    public static boolean isIdValid(String id) {
        String norm = normalisasiId(id);
        return !norm.isEmpty() && POLA_ID.matcher(norm).matches();
    }

    @Override
    public void setId(String id) {
        super.setId(normalisasiId(id));
    }

    @Override
    public void setNama(String nama) {
        super.setNama(nama == null ? "" : nama.trim());
    }

    public LocalDate getTanggalDaftar() {
        return tanggalDaftar;
    }

    public void setTanggalDaftar(LocalDate tanggalDaftar) {
        this.tanggalDaftar = tanggalDaftar == null ? LocalDate.now() : tanggalDaftar;
    }

    public String getAlamat() {
        return alamat;
    }

    public void setAlamat(String alamat) {
        this.alamat = alamat == null ? "" : alamat.trim();
    }

    public String getTelepon() {
        return telepon;
    }

    public void setTelepon(String telepon) {
        this.telepon = telepon == null ? "" : telepon.trim();
    }

    public StatusAnggota getStatus() {
        return status;
    }

    public void setStatus(StatusAnggota status) {
        if (status == null) {
            throw new IllegalArgumentException("Status anggota tidak boleh null.");
        }
        this.status = status;
    }

    public boolean isAktif() {
        return status == StatusAnggota.AKTIF;
    }

    public boolean isBlacklist() {
        return status == StatusAnggota.BLACKLIST;
    }

    public void setBlacklist(boolean blacklist) {
        if (blacklist) {
            this.status = StatusAnggota.BLACKLIST;
        } else if (this.status == StatusAnggota.BLACKLIST) {
            this.status = StatusAnggota.AKTIF;
        }
    }

    /** ID Card berbentuk teks untuk dicetak di console. */
    public String cetakIdCard() {
        String garis = "+" + "-".repeat(34) + "+";
        String tgl = tanggalDaftar.format(DateTimeFormatter.ofPattern("dd-MM-yyyy"));
        return garis + "\n"
                + String.format("| %-32s |%n", "     KARTU ANGGOTA SIPADU")
                + garis + "\n"
                + String.format("| %-32s |%n", "ID      : " + getId())
                + String.format("| %-32s |%n", "Nama    : " + getNama())
                + String.format("| %-32s |%n", "Status  : " + status.name())
                + String.format("| %-32s |%n", "Terdaftar: " + tgl)
                + garis;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Anggota other)) return false;
        return Objects.equals(getId(), other.getId());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getId());
    }

    @Override
    public String toString() {
        return "Anggota{id='" + getId() + "', nama='" + getNama()
                + "', status=" + status + ", tanggalDaftar=" + tanggalDaftar + '}';
    }
}
