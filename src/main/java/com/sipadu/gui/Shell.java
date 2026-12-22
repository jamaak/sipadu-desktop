package com.sipadu.gui;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JComponent;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.net.URL;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Isi jendela utama (sidebar + header + halaman); dipisah dari JFrame agar mudah diuji. */
class Shell extends JPanel {
    private final AppContext ctx;
    private final CardLayout tumpuk = new CardLayout();
    private final JPanel konten = new JPanel(tumpuk);
    private final Map<String, JComponent> halaman = new LinkedHashMap<>();
    private final List<Menu> menu = new ArrayList<>();
    private DataPeminjamPanel dataPeminjam;

    private final Runnable keluar;

    Shell(AppContext ctx, Peran peran, String nama, Runnable keluar) {
        this.ctx = ctx;
        this.keluar = keluar;

        String label;
        String layanan;
        String profilNama;
        String profilSub;
        switch (peran) {
            case PENGUNJUNG -> {
                label = "PENGUNJUNG";
                layanan = "SIPADU • LAYANAN PENGUNJUNG";
                profilNama = "Pengunjung";
                profilSub = "Masuk sebagai Tamu";
                tambah("absensi", "Absensi Kunjungan", "cal", new AbsensiPanel(ctx));
                tambah("katalog", "Katalog Buku", "book", new KatalogPanel(ctx));
            }
            case ADMIN -> {
                label = "ADMINISTRATOR";
                layanan = "SIPADU • LAYANAN ADMIN";
                profilNama = "Admin";
                profilSub = "Administrator";
                tambah("buku", "Manajemen Buku", "book", new BukuPanel(ctx));
                tambah("anggota", "Keanggotaan", "group", new AnggotaPanel(ctx));
                tambah("pinjam", "Peminjaman & Pengembalian", "swap", new PeminjamanPanel(ctx));
            }
            default -> {
                label = "KEPALA OPERASIONAL";
                layanan = null;
                profilNama = "Kepala Operasional";
                profilSub = "Monitoring Eksekutif";
                dataPeminjam = new DataPeminjamPanel(ctx);
                tambah("dashboard", "Dashboard Pelaporan", "dash",
                        new DashboardPanel(ctx, () -> tampil("data")));
                tambah("data", "Data Peminjam", "group", dataPeminjam);
            }
        }

        JPanel kanan = new JPanel(new BorderLayout());
        kanan.add(buatHeader(layanan, profilNama, profilSub, peran == Peran.KEPALA), BorderLayout.NORTH);
        konten.setOpaque(false);
        for (Map.Entry<String, JComponent> e : halaman.entrySet()) {
            konten.add(e.getValue(), e.getKey());
        }
        kanan.add(konten, BorderLayout.CENTER);

        setLayout(new BorderLayout());
        add(new Sidebar(label), BorderLayout.WEST);
        add(kanan, BorderLayout.CENTER);

        tampil(halaman.keySet().iterator().next());
    }

    private void tambah(String kunci, String teks, String ikon, JComponent isi) {
        halaman.put(kunci, isi);
        menu.add(new Menu(kunci, teks, ikon));
    }

    private void tampil(String kunci) {
        tumpuk.show(konten, kunci);
        JComponent c = halaman.get(kunci);
        if (c instanceof Refreshable r) {
            r.refresh();
        }
        for (Menu m : menu) {
            m.aktif = m.kunci.equals(kunci);
            m.repaint();
        }
    }

