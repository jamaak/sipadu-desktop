package com.sipadu.gui;

import com.sipadu.model.Anggota;

import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.table.DefaultTableModel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RadialGradientPaint;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

class AnggotaPanel extends Halaman {
    private final AppContext ctx;
    private final Ui.Field nama = Ui.kolomIsi("Masukkan nama lengkap");
    private final Ui.Field alamat = Ui.kolomIsi("Masukkan alamat");
    private final Ui.Field telepon = Ui.kolomIsi("08xxxxxxxxxx");
    private final KartuId kartuId = new KartuId();
    private final javax.swing.JLabel ketKartu = Ui.lbl(" ", Ui.f(13), Ui.MUTED);
    private final DefaultTableModel model = Ui.model("ID Anggota", "Nama", "Status", "Aksi");
    private final Ui.Tabel tabel = Ui.tabel(model);
    private final JPanel judulDaftar = new Ui.Baris(new java.awt.BorderLayout());
    private final Ui.Card daftar = new Ui.Card();
    private List<Anggota> tampil = List.of();
    private Anggota dipilih;

    AnggotaPanel(AppContext ctx) {
        super(null, "Keanggotaan", "Daftarkan anggota, lihat kartu anggota, dan kelola status keanggotaan.", null);
        this.ctx = ctx;

        Ui.Card form = new Ui.Card();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.add(Ui.kiri(Ui.lbl("Daftar Anggota Baru", Ui.fh(18), Ui.INK)));
        for (Object[] r : new Object[][]{{"Nama lengkap", nama}, {"Alamat", alamat}, {"Nomor telepon", telepon}}) {
            form.add(Ui.kiri(Ui.labelForm((String) r[0])));
            Ui.Field f = (Ui.Field) r[1];
            f.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
            form.add(Ui.kiri(f));
        }
        form.add(Ui.jarak(12));
        form.add(Ui.kiri(Ui.lbl("ID anggota dibuat otomatis setelah pendaftaran berhasil.", Ui.f(13), Ui.MUTED)));
        form.add(Ui.jarak(16));
        Ui.Btn daftarBtn = Ui.tombol("+ Daftarkan Anggota", Ui.K.PRIMARY);
        daftarBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        form.add(Ui.kiri(daftarBtn));
        daftarBtn.addActionListener(e -> daftar());
        nama.addActionListener(e -> daftar());

        Ui.Card pratinjau = new Ui.Card();
        pratinjau.setLayout(new BoxLayout(pratinjau, BoxLayout.Y_AXIS));
        pratinjau.add(Ui.kiri(Ui.lbl("Pratinjau ID Card", Ui.fh(18), Ui.INK)));
        pratinjau.add(Ui.jarak(14));
        pratinjau.add(Ui.kiri(kartuId));
        pratinjau.add(Ui.jarak(10));
        pratinjau.add(Ui.kiri(ketKartu));

        JPanel dua = new JPanel(new GridLayout(1, 2, 24, 0));
        dua.setOpaque(false);
        dua.add(form);
        dua.add(pratinjau);
        tambah(dua);
        tambah(Ui.jarakKomponen(20));

        daftar.setLayout(new BoxLayout(daftar, BoxLayout.Y_AXIS));
        judulDaftar.setOpaque(false);
        daftar.add(Ui.kiri(judulDaftar));
        daftar.add(Ui.kiri(Ui.kotakTabel(tabel)));
        daftar.add(Ui.jarak(12));
        daftar.add(Ui.kiri(Ui.lbl("Pencabutan blacklist tidak menghapus kewajiban pengembalian buku yang terlambat.",
                Ui.f(13), Ui.MUTED)));
        int[] lebar = {140, 380, 160, 330};
        for (int i = 0; i < lebar.length; i++) {
            tabel.getColumnModel().getColumn(i).setPreferredWidth(lebar[i]);
        }
        Ui.padaAksi(tabel, 3, (baris, tombol) -> {
            Anggota a = tampil.get(baris);
            if (tombol == 0) {
                dipilih = a;
                perbaruiKartu();
                Ui.toast(this, "Menampilkan ID Card " + a.getId() + ".", false);
            } else {
                ctx.anggota.cabutBlacklist(a.getId());
                refresh();
                Ui.toast(this, "Status blacklist " + a.getId() + " dicabut.", false);
            }
        });
        tambah(daftar);
        selesai();
        refresh();
    }

