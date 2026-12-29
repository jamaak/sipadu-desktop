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
import java.util.ArrayList;
import java.util.List;

class KatalogPanel extends Halaman {
    private final AppContext ctx;
    private final Ui.Combo<String> jenis = Ui.pilihan("Judul", "Penulis", "Kategori");
    private final Ui.Field kata = Ui.kolomIsi("Masukkan kata kunci buku...");
    private final javax.swing.JLabel info = Ui.lbl(" ", Ui.fs(12), Ui.INK);
    private final JPanel grid = new JPanel(new GridKartu());
    private final JPanel topik = new JPanel(new java.awt.GridLayout(0, 6, 8, 8));

    private final JPanel teratas = new JPanel(new java.awt.GridLayout(1, 4, 16, 0));
    private final JPanel bagianTeratas = Ui.kolom();

    private static final int[] SAMPUL = {0x2347D6, 0x0E1A3D, 0x0F8B8D, 0x5B3FE0, 0x0B6B3A, 0xF2B01E, 0x1B2A55,
            0xB42318};

    KatalogPanel(AppContext ctx) {
        super("Jelajahi koleksi", "Katalog Buku", "Cari koleksi berdasarkan judul, penulis, atau kategori dan pantau stoknya.", null);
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
        teratas.setOpaque(false);
        bagianTeratas.setBorder(javax.swing.BorderFactory.createEmptyBorder(20, 0, 0, 0));
        bagianTeratas.add(Ui.kiri(judulBagian("Peminjaman", "Paling sering dipinjam")));
        bagianTeratas.add(Ui.kiri(teratas));
        tambah(bagianTeratas);
        javax.swing.JComponent topikJudul = judulBagian("Discovery", "Topik koleksi");
        topikJudul.setBorder(javax.swing.BorderFactory.createEmptyBorder(20, 0, 0, 0));
        tambah(topikJudul);
        topik.setOpaque(false);
        topik.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 8, 0));
        tambah(topik);
        info.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 8, 0));
        tambah(judulBagian("Koleksi", "Semua buku"));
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
        isiTopik(semua);
        isiTeratas(semua);
        grid.removeAll();
        int i = 0;
        for (Buku b : hasil) {
            Kartu kartu = new Kartu(b, i++, ctx.reservasi.perluReservasi(b));
            kartu.setToolTipText("Klik untuk melihat detail buku");
            padaKlik(kartu, b);
            grid.add(kartu);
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

    private void padaKlik(JComponent kartu, Buku b) {
        kartu.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                detail(b);
            }
        });
    }

    private void detail(Buku b) {
        String[] info = infoBuku(b.getJudul());
        boolean penuh = ctx.reservasi.perluReservasi(b);
        JPanel isi = Ui.kolom();
        isi.add(Ui.kiri(Ui.lbl(b.getJudul(), Ui.fh(18), Ui.INK)));
        isi.add(Ui.jarak(10));
        for (String baris : new String[]{"Penulis: " + b.getPenulis(),
                "Tahun terbit: " + (info[0].isBlank() ? "belum diisi" : info[0]),
                "Kategori: " + b.getKategori(),
                penuh ? "Stok: tidak tersedia, bisa direservasi" : "Stok: " + b.getStok()}) {
            isi.add(Ui.kiri(Ui.lbl(baris, Ui.f(13), Ui.TEXT)));
            isi.add(Ui.jarak(4));
        }
        javax.swing.JTextArea teks = new javax.swing.JTextArea(info[1]);
        teks.setLineWrap(true);
        teks.setWrapStyleWord(true);
        teks.setEditable(false);
        teks.setFocusable(false);
        teks.setOpaque(false);
        teks.setFont(Ui.f(13));
        teks.setForeground(Ui.MUTED);
        teks.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 0, 12, 0));
        teks.setPreferredSize(new Dimension(420, 92));
        teks.setMaximumSize(new Dimension(420, 92));
        isi.add(Ui.kiri(teks));
        boolean[] cariPenulis = {false};
        Ui.Btn lain = new Ui.Btn("Lihat semua buku penulis ini", Ui.K.GHOST, true);
        lain.addActionListener(e -> {
            cariPenulis[0] = true;
            javax.swing.SwingUtilities.getWindowAncestor(lain).dispose();
        });
        isi.add(Ui.kiri(lain));
        isi.setPreferredSize(new Dimension(420, 268));
        boolean pesan = Ui.modal(this, "Detail buku", isi, penuh ? "Reservasi" : null, Ui.K.PRIMARY,
                penuh ? () -> null : null);
        if (cariPenulis[0]) {
            jenis.setSelectedIndex(1);
            kata.setText(b.getPenulis());
            refresh();
            getVerticalScrollBar().setValue(0);
        } else if (pesan && penuh) {
            reservasi(b);
        }
    }

    /** {tahun, deskripsi}; berkas data/info_buku.txt menimpa bawaan aplikasi. */
    private String[] infoBuku(String judul) {
        String[] hasil = {"", "Deskripsi belum tersedia."};
        java.util.List<String> baris = new ArrayList<>();
        try (var in = Ui.class.getResourceAsStream("info_buku.txt")) {
            baris.addAll(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).lines().toList());
            java.nio.file.Path luar = ctx.config.getBukuCsv().resolveSibling("info_buku.txt");
            if (java.nio.file.Files.exists(luar)) {
                baris.addAll(java.nio.file.Files.readAllLines(luar));
            }
        } catch (java.io.IOException ignored) {
            // berkas luar tidak terbaca: pakai bawaan
        }
        for (String s : baris) {
            String[] k = s.split("\\|", 3);
            if (k.length == 3 && k[0].trim().equalsIgnoreCase(judul)) {
                hasil = new String[]{k[1].trim(), k[2].trim()};
            }
        }
        return hasil;
    }

    private void reservasi(Buku b) {
        Ui.Field id = Ui.kolomIsi("ID Anggota, mis. AGT001");
        JPanel isi = Ui.kolom();
        isi.add(Ui.kiri(Ui.lbl(b.getJudul(), Ui.fs(14), Ui.INK)));
        isi.add(Ui.jarak(4));
        isi.add(Ui.kiri(Ui.lbl("Antrean saat ini: " + ctx.reservasi.antrean(b.getId()).size() + " orang",
                Ui.f(13), Ui.MUTED)));
        isi.add(Ui.jarak(12));
        id.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        isi.add(Ui.kiri(id));
        isi.setPreferredSize(new Dimension(420, 108));
        int[] nomor = {0};
        boolean berhasil = Ui.modal(this, "Reservasi buku", isi, "Reservasi", Ui.K.PRIMARY, () -> {
            try {
                nomor[0] = ctx.reservasi.reservasi(id.getText(), b.getId());
                return null;
            } catch (IllegalArgumentException | IllegalStateException e) {
                return e.getMessage();
            }
        });
        if (berhasil) {
            refresh();
            Ui.toast(this, "Reservasi berhasil. Nomor antrean " + nomor[0] + ".", false);
        }
    }

    void cariJudul(String teks) {
        boolean penulis = !teks.isBlank() && ctx.buku.cari(1, teks).isEmpty() && !ctx.buku.cari(2, teks).isEmpty();
        jenis.setSelectedIndex(penulis ? 1 : 0);
        kata.setText(teks);
        refresh();
    }

    private static javax.swing.JComponent judulBagian(String kecil, String besar) {
        JPanel p = Ui.kolom();
        p.add(Ui.kiri(Ui.lbl(kecil.toUpperCase(), Ui.fb(11), Ui.AKSEN)));
        p.add(Ui.kiri(Ui.lbl(besar, Ui.fh(18), Ui.INK)));
        p.add(Ui.jarak(6));
        return p;
    }

    /** Empat buku dengan riwayat pinjam terbanyak; disembunyikan saat sedang mencari. */
    private void isiTeratas(List<Buku> semua) {
        java.util.Map<String, Long> jumlah = ctx.laporan.semuaPeminjaman().stream().collect(
                java.util.stream.Collectors.groupingBy(p -> p.getBuku().getId(),
                        java.util.stream.Collectors.counting()));
        teratas.removeAll();
        int[] urut = {0};
        semua.stream().filter(b -> jumlah.containsKey(b.getId()))
                .sorted((a, b) -> Long.compare(jumlah.get(b.getId()), jumlah.get(a.getId())))
                .limit(4)
                .forEach(b -> {
                    Unggulan u = new Unggulan(b, ++urut[0], jumlah.get(b.getId()),
                            SAMPUL[semua.indexOf(b) % SAMPUL.length]);
                    padaKlik(u, b);
                    teratas.add(u);
                });
        bagianTeratas.setVisible(kata.getText().isBlank() && urut[0] > 0);
        teratas.revalidate();
    }

    /** Kartu yang naik halus saat disorot kursor. */
    private abstract static class Angkat extends JComponent {
        static final int NAIK = 12;
        private double p;
        private boolean sorot;
        private final javax.swing.Timer gerak = new javax.swing.Timer(15, null);

        Angkat() {
            gerak.addActionListener(e -> {
                double tuju = sorot ? 1 : 0;
                p += (tuju - p) * 0.22;
                if (Math.abs(tuju - p) < 0.01) {
                    p = tuju;
                    gerak.stop();
                }
                repaint();
            });
            setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseEntered(java.awt.event.MouseEvent e) {
                    sorot = true;
                    gerak.start();
                }

                @Override
                public void mouseExited(java.awt.event.MouseEvent e) {
                    sorot = false;
                    gerak.start();
                }
            });
        }

        @Override
        public void removeNotify() {
            gerak.stop();
            super.removeNotify();
        }

        /** Bayangan lalu geser kanvas ke posisi kartu saat ini; tinggiSampul = tinggi gambar sampul. */
        Graphics2D kanvas(Graphics g, int tinggiSampul) {
            Graphics2D g2 = Ui.aa(g);
            int y = (int) Math.round(NAIK * (1 - p));
            g2.translate(0, y);
            for (int i = 1; i <= 8; i++) {
                g2.setColor(new Color(14, 26, 61, (int) (7 * p)));
                g2.fillRoundRect(8 - i, 8, getWidth() - 16 + 2 * i, tinggiSampul - 8 + i, 18, 18);
            }
            return g2;
        }
    }

    private static final class Unggulan extends Angkat {
        private final Buku buku;
        private final int peringkat, warna;
        private final long kali;

        Unggulan(Buku buku, int peringkat, long kali, int warna) {
            this.buku = buku;
            this.peringkat = peringkat;
            this.kali = kali;
            this.warna = warna;
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(180, 320 + NAIK + 6);
        }

        @Override
        protected void paintComponent(Graphics g) {
            int w = getWidth(), h = 320;
            Graphics2D g2 = kanvas(g, h);
            g2.setColor(new Color(0x1F2937));
            g2.fillRoundRect(0, 0, w, h, 16, 16);
            java.awt.image.BufferedImage img = Sampul.ambil(buku.getId());
            if (img != null) {
                Sampul.gambar(g2, img, 10, 10, w - 20, 246);
            } else {
                g2.setColor(new Color(warna));
                g2.fillRoundRect((w - 170) / 2, 10, 170, 246, 14, 14);
            }
            g2.setColor(new Color(0, 0, 0, 210));
            g2.fillRoundRect(10, 10, 100, 28, 28, 28);
            g2.setFont(Ui.fb(13));
            g2.setColor(new Color(0xFFD36B));
            g2.drawString("#" + peringkat, 20, 29);
            g2.setColor(Color.WHITE);
            g2.setFont(Ui.fs(11));
            g2.drawString("Populer", 48, 29);
            g2.setFont(Ui.fh(14));
            g2.drawString(Ui.potong(buku.getJudul(), g2.getFontMetrics(), w - 24), 12, h - 34);
            g2.setFont(Ui.f(12));
            g2.drawString(kali + "x dipinjam", 12, h - 14);
            g2.dispose();
        }
    }

    /** Tombol topik: jalan pintas untuk pencarian "Kategori" yang sudah ada. */
    private void isiTopik(List<Buku> semua) {
        topik.removeAll();
        topik.add(chip("Semua", "", kata.getText().isBlank()));
        semua.stream().map(Buku::getKategori).filter(k -> !k.isBlank()).distinct().sorted()
                .forEach(k -> topik.add(chip(k, k,
                        jenis.getSelectedIndex() == 2 && k.equalsIgnoreCase(kata.getText()))));
        topik.revalidate();
        topik.repaint();
    }

    private Ui.Btn chip(String teks, String kunci, boolean aktif) {
        Ui.Btn b = new Ui.Btn(teks, aktif ? Ui.K.PRIMARY : Ui.K.GHOST, true);
        b.arc = 30;
        b.setToolTipText(teks);
        b.addActionListener(e -> {
            jenis.setSelectedIndex(kunci.isEmpty() ? 0 : 2);
            kata.setText(kunci);
            refresh();
        });
        return b;
    }

    /** Grid responsif: jumlah kolom menyesuaikan lebar jendela. */
    private static final class GridKartu implements LayoutManager {
        private static final int MIN = 170, GAP = 20, TINGGI = 376;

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

    private static final class Kartu extends Angkat {
        private final Buku buku;
        private final int urut;
        final boolean penuh;

        Kartu(Buku buku, int urut, boolean penuh) {
            this.penuh = penuh;
            this.buku = buku;
            this.urut = urut;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = kanvas(g, 240);
            int w = getWidth();
            java.awt.image.BufferedImage img = Sampul.ambil(buku.getId());
            if (img != null) {
                Sampul.gambar(g2, img, 0, 0, w, 240);
            } else {
            // sampul tegak
            int warna = SAMPUL[urut % SAMPUL.length];
            boolean terang = warna == 0xF2B01E;
            g2.setColor(new Color(warna));
            g2.fillRoundRect(0, 0, w, 240, 14, 14);
            g2.setColor(new Color(0, 0, 0, 40));
            g2.fillRect(10, 0, 2, 240); // lipatan punggung buku
            g2.setColor(terang ? Ui.GELAP : Color.WHITE);
            g2.setFont(Ui.fs(11));
            g2.drawString(buku.getId(), 24, 28);
            g2.setFont(Ui.fh(18));
            int atas = 72;
            for (String s : bungkus(buku.getJudul(), g2.getFontMetrics(), w - 40, 5)) {
                g2.drawString(s, 24, atas);
                atas += 25;
            }
            }
            // judul, penulis, kategori, stok
            g2.setColor(Ui.INK);
            g2.setFont(Ui.fs(14));
            int y = 264;
            for (String s : bungkus(buku.getJudul(), g2.getFontMetrics(), w - 4, 2)) {
                tengah(g2, s, w, y);
                y += 19;
            }
            g2.setColor(Ui.MUTED);
            g2.setFont(Ui.f(12));
            tengah(g2, Ui.potong(buku.getPenulis(), g2.getFontMetrics(), w), w, y);
            int stok = buku.getStok();
            String st = penuh ? (stok <= 0 ? "Habis" : "Dipesan") + ", klik reservasi"
                    : (stok <= 2 ? "Terbatas" : "Tersedia") + ", stok " + stok;
            g2.setColor(Ui.tinta(penuh ? 0xB42318 : stok <= 2 ? 0x7A5200 : 0x0B6B3A));
            tengah(g2, st, w, y + 19);
            String kat = Ui.potong(buku.getKategori(), g2.getFontMetrics(), w - 24);
            int kw = g2.getFontMetrics().stringWidth(kat) + 22;
            g2.setColor(Ui.latar(0xEAF5FD));
            g2.fillRoundRect((w - kw) / 2, y + 28, kw, 24, 24, 24);
            g2.setColor(Ui.AKSEN);
            tengah(g2, kat, w, y + 44);
            g2.dispose();
        }

        private static void tengah(Graphics2D g2, String s, int w, int y) {
            g2.drawString(s, (w - g2.getFontMetrics().stringWidth(s)) / 2, y);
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
