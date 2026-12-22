package com.sipadu.service;

import com.sipadu.model.Anggota;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

/**
 * Generator desain kartu anggota SIPADU beresolusi tinggi (810x912 px)
 * yang selaras dengan pratinjau kartu pada halaman Keanggotaan,
 * lengkap dengan barcode Code 128 tajam dan export ke format PNG.
 */
public class KartuAnggotaService {
    /** Rasio 3x dari pratinjau KartuId (270x304) agar tampilan download identik dan tetap tajam. */
    public static final int LEBAR_KARTU = 810;
    public static final int TINGGI_KARTU = 912;

    private static final Color INK = new Color(0x0E1A3D);
    private static final Color GOLD = new Color(0xF2B01E);
    private static final Color MUTED_LIGHT = new Color(0x9AA6CC);
    private static final Color DIVIDER = new Color(0x26345F);
    private static final Color AKTIF_BG = new Color(0xE8F5EE);
    private static final Color AKTIF_FG = new Color(0x137333);
    private static final Color BLACKLIST_BG = new Color(0xFDECEA);
    private static final Color BLACKLIST_FG = new Color(0xB42318);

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

    /** Menghasilkan gambar kartu anggota (810x912 px) sesuai desain baru lengkap dengan barcode Code 128. */
    public BufferedImage buatGambarKartu(Anggota anggota) {
        if (anggota == null) {
            throw new IllegalArgumentException("Data anggota tidak boleh kosong.");
        }
        String id = anggota.getId() == null ? "" : anggota.getId().trim();
        if (id.isEmpty()) {
            throw new IllegalArgumentException("ID anggota tidak boleh kosong.");
        }

        final int S = 3; // skala 3x dari basis 270x304
        BufferedImage kartu = new BufferedImage(LEBAR_KARTU, TINGGI_KARTU, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = kartu.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);

        // Latar kartu navy dengan sudut membulat + pita emas di kanan atas
        g.setColor(INK);
        g.fill(new RoundRectangle2D.Double(0, 0, LEBAR_KARTU, TINGGI_KARTU, 28 * S, 28 * S));
        g.setClip(new RoundRectangle2D.Double(0, 0, LEBAR_KARTU, TINGGI_KARTU, 28 * S, 28 * S));

        g.setColor(GOLD);
        g.fill(new RoundRectangle2D.Double(LEBAR_KARTU - 44 * S, -6 * S, 22 * S, 36 * S, 8 * S, 8 * S));

        // Header SIPADU & Kartu Anggota
        g.setColor(Color.WHITE);
        g.setFont(FONT_HEAD.deriveFont(15f * S));
        g.drawString("SIPADU", 22 * S, 39 * S);
        g.setColor(MUTED_LIGHT);
        g.setFont(FONT_REG.deriveFont(12f * S));
        g.drawString("Kartu Anggota", 22 * S, 57 * S);

        // Pill status Aktif / Blacklist
        boolean hitam = anggota.isBlacklist();
        String st = hitam ? "Blacklist" : "Aktif";
        Color tx = hitam ? BLACKLIST_FG : AKTIF_FG;
        g.setFont(FONT_SEMI.deriveFont(11f * S));
        FontMetrics fmSt = g.getFontMetrics();
        int pw = fmSt.stringWidth(st) + 34 * S;
        int px = LEBAR_KARTU - 52 * S - pw;
        int py = 30 * S;
        int ph = 22 * S;
        g.setColor(hitam ? BLACKLIST_BG : AKTIF_BG);
        g.fill(new RoundRectangle2D.Double(px, py, pw, ph, ph, ph));
        gambarIkonStatus(g, hitam, px + 9 * S, py + 5 * S, 12 * S, tx);
        g.setColor(tx);
        g.drawString(st, px + 25 * S, 45 * S);

        // Garis pemisah horizontal
        g.setColor(DIVIDER);
        g.fillRect(22 * S, 74 * S, LEBAR_KARTU - 44 * S, S);
        g.fillRect(22 * S, 140 * S, LEBAR_KARTU - 44 * S, S);

        // ID & Nama anggota
        g.setColor(GOLD);
        g.setFont(FONT_SEMI.deriveFont(11f * S));
        g.drawString(id, 22 * S, 94 * S);

        String nama = anggota.getNama() == null ? "-" : anggota.getNama().trim();
        g.setColor(Color.WHITE);
        g.setFont(FONT_HEAD.deriveFont(19f * S));
        g.drawString(potong(nama, g.getFontMetrics(), LEBAR_KARTU - 44 * S), 22 * S, 121 * S);

        // Baris metadata: Tanggal daftar, Alamat, Telepon
        String[][] info = {
                {"Tanggal daftar", formatTanggal(anggota.getTanggalDaftar())},
                {"Alamat", anggota.getAlamat() == null ? "" : anggota.getAlamat().trim()},
                {"Telepon", anggota.getTelepon() == null ? "" : anggota.getTelepon().trim()}
        };
        int y = 161 * S;
        for (String[] baris : info) {
            g.setFont(FONT_REG.deriveFont(12f * S));
            FontMetrics fmInfo = g.getFontMetrics();
            g.setColor(MUTED_LIGHT);
            g.drawString(baris[0], 22 * S, y);
            int sisa = LEBAR_KARTU - 56 * S - fmInfo.stringWidth(baris[0]);
            String isi = baris[1].isEmpty() ? "-" : potong(baris[1], fmInfo, sisa);
            g.setColor(Color.WHITE);
            g.drawString(isi, LEBAR_KARTU - 22 * S - fmInfo.stringWidth(isi), y);
            y += 21 * S;
        }

        // Kotak putih barcode Code 128 tajam di bagian bawah
        int bx = 20 * S;
        int by = 224 * S;
        int bw = LEBAR_KARTU - 40 * S;
        int bh = 62 * S;
        g.setColor(Color.WHITE);
        g.fill(new RoundRectangle2D.Double(bx, by, bw, bh, 12 * S, 12 * S));

        int barcodeW = bw - 16 * S;
        int barcodeH = 38 * S;
        BufferedImage barcodeImg = barcodeService.generateCode128(id, barcodeW, barcodeH);
        int ix = bx + (bw - barcodeImg.getWidth()) / 2;
        int iy = by + 6 * S;

        Graphics2D gb = (Graphics2D) g.create();
        gb.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        gb.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        gb.drawImage(barcodeImg, ix, iy, null);
        gb.dispose();

        g.setFont(FONT_BOLD.deriveFont(10f * S));
        g.setColor(INK);
        String label = id + " • CODE 128";
        FontMetrics fmLbl = g.getFontMetrics();
        g.drawString(label, bx + (bw - fmLbl.stringWidth(label)) / 2, by + bh - 6 * S);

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

    private static void gambarIkonStatus(Graphics2D g, boolean blacklist, int x, int y, int size, Color color) {
        Graphics2D gi = (Graphics2D) g.create();
        gi.setColor(color);
        gi.setStroke(new BasicStroke(Math.max(2f, size / 7f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        double pad = size * 0.08;
        double d = size - 2 * pad;
        gi.draw(new Ellipse2D.Double(x + pad, y + pad, d, d));
        if (blacklist) {
            gi.draw(new Line2D.Double(x + size * 0.28, y + size * 0.28, x + size * 0.72, y + size * 0.72));
        } else {
            gi.draw(new Line2D.Double(x + size * 0.28, y + size * 0.52, x + size * 0.44, y + size * 0.68));
            gi.draw(new Line2D.Double(x + size * 0.44, y + size * 0.68, x + size * 0.73, y + size * 0.35));
        }
        gi.dispose();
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
        return String.format("%02d-%02d-%d", d.getDayOfMonth(), d.getMonthValue(), d.getYear());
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
