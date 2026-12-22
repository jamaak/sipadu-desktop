package com.sipadu.gui;

import com.sipadu.model.Kunjungan;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.Comparator;
import java.util.List;

class AbsensiPanel extends Halaman {
    private final AppContext ctx;
    private final Ui.Field input = Ui.kolomIsi("Mis. AGT001 atau Andi Pratama");
    private final Hasil hasil = new Hasil();
    private final Terbaru terbaru = new Terbaru();

    AbsensiPanel(AppContext ctx) {
        super(null, "Absensi Kunjungan",
                "Ketik nama atau ID Anggota, lalu tekan Catat Kehadiran. Non-anggota cukup mengetik nama.", null);
        this.ctx = ctx;

        Ui.Card form = new Ui.Card();
        form.setLayout(new javax.swing.BoxLayout(form, javax.swing.BoxLayout.Y_AXIS));
        JComponent ikon = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = Ui.aa(g);
                g2.setPaint(new java.awt.GradientPaint(0, 0, Ui.BLUE, 48, 48, new Color(0x7A3FF2)));
                g2.fill(new RoundRectangle2D.Double(0, 0, 48, 48, 14, 14));
                Icons.draw(g2, "cal", 12, 12, 24, Color.WHITE);
                g2.dispose();
            }
        };
        ikon.setPreferredSize(new Dimension(48, 48));
        ikon.setMaximumSize(new Dimension(48, 48));
        form.add(Ui.kiri(ikon));
        form.add(Ui.jarak(14));
        form.add(Ui.kiri(Ui.lbl("Catat Kehadiran", Ui.fh(22), Ui.INK)));
        form.add(Ui.kiri(Ui.labelForm("Nama atau ID Anggota")));
        input.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        form.add(Ui.kiri(input));
        form.add(Ui.jarak(16));
        Ui.Btn catat = Ui.tombol("Catat Kehadiran", Ui.K.PRIMARY);
        catat.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        form.add(Ui.kiri(catat));
        form.add(Ui.jarak(16));
        form.add(Ui.kiri(hasil));
        catat.addActionListener(e -> catat());
        input.addActionListener(e -> catat());

        Ui.Card riwayat = new Ui.Card();
        riwayat.setLayout(new BorderLayout(0, 10));
        riwayat.add(Ui.lbl("Kehadiran terbaru", Ui.fh(18), Ui.INK), BorderLayout.NORTH);
        riwayat.add(terbaru, BorderLayout.CENTER);

        JPanel dua = new JPanel(new GridLayout(1, 2, 24, 0));
        dua.setOpaque(false);
        dua.add(form);
        dua.add(riwayat);
        tambah(dua);
        selesai();
        refresh();
    }

    @Override
    public void refresh() {
        terbaru.isi(ctx.laporan.daftarKunjungan());
    }

    private void catat() {
        try {
            Kunjungan k = ctx.kunjungan.catat(input.getText());
            hasil.tampil(true, "Tercatat: " + k.getNama() + " ("
                    + (k.isAnggota() ? k.getIdAnggota() : "Non-Anggota") + ")", k.getWaktu().format(Ui.WAKTU));
            input.setText("");
            refresh();
        } catch (IllegalArgumentException e) {
            hasil.tampil(false, e.getMessage(), null);
        }
    }

    /** Kotak hasil hijau/merah di bawah tombol. */
    private static final class Hasil extends JComponent {
        private boolean ok;
        private String baris1 = "";
        private String baris2;

        Hasil() {
            setVisible(false);
        }

        void tampil(boolean ok, String b1, String b2) {
            this.ok = ok;
            this.baris1 = b1;
            this.baris2 = b2;
            setVisible(true);
            revalidate();
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(100, baris2 == null ? 56 : 66);
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = Ui.aa(g);
            int w = getWidth(), h = getHeight() - 1;
            g2.setColor(ok ? new Color(0xECFDF5) : new Color(0xFEF2F2));
            g2.fill(new RoundRectangle2D.Double(0, 0, w, h, 14, 14));
            g2.setColor(ok ? new Color(0xA7F3D0) : new Color(0xFECACA));
            g2.draw(new RoundRectangle2D.Double(0.5, 0.5, w - 1, h - 1, 14, 14));
            Icons.draw(g2, ok ? "ok" : "err", 16, (h - 22) / 2.0, 22, ok ? new Color(0x047857) : new Color(0xB91C1C));
            g2.setColor(ok ? new Color(0x064E3B) : new Color(0x7F1D1D));
            g2.setFont(Ui.fs(13));
            FontMetrics fm = g2.getFontMetrics();
            String t = Ui.potong(baris1, fm, w - 64);
            if (baris2 == null) {
                g2.drawString(t, 50, (h + fm.getAscent() - fm.getDescent()) / 2f);
            } else {
                g2.drawString(t, 50, h / 2f - 3);
                g2.setFont(Ui.f(13));
                g2.drawString(baris2, 50, h / 2f + 16);
            }
            g2.dispose();
        }
    }

    /** Daftar 5 kunjungan terakhir dengan avatar inisial berwarna. */
    private static final class Terbaru extends JComponent {
        private List<Kunjungan> data = List.of();
        private static final Color[] LATAR = {new Color(0xE3E9FF), new Color(0xFFE9B8), new Color(0xD2F1EC)};
        private static final Color[] TINTA = {new Color(0x1E4FD8), new Color(0x7A5200), new Color(0x0A6B6D)};

        void isi(List<Kunjungan> semua) {
            data = semua.stream().sorted(Comparator.comparing(Kunjungan::getWaktu).reversed()).limit(5).toList();
            revalidate();
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(100, Math.max(1, data.size()) * 60 + 4);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = Ui.aa(g);
            int w = getWidth();
            if (data.isEmpty()) {
                g2.setFont(Ui.f(14));
                g2.setColor(Ui.MUTED);
                g2.drawString("Belum ada kunjungan tercatat.", 4, 30);
            }
            for (int i = 0; i < data.size(); i++) {
                Kunjungan k = data.get(i);
                int y = i * 60;
                g2.setColor(new Color(0xE7ECF5));
                g2.fillRect(0, y + 59, w, 1);
                g2.setColor(LATAR[i % 3]);
                g2.fill(new Ellipse2D.Double(0, y + 14, 34, 34));
                g2.setColor(TINTA[i % 3]);
                g2.setFont(Ui.fs(12));
                FontMetrics fm = g2.getFontMetrics();
                String ini = Ui.inisial(k.getNama());
                g2.drawString(ini, 17 - fm.stringWidth(ini) / 2f, y + 31 + (fm.getAscent() - fm.getDescent()) / 2f);
                g2.setColor(Ui.TEXT);
                g2.setFont(Ui.fs(14));
                g2.drawString(Ui.potong(k.getNama(), g2.getFontMetrics(), w - 130), 48, y + 28);
                g2.setColor(Ui.MUTED);
                g2.setFont(Ui.f(12));
                g2.drawString(k.isAnggota() ? "Anggota · " + k.getIdAnggota() : "Non-Anggota", 48, y + 46);
                String jam = k.getWaktu().format(Ui.JAM);
                g2.drawString(jam, w - g2.getFontMetrics().stringWidth(jam), y + 36);
            }
            g2.dispose();
        }
    }

    static void tidakDipakai() {
        BorderFactory.createEmptyBorder();
    }
}
