package com.sipadu.service;

import com.sipadu.model.Anggota;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

/**
 * Generator desain kartu anggota SIPADU siap cetak (rasio CR80 ~300 DPI: 1012x638 px)
 * lengkap dengan data anggota, barcode Code 128 tajam, dan export ke format PNG.
 */
public class KartuAnggotaService {
    /** Lebar kartu standar CR80 (85,6 mm) pada ~300 DPI. */
    public static final int LEBAR_KARTU = 1012;
    /** Tinggi kartu standar CR80 (53,98 mm) pada ~300 DPI. */
    public static final int TINGGI_KARTU = 638;

    private static final Color INK = new Color(0x0E1A3D);
    private static final Color NAVY_CARD = new Color(0x142454);
    private static final Color GOLD = new Color(0xF2B01E);
    private static final Color GOLD_SOFT = new Color(0xFFD36B);
    private static final Color AKTIF_BG = new Color(0x1E4FD8);
    private static final Color BLACKLIST_BG = new Color(0xB42318);
    private static final Color MUTED_LIGHT = new Color(255, 255, 255, 195);
    private static final String[] BULAN = {
            "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
            "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
    };

    private static final Font FONT_REG = muatFont("Inter-Regular", Font.PLAIN);
    private static final Font FONT_SEMI = muatFont("Inter-SemiBold", Font.BOLD);
    private static final Font FONT_BOLD = muatFont("Inter-Bold", Font.BOLD);
    private static final Font FONT_HEAD = muatFont("Jakarta-Bold", Font.BOLD);

    private final BarcodeService barcodeService;

    public KartuAnggotaService() {
        this(new BarcodeService());
    }

    public KartuAnggotaService(BarcodeService barcodeService) {
        this.barcodeService = barcodeService;
    }

