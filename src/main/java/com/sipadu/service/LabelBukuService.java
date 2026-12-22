package com.sipadu.service;

import com.sipadu.model.Buku;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Generator label barcode buku SIPADU (Code 128) yang selaras dengan tema kartu anggota.
 * Ukuran dasar 460x268 px (pratinjau UI) dan 920x536 px (skala 2x untuk export PNG siap cetak).
 */
public class LabelBukuService {
    public static final int LEBAR_DASAR = 460;
    public static final int TINGGI_DASAR = 268;
    public static final int SKALA_EXPORT = 2;

    private static final Color INK = new Color(0x0E1A3D);
    private static final Color GOLD = new Color(0xF2B01E);
    private static final Color BLUE = new Color(0x2347D6);
    private static final Color PILL_BG = new Color(0xEEEDFD);
    private static final Color REDUP = new Color(0x9AA6CC);
    private static final Color DIVIDER = new Color(0x26345F);

    private static final Font FONT_REG = muatFont("Inter-Regular", Font.PLAIN);
    private static final Font FONT_SEMI = muatFont("Inter-SemiBold", Font.BOLD);
    private static final Font FONT_HEAD = muatFont("Jakarta-Bold", Font.BOLD);

    private final BarcodeService barcodeService;

    public LabelBukuService() {
        this(new BarcodeService());
    }

    public LabelBukuService(BarcodeService barcodeService) {
        this.barcodeService = barcodeService;
    }

    /** Menghasilkan gambar label buku beresolusi tinggi (skala export 2x: 920x536 px). */
    public BufferedImage buatGambarLabel(Buku buku) {
        return buatGambarLabel(buku, SKALA_EXPORT);
    }

    /** Menghasilkan gambar label buku sesuai faktor skala (1 untuk pratinjau UI, 2 untuk PNG cetak). */
    public BufferedImage buatGambarLabel(Buku buku, int skala) {
        if (buku == null) {
            throw new IllegalArgumentException("Data buku tidak boleh kosong.");
        }
        String id = buku.getId() == null ? "" : buku.getId().trim();
        if (id.isEmpty()) {
            throw new IllegalArgumentException("ID buku tidak boleh kosong.");
        }
        int s = Math.max(1, skala);
        int w = LEBAR_DASAR * s;
        int h = TINGGI_DASAR * s;

        BufferedImage gambar = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = gambar.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);

        // Latar kartu navy membulat & pita aksen emas kanan atas
        g2.setColor(INK);
        g2.fillRoundRect(0, 0, w, h, 20 * s, 20 * s);
        g2.setColor(GOLD);
        g2.fillRoundRect(w - 36 * s, -6 * s, 20 * s, 32 * s, 8 * s, 8 * s);

        // Header SIPADU & subtitle
        g2.setColor(Color.WHITE);
        g2.setFont(FONT_HEAD.deriveFont(15f * s));
        g2.drawString("SIPADU", 22 * s, 31 * s);
        g2.setColor(REDUP);
        g2.setFont(FONT_REG.deriveFont(11f * s));
        g2.drawString("Label Koleksi Buku", 22 * s, 47 * s);

        // Pil kategori (di kiri pita emas)
        String kat = buku.getKategori() == null || buku.getKategori().isBlank() ? "Umum" : buku.getKategori().trim();
        g2.setFont(FONT_SEMI.deriveFont(11f * s));
        FontMetrics fmKat = g2.getFontMetrics();
        int maxKatW = Math.max(40 * s, w - 210 * s);
        String katTampil = potong(kat, fmKat, maxKatW);
        int kw = fmKat.stringWidth(katTampil) + 20 * s;
        int kx = w - 46 * s - kw;
        int ky = 22 * s;
        int kh = 22 * s;
        g2.setColor(PILL_BG);
        g2.fillRoundRect(kx, ky, kw, kh, kh, kh);
        g2.setColor(BLUE);
        g2.drawString(katTampil, kx + 10 * s, ky + (kh + fmKat.getAscent() - fmKat.getDescent()) / 2f);

        // Garis pemisah tipis
        g2.setColor(DIVIDER);
        g2.fillRect(22 * s, 60 * s, w - 44 * s, s);

        // ID buku (emas)
        g2.setColor(GOLD);
        g2.setFont(FONT_SEMI.deriveFont(11f * s));
        g2.drawString(id, 22 * s, 79 * s);

        // Judul buku (maks. 2 baris)
        String judul = buku.getJudul() == null || buku.getJudul().isBlank() ? "-" : buku.getJudul().trim();
        g2.setColor(Color.WHITE);
        g2.setFont(FONT_HEAD.deriveFont(16.5f * s));
        List<String> barisJudul = bungkus(judul, g2.getFontMetrics(), w - 44 * s, 2);
        int yJudul = 101 * s;
        for (String baris : barisJudul) {
            g2.drawString(baris, 22 * s, yJudul);
            yJudul += 20 * s;
        }

        // Penulis (stok sengaja tidak dicetak agar label fisik tetap valid walau buku sedang dipinjam)
        String penulis = buku.getPenulis() == null || buku.getPenulis().isBlank() ? "-" : buku.getPenulis().trim();
        g2.setColor(REDUP);
        g2.setFont(FONT_REG.deriveFont(12f * s));
        g2.drawString(potong(penulis, g2.getFontMetrics(), w - 44 * s), 22 * s, 144 * s);

