package com.sipadu.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.EncodeHintType;
import com.google.zxing.LuminanceSource;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.NotFoundException;
import com.google.zxing.Result;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.common.GlobalHistogramBinarizer;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.oned.Code128Writer;
import com.sipadu.model.Anggota;
import com.sipadu.model.Buku;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Layanan pembuatan dan pembacaan barcode Code 128 berbasis library ZXing.
 * Dipakai untuk kartu anggota dan pemindaian via perangkat scanner USB maupun file gambar.
 */
public class BarcodeService {
    public static final int LEBAR_DEFAULT = 560;
    public static final int TINGGI_DEFAULT = 120;
    private static final int MARGIN_DEFAULT = 12;

    /** Membuat gambar barcode Code 128 ukuran default. */
    public BufferedImage generateCode128(String isi) {
        return generateCode128(isi, LEBAR_DEFAULT, TINGGI_DEFAULT);
    }

    /** Membuat gambar barcode Code 128 hitam-putih tajam yang siap dicetak dan dipindai. */
    public BufferedImage generateCode128(String isi, int lebar, int tinggi) {
        String data = normalisasiInputScanner(isi);
        if (data.isEmpty()) {
            throw new IllegalArgumentException("Isi barcode tidak boleh kosong.");
        }
        if (lebar <= 0 || tinggi <= 0) {
            throw new IllegalArgumentException("Ukuran barcode harus lebih besar dari 0.");
        }
        for (int i = 0; i < data.length(); i++) {
            char c = data.charAt(i);
            if (c < 32 || c > 126) {
                throw new IllegalArgumentException("Barcode Code 128 hanya mendukung karakter ASCII standar.");
            }
        }

        Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
        hints.put(EncodeHintType.MARGIN, MARGIN_DEFAULT);

        try {
            Code128Writer writer = new Code128Writer();
            BitMatrix matrix = writer.encode(data, BarcodeFormat.CODE_128, lebar, tinggi, hints);
            return MatrixToImageWriter.toBufferedImage(matrix);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("Gagal membuat barcode Code 128: " + e.getMessage(), e);
        }
    }

    /** Membaca kode barcode dari objek gambar menggunakan ZXing. */
    public String decodeBarcode(BufferedImage gambar) {
        if (gambar == null) {
            throw new IllegalArgumentException("Gambar barcode tidak valid atau kosong.");
        }

        LuminanceSource source = new BufferedImageLuminanceSource(gambar);
        Map<DecodeHintType, Object> hints = new EnumMap<>(DecodeHintType.class);
        hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
        hints.put(DecodeHintType.POSSIBLE_FORMATS, List.of(
                BarcodeFormat.CODE_128,
                BarcodeFormat.CODE_39,
                BarcodeFormat.EAN_13,
                BarcodeFormat.EAN_8,
                BarcodeFormat.UPC_A,
                BarcodeFormat.QR_CODE
        ));

        MultiFormatReader reader = new MultiFormatReader();
        reader.setHints(hints);

        // Coba HybridBinarizer terlebih dahulu, lalu fallback ke GlobalHistogramBinarizer
        // agar kartu berlatar gelap dengan kotak barcode putih tetap terbaca akurat.
        try {
            Result hasil = reader.decodeWithState(new BinaryBitmap(new HybridBinarizer(source)));
            return normalisasiInputScanner(hasil.getText());
        } catch (NotFoundException first) {
            reader.reset();
            try {
                Result hasil = reader.decodeWithState(new BinaryBitmap(new GlobalHistogramBinarizer(source)));
                return normalisasiInputScanner(hasil.getText());
            } catch (NotFoundException second) {
                throw new IllegalArgumentException("Barcode tidak terdeteksi pada gambar. Pastikan gambar jelas dan tidak terpotong.");
            }
        } finally {
            reader.reset();
        }
    }

    /** Membaca kode barcode dari file gambar (PNG/JPG/BMP). */
    public String decodeBarcode(File file) {
        if (file == null || !file.isFile()) {
            throw new IllegalArgumentException("File gambar tidak ditemukan.");
        }
        try {
            BufferedImage gambar = ImageIO.read(file);
            if (gambar == null) {
                throw new IllegalArgumentException("Format gambar tidak didukung. Gunakan PNG atau JPG.");
            }
            return decodeBarcode(gambar);
        } catch (IOException e) {
            throw new IllegalStateException("Gagal membaca file gambar: " + e.getMessage(), e);
        }
    }

    /** Membaca kode barcode dari Path file gambar. */
    public String decodeBarcode(Path path) {
        if (path == null) {
            throw new IllegalArgumentException("Path gambar tidak boleh kosong.");
        }
        return decodeBarcode(path.toFile());
    }

    /**
     * Membersihkan input mentah dari perangkat USB barcode scanner (HID/keyboard wedge),
     * termasuk spasi berlebih dan karakter kontrol seperti CR/LF/TAB.
     */
    public String normalisasiInputScanner(String inputMentah) {
        if (inputMentah == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < inputMentah.length(); i++) {
            char c = inputMentah.charAt(i);
            if (c >= 32 && c != 127) {
                sb.append(c);
            }
        }
        return sb.toString().trim();
    }

    /** Menormalisasi hasil scan menjadi format ID anggota huruf kapital. */
    public String normalisasiIdAnggota(String inputMentah) {
        return normalisasiInputScanner(inputMentah).toUpperCase();
    }

    /** Menormalisasi hasil scan menjadi format ID buku huruf kapital. */
    public String normalisasiIdBuku(String inputMentah) {
        return normalisasiInputScanner(inputMentah).toUpperCase();
    }

    /** Mencari data anggota langsung dari string hasil pemindaian scanner. */
    public Anggota cariDariScan(AnggotaService anggotaService, String hasilScan) {
        if (anggotaService == null) {
            throw new IllegalArgumentException("Layanan anggota tidak tersedia.");
        }
        String id = normalisasiIdAnggota(hasilScan);
        if (id.isEmpty()) {
            throw new IllegalArgumentException("Kode barcode kosong. Silakan pindai ulang kartu anggota.");
        }
        return anggotaService.cari(id);
    }

    /** Mencari data buku langsung dari string hasil pemindaian scanner. */
    public Buku cariBukuDariScan(BukuService bukuService, String hasilScan) {
        if (bukuService == null) {
            throw new IllegalArgumentException("Layanan buku tidak tersedia.");
        }
        String id = normalisasiIdBuku(hasilScan);
        if (id.isEmpty()) {
            throw new IllegalArgumentException("Kode barcode kosong. Silakan pindai ulang label buku.");
        }
        return bukuService.cari(id);
    }
}
