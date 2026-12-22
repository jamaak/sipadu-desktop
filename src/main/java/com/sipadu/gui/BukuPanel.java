package com.sipadu.gui;

import com.sipadu.model.Buku;
import com.sipadu.service.BarcodeService;

import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;

import javax.swing.BoxLayout;
import javax.swing.JPanel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.List;

/** Manajemen Buku (Admin): cari, tambah, ubah, hapus. */
class BukuPanel extends Halaman {
    private final AppContext ctx;
    private final BarcodeService barcodeService = new BarcodeService();
    private final Ui.Combo<String> jenis = Ui.pilihan("Judul", "Penulis", "Kategori");
    private final Ui.Field kata = Ui.kolomIsi("Masukkan kata kunci...");
    private final DefaultTableModel model = Ui.model("ID", "Judul / Penulis", "Kategori", "Stok tersedia",
            "Sedang dipinjam", "Aksi");
    private final Ui.Tabel tabel = Ui.tabel(model);
    private final Ui.Card daftar = new Ui.Card();
    private List<Buku> tampil = List.of();

    BukuPanel(AppContext ctx) {
        super(null, "Manajemen Buku", "Kelola daftar koleksi, ketersediaan stok, dan status peminjaman buku.",
                Ui.tombol("+ Tambah Buku", Ui.K.PRIMARY));
        this.ctx = ctx;
        ringkas("Manajemen Buku", "Kelola daftar koleksi, ketersediaan stok, dan status peminjaman buku.");
        tabel.ringan();
        ((Ui.Btn) aksiKanan).addActionListener(e -> form(null));

        Ui.Btn cari = Ui.tombol("Cari", Ui.K.PRIMARY);
        Ui.Btn semua = Ui.tombol("Tampilkan Semua", Ui.K.GHOST);
        cari.addActionListener(e -> refresh());
        kata.addActionListener(e -> refresh());
        semua.addActionListener(e -> {
            kata.setText("");
            jenis.setSelectedIndex(0);
            refresh();
        });
        Ui.Card catatan = new Ui.Card(new java.awt.Color(0xFFF0D6), new java.awt.Color(0x7A5200));
        catatan.arc = 16;
        catatan.setBorder(Ui.pad(9, 14, 16, 14));
        catatan.setLayout(new BorderLayout(10, 0));
        javax.swing.JComponent info = new javax.swing.JComponent() {
            @Override
            protected void paintComponent(java.awt.Graphics g) {
                java.awt.Graphics2D g2 = Ui.aa(g);
                Icons.draw(g2, "info", 0, 1, 15, new java.awt.Color(0x7A5200));
                g2.dispose();
            }
        };
        info.setPreferredSize(new Dimension(16, 16));
        catatan.add(info, BorderLayout.WEST);
        javax.swing.JComponent isiCatatan = Ui.teks("Setiap buku memiliki barcode Code 128 berdasarkan ID buku. Gunakan tombol Barcode untuk melihat atau menyimpan PNG; scanner USB dapat dipakai pada form peminjaman. Judul wajib diisi dan stok tidak boleh negatif.");
        isiCatatan.setFont(Ui.f(13));
        isiCatatan.setForeground(new java.awt.Color(0x7A5200));
        catatan.add(isiCatatan, BorderLayout.CENTER);
        tambah(catatan);
        tambah(Ui.jarakKomponen(6));

        daftar.setLayout(new BoxLayout(daftar, BoxLayout.Y_AXIS));
        jenis.getAccessibleContext().setAccessibleName("Cari berdasarkan");
        jenis.setPreferredSize(new Dimension(180, 44));
        kata.getAccessibleContext().setAccessibleName("Kata kunci");
        kata.ikonCari();
        cari.ikon = "search";
        JPanel kiri = new JPanel(new BorderLayout());
        kiri.setOpaque(false);
        kiri.add(Ui.labelForm("Cari berdasarkan"), BorderLayout.NORTH);
        kiri.add(jenis, BorderLayout.CENTER);
        JPanel tengah = new JPanel(new BorderLayout());
        tengah.setOpaque(false);
        tengah.add(Ui.labelForm("Kata kunci"), BorderLayout.NORTH);
        tengah.add(kata, BorderLayout.CENTER);
        JPanel aksiCari = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 4, 0));
        aksiCari.setOpaque(false);
        aksiCari.add(cari);
        aksiCari.add(semua);
        JPanel bawah = new JPanel(new BorderLayout());
        bawah.setOpaque(false);
        bawah.add(aksiCari, BorderLayout.SOUTH);
        JPanel saring = new Ui.Baris(new BorderLayout(10, 0));
        saring.setBorder(Ui.pad(0, 0, 18, 0));
        saring.add(kiri, BorderLayout.WEST);
        saring.add(tengah, BorderLayout.CENTER);
        saring.add(bawah, BorderLayout.EAST);
        daftar.add(Ui.kiri(saring));
        daftar.add(Ui.kiri(Ui.kotakTabel(tabel)));
        int[] lebar = {60, 250, 120, 100, 110, 260};
        for (int i = 0; i < lebar.length; i++) {
            tabel.getColumnModel().getColumn(i).setPreferredWidth(lebar[i]);
        }
        tabel.lebarResponsif(new int[]{60, 0, 112, 106, 126, 230}, new int[]{52, 0, 96, 60, 104, 220});
        Ui.padaAksi(tabel, 5, (baris, tombol) -> {
            Buku b = tampil.get(baris);
            if (tombol == 0) {
                tampilkanBarcode(b);
            } else if (tombol == 1) {
                form(b);
            } else {
                hapus(b);
            }
        });
        tambah(daftar);
        selesai();
        refresh();
    }

    @Override
    public void refresh() {
        List<Buku> semua = ctx.buku.semua();
        tampil = kata.getText().isBlank() ? semua : ctx.buku.cari(jenis.getSelectedIndex() + 1, kata.getText());
        model.setRowCount(0);
        for (Buku b : tampil) {
            long dipinjam = ctx.laporan.jumlahDipinjam(b.getId());
            model.addRow(new Object[]{b.getId(), new Ui.Dua(b.getJudul(), b.getPenulis()),
                    new Ui.Pill(b.getKategori(), Ui.Warna.BIRU, ""), b.getStok(),
                    new Ui.Pill(dipinjam + " dipinjam", dipinjam > 0 ? Ui.Warna.KUNING : Ui.Warna.HIJAU,
                            dipinjam > 0 ? "open" : "ok"),
                    Ui.Aksi.dari(new Ui.Act("Barcode", Ui.K.PRIMARY, true),
                            new Ui.Act("Ubah", Ui.K.SOFT, true),
                            new Ui.Act("Hapus", Ui.K.DANGER, dipinjam == 0))});
        }
        daftar.revalidate();
        daftar.repaint();
    }

    private void form(Buku lama) {
        Ui.Field fj = Ui.kolomIsi("Judul buku");
        Ui.Field fp = Ui.kolomIsi("Nama penulis");
        Ui.Field fk = Ui.kolomIsi("Mis. Novel, Teknologi");
        Ui.Field fs = Ui.kolomIsi("0");
        if (lama != null) {
            fj.setText(lama.getJudul());
            fp.setText(lama.getPenulis());
            fk.setText(lama.getKategori());
            fs.setText(String.valueOf(lama.getStok()));
        } else {
            fs.setText("0");
        }
        JPanel isi = Ui.kolom();
        isi.setPreferredSize(new Dimension(420, 300));
        for (Object[] r : new Object[][]{{"Judul", fj}, {"Penulis", fp}, {"Kategori", fk}, {"Stok", fs}}) {
            isi.add(Ui.kiri(Ui.labelForm((String) r[0])));
            Ui.Field f = (Ui.Field) r[1];
            f.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
            isi.add(Ui.kiri(f));
        }
        javax.swing.JLabel galat = Ui.lbl(" ", Ui.fs(13), Ui.MERAH);
        isi.add(Ui.kiri(galat));
        isi.setPreferredSize(new Dimension(420, 330));
        boolean ok = Ui.modal(this, lama == null ? "Tambah Buku" : "Ubah Buku " + lama.getId(), isi, "Simpan",
                Ui.K.PRIMARY, () -> {
                    int stok;
                    try {
                        stok = Integer.parseInt(fs.getText().trim());
                    } catch (NumberFormatException e) {
                        galat.setText("Stok harus berupa angka.");
                        return "Stok harus berupa angka.";
                    }
                    try {
                        if (lama == null) {
                            ctx.buku.tambah(fj.getText(), fp.getText(), fk.getText(), stok);
                        } else {
                            ctx.buku.ubah(lama.getId(), fj.getText(), fp.getText(), fk.getText(), stok);
                        }
                        return null;
                    } catch (IllegalArgumentException | IllegalStateException e) {
                        galat.setText(e.getMessage());
                        return e.getMessage();
                    }
                });
        if (ok) {
            refresh();
            Ui.toast(this, lama == null ? "Buku ditambahkan." : "Buku diperbarui.", false);
        }
    }


    /** Menampilkan barcode Code 128 berdasarkan ID unik buku dan menyediakan ekspor PNG. */
    private void tampilkanBarcode(Buku buku) {
        BufferedImage gambar;
        try {
            gambar = barcodeService.generateCode128(buku.getId(), 560, 140);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            Ui.toast(this, ex.getMessage(), true);
            return;
        }
        JPanel isi = new JPanel(new BorderLayout(0, 12));
        isi.setOpaque(false);
        isi.add(Ui.lbl(buku.getJudul(), Ui.fh(16), Ui.INK), BorderLayout.NORTH);
        JLabel barcode = new JLabel(new ImageIcon(gambar));
        barcode.setHorizontalAlignment(JLabel.CENTER);
        barcode.setBorder(Ui.pad(12, 8, 8, 8));
        isi.add(barcode, BorderLayout.CENTER);
        JLabel kode = Ui.lbl("Kode Buku: " + buku.getId(), Ui.f(14), Ui.MUTED);
        kode.setHorizontalAlignment(JLabel.CENTER);
        isi.add(kode, BorderLayout.SOUTH);
        isi.setPreferredSize(new Dimension(600, 230));
        Ui.Btn simpan = Ui.tombol("Simpan Barcode PNG", Ui.K.PRIMARY);
        simpan.addActionListener(e -> simpanBarcode(buku, gambar));
        JPanel pembungkus = new JPanel(new BorderLayout(0, 10));
        pembungkus.setOpaque(false);
        pembungkus.add(isi, BorderLayout.CENTER);
        pembungkus.add(simpan, BorderLayout.SOUTH);
        Ui.modal(this, "Barcode Buku", pembungkus, null, Ui.K.PRIMARY, null);
    }

    private void simpanBarcode(Buku buku, BufferedImage gambar) {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Simpan Barcode Buku (PNG)");
        fc.setFileFilter(new FileNameExtensionFilter("Gambar PNG (*.png)", "png"));
        fc.setSelectedFile(new java.io.File("barcode-" + buku.getId().toLowerCase() + ".png"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path tujuan = fc.getSelectedFile().toPath();
        if (!tujuan.toString().toLowerCase().endsWith(".png")) tujuan = Path.of(tujuan + ".png");
        try {
            ImageIO.write(gambar, "png", tujuan.toFile());
            Ui.toast(this, "Barcode tersimpan: " + tujuan.getFileName(), false);
        } catch (IOException ex) {
            Ui.toast(this, "Gagal menyimpan barcode: " + ex.getMessage(), true);
        }
    }

    private void hapus(Buku b) {
        if (!Ui.konfirmasi(this, "Hapus buku?", "Hapus buku " + b.getId() + " (" + b.getJudul()
                + ")? Tindakan ini tidak dapat dibatalkan.", "Hapus")) {
            return;
        }
        try {
            ctx.buku.hapus(b.getId());
            refresh();
            Ui.toast(this, "Buku dihapus.", false);
        } catch (IllegalArgumentException | IllegalStateException e) {
            Ui.toast(this, e.getMessage(), true);
        }
    }
}