        // Kotak putih kontras tinggi untuk barcode Code 128
        int bx = 20 * s;
        int by = 158 * s;
        int bw = w - 40 * s;
        int bh = 90 * s;
        g2.setColor(Color.WHITE);
        g2.fill(new RoundRectangle2D.Double(bx, by, bw, bh, 14 * s, 14 * s));

        int barcodeW = bw - 28 * s;
        int barcodeH = 56 * s;

        // Render barcode pada resolusi 2x, lalu turunkan dengan nearest-neighbor.
        // Ini menjaga modul garis Code 128 tetap tegas pada preview HiDPI Windows
        // (mis. display scaling 125%/150%) dan saat label diekspor ke PNG.
        int faktorResolusi = 2;
        BufferedImage barcodeImg = barcodeService.generateCode128(
                id, barcodeW * faktorResolusi, barcodeH * faktorResolusi);
        int ix = bx + (bw - barcodeW) / 2;
        int iy = by + 8 * s;

        Graphics2D gb = (Graphics2D) g2.create();
        gb.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        gb.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        gb.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        gb.drawImage(barcodeImg, ix, iy, barcodeW, barcodeH, null);
        gb.dispose();

        g2.setFont(FONT_SEMI.deriveFont(11f * s));
        g2.setColor(INK);
        String labelKode = id + " • CODE 128";
        g2.drawString(labelKode, bx + (bw - g2.getFontMetrics().stringWidth(labelKode)) / 2, by + bh - 10 * s);

        g2.dispose();
        return gambar;
    }

    /** Mengekspor label barcode buku ke file PNG siap cetak. */
    public Path exportPng(Buku buku, Path tujuan) {
        if (tujuan == null) {
            throw new IllegalArgumentException("Lokasi file tujuan tidak boleh kosong.");
        }
        String namaFile = tujuan.getFileName().toString();
        Path finalPath = namaFile.toLowerCase().endsWith(".png")
                ? tujuan
                : tujuan.resolveSibling(namaFile + ".png");

        try {
            Path parent = finalPath.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            BufferedImage gambar = buatGambarLabel(buku, SKALA_EXPORT);
            if (!ImageIO.write(gambar, "png", finalPath.toFile())) {
                throw new IllegalStateException("Writer PNG tidak tersedia pada lingkungan Java ini.");
            }
            return finalPath;
        } catch (IOException e) {
            throw new IllegalStateException("Gagal menyimpan file PNG: " + e.getMessage(), e);
        }
    }

    /** Menghasilkan nama file default yang aman untuk penyimpanan label buku. */
    public String namaFileDefault(Buku buku) {
        if (buku == null) {
            return "label-buku.png";
        }
        String id = bersihkanNamaFile(buku.getId());
        String judul = bersihkanNamaFile(buku.getJudul());
        if (judul.isEmpty()) {
            return "label-buku-" + id + ".png";
        }
        return "label-buku-" + id + "-" + judul + ".png";
    }

    private static String bersihkanNamaFile(String s) {
        if (s == null) {
            return "";
        }
        return s.trim().toLowerCase()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
    }

    private static List<String> bungkus(String teks, FontMetrics fm, int maxLebar, int maxBaris) {
        List<String> hasil = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (String kata : teks.split("\\s+")) {
            String coba = cur.length() == 0 ? kata : cur + " " + kata;
            if (fm.stringWidth(coba) > maxLebar && cur.length() > 0) {
                hasil.add(cur.toString());
                cur = new StringBuilder(kata);
            } else {
                cur = new StringBuilder(coba);
            }
        }
        if (cur.length() > 0) {
            hasil.add(cur.toString());
        }
        if (hasil.size() > maxBaris) {
            List<String> potongList = new ArrayList<>(hasil.subList(0, maxBaris));
            String sisa = String.join(" ", hasil.subList(maxBaris - 1, hasil.size()));
            potongList.set(maxBaris - 1, potong(sisa, fm, maxLebar));
            return potongList;
        }
        if (!hasil.isEmpty()) {
            hasil.set(0, potong(hasil.get(0), fm, maxLebar));
        }
        return hasil;
    }

    private static String potong(String s, FontMetrics fm, int maxLebar) {
        if (fm.stringWidth(s) <= maxLebar) {
            return s;
        }
        String elipsis = "...";
        int batas = Math.max(0, maxLebar - fm.stringWidth(elipsis));
        int len = s.length();
        while (len > 0 && fm.stringWidth(s.substring(0, len)) > batas) {
            len--;
        }
        return s.substring(0, len) + elipsis;
    }

    private static Font muatFont(String nama, int gayaFallback) {
        String path = "/com/sipadu/gui/font/" + nama + ".ttf";
        try (InputStream in = LabelBukuService.class.getResourceAsStream(path)) {
            if (in != null) {
                return Font.createFont(Font.TRUETYPE_FONT, in).deriveFont(16f);
            }
        } catch (Exception ignored) {
            // fallback ke font sistem jika file font resource tidak ditemukan
        }
        return new Font("SansSerif", gayaFallback, 16);
    }
}
