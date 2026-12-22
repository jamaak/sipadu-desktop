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
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

class KatalogPanel extends Halaman {
    private final AppContext ctx;
    private final Ui.Combo<String> jenis = Ui.pilihan("Judul", "Penulis", "Kategori");
    private final Ui.Field kata = Ui.kolomIsi("Masukkan kata kunci buku...");
    private final javax.swing.JLabel info = Ui.lbl(" ", Ui.fs(12), Ui.INK);
    private final JPanel grid = new JPanel(new GridKartu());

    private static final int[] SAMPUL = {0x2347D6, 0x0E1A3D, 0x0F8B8D, 0x5B3FE0, 0x0B6B3A, 0xF2B01E, 0x1B2A55,
            0xB42318};

    KatalogPanel(AppContext ctx) {
        super(null, "Katalog Buku", "Cari koleksi berdasarkan judul, penulis, atau kategori dan pantau stoknya.", null);
        this.ctx = ctx;

        Ui.Btn cari = Ui.tombol("Cari", Ui.K.PRIMARY);
        cari.ikon = "search";
        Ui.Btn semua = Ui.tombol("Tampilkan Semua", Ui.K.GHOST);
        // kata kunci mengisi sisa lebar agar tetap terbaca di jendela 1000 px
        Ui.Card filter = new Ui.Card();
        filter.setLayout(new BorderLayout(10, 0));
        jenis.setPreferredSize(new java.awt.Dimension(130, 46));
        jenis.getAccessibleContext().setAccessibleName("Cari berdasarkan");
        kata.getAccessibleContext().setAccessibleName("Kata kunci");
        JPanel tombol = new JPanel(new java.awt.GridBagLayout());
        tombol.setOpaque(false);
        tombol.add(cari);
        java.awt.GridBagConstraints g = new java.awt.GridBagConstraints();
        g.insets = new java.awt.Insets(0, 8, 0, 0);
        tombol.add(semua, g);
        JPanel kiri = Ui.kolom();
        kiri.add(Ui.kiri(Ui.lbl("Cari berdasarkan", Ui.fs(12), Ui.MUTED)));
        kiri.add(Ui.jarak(8));
        kiri.add(Ui.kiri(jenis));
        JPanel tengah = Ui.kolom();
        tengah.add(Ui.kiri(Ui.lbl("Kata kunci", Ui.fs(12), Ui.MUTED)));
        tengah.add(Ui.jarak(8));
        tengah.add(Ui.kiri(kata));
        jenis.setMaximumSize(new java.awt.Dimension(130, 46));
        kata.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, 46));
        tombol.setBorder(javax.swing.BorderFactory.createEmptyBorder(22, 0, 0, 0));
        filter.add(kiri, BorderLayout.WEST);
        filter.add(tengah, BorderLayout.CENTER);
        filter.add(tombol, BorderLayout.EAST);
        cari.addActionListener(e -> refresh());
        kata.addActionListener(e -> refresh());
        semua.addActionListener(e -> {
            kata.setText("");
            jenis.setSelectedIndex(0);
            refresh();
        });

        grid.setOpaque(false);
        tambah(filter);
        info.setBorder(javax.swing.BorderFactory.createEmptyBorder(18, 0, 14, 0));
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
        private static final int MIN = 215, GAP = 16, TINGGI = 298;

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
            g2.setColor(Color.WHITE);
            g2.fill(new RoundRectangle2D.Double(0, 0, w, h, 24, 24));
            g2.setColor(Ui.LINE);
            g2.draw(new RoundRectangle2D.Double(0.5, 0.5, w - 1, h - 1, 24, 24));
            // sampul
            int warna = SAMPUL[urut % SAMPUL.length];
            boolean terang = warna == 0xF2B01E || warna == 0x0F8B8D;
            g2.setColor(new Color(warna));
            g2.fillRoundRect(14, 14, w - 28, 128, 18, 18);
            g2.setColor(terang ? Ui.INK : Ui.GOLD);
            g2.fillRoundRect(w - 36, 12, 7, 24, 4, 4);
            g2.setColor(terang ? Ui.INK : Color.WHITE);
            g2.setFont(Ui.fs(11));
            g2.drawString(buku.getId(), 28, 40);
            g2.setFont(Ui.fh(15));
            List<String> baris = bungkus(buku.getJudul(), g2.getFontMetrics(), w - 56, 3);
            int y = 128 - (baris.size() - 1) * 20;
            for (String s : baris) {
                g2.drawString(s, 28, y);
                y += 20;
            }
            // judul & penulis
            g2.setColor(Ui.INK);
            List<String> judul = bungkus(buku.getJudul(), g2.getFontMetrics(), w - 28, 2);
            y = 170;
            for (String s : judul) {
                g2.drawString(s, 14, y);
                y += 19;
            }
            g2.setColor(Ui.MUTED);
            g2.setFont(Ui.f(12));
            g2.drawString(Ui.potong(buku.getPenulis(), g2.getFontMetrics(), w - 28), 14, y + 2);

            // pil kategori & stok; ditumpuk bila kartu sempit
            int stok = buku.getStok();
            String st = stok <= 0 ? "Habis, stok 0" : (stok <= 2 ? "Terbatas" : "Tersedia") + ", stok " + stok;
            Color bg = new Color(stok <= 0 ? 0xFDECEA : stok <= 2 ? 0xFFF0D6 : 0xE8F5EE);
            Color tx = new Color(stok <= 0 ? 0xB42318 : stok <= 2 ? 0x7A5200 : 0x0B6B3A);
            g2.setFont(Ui.fs(11));
            FontMetrics fm = g2.getFontMetrics();
            String kat = Ui.potong(buku.getKategori(), fm, w - 48);
            int kw = fm.stringWidth(kat) + 18, sw = fm.stringWidth(st) + 32;
            boolean muat = kw + sw + 36 <= w;
            int sy = h - 34, ky = muat ? sy : sy - 26;
            int sx = muat ? w - 14 - sw : 14;
            g2.setColor(Ui.LINE);
            g2.fillRect(14, ky - 10, w - 28, 1);
            g2.setColor(new Color(0xEEEDFD));
            g2.fillRoundRect(14, ky, kw, 22, 22, 22);
            g2.setColor(Ui.BLUE);
            g2.drawString(kat, 23, ky + 15);
            g2.setColor(bg);
            g2.fillRoundRect(sx, sy, sw, 22, 22, 22);
            Icons.draw(g2, stok <= 0 ? "err" : stok <= 2 ? "clock" : "ok", sx + 8, sy + 5, 12, tx);
            g2.setColor(tx);
            g2.drawString(st, sx + 24, sy + 15);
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