    @Override
    public void refresh() {
        tampil = ctx.anggota.semua();
        if (dipilih == null && !tampil.isEmpty()) {
            dipilih = tampil.get(0);
        }
        model.setRowCount(0);
        for (Anggota a : tampil) {
            Ui.Act cabut = new Ui.Act("Cabut Blacklist", Ui.K.SOFT, true);
            model.addRow(new Object[]{a.getId(), a.getNama(),
                    a.isBlacklist() ? new Ui.Pill("Blacklist", Ui.Warna.MERAH) : new Ui.Pill("Aktif", Ui.Warna.BIRU),
                    a.isBlacklist()
                            ? Ui.Aksi.dari(new Ui.Act("Lihat ID Card", Ui.K.SOFT, true), cabut)
                            : Ui.Aksi.dari(new Ui.Act("Lihat ID Card", Ui.K.SOFT, true))});
        }
        judulDaftar.removeAll();
        judulDaftar.add(Ui.judulKartu("Daftar Anggota", Ui.lencana(tampil.size() + " anggota", Ui.Warna.BIRU)));
        judulDaftar.revalidate();
        perbaruiKartu();
        daftar.revalidate();
        daftar.repaint();
    }

    private void perbaruiKartu() {
        kartuId.setAnggota(dipilih);
        if (dipilih == null) {
            ketKartu.setText("Belum ada anggota.");
            return;
        }
        StringBuilder sb = new StringBuilder("Terdaftar " + Ui.tgl(dipilih.getTanggalDaftar()));
        if (!dipilih.getAlamat().isEmpty()) {
            sb.append(" • ").append(dipilih.getAlamat());
        }
        if (!dipilih.getTelepon().isEmpty()) {
            sb.append(" • ").append(dipilih.getTelepon());
        }
        ketKartu.setText(sb.toString());
    }

    private void daftar() {
        try {
            Anggota a = ctx.anggota.daftar(nama.getText(), alamat.getText(), telepon.getText());
            nama.setText("");
            alamat.setText("");
            telepon.setText("");
            dipilih = a;
            refresh();
            Ui.toast(this, "Anggota terdaftar dengan ID " + a.getId() + ".", false);
        } catch (IllegalArgumentException e) {
            Ui.toast(this, e.getMessage(), true);
        }
    }

    /** Kartu anggota gelap dengan aksen emas, meniru .idcard pada versi Electron. */
    private static final class KartuId extends JComponent {
        private Anggota a;

        void setAnggota(Anggota a) {
            this.a = a;
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(100, 230);
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, 230);
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (a == null) {
                return;
            }
            Graphics2D g2 = Ui.aa(g);
            int w = getWidth(), h = getHeight() - 4;
            RoundRectangle2D bentuk = new RoundRectangle2D.Double(0, 0, w, h, 16, 16);
            g2.setColor(new Color(14, 26, 61, 50));
            g2.fill(new RoundRectangle2D.Double(6, 8, w - 12, h, 16, 16));
            g2.setColor(Ui.INK);
            g2.fill(bentuk);
            Graphics2D c = (Graphics2D) g2.create();
            c.clip(bentuk);
            c.setPaint(new RadialGradientPaint(new Point2D.Double(w, 0), 200f, new float[]{0f, 1f},
                    new Color[]{new Color(242, 176, 30, 90), new Color(242, 176, 30, 0)}));
            c.fillRect(0, 0, w, h);
            c.setColor(Ui.GOLD);
            c.fillRect(0, 0, 9, h);
            c.dispose();

            int x = 38;
            Icons.draw(g2, "idcard", x, 22, 20, Ui.GOLD);
            g2.setFont(Ui.fh(16));
            g2.setColor(Color.WHITE);
            g2.drawString("SIPADU", x + 28, 38);
            g2.setFont(Ui.f(12));
            g2.setColor(new Color(255, 255, 255, 200));
            g2.drawString("Perpustakaan Terpadu • Kartu Anggota", x, 58);
            g2.setFont(Ui.fh(26));
            g2.setColor(Ui.GOLD_SOFT);
            g2.drawString(Ui.potong(a.getNama(), g2.getFontMetrics(), w - x - 20), x, 104);
            g2.setFont(Ui.fs(14));
            g2.setColor(Color.WHITE);
            g2.drawString("ID Anggota: " + a.getId(), x, 132);
            String st = a.isBlacklist() ? "Blacklist" : "Aktif";
            g2.setFont(Ui.fb(12));
            FontMetrics fm = g2.getFontMetrics();
            int pw = fm.stringWidth(st) + 24;
            g2.setColor(new Color(255, 255, 255, 46));
            g2.fill(new RoundRectangle2D.Double(x, 146, pw, 26, 26, 26));
            g2.setColor(Color.WHITE);
            g2.drawString(st, x + 12, 146 + 17);
            g2.setColor(new Color(255, 255, 255, 100));
            g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f,
                    new float[]{4f, 4f}, 0f));
            g2.drawLine(x, 188, w - 24, 188);
            g2.setFont(Ui.f(12));
            g2.setColor(new Color(255, 255, 255, 215));
            g2.drawString("Gunakan ID anggota saat meminjam buku.", x, 208);
            g2.dispose();
        }
    }
}
