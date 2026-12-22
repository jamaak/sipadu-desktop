package com.sipadu.gui;

import javax.swing.BorderFactory;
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
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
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

        switch (peran) {
            case PENGUNJUNG -> {
                tambah("absensi", "Absensi Kunjungan", "hadir", new AbsensiPanel(ctx));
                tambah("katalog", "Katalog Buku", "open", new KatalogPanel(ctx));
            }
            case ADMIN -> {
                tambah("buku", "Manajemen Buku", "books", new BukuPanel(ctx));
                tambah("anggota", "Keanggotaan", "idcard", new AnggotaPanel(ctx));
                tambah("pinjam", "Peminjaman & Pengembalian", "swap", new PeminjamanPanel(ctx));
            }
            default -> {
                dataPeminjam = new DataPeminjamPanel(ctx);
                tambah("dashboard", "Dashboard Pelaporan", "dash",
                        new DashboardPanel(ctx, () -> tampil("data")));
                tambah("data", "Data Peminjam", "group", dataPeminjam);
            }
        }

        JPanel kanan = new JPanel(new BorderLayout());
        kanan.add(buatHeader(peran), BorderLayout.NORTH);
        konten.setOpaque(false);
        for (Map.Entry<String, JComponent> e : halaman.entrySet()) {
            konten.add(e.getValue(), e.getKey());
        }
        kanan.add(konten, BorderLayout.CENTER);

        setLayout(new BorderLayout());
        add(new Sidebar(), BorderLayout.WEST);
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
            if (m.aktif) {
                judulHalaman = m.teks;
                ikonHalaman = m.ikon;
            }
        }
        if (header != null) {
            header.repaint();
        }
    }

    private String judulHalaman = "";
    private String ikonHalaman = "";
    private JPanel header;

    // ---------------------------------------------------------------- header
    private JPanel buatHeader(Peran peran) {
        header = new JPanel(new BorderLayout(20, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = Ui.aa(g);
                int w = getWidth(), h = getHeight();
                g2.setColor(Color.WHITE);
                g2.fillRect(0, 0, w, h);
                g2.setColor(Ui.LINE);
                g2.fillRect(0, h - 1, w, 1);
                Icons.draw(g2, ikonHalaman, 24, (h - 20) / 2.0, 20, Ui.BLUE);
                g2.setFont(Ui.fh(16));
                g2.setColor(Ui.INK);
                g2.drawString(judulHalaman, 52, h / 2 + 6);

                boolean kios = judulHalaman.startsWith("Absensi");
                String t = kios ? "Kios Pintu Masuk" : judulHalaman.startsWith("Katalog") ? "Koleksi Aktif" : peran == Peran.ADMIN ? "Admin Operasional" : peran.label;
                Color tinta = kios ? Ui.HIJAU : Ui.BLUE;
                g2.setFont(Ui.fs(12));
                int lebar = g2.getFontMetrics().stringWidth(t) + 42, x = w - 24 - lebar, y = (h - 26) / 2;
                g2.setColor(kios ? new Color(0xE8F5EE) : new Color(0xEEEDFD));
                g2.fillRoundRect(x, y, lebar, 26, 26, 26);
                Icons.draw(g2, kios ? "ok" : peran == Peran.ADMIN ? "shield" : "open", x + 11, y + 6, 14, tinta);
                g2.setColor(tinta);
                g2.drawString(t, x + 31, y + 17);
                g2.dispose();
            }
        };
        header.setPreferredSize(new Dimension(100, 66));
        if (peran == Peran.KEPALA) {
            header.setLayout(new java.awt.GridBagLayout());
            Ui.Field cari = Ui.kolomIsi("Cari sirkulasi, buku, atau peminjam...");
            cari.setPreferredSize(new Dimension(300, 40));
            cari.addActionListener(e -> {
                dataPeminjam.cari(cari.getText());
                tampil("data");
            });
            header.add(cari);
        }
        return header;
    }

    // ---------------------------------------------------------------- sidebar
    private final class Sidebar extends JPanel {
        Sidebar() {
            setLayout(new BorderLayout());
            setPreferredSize(new Dimension(272, 100));
            setOpaque(false);

            JPanel atas = Ui.kolom();
            atas.setBorder(BorderFactory.createEmptyBorder(22, 18, 0, 18));
            atas.add(Ui.kiri(logo()));
            atas.add(Ui.jarak(30));
            for (Menu m : menu) {
                atas.add(Ui.kiri(m));
                atas.add(Ui.jarak(6));
            }

            Menu logout = new Menu("logout", "Logout", "logout");
            logout.klik = keluar;
            JPanel bawah = Ui.kolom();
            bawah.setBorder(BorderFactory.createEmptyBorder(0, 18, 20, 18));
            JPanel garis = new JPanel();
            garis.setBackground(new Color(0x1E2B55));
            garis.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
            garis.setPreferredSize(new Dimension(10, 1));
            bawah.add(Ui.kiri(garis));
            bawah.add(Ui.jarak(14));
            bawah.add(Ui.kiri(logout));

            add(atas, BorderLayout.NORTH);
            add(bawah, BorderLayout.SOUTH);
        }

        private JComponent logo() {
            JComponent p = new JComponent() {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = Ui.aa(g);
                    g2.setColor(new Color(0x1B2A55));
                    g2.fillRoundRect(3, 6, 36, 36, 14, 14);
                    Icons.draw(g2, "open", 11, 14, 20, Color.WHITE);
                    g2.setColor(Ui.GOLD);
                    g2.fillRoundRect(32, 2, 4, 8, 2, 2);
                    g2.setColor(Color.WHITE);
                    g2.setFont(Ui.fh(19));
                    g2.drawString("SIPADU", 47, 23);
                    g2.setColor(new Color(0x9AA6CC));
                    g2.setFont(Ui.f(12));
                    g2.drawString("Perpustakaan Terpadu", 47, 40);
                    g2.dispose();
                }
            };
            p.setPreferredSize(new Dimension(228, 46));
            p.setMaximumSize(new Dimension(228, 46));
            return p;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = Ui.aa(g);
            g2.setColor(Ui.INK);
            g2.fillRect(0, 0, getWidth(), getHeight());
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
            return new Dimension(236, 50);
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, 50);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = Ui.aa(g);
            int w = getWidth(), h = getHeight();
            Color tinta;
            if (aktif) {
                g2.setColor(Ui.GOLD);
                g2.fillRoundRect(0, 0, w, h - 4, 14, 14);
                tinta = Ui.INK;
            } else {
                if (hover) {
                    g2.setColor(new Color(0x1B2A55));
                    g2.fillRoundRect(0, 0, w, h - 4, 14, 14);
                }
                tinta = klik != null && !hover ? new Color(0x9AA6CC) : Color.WHITE;
            }
            Icons.draw(g2, ikon, 14, (h - 4 - 20) / 2.0, 20, tinta);
            g2.setFont(Ui.fs(13.5f));
            g2.setColor(tinta);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(teks, 42, (h - 4 + fm.getAscent() - fm.getDescent()) / 2f);
            g2.dispose();
        }
    }
}
