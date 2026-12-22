package com.sipadu.gui;

import com.sipadu.model.Kunjungan;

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
    private final Ui.Field input = Ui.kolomIsi("Contoh: AGT001 atau Andi Pratama");
    private final Hasil hasil = new Hasil();
    private final Terbaru terbaru = new Terbaru();

    AbsensiPanel(AppContext ctx) {
        super(null, "Absensi Kunjungan",
                "Catat kehadiran Anda dengan memasukkan ID Anggota atau nama lengkap di kios ini.", null);
        this.ctx = ctx;

        Ui.Card form = new Ui.Card();
        form.setLayout(new javax.swing.BoxLayout(form, javax.swing.BoxLayout.Y_AXIS));
        form.add(Ui.kiri(Ui.lbl("Catat Kehadiran", Ui.fh(20), Ui.INK)));
        form.add(Ui.jarak(4));
        form.add(Ui.kiri(Ui.lbl("Non-anggota cukup mengetik nama.", Ui.f(13), Ui.MUTED)));
        form.add(Ui.jarak(8));
        form.add(Ui.kiri(Ui.labelForm("Nama atau ID Anggota")));
        input.setPreferredSize(new Dimension(100, 56));
        input.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        form.add(Ui.kiri(input));
        form.add(Ui.jarak(16));
        Ui.Btn catat = Ui.tombol("Catat Kehadiran", Ui.K.PRIMARY);
        catat.setFont(Ui.fs(15));
        catat.ikon = "hadir";
        catat.setPreferredSize(new Dimension(100, 56));
        catat.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        form.add(Ui.kiri(catat));
        form.add(Ui.jarak(16));
        form.add(Ui.kiri(hasil));
        catat.addActionListener(e -> catat());
        input.addActionListener(e -> catat());

        Ui.Card riwayat = new Ui.Card();
        riwayat.setLayout(new BorderLayout(0, 10));
        JPanel kepalaRiwayat = Ui.kolom();
        kepalaRiwayat.add(Ui.kiri(Ui.lbl("Kehadiran terbaru", Ui.fh(20), Ui.INK)));
        kepalaRiwayat.add(Ui.jarak(4));
        kepalaRiwayat.add(Ui.kiri(Ui.lbl("5 pengunjung terakhir", Ui.f(13), Ui.MUTED)));
        riwayat.add(kepalaRiwayat, BorderLayout.NORTH);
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
            hasil.tampil(k);
            input.setText("");
            refresh();
        } catch (IllegalArgumentException e) {
            hasil.galat(e.getMessage());
        }
    }

    /** Kotak hasil hijau/merah di bawah tombol. */
    private static final class Hasil extends JComponent {
        private Kunjungan k;
        private String pesan;

        Hasil() {
            setVisible(false);
        }

        void tampil(Kunjungan kunjungan) {
            k = kunjungan;
            ganti();
        }

        void galat(String teks) {
            k = null;
            pesan = teks;
            ganti();
        }

        private void ganti() {
            setVisible(true);
            revalidate();
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(100, k == null ? 56 : 124);
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = Ui.aa(g);
            int w = getWidth(), h = getHeight() - 1;
            Color tinta = k != null ? Ui.HIJAU : Ui.MERAH;
            g2.setColor(k != null ? new Color(0xE8F5EE) : new Color(0xFEF2F2));
            g2.fill(new RoundRectangle2D.Double(0, 0, w - 1, h, 24, 24));
            g2.setColor(tinta);
            g2.draw(new RoundRectangle2D.Double(0.5, 0.5, w - 2, h - 1, 24, 24));
            Icons.draw(g2, k != null ? "ok" : "err", 15, k != null ? 14 : 18, 18, tinta);
            g2.setFont(Ui.fs(13));
            if (k == null) {
                g2.drawString(Ui.potong(pesan, g2.getFontMetrics(), w - 56), 42, 32);
                g2.dispose();
                return;
            }
            g2.drawString("Kehadiran berhasil dicatat", 40, 28);
            String jam = k.getWaktu().format(Ui.JAM);
            g2.drawString(jam, w - 16 - g2.getFontMetrics().stringWidth(jam), 28);
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(14, 42, w - 28, 68, 18, 18);
            g2.setColor(Ui.INK);
            g2.setFont(Ui.fh(15));
            g2.drawString(Ui.potong(k.getNama(), g2.getFontMetrics(), w - 170), 28, 71);
            g2.setColor(Ui.MUTED);
            g2.setFont(Ui.f(12));
            g2.drawString(k.isAnggota() ? k.getIdAnggota() : "Tamu", 28, 93);
            String status = k.isAnggota() ? "Anggota" : "Non-Anggota";
            g2.setFont(Ui.fs(12));
            int lp = g2.getFontMetrics().stringWidth(status) + 22;
            g2.setColor(new Color(0xE8F5EE));
            g2.fillRoundRect(w - 28 - lp, 65, lp, 22, 22, 22);
            g2.setColor(Ui.HIJAU);
            g2.drawString(status, w - 17 - lp, 80);
            g2.dispose();
        }
    }

    /** Daftar 5 kunjungan terakhir dengan avatar inisial berwarna. */
    private static final class Terbaru extends JComponent {
        private List<Kunjungan> data = List.of();
        private static final Color[] LATAR = {Ui.BLUE, Ui.VIOLET, Ui.INK, new Color(0x0F8B8D), Ui.GOLD};

        void isi(List<Kunjungan> semua) {
            data = semua.stream().sorted(Comparator.comparing(Kunjungan::getWaktu).reversed()).limit(5).toList();
            revalidate();
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(100, Math.max(1, data.size()) * 62 + 4);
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
                int y = i * 62;
                if (i < data.size() - 1) {
                    g2.setColor(Ui.LINE);
                    g2.fillRect(0, y + 61, w, 1);
                }
                g2.setColor(LATAR[i % 5]);
                g2.fill(new Ellipse2D.Double(0, y + 13, 36, 36));
                g2.setColor(i % 5 == 4 ? Ui.INK : Color.WHITE);
                g2.setFont(Ui.fs(12));
                FontMetrics fm = g2.getFontMetrics();
                String ini = Ui.inisial(k.getNama());
                g2.drawString(ini, 18 - fm.stringWidth(ini) / 2f, y + 31 + (fm.getAscent() - fm.getDescent()) / 2f);
                g2.setColor(Ui.INK);
                g2.setFont(Ui.fs(13.5f));
                g2.drawString(Ui.potong(k.getNama(), g2.getFontMetrics(), w - 110), 50, y + 27);
                Color c = k.isAnggota() ? Ui.HIJAU : Ui.MUTED;
                Icons.draw(g2, k.isAnggota() ? "shield" : "user", 50, y + 35, 13, c);
                g2.setColor(c);
                g2.setFont(Ui.f(12));
                g2.drawString(k.isAnggota() ? "Anggota" : "Non-Anggota", 67, y + 46);
                g2.setColor(Ui.MUTED);
                String jam = k.getWaktu().format(Ui.JAM);
                g2.drawString(jam, w - g2.getFontMetrics().stringWidth(jam), y + 36);
            }
            g2.dispose();
        }
    }
}
