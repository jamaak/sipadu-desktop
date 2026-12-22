package com.sipadu.gui;

import com.sipadu.model.Buku;

import javax.swing.BoxLayout;
import javax.swing.JPanel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.List;

/** Manajemen Buku (Admin): cari, tambah, ubah, hapus. */
class BukuPanel extends Halaman {
    private final AppContext ctx;
    private final Ui.Combo<String> jenis = Ui.pilihan("Judul", "Penulis", "Kategori");
    private final Ui.Field kata = Ui.kolomIsi("Ketik kata kunci...");
    private final DefaultTableModel model = Ui.model("ID", "Judul / Penulis", "Kategori", "Stok tersedia",
            "Sedang dipinjam", "Aksi");
    private final Ui.Tabel tabel = Ui.tabel(model);
    private final JPanel judulDaftar = new Ui.Baris(new BorderLayout());
    private final Ui.Card daftar = new Ui.Card();
    private List<Buku> tampil = List.of();

    BukuPanel(AppContext ctx) {
        super(null, "Manajemen Buku", "Kelola koleksi dan ketersediaan buku perpustakaan.",
                Ui.tombol("+ Tambah Buku", Ui.K.GOLD));
        this.ctx = ctx;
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
        tambah(Ui.kartuFilter(jenis, kata, cari, semua));

        daftar.setLayout(new BoxLayout(daftar, BoxLayout.Y_AXIS));
        judulDaftar.setOpaque(false);
        daftar.add(Ui.kiri(judulDaftar));
        daftar.add(Ui.kiri(Ui.kotakTabel(tabel)));
        int[] lebar = {70, 360, 150, 130, 150, 190};
        for (int i = 0; i < lebar.length; i++) {
            tabel.getColumnModel().getColumn(i).setPreferredWidth(lebar[i]);
        }
        Ui.padaAksi(tabel, 5, (baris, tombol) -> {
            Buku b = tampil.get(baris);
            if (tombol == 0) {
                form(b);
            } else {
                hapus(b);
            }
        });
        tambah(Ui.jarakKomponen(20));
        tambah(daftar);
        tambah(Ui.jarakKomponen(20));
        tambah(Ui.kartuCatatan("Ketentuan pengelolaan buku",
                "Judul wajib diisi. Stok tidak boleh negatif. Buku yang masih dipinjam tidak dapat dihapus.",
                "Buku rusak atau hilang belum memiliki status khusus; penyesuaian stok dilakukan secara manual."));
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
                    new Ui.Pill(b.getKategori(), Ui.Warna.BIRU), b.getStok(), dipinjam,
                    Ui.Aksi.dari(new Ui.Act("Ubah", Ui.K.SOFT, true),
                            new Ui.Act("Hapus", Ui.K.DANGER, dipinjam == 0))});
        }
        judulDaftar.removeAll();
        judulDaftar.add(Ui.judulKartu("Daftar Buku", Ui.lencana(tampil.size() + " buku", Ui.Warna.BIRU)));
        judulDaftar.revalidate();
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
        boolean ok = Ui.modal(this, lama == null ? "Tambah Buku" : "Ubah Buku " + lama.getId(), isi, "Simpan",
                Ui.K.PRIMARY, () -> {
                    int stok;
                    try {
                        stok = Integer.parseInt(fs.getText().trim());
                    } catch (NumberFormatException e) {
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

    static GridLayout tidakDipakai() {
        return new GridLayout();
    }
}
