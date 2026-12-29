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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Isi jendela utama (sidebar + header + halaman); dipisah dari JFrame agar mudah diuji. */
class Shell extends JPanel {
    private final AppContext ctx;
    private final CardLayout tumpuk = new CardLayout();
    private static final java.awt.Image FOTO =
            new javax.swing.ImageIcon(Ui.class.getResource("login_bg.jpg")).getImage();
    private boolean pakaiFoto;
    private final JPanel konten = new JPanel(tumpuk) {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (!pakaiFoto) {
                return;
            }
            Graphics2D g2 = Ui.aa(g);
            g2.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                    java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            int w = getWidth(), h = getHeight();
            double skala = Math.max(w / (double) FOTO.getWidth(null), h / (double) FOTO.getHeight(null));
            int lw = (int) Math.ceil(FOTO.getWidth(null) * skala), lh = (int) Math.ceil(FOTO.getHeight(null) * skala);
            g2.drawImage(FOTO, (w - lw) / 2, (h - lh) / 2, lw, lh, null);
            // lembar kaca sewarna tema supaya tulisan tetap terbaca
            g2.setColor(Ui.alpha(Ui.BG, Ui.gelap ? 190 : 185));
            g2.fillRoundRect(14, 14, w - 28, h - 28, 24, 24);
            g2.setColor(new Color(255, 255, 255, 150));
            g2.drawRoundRect(14, 14, w - 29, h - 29, 24, 24);
            g2.dispose();
        }
    };
    private final Map<String, JComponent> halaman = new LinkedHashMap<>();
    private final List<Menu> menu = new ArrayList<>();
    private DataPeminjamPanel dataPeminjam;
    private KatalogPanel katalog;

    private final Runnable keluar;
    private final Runnable gantiTema;
    private String aktif;

    Shell(AppContext ctx, Peran peran, String nama, Runnable keluar) {
        this.ctx = ctx;
        this.keluar = keluar;
        this.gantiTema = () -> {
            Ui.gantiTema();
            Shell baru = new Shell(ctx, peran, nama, keluar);
            baru.tampil(aktif);
            javax.swing.JRootPane akar = javax.swing.SwingUtilities.getRootPane(this);
            akar.setContentPane(baru);
            akar.revalidate();
            akar.repaint();
        };

        switch (peran) {
            case PENGUNJUNG -> {
                tambah("absensi", "Absensi Kunjungan", "hadir", new AbsensiPanel(ctx));
                katalog = new KatalogPanel(ctx);
                tambah("katalog", "Katalog Buku", "open", katalog);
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

        if (peran == Peran.PENGUNJUNG) {
            pakaiFoto = true;
            konten.setBackground(Ui.BG);
            for (JComponent c : halaman.values()) {
                if (c instanceof Halaman hal) {
                    hal.tembus();
                }
            }
        }

        JPanel kanan = new JPanel(new BorderLayout());
        kanan.add(buatNavbar(peran), BorderLayout.NORTH);
        konten.setOpaque(pakaiFoto);
        for (Map.Entry<String, JComponent> e : halaman.entrySet()) {
            konten.add(e.getValue(), e.getKey());
        }
        kanan.add(konten, BorderLayout.CENTER);

        JPanel kaki = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.CENTER, 0, 8));
        kaki.setBackground(new Color(0x0077CC));
        kaki.add(Ui.lbl("\u00a9 " + java.time.Year.now() + " SIPADU - Perpustakaan Terpadu", Ui.fs(12), Color.WHITE));
        kanan.add(kaki, BorderLayout.SOUTH);

        setLayout(new BorderLayout());
        add(kanan, BorderLayout.CENTER);

        tampil(halaman.keySet().iterator().next());
    }

    private void tambah(String kunci, String teks, String ikon, JComponent isi) {
        halaman.put(kunci, isi);
        menu.add(new Menu(kunci, teks));
    }

    private void tampil(String kunci) {
        aktif = kunci;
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

    // ---------------------------------------------------------------- navbar atas
    private JComponent buatNavbar(Peran peran) {
        JPanel atas = new JPanel(new BorderLayout(20, 0));
        atas.setOpaque(false);
        atas.setBorder(BorderFactory.createEmptyBorder(12, 24, 6, 24));
        atas.add(logo(), BorderLayout.WEST);

        if (peran == Peran.KEPALA) {
            JPanel tengah = new JPanel(new java.awt.GridBagLayout());
            tengah.setOpaque(false);
            Ui.Field cari = Ui.kolomIsi("Cari sirkulasi, buku, atau peminjam...");
            cari.setPreferredSize(new Dimension(320, 40));
            cari.addActionListener(e -> {
                dataPeminjam.cari(cari.getText());
                tampil("data");
            });
            tengah.add(cari);
            atas.add(tengah, BorderLayout.CENTER);
        }

        if (peran == Peran.PENGUNJUNG) {
            JPanel tengah = new JPanel(new BorderLayout());
            tengah.setOpaque(false);
            tengah.setBorder(BorderFactory.createEmptyBorder(2, 30, 2, 30));
            Ui.Field cari = Ui.kolomIsi("Cari judul atau penulis...");
            Ui.Btn tombol = Ui.tombol("Cari", Ui.K.PRIMARY);
            Runnable jalan = () -> {
                katalog.cariJudul(cari.getText());
                tampil("katalog");
            };
            cari.addActionListener(e -> jalan.run());
            tombol.addActionListener(e -> jalan.run());
            tengah.add(cari, BorderLayout.CENTER);
            tengah.add(tombol, BorderLayout.EAST);
            atas.add(tengah, BorderLayout.CENTER);
        }

        JPanel aksi = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 12, 4));
        aksi.setOpaque(false);
        String nama = peran == Peran.ADMIN ? "Admin Operasional" : peran.label;
        aksi.add(Ui.lbl(nama, Ui.fs(13), Ui.MUTED));
        Ui.Btn tema = Ui.tombol(Ui.gelap ? "Mode terang" : "Mode gelap", Ui.K.GHOST);
        tema.setFocusable(false);
        tema.addActionListener(e -> gantiTema.run());
        aksi.add(tema);
        Ui.Btn logout = Ui.tombol("Logout", Ui.K.GOLD);
        logout.addActionListener(e -> keluar.run());
        logout.setFocusable(false);
        aksi.add(logout);
        atas.add(aksi, BorderLayout.EAST);

        JPanel tab = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 4, 0));
        tab.setOpaque(false);
        tab.setBorder(BorderFactory.createEmptyBorder(0, 20, 0, 20));
        menu.forEach(tab::add);

        JPanel nav = new JPanel(new BorderLayout());
        nav.setBackground(Ui.CARD);
        nav.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(6, 0, 0, 0, new Color(0x008FE5)),
                BorderFactory.createMatteBorder(0, 0, 1, 0, Ui.LINE)));
        nav.add(atas, BorderLayout.NORTH);
        nav.add(tab, BorderLayout.SOUTH);
        return nav;
    }

    private JComponent logo() {
        JComponent p = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = Ui.aa(g);
                Logo.gambar(g2, 0, 3, 40);
                g2.setColor(Ui.INK);
                g2.setFont(Ui.fh(20));
                g2.drawString("SIPADU", 48, 22);
                g2.setColor(Ui.MUTED);
                g2.setFont(Ui.f(12));
                g2.drawString("Perpustakaan Terpadu", 48, 39);
                g2.dispose();
            }
        };
        p.setPreferredSize(new Dimension(200, 46));
        return p;
    }

    private final class Menu extends JComponent {
        final String kunci;
        final String teks;
        boolean aktif;
        boolean hover;

        Menu(String kunci, String teks) {
            this.kunci = kunci;
            this.teks = teks;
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
                    tampil(Menu.this.kunci);
                }
            });
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(getFontMetrics(Ui.fs(14)).stringWidth(teks) + 28, 40);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = Ui.aa(g);
            int w = getWidth(), h = getHeight();
            g2.setFont(Ui.fs(14));
            g2.setColor(aktif || hover ? Ui.AKSEN : Ui.TEXT);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(teks, (w - fm.stringWidth(teks)) / 2f, 24);
            if (aktif) {
                g2.fillRect(14, h - 3, w - 28, 3);
            }
            g2.dispose();
        }
    }
}
