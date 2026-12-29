package com.sipadu.service;

import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Memuat konfigurasi SIPADU dari application.properties (classpath dan override eksternal)
 * serta menyelesaikan lokasi folder data CSV secara konsisten baik dari JAR, IDE, maupun Maven.
 */
public final class KonfigurasiSipadu {
    private static final String RESOURCE_PATH = "/application.properties";

    private final String appName;
    private final Path dataDir;
    private final String bukuCsvName;
    private final String anggotaCsvName;
    private final String peminjamanCsvName;
    private final String kunjunganCsvName;

    private KonfigurasiSipadu(String appName, Path dataDir, String bukuCsvName, String anggotaCsvName,
                              String peminjamanCsvName, String kunjunganCsvName) {
        this.appName = appName;
        this.dataDir = dataDir;
        this.bukuCsvName = bukuCsvName;
        this.anggotaCsvName = anggotaCsvName;
        this.peminjamanCsvName = peminjamanCsvName;
        this.kunjunganCsvName = kunjunganCsvName;
    }

    public static KonfigurasiSipadu muatDefault() {
        Properties props = new Properties();
        try (InputStream in = KonfigurasiSipadu.class.getResourceAsStream(RESOURCE_PATH)) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException ignored) {
            // gunakan nilai bawaan jika resource tidak dapat dibaca
        }

        // Izinkan override opsional melalui berkas application.properties di folder kerja / sebelah JAR
        Path externalProps = cariBerkasEksternal("application.properties");
        if (externalProps != null && Files.isRegularFile(externalProps)) {
            try (InputStream in = Files.newInputStream(externalProps)) {
                props.load(in);
            } catch (IOException ignored) {
                // abaikan bila gagal membaca override eksternal
            }
        }

        String appName = props.getProperty("spring.application.name", "sipadu-desktop").trim();
        String propDir = System.getProperty("sipadu.data.dir");
        if (propDir == null || propDir.isBlank()) {
            propDir = props.getProperty("sipadu.data.dir", "data").trim();
        }
        Path dataDir = selesaikanFolderData(propDir);

        return new KonfigurasiSipadu(
                appName,
                dataDir,
                props.getProperty("sipadu.csv.buku", "buku.csv").trim(),
                props.getProperty("sipadu.csv.anggota", "anggota.csv").trim(),
                props.getProperty("sipadu.csv.peminjaman", "peminjaman.csv").trim(),
                props.getProperty("sipadu.csv.kunjungan", "kunjungan.csv").trim()
        );
    }

    public static KonfigurasiSipadu untukFolder(Path dataDir) {
        return new KonfigurasiSipadu(
                "sipadu-desktop",
                dataDir,
                "buku.csv",
                "anggota.csv",
                "peminjaman.csv",
                "kunjungan.csv"
        );
    }

    public String getAppName() {
        return appName;
    }

    public Path getDataDir() {
        return dataDir;
    }

    public Path getBukuCsv() {
        return dataDir.resolve(bukuCsvName);
    }

    public Path getAnggotaCsv() {
        return dataDir.resolve(anggotaCsvName);
    }

    public Path getPeminjamanCsv() {
        return dataDir.resolve(peminjamanCsvName);
    }

    public Path getKunjunganCsv() {
        return dataDir.resolve(kunjunganCsvName);
    }

    private static Path selesaikanFolderData(String namaFolder) {
        Path kandidat = Path.of(namaFolder);
        if (kandidat.isAbsolute()) {
            return kandidat;
        }
        Path diCwd = kandidat.toAbsolutePath().normalize();
        if (Files.isDirectory(diCwd)) {
            return diCwd;
        }

        Path lokasiKode = deteksiFolderKode();
        if (lokasiKode != null) {
            Path cur = lokasiKode;
            for (int i = 0; i < 3 && cur != null; i++) {
                Path cek = cur.resolve(namaFolder).normalize();
                if (Files.isDirectory(cek)) {
                    return cek;
                }
                cur = cur.getParent();
            }
            return lokasiKode.resolve(namaFolder).normalize();
        }
        return diCwd;
    }

    private static Path cariBerkasEksternal(String namaBerkas) {
        Path diCwd = Path.of(namaBerkas).toAbsolutePath().normalize();
        if (Files.isRegularFile(diCwd)) {
            return diCwd;
        }
        Path lokasiKode = deteksiFolderKode();
        if (lokasiKode != null) {
            Path diKode = lokasiKode.resolve(namaBerkas).normalize();
            if (Files.isRegularFile(diKode)) {
                return diKode;
            }
        }
        return null;
    }

    private static Path deteksiFolderKode() {
        try {
            URL loc = KonfigurasiSipadu.class.getProtectionDomain().getCodeSource().getLocation();
            if (loc == null) {
                return null;
            }
            Path p = Path.of(loc.toURI()).toAbsolutePath().normalize();
            return Files.isRegularFile(p) ? p.getParent() : p;
        } catch (URISyntaxException | SecurityException | IllegalArgumentException e) {
            return null;
        }
    }
}