    /** Menghasilkan gambar kartu anggota beresolusi tinggi (1012x638 px) lengkap dengan barcode Code 128. */
    public BufferedImage buatGambarKartu(Anggota anggota) {
        if (anggota == null) {
            throw new IllegalArgumentException("Data anggota tidak boleh kosong.");
        }
        String id = anggota.getId() == null ? "" : anggota.getId().trim();
        if (id.isEmpty()) {
            throw new IllegalArgumentException("ID anggota tidak boleh kosong.");
        }

        BufferedImage kartu = new BufferedImage(LEBAR_KARTU, TINGGI_KARTU, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = kartu.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);

        // 1. Latar gelap navy dengan pendaran emas halus (tema Ruang Baca Malam)
        g.setColor(INK);
        g.fillRect(0, 0, LEBAR_KARTU, TINGGI_KARTU);

        g.setPaint(new RadialGradientPaint(
                new Point2D.Double(LEBAR_KARTU - 80, 40),
                460f,
                new float[]{0f, 1f},
                new Color[]{new Color(242, 176, 30, 88), new Color(242, 176, 30, 0)}
        ));
        g.fillRect(0, 0, LEBAR_KARTU, TINGGI_KARTU);

        g.setPaint(new RadialGradientPaint(
                new Point2D.Double(180, LEBAR_KARTU * 0.45),
                380f,
                new float[]{0f, 1f},
                new Color[]{new Color(35, 71, 214, 65), new Color(35, 71, 214, 0)}
        ));
        g.fillRect(0, 0, LEBAR_KARTU, TINGGI_KARTU);

        // Pita aksen emas di sisi kiri dan garis bingkai halus untuk panduan potong saat dicetak
        g.setColor(GOLD);
        g.fillRect(0, 0, 22, TINGGI_KARTU);

        g.setColor(new Color(255, 255, 255, 38));
        g.setStroke(new BasicStroke(2f));
        g.draw(new RoundRectangle2D.Double(36, 20, LEBAR_KARTU - 56, TINGGI_KARTU - 40, 24, 24));

        // 2. Header logo & status keanggotaan
        int x = 68;
        gambarIkonKartu(g, x, 46, 54);
        g.setFont(FONT_HEAD.deriveFont(36f));
        g.setColor(Color.WHITE);
        g.drawString("SIPADU", x + 72, 74);
        g.setFont(FONT_REG.deriveFont(18f));
        g.setColor(MUTED_LIGHT);
        g.drawString("Sistem Perpustakaan Terpadu • Kartu Anggota", x + 72, 100);

        String status = anggota.isBlacklist() ? "BLACKLIST" : "AKTIF";
        Color warnaStatus = anggota.isBlacklist() ? BLACKLIST_BG : AKTIF_BG;
        g.setFont(FONT_BOLD.deriveFont(18f));
        FontMetrics fmStatus = g.getFontMetrics();
        int statusW = fmStatus.stringWidth(status) + 46;
        int statusX = LEBAR_KARTU - 54 - statusW;
        g.setColor(warnaStatus);
        g.fill(new RoundRectangle2D.Double(statusX, 50, statusW, 44, 44, 44));
        g.setColor(new Color(255, 255, 255, 90));
        g.setStroke(new BasicStroke(1.5f));
        g.draw(new RoundRectangle2D.Double(statusX, 50, statusW, 44, 44, 44));
        g.setColor(Color.WHITE);
        g.drawString(status, statusX + 23, 50 + (44 + fmStatus.getAscent() - fmStatus.getDescent()) / 2f);

        // Garis tipis pemisah header
        g.setColor(new Color(255, 255, 255, 45));
        g.setStroke(new BasicStroke(1.5f));
        g.draw(new Line2D.Double(x, 128, LEBAR_KARTU - 54, 128));

        // 3. Avatar inisial & biodata anggota
        String nama = anggota.getNama() == null ? "-" : anggota.getNama().trim();
        int avSize = 112;
        int avY = 158;
        g.setColor(NAVY_CARD);
        g.fill(new Ellipse2D.Double(x, avY, avSize, avSize));
        g.setColor(GOLD);
        g.setStroke(new BasicStroke(3f));
        g.draw(new Ellipse2D.Double(x, avY, avSize, avSize));
        g.setFont(FONT_HEAD.deriveFont(42f));
        FontMetrics fmIni = g.getFontMetrics();
        String ini = inisial(nama);
        g.setColor(GOLD_SOFT);
        g.drawString(ini, x + (avSize - fmIni.stringWidth(ini)) / 2f,
                avY + (avSize + fmIni.getAscent() - fmIni.getDescent()) / 2f);

        int dx = x + avSize + 32;
        int maxLebarTeks = LEBAR_KARTU - 54 - dx;

        g.setFont(FONT_SEMI.deriveFont(15f));
        g.setColor(new Color(255, 255, 255, 165));
        g.drawString("NAMA ANGGOTA", dx, 174);

        g.setFont(FONT_HEAD.deriveFont(40f));
        g.setColor(GOLD_SOFT);
        g.drawString(potong(nama, g.getFontMetrics(), maxLebarTeks), dx, 218);

        g.setFont(FONT_SEMI.deriveFont(22f));
        g.setColor(Color.WHITE);
        g.drawString("ID Anggota: " + id, dx, 256);

        // Baris metadata (Terdaftar, Telepon, Alamat)
        int metaY = 304;
        g.setFont(FONT_SEMI.deriveFont(16f));
        g.setColor(new Color(255, 255, 255, 160));
        g.drawString("TERDAFTAR", x, metaY);
        g.drawString("TELEPON", x + 280, metaY);
        g.drawString("ALAMAT", x + 530, metaY);

        g.setFont(FONT_REG.deriveFont(20f));
        g.setColor(Color.WHITE);
        g.drawString(formatTanggal(anggota.getTanggalDaftar()), x, metaY + 28);
        String telp = anggota.getTelepon().isEmpty() ? "-" : anggota.getTelepon();
        g.drawString(potong(telp, g.getFontMetrics(), 230), x + 280, metaY + 28);
        String alamat = anggota.getAlamat().isEmpty() ? "-" : anggota.getAlamat();
        g.drawString(potong(alamat, g.getFontMetrics(), LEBAR_KARTU - 54 - (x + 530)), x + 530, metaY + 28);

        // Garis putus-putus sebelum zona barcode
        g.setColor(new Color(255, 255, 255, 85));
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f,
                new float[]{8f, 8f}, 0f));
        g.draw(new Line2D.Double(x, 362, LEBAR_KARTU - 54, 362));

        // 4. Kotak putih kontras tinggi berisi Barcode Code 128 agar mudah dipindai
        int boxX = x;
        int boxY = 386;
        int boxW = LEBAR_KARTU - 54 - x;
        int boxH = 178;
        g.setColor(Color.WHITE);
        g.fill(new RoundRectangle2D.Double(boxX, boxY, boxW, boxH, 18, 18));

        int barcodeW = boxW - 44;
        int barcodeH = 116;
        BufferedImage barcodeImg = barcodeService.generateCode128(id, barcodeW, barcodeH);

        // Gambar barcode tanpa blur agar garis batang tetap tajam saat dicetak & discan
        int drawX = boxX + (boxW - barcodeImg.getWidth()) / 2;
        int drawY = boxY + 18;
        Graphics2D gb = (Graphics2D) g.create();
        gb.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        gb.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        gb.drawImage(barcodeImg, drawX, drawY, null);
        gb.dispose();

        // Teks ID yang mudah dibaca tepat di bawah batang barcode
        g.setFont(FONT_BOLD.deriveFont(22f));
        g.setColor(INK);
        FontMetrics fmId = g.getFontMetrics();
        String labelBarcode = id + "  •  CODE 128";
        g.drawString(labelBarcode, boxX + (boxW - fmId.stringWidth(labelBarcode)) / 2f, boxY + boxH - 18);

        // Footer instruksi
        g.setFont(FONT_REG.deriveFont(16f));
        g.setColor(MUTED_LIGHT);
        g.drawString("Tunjukkan atau pindai barcode ini saat absensi kunjungan dan peminjaman buku.", x, 594);

        g.dispose();
        return kartu;
    }

    /** Mengekspor kartu anggota sebagai file PNG beresolusi penuh dan mengembalikan path hasil simpan. */
    public Path exportPng(Anggota anggota, Path tujuan) {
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
            BufferedImage gambar = buatGambarKartu(anggota);
            if (!ImageIO.write(gambar, "png", finalPath.toFile())) {
                throw new IllegalStateException("Writer PNG tidak tersedia pada lingkungan Java ini.");
            }
            return finalPath;
        } catch (IOException e) {
            throw new IllegalStateException("Gagal menyimpan file PNG: " + e.getMessage(), e);
        }
    }

    /** Menghasilkan nama file default yang aman untuk penyimpanan kartu anggota. */
    public String namaFileDefault(Anggota anggota) {
        if (anggota == null) {
            return "kartu-anggota.png";
        }
        String id = bersihkanNamaFile(anggota.getId());
        String nama = bersihkanNamaFile(anggota.getNama());
        if (nama.isEmpty()) {
            return "kartu-anggota-" + id + ".png";
        }
        return "kartu-anggota-" + id + "-" + nama + ".png";
    }

    private static String bersihkanNamaFile(String s) {
        if (s == null) {
            return "";
        }
        return s.trim().toLowerCase()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
    }

    private static String formatTanggal(LocalDate d) {
        if (d == null) {
            return "-";
        }
        return String.format("%02d %s %d", d.getDayOfMonth(), BULAN[d.getMonthValue() - 1], d.getYear());
    }

    private static String inisial(String nama) {
        StringBuilder sb = new StringBuilder();
        for (String kata : nama.trim().split("\\s+")) {
            if (!kata.isEmpty() && sb.length() < 2) {
                sb.append(Character.toUpperCase(kata.charAt(0)));
            }
        }
        return sb.length() == 0 ? "?" : sb.toString();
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

    private static void gambarIkonKartu(Graphics2D g, int x, int y, int size) {
        g.setColor(GOLD);
        g.fill(new RoundRectangle2D.Double(x, y, size, size, 14, 14));
        g.setColor(INK);
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new RoundRectangle2D.Double(x + 11, y + 15, size - 22, size - 30, 5, 5));
        g.draw(new Ellipse2D.Double(x + 17, y + 21, 9, 9));
        g.draw(new Line2D.Double(x + 31, y + 23, x + 38, y + 23));
        g.draw(new Line2D.Double(x + 31, y + 30, x + 38, y + 30));
    }

    private static Font muatFont(String nama, int gayaFallback) {
        String path = "/com/sipadu/gui/font/" + nama + ".ttf";
        try (InputStream in = KartuAnggotaService.class.getResourceAsStream(path)) {
            if (in != null) {
                return Font.createFont(Font.TRUETYPE_FONT, in).deriveFont(16f);
            }
        } catch (Exception ignored) {
            // fallback ke font sistem jika file font resource tidak ditemukan
        }
        return new Font("SansSerif", gayaFallback, 16);
    }
}
