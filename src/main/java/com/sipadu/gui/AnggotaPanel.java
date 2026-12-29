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
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;
import java.util.List;

class AnggotaPanel extends Halaman {
    private final AppContext ctx;
    private final BarcodeService barcodeService = new BarcodeService();
    private final KartuAnggotaService kartuService = new KartuAnggotaService(barcodeService);
    private final Ui.Field nama = Ui.kolomIsi("Contoh: Rina Kartika");
    private final Ui.Field alamat = Ui.kolomIsi("Contoh: Jl. Diponegoro No. 8");
    private final Ui.Field telepon = Ui.kolomIsi("Contoh: 081298765432");
    private final KartuId kartuId = new KartuId(barcodeService);
    private final Ui.Btn downloadBtn = Ui.tombol("Download Kartu (PNG)", Ui.K.PRIMARY);
    private final Ui.Btn pindaiBtn = Ui.tombol("Pindai Barcode", Ui.K.SOFT);
    private final javax.swing.JLabel ketKartu = Ui.lbl(" ", Ui.f(13), Ui.MUTED);
    private final DefaultTableModel model = Ui.model("ID Anggota", "Nama", "Status", "Aksi");
    private final Ui.Tabel tabel = Ui.tabel(model);
    private final javax.swing.JLabel jumlah = Ui.lbl(" ", Ui.fs(12), Ui.MUTED);
    private final Ui.Card daftar = new Ui.Card();
    private List<Anggota> tampil = List.of();
    private Anggota dipilih;

