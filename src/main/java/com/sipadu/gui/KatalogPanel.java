package com.sipadu.gui;

import com.sipadu.model.Buku;

import javax.swing.JComponent;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

class KatalogPanel extends Halaman {
    private final AppContext ctx;
    private final Ui.Combo<String> jenis = Ui.pilihan("Judul", "Penulis", "Kategori");
    private final Ui.Field kata = Ui.kolomIsi("Ketik kata kunci...");
    private final javax.swing.JLabel info = Ui.lbl(" ", Ui.f(13), Ui.MUTED);
    private final JPanel grid = new JPanel(new GridKartu());

    private static final Color[][] SAMPUL = {
            {new Color(0x2347D6), new Color(0x5B8DEF)}, {new Color(0x0F8B8D), new Color(0x22C3A6)},
            {new Color(0x6B2FE0), new Color(0xB26BFF)}, {new Color(0xD9341A), new Color(0xFF8A3D)},
            {new Color(0x14206B), new Color(0x3B4CCA)}, {new Color(0xF2B01E), new Color(0xFFD36B)}};

    KatalogPanel(AppContext ctx) {
        super(null, "Katalog Buku", "Cari koleksi perpustakaan berdasarkan judul, penulis, atau kategori.", null);
        this.ctx = ctx;

        Ui.Btn cari = Ui.tombol("Cari", Ui.K.PRIMARY);
        Ui.Btn semua = Ui.tombol("Tampilkan Semua", Ui.K.GHOST);
        Ui.Card filter = Ui.kartuFilter(jenis, kata, cari, semua);
        cari.addActionListener(e -> refresh());
        kata.addActionListener(e -> refresh());
        semua.addActionListener(e -> {
            kata.setText("");
            jenis.setSelectedIndex(0);
            refresh();
        });

        grid.setOpaque(false);
        tambah(filter);
        info.setBorder(javax.swing.BorderFactory.createEmptyBorder(14, 4, 14, 0));
        tambah(info);
        tambah(grid);
        selesai();
        refresh();
    }

    @Override
    public void refresh() {
        List<Buku> semua = ctx.buku.semua();
        List<Buku> hasil = kata.getText().isBlank() ? semua
                : ctx.buku.cari(jenis.getSelectedIndex() + 1, kata.getText());
        info.setText("Menampilkan " + hasil.size() + " dari " + semua.size() + " buku");
        grid.removeAll();
        int i = 0;
        for (Buku b : hasil) {
            grid.add(new Kartu(b, i++));
        }
        if (hasil.isEmpty()) {
            JPanel kosong = new JPanel(new BorderLayout());
            kosong.setOpaque(false);
            kosong.add(Ui.lbl("Tidak ada buku yang cocok.", Ui.f(14), Ui.MUTED), BorderLayout.CENTER);
            grid.add(kosong);
        }
        grid.revalidate();
        grid.repaint();
    }

    /** Grid responsif: jumlah kolom menyesuaikan lebar jendela. */
    private static final class GridKartu implements LayoutManager {
        private static final int MIN = 250, GAP = 20, TINGGI = 262;

        private int kolom(Container c) {
            int w = c.getWidth() > 0 ? c.getWidth() : 1000;
            return Math.max(1, (w + GAP) / (MIN + GAP));
        }

        @Override
        public void addLayoutComponent(String n, java.awt.Component c) {
        }

        @Override
        public void removeLayoutComponent(java.awt.Component c) {
        }

        @Override
        public Dimension preferredLayoutSize(Container c) {
            int n = c.getComponentCount();
            if (n == 1 && !(c.getComponent(0) instanceof Kartu)) {
                return new Dimension(100, 80);
            }
            int baris = (int) Math.ceil(n / (double) kolom(c));
            return new Dimension(100, Math.max(0, baris * (TINGGI + GAP) - GAP));
        }

        @Override
        public Dimension minimumLayoutSize(Container c) {
            return preferredLayoutSize(c);
        }

        @Override
        public void layoutContainer(Container c) {
            Insets in = c.getInsets();
            int k = kolom(c);
            int lebar = (c.getWidth() - in.left - in.right - GAP * (k - 1)) / k;
            if (c.getComponentCount() == 1 && !(c.getComponent(0) instanceof Kartu)) {
                c.getComponent(0).setBounds(in.left, 0, c.getWidth(), 80);
                return;
            }
            for (int i = 0; i < c.getComponentCount(); i++) {
                int r = i / k, col = i % k;
                c.getComponent(i).setBounds(in.left + col * (lebar + GAP), r * (TINGGI + GAP), lebar, TINGGI);
            }
        }
    }

    private static final class Kartu extends JComponent {
        private final Buku buku;
        private final int urut;

