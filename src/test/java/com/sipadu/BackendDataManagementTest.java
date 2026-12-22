package com.sipadu;

import com.sipadu.model.Anggota;
import com.sipadu.model.Anggota.StatusAnggota;
import com.sipadu.model.Kunjungan;
import com.sipadu.repository.AnggotaRepository;
import com.sipadu.repository.KunjunganRepository;
import com.sipadu.service.AnggotaService;
import com.sipadu.service.KunjunganService;
import com.sipadu.service.PenyimpananCsv;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class BackendDataManagementTest {
    private static int lulus = 0;

    public static void main(String[] args) throws Exception {
        Path tempDir = Files.createTempDirectory("sipadu-test-");
        Path anggotaCsv = tempDir.resolve("anggota.csv");
        Path kunjunganCsv = tempDir.resolve("kunjungan.csv");

        testModelAnggotaDanValidasiId();
        testCrudAnggotaDanCsv(anggotaCsv);
        testValidasiStatusAnggota();
        testKunjunganDanDuplikasi(kunjunganCsv);
        testParserCsvRfc4180();

        Files.deleteIfExists(anggotaCsv);
        Files.deleteIfExists(kunjunganCsv);
        Files.deleteIfExists(tempDir);

        System.out.println("SEMUA TES LULUS: " + lulus + " asersi berhasil.");
    }

    private static void testModelAnggotaDanValidasiId() {
        assertTrue(Anggota.isIdValid("AGT001"), "AGT001 harus valid");
        assertTrue(Anggota.isIdValid(" agt1234 "), "agt1234 harus valid setelah normalisasi");
        assertFalse(Anggota.isIdValid("ANG001"), "ANG001 tidak valid");
        assertFalse(Anggota.isIdValid("AGT1"), "AGT1 kurang dari 3 digit");
        assertFalse(Anggota.isIdValid(""), "ID kosong tidak valid");

        Anggota a = new Anggota("agt007", "Made Wijaya");
        assertEquals("AGT007", a.getId(), "ID harus dinormalisasi uppercase");
        assertEquals(StatusAnggota.AKTIF, a.getStatus(), "Status awal harus AKTIF");
        assertTrue(a.isAktif(), "isAktif harus true");
        a.setBlacklist(true);
        assertEquals(StatusAnggota.BLACKLIST, a.getStatus(), "setBlacklist(true) harus set BLACKLIST");
        assertTrue(a.isBlacklist(), "isBlacklist harus true");
        a.setBlacklist(false);
        assertEquals(StatusAnggota.AKTIF, a.getStatus(), "setBlacklist(false) harus kembali AKTIF");
    }

    private static void testCrudAnggotaDanCsv(Path anggotaCsv) throws Exception {
        AnggotaRepository repo = new AnggotaRepository(anggotaCsv);
        AnggotaService service = new AnggotaService(repo);

        // CREATE
        Anggota a1 = service.daftar("I Putu \"Budi\", S.Kom.", "Jl. Sunset Road No. 1, Badung", "081234567890");
        Anggota a2 = service.daftar("Ni Luh Sari", "Jl. Imam Bonjol No. 20, Denpasar", "081298765432");
        assertEquals("AGT001", a1.getId(), "ID pertama harus AGT001");
        assertEquals("AGT002", a2.getId(), "ID kedua harus AGT002");

        // DUPLICATE ID rejected
        assertThrows(() -> repo.tambah(new Anggota("AGT001", "Duplikat")), "ID duplikat harus ditolak");

        // READ
        assertEquals("I Putu \"Budi\", S.Kom.", service.cari("agt001").getNama(), "Cari case-insensitive gagal");

        // UPDATE
        service.ubah("AGT002", "Ni Luh Sari Dewi", "Jl. Teuku Umar, Denpasar", "081200000000", StatusAnggota.NONAKTIF);
        assertEquals("Ni Luh Sari Dewi", service.cari("AGT002").getNama(), "Nama hasil ubah harus sesuai");
        assertEquals(StatusAnggota.NONAKTIF, service.cari("AGT002").getStatus(), "Status hasil ubah harus NONAKTIF");

        // RELOAD FROM CSV
        AnggotaRepository repoBaru = new AnggotaRepository(anggotaCsv);
        repoBaru.muatDariCsv(anggotaCsv);
        assertEquals(2, repoBaru.jumlah(), "Jumlah anggota setelah reload CSV harus 2");
        assertEquals("I Putu \"Budi\", S.Kom.", repoBaru.cari("AGT001").getNama(), "Nama dengan koma & kutip harus utuh");
        assertEquals("Jl. Sunset Road No. 1, Badung", repoBaru.cari("AGT001").getAlamat(), "Alamat dengan koma harus utuh");
        assertEquals(StatusAnggota.NONAKTIF, repoBaru.cari("AGT002").getStatus(), "Status NONAKTIF harus tersimpan di CSV");
        assertEquals("AGT003", repoBaru.buatIdBerikutnya(), "ID berikutnya harus AGT003 setelah reload");

        // DELETE
        assertTrue(repoBaru.hapus("agt001"), "Hapus AGT001 harus berhasil");
        assertFalse(repoBaru.hapus("AGT999"), "Hapus AGT999 harus mengembalikan false");
        assertEquals(1, repoBaru.jumlah(), "Jumlah anggota setelah hapus harus 1");

        // VERIFY CSV AFTER DELETE
        AnggotaRepository repoCek = new AnggotaRepository();
        repoCek.muatDariCsv(anggotaCsv);
        assertEquals(1, repoCek.jumlah(), "CSV harus ikut diperbarui setelah hapus");
        assertTrue(repoCek.cari("AGT001") == null, "AGT001 tidak boleh ada di CSV");
    }

    private static void testValidasiStatusAnggota() {
        AnggotaRepository repo = new AnggotaRepository();
        AnggotaService service = new AnggotaService(repo);

        Anggota aktif = service.daftar("Kadek Aktif");
        Anggota nonaktif = service.daftar("Komang Nonaktif");
        service.ubahStatus(nonaktif.getId(), StatusAnggota.NONAKTIF);
        Anggota blacklist = service.daftar("Ketut Blacklist");
        service.setBlacklist(blacklist.getId(), true);

        assertEquals(aktif.getId(), service.validasiStatusAktif(aktif.getId()).getId(), "Anggota AKTIF harus lolos");
        assertThrows(() -> service.validasiStatusAktif(nonaktif.getId()), "NONAKTIF harus ditolak");
        assertThrows(() -> service.validasiStatusAktif(blacklist.getId()), "BLACKLIST harus ditolak");
        assertThrows(() -> service.validasiId("INVALID"), "ID format salah harus ditolak");
        assertThrows(() -> StatusAnggota.dariString("ASAL"), "Status tidak dikenal harus ditolak");
    }

    private static void testKunjunganDanDuplikasi(Path kunjunganCsv) throws Exception {
        AnggotaRepository anggotaRepo = new AnggotaRepository();
        AnggotaService anggotaService = new AnggotaService(anggotaRepo);
        Anggota andi = anggotaService.daftar("Andi Pratama");
        Anggota nonaktif = anggotaService.daftar("Tamu Nonaktif");
        anggotaService.ubahStatus(nonaktif.getId(), StatusAnggota.NONAKTIF);

        KunjunganRepository kunjunganRepo = new KunjunganRepository(kunjunganCsv);
        KunjunganService kunjunganService = new KunjunganService(kunjunganRepo, anggotaRepo);

        LocalDateTime hari1Pagi = LocalDateTime.of(2026, 12, 22, 9, 0, 0);
        LocalDateTime hari1Sore = LocalDateTime.of(2026, 12, 22, 15, 0, 0);
        LocalDateTime hari2Pagi = LocalDateTime.of(2026, 12, 23, 9, 0, 0);

        Kunjungan k1 = kunjunganService.catat(andi.getId(), hari1Pagi);
        assertEquals("AGT001", k1.getIdAnggota(), "Kunjungan anggota harus mencatat ID");
        assertTrue(kunjunganService.sudahBerkunjungPadaTanggal("AGT001", LocalDate.of(2026, 12, 22)),
                "sudahBerkunjungPadaTanggal harus true");

        // Duplikat anggota di hari yang sama (lewat ID maupun nama) harus ditolak
        assertThrows(() -> kunjunganService.catat("agt001", hari1Sore), "Duplikat ID hari sama harus ditolak");
        assertThrows(() -> kunjunganService.catat("Andi Pratama", hari1Sore), "Duplikat nama anggota hari sama harus ditolak");

        // Anggota sama di hari berbeda diperbolehkan
        kunjunganService.catat("AGT001", hari2Pagi);
        assertEquals(2, kunjunganRepo.cariBerdasarkanIdAnggota("AGT001").size(), "Harus ada 2 kunjungan AGT001");

        // Anggota NONAKTIF ditolak
        assertThrows(() -> kunjunganService.catat(nonaktif.getId(), hari1Pagi), "Anggota NONAKTIF tidak boleh berkunjung");

        // Non-anggota & duplikat case-insensitive
        kunjunganService.catat("Pengunjung Umum", hari1Pagi);
        assertThrows(() -> kunjunganService.catat("pengunjung umum", hari1Sore),
                "Duplikat non-anggota hari sama harus ditolak");

        // Reload dari CSV dan pastikan duplikat tetap terdeteksi
        KunjunganRepository reload = new KunjunganRepository(kunjunganCsv);
        reload.muatDariCsv(kunjunganCsv);
        assertEquals(3, reload.jumlah(), "Jumlah kunjungan setelah reload CSV harus 3");
        assertTrue(reload.sudahBerkunjungPadaTanggal("AGT001", "Andi Pratama", LocalDate.of(2026, 12, 22)),
                "Indeks duplikasi harus pulih setelah reload CSV");
    }

    private static void testParserCsvRfc4180() {
        String encoded = PenyimpananCsv.baris("AGT001", "Budi, \"Si Pembaca\"", "Denpasar, Bali", "08123", "2026-12-22", "AKTIF");
        List<String> decoded = PenyimpananCsv.parseBaris(encoded);
        assertEquals(6, decoded.size(), "Jumlah kolom parse harus 6");
        assertEquals("Budi, \"Si Pembaca\"", decoded.get(1), "Isi kutip ganda dan koma harus utuh");
        assertEquals("Denpasar, Bali", decoded.get(2), "Alamat dengan koma harus utuh");
    }

    private static void assertTrue(boolean kondisi, String pesan) {
        if (!kondisi) throw new AssertionError("GAGAL: " + pesan);
        lulus++;
    }

    private static void assertFalse(boolean kondisi, String pesan) {
        assertTrue(!kondisi, pesan);
    }

    private static void assertEquals(Object expected, Object actual, String pesan) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError("GAGAL: " + pesan + " (expected=" + expected + ", actual=" + actual + ")");
        }
        lulus++;
    }

    private static void assertThrows(Runnable r, String pesan) {
        try {
            r.run();
        } catch (IllegalArgumentException e) {
            lulus++;
            return;
        }
        throw new AssertionError("GAGAL: " + pesan + " (tidak melempar IllegalArgumentException)");
    }
}
