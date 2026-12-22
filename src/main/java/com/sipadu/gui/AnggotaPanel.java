package com.sipadu.gui;

import com.sipadu.model.Anggota;
import com.sipadu.service.BarcodeService;
import com.sipadu.service.KartuAnggotaService;

import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;
import java.util.List;

class AnggotaPanel extends Halaman {
    private final AppContext ctx;
    private final BarcodeService barcodeService = new BarcodeService();
    private final KartuAnggotaService kartuService = new KartuAnggotaService(barcodeService);
    private final Ui.Field nama = Ui.kolomIsi("Masukkan nama lengkap");
    private final Ui.Field alamat = Ui.kolomIsi("Masukkan alamat");
    private final Ui.Field telepon = Ui.kolomIsi("08xxxxxxxxxx");
    private final KartuId kartuId = new KartuId(kartuService);
    private final javax.swing.JLabel ketKartu = Ui.lbl(" ", Ui.f(13), Ui.MUTED);
    private final Ui.Btn downloadBtn = Ui.tombol("Download Kartu (PNG)", Ui.K.PRIMARY);
    private final Ui.Btn scanBtn = Ui.tombol("Pindai Barcode", Ui.K.SOFT);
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
        pratinjau.add(Ui.jarak(12));
        JPanel aksiKartu = new Ui.Baris(new GridLayout(1, 2, 12, 0));
        aksiKartu.add(downloadBtn);
        aksiKartu.add(scanBtn);
        pratinjau.add(Ui.kiri(aksiKartu));
        downloadBtn.addActionListener(e -> downloadKartu());
        scanBtn.addActionListener(e -> bukaScanner());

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
        downloadBtn.setEnabled(dipilih != null);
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

    private void downloadKartu() {
        if (dipilih == null) {
            Ui.toast(this, "Pilih anggota terlebih dahulu sebelum mengunduh kartu.", true);
            return;
        }
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Simpan Kartu Anggota (PNG)");
        fc.setFileFilter(new FileNameExtensionFilter("Gambar PNG (*.png)", "png"));
        fc.setSelectedFile(new File(kartuService.namaFileDefault(dipilih)));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            Path tersimpan = kartuService.exportPng(dipilih, fc.getSelectedFile().toPath());
            Ui.toast(this, "Kartu anggota berhasil disimpan: " + tersimpan.getFileName(), false);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            Ui.toast(this, ex.getMessage(), true);
        }
    }

    private void bukaScanner() {
        BarcodeScannerDialog dialog = new BarcodeScannerDialog(
                SwingUtilities.getWindowAncestor(this),
                ctx,
                barcodeService,
                anggota -> {
                    dipilih = anggota;
                    perbaruiKartu();
                    Ui.toast(this, "Menampilkan kartu hasil scan: " + anggota.getId() + ".", false);
                }
        );
        dialog.setVisible(true);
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

    /** Pratinjau kartu anggota SIPADU lengkap dengan barcode Code 128 dari KartuAnggotaService. */
    private static final class KartuId extends JComponent {
        private final KartuAnggotaService service;
        private Anggota a;
        private String kunciCache = "";
        private BufferedImage cacheGambar;

        KartuId(KartuAnggotaService service) {
            this.service = service;
        }

        void setAnggota(Anggota a) {
            this.a = a;
            if (a == null) {
                kunciCache = "";
                cacheGambar = null;
            } else {
                String kunciBaru = a.getId() + "|" + a.getNama() + "|" + a.getAlamat()
                        + "|" + a.getTelepon() + "|" + a.isBlacklist() + "|" + a.getTanggalDaftar();
                if (!kunciBaru.equals(kunciCache)) {
                    cacheGambar = service.buatGambarKartu(a);
                    kunciCache = kunciBaru;
                }
            }
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(100, 260);
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, 260);
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (a == null || cacheGambar == null) {
                return;
            }
            Graphics2D g2 = Ui.aa(g);
            int w = getWidth(), h = getHeight() - 4;
            double rasio = (double) KartuAnggotaService.LEBAR_KARTU / KartuAnggotaService.TINGGI_KARTU;
            int drawW = w;
            int drawH = (int) Math.round(drawW / rasio);
            if (drawH > h) {
                drawH = h;
                drawW = (int) Math.round(drawH * rasio);
            }
            int dx = (w - drawW) / 2;
            int dy = (h - drawH) / 2;

            g2.setColor(new Color(14, 26, 61, 45));
            g2.fill(new RoundRectangle2D.Double(dx + 4, dy + 6, drawW - 8, drawH, 16, 16));

            RoundRectangle2D clip = new RoundRectangle2D.Double(dx, dy, drawW, drawH, 14, 14);
            Graphics2D c = (Graphics2D) g2.create();
            c.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            c.clip(clip);
            c.drawImage(cacheGambar, dx, dy, drawW, drawH, null);
            c.dispose();
            g2.dispose();
        }
    }
}