        Kartu(Buku buku, int urut) {
            this.buku = buku;
            this.urut = urut;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = Ui.aa(g);
            int w = getWidth() - 1, h = getHeight() - 1;
            RoundRectangle2D bentuk = new RoundRectangle2D.Double(0, 0, w, h - 8, 20, 20);
            for (int i = 5; i >= 1; i--) {
                g2.setColor(new Color(14, 26, 61, 3));
                g2.fill(new RoundRectangle2D.Double(i, i + 3, w - 2 * i, h - 8 - i + 2, 20, 20));
            }
            g2.setColor(Color.WHITE);
            g2.fill(bentuk);
            // sampul berwarna
            Graphics2D c = (Graphics2D) g2.create();
            c.clip(bentuk);
            Color[] warna = SAMPUL[urut % SAMPUL.length];
            boolean kuning = urut % SAMPUL.length == 5;
            c.setPaint(new GradientPaint(0, 0, warna[0], w, 120, warna[1]));
            c.fillRect(0, 0, w + 1, 120);
            c.setColor(new Color(0, 0, 0, 51));
            c.fillRect(0, 0, 14, 120);
            c.setColor(new Color(255, 255, 255, 36));
            c.fillRect(14, 0, 2, 120);
            c.setColor(new Color(255, 255, 255, 41));
            c.fill(new Ellipse2D.Double(w - 116, 76, 150, 150));
            Path2D pita = new Path2D.Double();
            pita.moveTo(w - 29, 0);
            pita.lineTo(w - 18, 0);
            pita.lineTo(w - 18, 50);
            pita.lineTo(w - 23.5, 39);
            pita.lineTo(w - 29, 50);
            pita.closePath();
            c.setColor(kuning ? Ui.INK : Ui.GOLD);
            c.fill(pita);
            c.setColor(kuning ? Ui.INK : Color.WHITE);
            c.setFont(Ui.fh(16));
            FontMetrics fm = c.getFontMetrics();
            List<String> baris = bungkus(buku.getJudul(), fm, w - 66, 3);
            int y = 120 - 14 - (baris.size() - 1) * 20;
            for (String s : baris) {
                c.drawString(s, 28, y);
                y += 20;
            }
            c.dispose();
            // isi
            g2.setColor(Ui.TEXT);
            g2.setFont(Ui.fs(14));
            g2.drawString(Ui.potong(buku.getPenulis(), g2.getFontMetrics(), w - 32), 16, 120 + 28);
            g2.setColor(Ui.MUTED);
            g2.setFont(Ui.f(12));
            g2.drawString(buku.getId(), 16, 120 + 46);
            // pil kategori & stok
            int by = h - 8 - 42;
            g2.setFont(Ui.fs(12));
            FontMetrics f2 = g2.getFontMetrics();
            String kat = Ui.potong(buku.getKategori(), f2, w / 2 - 30);
            int kw = f2.stringWidth(kat) + 20;
            g2.setColor(Ui.SOFT_BLUE);
            g2.fill(new RoundRectangle2D.Double(16, by, kw, 24, 24, 24));
            g2.setColor(new Color(0xD2E3FC));
            g2.draw(new RoundRectangle2D.Double(16.5, by + 0.5, kw - 1, 23, 24, 24));
            g2.setColor(new Color(0x1E4FD8));
            g2.drawString(kat, 26, by + 16);

            int stok = buku.getStok();
            String st = stok <= 0 ? "Stok 0 · Habis" : "Stok " + stok + " · " + (stok <= 2 ? "Terbatas" : "Tersedia");
            Color bg = stok <= 0 ? new Color(0xFEF2F2) : stok <= 2 ? new Color(0xFFF8E1) : new Color(0xECFDF5);
            Color bd = stok <= 0 ? new Color(0xFECACA) : stok <= 2 ? new Color(0xFFE082) : new Color(0xA7F3D0);
            Color tx = stok <= 0 ? new Color(0x991B1B) : stok <= 2 ? new Color(0x8F6B00) : new Color(0x065F46);
            int sw = f2.stringWidth(st) + 20;
            int sx = w - 16 - sw;
            g2.setColor(bg);
            g2.fill(new RoundRectangle2D.Double(sx, by, sw, 24, 24, 24));
            g2.setColor(bd);
            g2.draw(new RoundRectangle2D.Double(sx + 0.5, by + 0.5, sw - 1, 23, 24, 24));
            g2.setColor(tx);
            g2.drawString(st, sx + 10, by + 16);
            g2.setColor(Ui.LINE);
            g2.draw(new RoundRectangle2D.Double(0.5, 0.5, w - 1, h - 9, 20, 20));
            g2.dispose();
        }

        private static List<String> bungkus(String teks, FontMetrics fm, int lebar, int maks) {
            List<String> hasil = new ArrayList<>();
            StringBuilder cur = new StringBuilder();
            for (String kata : teks.split(" ")) {
                String coba = cur.length() == 0 ? kata : cur + " " + kata;
                if (fm.stringWidth(coba) > lebar && cur.length() > 0) {
                    hasil.add(cur.toString());
                    cur = new StringBuilder(kata);
                } else {
                    cur = new StringBuilder(coba);
                }
            }
            if (cur.length() > 0) {
                hasil.add(cur.toString());
            }
            if (hasil.size() > maks) {
                hasil = new ArrayList<>(hasil.subList(0, maks));
                hasil.set(maks - 1, Ui.potong(hasil.get(maks - 1) + "…", fm, lebar));
            }
            return hasil;
        }
    }
}