    AnggotaPanel(AppContext ctx) {
        super(null, "Keanggotaan", "Daftarkan anggota baru, lihat pratinjau kartu anggota, dan kelola status keanggotaan.", null);
        this.ctx = ctx;
        ringkas("Keanggotaan", "Daftarkan anggota baru, lihat pratinjau kartu anggota, dan kelola status keanggotaan.");
        tabel.ringan();

        Ui.Card form = new Ui.Card();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.add(Ui.kiri(Ui.lbl("Daftar Anggota Baru", Ui.fh(18), Ui.INK)));
        form.add(Ui.jarak(4));
        form.add(Ui.kiri(Ui.lbl("ID Anggota dibuat otomatis saat disimpan.", Ui.f(12), Ui.MUTED)));
        for (Object[] r : new Object[][]{{"Nama lengkap", nama}, {"Alamat", alamat}, {"Nomor telepon", telepon}}) {
            form.add(Ui.kiri(Ui.labelForm((String) r[0])));
            Ui.Field f = (Ui.Field) r[1];
            f.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
            form.add(Ui.kiri(f));
        }
        form.add(Ui.jarak(16));
        Ui.Btn daftarBtn = Ui.tombol("+ Daftarkan Anggota", Ui.K.PRIMARY);
        daftarBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        form.add(Ui.kiri(daftarBtn));
        daftarBtn.addActionListener(e -> daftar());
        nama.addActionListener(e -> daftar());

        Ui.Card pratinjau = new Ui.Card();
        pratinjau.setLayout(new BoxLayout(pratinjau, BoxLayout.Y_AXIS));
        pratinjau.add(Ui.kiri(Ui.judulKartu("Pratinjau ID Card", Ui.lbl("Kartu Resmi", Ui.fs(12), Ui.MUTED))));
        pratinjau.add(Ui.kiri(kartuId));
        pratinjau.add(Ui.jarak(10));
        pratinjau.add(Ui.kiri(ketKartu));
        ketKartu.setVisible(false);
        pratinjau.add(Ui.jarak(12));
        JPanel tombolKartu = new Ui.Baris(new java.awt.GridLayout(1, 2, 8, 0));
        tombolKartu.add(downloadBtn);
        tombolKartu.add(pindaiBtn);
        pratinjau.add(Ui.kiri(tombolKartu));
        downloadBtn.addActionListener(e -> exportKartu());
        pindaiBtn.addActionListener(e -> bukaScanner());

        daftar.setLayout(new BoxLayout(daftar, BoxLayout.Y_AXIS));
        daftar.add(Ui.kiri(Ui.judulKartu("Daftar Anggota", jumlah)));
        daftar.add(Ui.kiri(Ui.kotakTabel(tabel)));
        daftar.add(Ui.jarak(12));
        Ui.Card ket = new Ui.Card(Ui.latar(0xF5F7FC), Ui.LINE);
        ket.arc = 16;
        ket.setBorder(Ui.pad(9, 14, 16, 14));
        ket.setLayout(new java.awt.BorderLayout(10, 0));
        JComponent info = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = Ui.aa(g);
                Icons.draw(g2, "info", 0, 1, 16, Ui.BLUE);
                g2.dispose();
            }
        };
        info.setPreferredSize(new Dimension(16, 16));
        ket.add(info, java.awt.BorderLayout.WEST);
        JComponent isiKet = Ui.teks("Keterangan: anggota yang di-blacklist berstatus Nonaktif dan tidak dapat meminjam. "
                + "Kewajiban mengembalikan buku tetap berlaku. Anggota yang masih meminjam buku tidak dapat dihapus.");
        isiKet.setFont(Ui.f(13));
        ket.add(isiKet, java.awt.BorderLayout.CENTER);
        daftar.add(Ui.kiri(ket));
        int[] lebar = {90, 200, 110, 320};
        for (int i = 0; i < lebar.length; i++) {
            tabel.getColumnModel().getColumn(i).setPreferredWidth(lebar[i]);
        }
        tabel.lebarTetap(96, 0, 110, 320);
        Ui.padaAksi(tabel, 3, (baris, tombol) -> {
            Anggota a = tampil.get(baris);
            if (tombol == 0) {
                dipilih = a;
                perbaruiKartu();
                Ui.toast(this, "Menampilkan ID Card " + a.getId() + ".", false);
            } else if (tombol == 1) {
                ubahBlacklist(a);
            } else {
                hapus(a);
            }
        });
        tambah(new Susun(form, pratinjau, daftar));
        selesai();
        refresh();
    }

    /** Lebar cukup: form di kiri atas, pratinjau di kanan atas. Sempit: ditumpuk. Tabel selalu di bawah. */
    private static final class Susun extends JPanel {
        private final JComponent a, b, c;

        Susun(JComponent a, JComponent b, JComponent c) {
            super(null);
            this.a = a;
            this.b = b;
            this.c = c;
            setOpaque(false);
            add(a);
            add(b);
            add(c);
            addComponentListener(new java.awt.event.ComponentAdapter() {
                @Override
                public void componentResized(java.awt.event.ComponentEvent e) {
                    revalidate();
                }
            });
        }

        private int atur(int w, boolean pasang) {
            int ha = a.getPreferredSize().height, hb = b.getPreferredSize().height, hc = c.getPreferredSize().height;
            int atas;
            if (w >= 680) {
                int separuh = (w - 16) / 2;
                atas = Math.max(ha, hb);
                if (pasang) {
                    a.setBounds(0, 0, separuh, atas);
                    b.setBounds(separuh + 16, 0, w - separuh - 16, atas);
                }
            } else {
                atas = ha + 16 + hb;
                if (pasang) {
                    a.setBounds(0, 0, w, ha);
                    b.setBounds(0, ha + 16, w, hb);
                }
            }
            if (pasang) {
                c.setBounds(0, atas + 16, w, hc);
            }
            return atas + 16 + hc;
        }

        @Override
        public void doLayout() {
            atur(getWidth(), true);
        }

        @Override
        public Dimension getPreferredSize() {
            int w = getWidth() > 0 ? getWidth() : 700;
            return new Dimension(w, atur(w, false));
        }
    }

    @Override
    public void refresh() {
        tampil = ctx.anggota.semua();
        if (dipilih == null || !tampil.contains(dipilih)) {
            dipilih = tampil.isEmpty() ? null : tampil.get(0);
        }
        model.setRowCount(0);
        for (Anggota a : tampil) {
            Ui.Act blacklist = a.isBlacklist()
                    ? new Ui.Act("Cabut Blacklist", Ui.K.GOLD, true)
                    : new Ui.Act("Blacklist", Ui.K.DANGER, true);
            model.addRow(new Object[]{a.getId(), new Ui.Dua(a.getNama(), ""),
                    a.isAktif() ? new Ui.Pill("Aktif", Ui.Warna.HIJAU) : new Ui.Pill("Nonaktif", Ui.Warna.MERAH, "ban"),
                    Ui.Aksi.dari(new Ui.Act("Lihat ID Card", Ui.K.SOFT, true), blacklist,
                            new Ui.Act("Hapus", Ui.K.DANGER_SOLID, true))});
        }
        jumlah.setText(tampil.size() + " anggota terdaftar");
        perbaruiKartu();
        daftar.revalidate();
        daftar.repaint();
    }

    private void perbaruiKartu() {
        kartuId.setAnggota(dipilih);
        downloadBtn.setEnabled(dipilih != null);
        if (dipilih == null) {
            ketKartu.setText("Belum ada anggota.");
            ketKartu.setVisible(true);
            return;
        }
        ketKartu.setVisible(false);
    }

    private void ubahBlacklist(Anggota a) {
        boolean masukkan = !a.isBlacklist();
        ctx.anggota.setBlacklist(a.getId(), masukkan);
        refresh();
        Ui.toast(this, masukkan
                ? a.getId() + " di-blacklist. Status menjadi Nonaktif."
                : "Blacklist " + a.getId() + " dicabut. Status kembali Aktif.", false);
    }

    private void hapus(Anggota a) {
        int pinjaman = ctx.peminjaman.jumlahPinjamanAktif(a.getId());
        if (pinjaman > 0) {
            Ui.info(this, "Anggota belum bisa dihapus", a.getNama() + " (" + a.getId() + ") masih meminjam "
                    + pinjaman + " buku. Selesaikan pengembalian buku terlebih dahulu.");
            return;
        }
        if (!Ui.konfirmasi(this, "Hapus anggota secara permanen?",
                a.getNama() + " (" + a.getId() + ") akan dihapus secara permanen. "
                        + "Tindakan ini tidak dapat dibatalkan.", "Hapus Permanen")) {
            return;
        }
        ctx.anggota.hapus(a.getId());
        refresh();
        Ui.toast(this, "Anggota " + a.getId() + " dihapus.", false);
    }

    private void exportKartu() {
        if (dipilih == null) {
            Ui.toast(this, "Pilih anggota terlebih dahulu.", true);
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
            Path hasil = kartuService.exportPng(dipilih, fc.getSelectedFile().toPath());
            Ui.toast(this, "Kartu tersimpan: " + hasil.getFileName() + ".", false);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            Ui.toast(this, ex.getMessage(), true);
        }
    }

    private void bukaScanner() {
        Window owner = SwingUtilities.getWindowAncestor(this);
        BarcodeScannerDialog dialog = new BarcodeScannerDialog(owner, ctx, barcodeService, anggota -> {
            dipilih = anggota;
            perbaruiKartu();
            Ui.toast(this, "Menampilkan ID Card " + anggota.getId() + ".", false);
        });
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

    /** Kartu anggota gelap dengan aksen emas dan barcode Code 128. */
    private static final class KartuId extends JComponent {
        private final BarcodeService barcodeService;
        private Anggota a;
        private BufferedImage barcodeImg;
        private String barcodeId;

        KartuId(BarcodeService barcodeService) {
            this.barcodeService = barcodeService;
        }

        void setAnggota(Anggota a) {
            this.a = a;
            if (a == null || a.getId() == null || a.getId().trim().isEmpty()) {
                this.barcodeImg = null;
                this.barcodeId = null;
            } else if (!a.getId().equals(this.barcodeId)) {
                this.barcodeId = a.getId();
                try {
                    this.barcodeImg = barcodeService.generateCode128(barcodeId, 240, 44);
                } catch (IllegalArgumentException | IllegalStateException ex) {
                    this.barcodeImg = null;
                }
            }
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(100, 304);
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, 304);
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (a == null) {
                return;
            }
            Graphics2D g2 = Ui.aa(g);
            int w = getWidth(), h = getHeight();
            Color redup = new Color(0x9AA6CC);
            g2.setColor(Ui.GELAP);
            g2.fillRoundRect(0, 0, w, h, 28, 28);
            g2.setColor(Ui.GOLD);
            g2.fillRoundRect(w - 44, -6, 22, 36, 8, 8);
            g2.setColor(Color.WHITE);
            g2.setFont(Ui.fh(15));
            g2.drawString("SIPADU", 22, 39);
            g2.setColor(redup);
            g2.setFont(Ui.f(12));
            g2.drawString("Kartu Anggota", 22, 57);
            boolean hitam = !a.isAktif();
            String st = hitam ? "Nonaktif" : "Aktif";
            Color tx = hitam ? Ui.MERAH : Ui.HIJAU;
            g2.setFont(Ui.fs(11));
            int pw = g2.getFontMetrics().stringWidth(st) + 34, px = w - 52 - pw;
            g2.setColor(Ui.latar(hitam ? 0xFDECEA : 0xE8F5EE));
            g2.fillRoundRect(px, 30, pw, 22, 22, 22);
            Icons.draw(g2, hitam ? "ban" : "ok", px + 9, 35, 12, tx);
            g2.setColor(tx);
            g2.drawString(st, px + 25, 45);
            g2.setColor(new Color(0x26345F));
            g2.fillRect(22, 74, w - 44, 1);
            g2.fillRect(22, 140, w - 44, 1);
            g2.setColor(Ui.GOLD);
            g2.drawString(a.getId(), 22, 94);
            g2.setColor(Color.WHITE);
            g2.setFont(Ui.fh(19));
            g2.drawString(Ui.potong(a.getNama(), g2.getFontMetrics(), w - 44), 22, 121);
            String[][] info = {{"Tanggal daftar", a.getTanggalDaftar().format(Ui.TGL)},
                    {"Alamat", a.getAlamat()}, {"Telepon", a.getTelepon()}};
            int y = 161;
            for (String[] baris : info) {
                g2.setFont(Ui.f(12));
                g2.setColor(redup);
                g2.drawString(baris[0], 22, y);
                int sisa = w - 56 - g2.getFontMetrics().stringWidth(baris[0]);
                String isi = baris[1].isEmpty() ? "-" : Ui.potong(baris[1], g2.getFontMetrics(), sisa);
                g2.setColor(Color.WHITE);
                g2.drawString(isi, w - 22 - g2.getFontMetrics().stringWidth(isi), y);
                y += 21;
            }

            if (barcodeImg != null) {
                int bx = 20, by = 224, bw = w - 40, bh = 62;
                g2.setColor(Color.WHITE);
                g2.fill(new RoundRectangle2D.Double(bx, by, bw, bh, 12, 12));
                int maxImgW = Math.max(10, bw - 16);
                int imgH = 38;
                int imgW = Math.min(maxImgW, barcodeImg.getWidth());
                int ix = bx + (bw - imgW) / 2;
                int iy = by + 6;
                Graphics2D gb = (Graphics2D) g2.create();
                gb.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
                gb.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
                gb.drawImage(barcodeImg, ix, iy, imgW, imgH, null);
                gb.dispose();
                g2.setFont(Ui.fs(10));
                g2.setColor(Ui.GELAP);
                String label = a.getId() + " • CODE 128";
                g2.drawString(label, bx + (bw - g2.getFontMetrics().stringWidth(label)) / 2, by + bh - 6);
            }
            g2.dispose();
        }
    }
}