    // ---------------------------------------------------------------- header
    private JPanel buatHeader(String layanan, String nama, String sub, boolean denganCari) {
        JPanel h = new JPanel(new BorderLayout(20, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(Color.WHITE);
                g.fillRect(0, 0, getWidth(), getHeight());
                g.setColor(new Color(14, 26, 61, 20));
                g.fillRect(0, getHeight() - 1, getWidth(), 1);
            }
        };
        h.setOpaque(false);
        h.setPreferredSize(new Dimension(100, 66));
        h.setBorder(BorderFactory.createEmptyBorder(0, 32, 0, 32));

        JPanel kiri = new JPanel(new java.awt.GridBagLayout());
        kiri.setOpaque(false);
        if (denganCari) {
            Ui.Field cari = Ui.kolomIsi("Cari nomor sirkulasi, buku, atau peminjam...");
            cari.setPreferredSize(new Dimension(380, 40));
            cari.addActionListener(e -> {
                dataPeminjam.cari(cari.getText());
                tampil("data");
            });
            kiri.add(cari);
        } else {
            kiri.add(Ui.lbl(layanan, Ui.fs(11), Ui.MUTED));
        }

        JPanel profil = new JPanel(new BorderLayout(12, 0));
        profil.setOpaque(false);
        JPanel t = new JPanel();
        t.setLayout(new javax.swing.BoxLayout(t, javax.swing.BoxLayout.Y_AXIS));
        t.setOpaque(false);
        JPanel bungkus = new JPanel(new java.awt.GridBagLayout());
        bungkus.setOpaque(false);
        javax.swing.JLabel n = Ui.lbl(nama, Ui.fs(14), Ui.TEXT);
        javax.swing.JLabel s = Ui.lbl(sub, Ui.f(12), Ui.MUTED);
        n.setAlignmentX(1f);
        s.setAlignmentX(1f);
        t.add(n);
        t.add(s);
        bungkus.add(t);
        JComponent avatar = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = Ui.aa(g);
                g2.setColor(Ui.SOFT_BLUE);
                g2.fill(new Ellipse2D.Double(0, 0, 40, 40));
                Icons.draw(g2, "user", 10, 10, 20, new Color(0x1E4FD8));
                g2.dispose();
            }
        };
        avatar.setPreferredSize(new Dimension(40, 40));
        JPanel av = new JPanel(new java.awt.GridBagLayout());
        av.setOpaque(false);
        av.add(avatar);
        profil.add(bungkus, BorderLayout.CENTER);
        profil.add(av, BorderLayout.EAST);

        h.add(kiri, BorderLayout.WEST);
        h.add(profil, BorderLayout.EAST);
        return h;
    }

    // ---------------------------------------------------------------- sidebar
    private final class Sidebar extends JPanel {
        Sidebar(String label) {
            setLayout(new BorderLayout());
            setPreferredSize(new Dimension(272, 100));
            setOpaque(false);

            JPanel atas = Ui.kolom();
            atas.setBorder(BorderFactory.createEmptyBorder(24, 16, 0, 16));
            atas.add(Ui.kiri(logo()));
            atas.add(Ui.jarak(26));
            javax.swing.JLabel l = Ui.lbl(label, Ui.fs(11), Ui.SIDE_LABEL);
            l.setBorder(BorderFactory.createEmptyBorder(0, 12, 8, 0));
            atas.add(Ui.kiri(l));
            for (Menu m : menu) {
                atas.add(Ui.kiri(m));
                atas.add(Ui.jarak(4));
            }

            Menu logout = new Menu("logout", "Logout", "logout");
            logout.klik = keluar;
            JPanel bawah = Ui.kolom();
            bawah.setBorder(BorderFactory.createEmptyBorder(0, 16, 24, 16));
            bawah.add(Ui.kiri(logout));

            add(atas, BorderLayout.NORTH);
            add(bawah, BorderLayout.SOUTH);
        }

        private JComponent logo() {
            JPanel p = new JPanel(new BorderLayout(12, 0));
            p.setOpaque(false);
            p.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 0));
            JComponent ikon = new JComponent() {
                final Image img = muat();

                Image muat() {
                    URL u = Ui.class.getResource("icon.png");
                    return u == null ? null : new ImageIcon(u).getImage();
                }

                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = Ui.aa(g);
                    g2.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                            java.awt.RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                    g2.setColor(new Color(242, 176, 30, 40));
                    g2.fill(new RoundRectangle2D.Double(0, 0, 44, 44, 16, 16));
                    g2.setColor(new Color(242, 176, 30, 150));
                    g2.setStroke(new java.awt.BasicStroke(3f));
                    g2.draw(new RoundRectangle2D.Double(3, 3, 38, 38, 12, 12));
                    g2.setClip(new RoundRectangle2D.Double(4, 4, 36, 36, 11, 11));
                    if (img != null) {
                        g2.drawImage(img, 4, 4, 36, 36, null);
                    }
                    g2.dispose();
                }
            };
            ikon.setPreferredSize(new Dimension(44, 44));
            JPanel t = Ui.kolom();
            t.add(Ui.lbl("SIPADU", Ui.fh(19), Color.WHITE));
            t.add(Ui.lbl("Perpustakaan Terpadu", Ui.f(11), new Color(0x8A9BE0)));
            p.add(ikon, BorderLayout.WEST);
            p.add(t, BorderLayout.CENTER);
            return p;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = Ui.aa(g);
            g2.setColor(Ui.INK);
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setPaint(new RadialGradientPaint(new Point2D.Double(0, 0), 260f, new float[]{0f, 1f},
                    new Color[]{new Color(242, 176, 30, 56), new Color(242, 176, 30, 0)}));
            g2.fillRect(0, 0, getWidth(), 260);
            g2.dispose();
        }
    }

    private final class Menu extends JComponent {
        final String kunci;
        final String teks;
        final String ikon;
        boolean aktif;
        boolean hover;
        Runnable klik;

        Menu(String kunci, String teks, String ikon) {
            this.kunci = kunci;
            this.teks = teks;
            this.ikon = ikon;
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hover = false;
                    repaint();
                }

                @Override
                public void mouseClicked(MouseEvent e) {
                    if (klik != null) {
                        klik.run();
                    } else {
                        tampil(Menu.this.kunci);
                    }
                }
            });
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(240, 46);
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, 46);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = Ui.aa(g);
            int w = getWidth(), h = getHeight();
            Color tinta;
            if (aktif) {
                g2.setColor(new Color(242, 176, 30, 60));
                g2.fill(new RoundRectangle2D.Double(0, 4, w, h - 2, 14, 14));
                g2.setColor(Ui.GOLD);
                g2.fill(new RoundRectangle2D.Double(0, 0, w, h - 4, 12, 12));
                tinta = Ui.INK;
            } else {
                if (hover) {
                    g2.setColor(new Color(255, 255, 255, 26));
                    g2.fill(new RoundRectangle2D.Double(0, 0, w, h - 4, 12, 12));
                }
                tinta = hover ? Color.WHITE : Ui.SIDE_TEXT;
            }
            Icons.draw(g2, ikon, 14, (h - 4 - 20) / 2.0, 20, tinta);
            g2.setFont(Ui.fs(13.5f));
            g2.setColor(tinta);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(teks, 44, (h - 4 + fm.getAscent() - fm.getDescent()) / 2f);
            g2.dispose();
        }
    }
}
