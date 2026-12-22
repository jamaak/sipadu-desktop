package com.sipadu.gui;

import com.sipadu.model.Buku;
import com.sipadu.service.BarcodeService;
import com.sipadu.service.LabelBukuService;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;
import java.util.List;

/** Manajemen Buku (Admin): cari, tambah, ubah, hapus, dan lihat/download label barcode. */
class BukuPanel extends Halaman {
    private final AppContext ctx;
    private final BarcodeService barcodeService = new BarcodeService();
    private final LabelBukuService labelService = new LabelBukuService(barcodeService);
    private final Ui.Combo<String> jenis = Ui.pilihan("Judul", "Penulis", "Kategori");
    private final Ui.Field kata = Ui.kolomIsi("Masukkan kata kunci...");
    private final DefaultTableModel model = Ui.model("ID", "Judul / Penulis", "Kategori", "Stok tersedia",
            "Sedang dipinjam", "Aksi");
    private final Ui.Tabel tabel = Ui.tabel(model);
    private final Ui.Card daftar = new Ui.Card();
    private List<Buku> tampil = List.of();

    BukuPanel(AppContext ctx) {
        super(null, "Manajemen Buku", "Kelola daftar koleksi, ketersediaan stok, label barcode, dan status peminjaman buku.",
                Ui.tombol("+ Tambah Buku", Ui.K.PRIMARY));
        this.ctx = ctx;
        ringkas("Manajemen Buku", "Kelola daftar koleksi, ketersediaan stok, label barcode, dan status peminjaman buku.");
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
        JComponent info = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                java.awt.Graphics2D g2 = Ui.aa(g);
                Icons.draw(g2, "info", 0, 1, 15, new java.awt.Color(0x7A5200));
                g2.dispose();
            }
        };
        info.setPreferredSize(new Dimension(16, 16));
        catatan.add(info, BorderLayout.WEST);
        JComponent isiCatatan = Ui.teks("Judul wajib diisi, stok tidak boleh negatif, buku yang sedang "
                + "dipinjam tidak dapat dihapus, dan buku rusak atau hilang disesuaikan manual lewat stok.");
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
        JPanel aksiCari = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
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
        int[] lebar = {58, 220, 106, 90, 118, 212};
        for (int i = 0; i < lebar.length; i++) {
            tabel.getColumnModel().getColumn(i).setPreferredWidth(lebar[i]);
        }
        tabel.lebarResponsif(new int[]{58, 0, 106, 90, 118, 212}, new int[]{50, 0, 90, 56, 100, 202});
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
                    Ui.Aksi.dari(new Ui.Act("Barcode", Ui.K.SOFT, true),
                            new Ui.Act("Ubah", Ui.K.SOFT, true),
                            new Ui.Act("Hapus", Ui.K.DANGER, dipinjam == 0))});
        }
        daftar.revalidate();
        daftar.repaint();
    }

    private void tampilkanBarcode(Buku b) {
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog d = new JDialog(owner, "Label Barcode Buku — " + b.getId(), JDialog.ModalityType.APPLICATION_MODAL);
        d.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        d.setResizable(false);

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(Ui.BG);
        root.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        Ui.Card card = new Ui.Card();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.add(Ui.kiri(Ui.judulKartu("Label Barcode Buku", Ui.lbl("Code 128", Ui.fs(12), Ui.MUTED))));

        BufferedImage pratinjau = labelService.buatGambarLabel(b, 1);
        JComponent kanvas = new JComponent() {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(pratinjau.getWidth(), pratinjau.getHeight());
            }

            @Override
            public Dimension getMinimumSize() {
                return getPreferredSize();
            }

            @Override
            public Dimension getMaximumSize() {
                return getPreferredSize();
            }

            @Override
            protected void paintComponent(Graphics g) {
                g.drawImage(pratinjau, 0, 0, null);
            }
        };
        card.add(Ui.kiri(kanvas));
        card.add(Ui.jarak(12));
        JComponent ket = Ui.teks("Tempelkan label ini pada sampul atau punggung buku untuk dipindai saat peminjaman.");
        ket.setFont(Ui.f(12.5f));
        ket.setForeground(Ui.MUTED);
        card.add(Ui.kiri(ket));

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        footer.setOpaque(false);
        Ui.Btn tutupBtn = Ui.tombol("Tutup", Ui.K.GHOST);
        Ui.Btn downloadBtn = Ui.tombol("Download Label (PNG)", Ui.K.PRIMARY);
        footer.add(tutupBtn);
        footer.add(downloadBtn);

        tutupBtn.addActionListener(e -> d.dispose());
        downloadBtn.addActionListener(e -> {
            JFileChooser fc = new JFileChooser();
            fc.setDialogTitle("Simpan Label Barcode Buku (PNG)");
            fc.setFileFilter(new FileNameExtensionFilter("Gambar PNG (*.png)", "png"));
            fc.setSelectedFile(new File(labelService.namaFileDefault(b)));
            if (fc.showSaveDialog(d) != JFileChooser.APPROVE_OPTION) {
                return;
            }
            try {
                Path hasil = labelService.exportPng(b, fc.getSelectedFile().toPath());
                Ui.toast(d.getRootPane(), "Label tersimpan: " + hasil.getFileName() + ".", false);
            } catch (IllegalArgumentException | IllegalStateException ex) {
                Ui.toast(d.getRootPane(), ex.getMessage(), true);
            }
        });

        root.add(card, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);
        d.setContentPane(root);
        d.getRootPane().registerKeyboardAction(e -> d.dispose(), KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        d.pack();
        d.setLocationRelativeTo(owner);
        d.setVisible(true);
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
