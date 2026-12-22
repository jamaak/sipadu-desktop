package com.sipadu.gui;

import com.sipadu.model.Anggota;
import com.sipadu.model.Buku;
import com.sipadu.model.Peminjaman;
import com.sipadu.service.PeminjamanService;

import javax.swing.BoxLayout;
import javax.swing.JPanel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

class PeminjamanPanel extends Halaman {
    private final AppContext ctx;
    private final Ui.Combo<String> cbAnggota = new Ui.Combo<>();
    private final Ui.Combo<String> cbBuku = new Ui.Combo<>();
    private final Ui.Field tglPinjam = Ui.kolomIsi("dd-MM-yyyy");
    private final Ui.Field tglTempo = Ui.kolomIsi("");
    private final DefaultTableModel model = Ui.model("Anggota / Buku", "Tanggal pinjam", "Jatuh tempo", "Status",
            "Denda", "Aksi");
    private final Ui.Tabel tabel = Ui.tabel(model);
    private final javax.swing.JLabel periode = Ui.lbl(" ", Ui.f(13), Ui.MUTED);
    private final Ui.Card riwayat = new Ui.Card();
    private List<Peminjaman> tampil = new ArrayList<>();

    PeminjamanPanel(AppContext ctx) {
        super(null, "Peminjaman & Pengembalian", "Kelola transaksi buku, pengembalian, dan riwayat peminjaman.", null);
        this.ctx = ctx;

        Ui.Card form = new Ui.Card();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.add(Ui.kiri(Ui.lbl("Peminjaman Baru", Ui.fh(18), Ui.INK)));
        form.add(Ui.kiri(Ui.labelForm("Anggota")));
        cbAnggota.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        form.add(Ui.kiri(cbAnggota));
        form.add(Ui.kiri(Ui.labelForm("Buku")));
        cbBuku.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        form.add(Ui.kiri(cbBuku));

        JPanel tanggal = new JPanel(new GridLayout(1, 2, 14, 0));
        tanggal.setOpaque(false);
        JPanel t1 = new JPanel(new java.awt.BorderLayout());
        t1.setOpaque(false);
        t1.add(Ui.labelForm("Tanggal pinjam"), java.awt.BorderLayout.NORTH);
        t1.add(tglPinjam, java.awt.BorderLayout.CENTER);
        JPanel t2 = new JPanel(new java.awt.BorderLayout());
        t2.setOpaque(false);
        t2.add(Ui.labelForm("Jatuh tempo"), java.awt.BorderLayout.NORTH);
        t2.add(tglTempo, java.awt.BorderLayout.CENTER);
        tanggal.add(t1);
        tanggal.add(t2);
        tanggal.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));
        form.add(Ui.kiri(tanggal));
        tglTempo.setEditable(false);
        tglTempo.setFocusable(false);
        tglPinjam.setText(LocalDate.now().format(Ui.TGL));
        tglPinjam.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                hitungTempo();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                hitungTempo();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                hitungTempo();
            }
        });
        hitungTempo();

        form.add(Ui.jarak(16));
        Ui.Card info = new Ui.Card(new java.awt.Color(0xFFF3D1), new java.awt.Color(0xF2D58A));
        info.setBorder(Ui.pad(12, 16, 20, 16));
        info.setLayout(new java.awt.BorderLayout());
        var teks = Ui.teks("Durasi peminjaman " + PeminjamanService.LAMA_PINJAM
                + " hari. Stok berkurang saat peminjaman berhasil dan bertambah saat buku dikembalikan.");
        teks.setForeground(new java.awt.Color(0x6B5200));
        info.add(teks);
        info.arc = 14;
        form.add(Ui.kiri(info));
        form.add(Ui.jarak(8));
        Ui.Btn pinjam = Ui.tombol("+ Pinjamkan Buku", Ui.K.PRIMARY);
        pinjam.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        form.add(Ui.kiri(pinjam));
        pinjam.addActionListener(e -> pinjam());

        Ui.Card aturan = new Ui.Card();
        aturan.setLayout(new BoxLayout(aturan, BoxLayout.Y_AXIS));
        aturan.add(Ui.kiri(Ui.lbl("Ketentuan Peminjaman", Ui.fh(18), Ui.INK)));
        String[] butir = {
                "Maksimal " + Anggota.MAX_PINJAM + " buku aktif per anggota.",
                "Denda " + Ui.rp(PeminjamanService.DENDA_PER_HARI) + " per hari keterlambatan.",
                "Keterlambatan lebih dari " + PeminjamanService.BATAS_BLACKLIST
                        + " hari menyebabkan blacklist otomatis.",
                "Anggota berstatus blacklist atau memiliki buku terlambat tidak dapat meminjam.",
                "Buku dengan stok habis tidak dapat dipinjam.",
                "Buku yang sama tidak dapat dipinjam lagi sebelum pinjaman sebelumnya dikembalikan."};
        for (String b : butir) {
            aturan.add(Ui.jarak(12));
            aturan.add(Ui.kiri(Ui.teks("•  " + b)));
        }

        JPanel dua = new JPanel(new GridLayout(1, 2, 24, 0));
        dua.setOpaque(false);
        dua.add(form);
        dua.add(aturan);
        tambah(dua);
        tambah(Ui.jarakKomponen(20));

        riwayat.setLayout(new BoxLayout(riwayat, BoxLayout.Y_AXIS));
        riwayat.add(Ui.kiri(Ui.lbl("Riwayat Peminjaman", Ui.fh(18), Ui.INK)));
        riwayat.add(Ui.jarak(4));
        riwayat.add(Ui.kiri(periode));
        riwayat.add(Ui.jarak(14));
        riwayat.add(Ui.kiri(Ui.kotakTabel(tabel)));
        int[] lebar = {330, 130, 130, 190, 110, 150};
        for (int i = 0; i < lebar.length; i++) {
            tabel.getColumnModel().getColumn(i).setPreferredWidth(lebar[i]);
        }
        Ui.padaAksi(tabel, 5, (baris, tombol) -> kembalikan(tampil.get(baris)));
        tambah(riwayat);
        selesai();
        refresh();
    }

    private void hitungTempo() {
        try {
            LocalDate d = LocalDate.parse(tglPinjam.getText().trim(), Ui.TGL);
            tglTempo.setText(d.plusDays(PeminjamanService.LAMA_PINJAM).format(Ui.TGL));
        } catch (DateTimeParseException e) {
            tglTempo.setText("");
        }
    }

    @Override
    public void refresh() {
        String ta = (String) cbAnggota.getSelectedItem();
        String tb = (String) cbBuku.getSelectedItem();
        cbAnggota.removeAllItems();
        cbAnggota.addItem("Pilih anggota");
        for (Anggota a : ctx.anggota.semua()) {
            cbAnggota.addItem(a.getId() + " — " + a.getNama() + (a.isBlacklist() ? " (blacklist)" : ""));
        }
        cbBuku.removeAllItems();
        cbBuku.addItem("Pilih buku tersedia");
        for (Buku b : ctx.buku.semua()) {
            if (b.getStok() > 0) {
                cbBuku.addItem(b.getId() + " — " + b.getJudul() + " • Stok " + b.getStok());
            }
        }
        pilihSama(cbAnggota, ta);
        pilihSama(cbBuku, tb);

        periode.setText("Perhitungan keterlambatan per " + Ui.tgl(LocalDate.now()) + ".");
        tampil = new ArrayList<>(ctx.laporan.semuaPeminjaman());
        tampil.sort(Comparator.comparingInt(Peminjaman::getId).reversed());
        model.setRowCount(0);
        LocalDate hariIni = LocalDate.now();
        for (Peminjaman p : tampil) {
            model.addRow(new Object[]{new Ui.Dua(p.getAnggota().getNama(), p.getBuku().getJudul()),
                    p.getTglPinjam().format(Ui.TGL), p.getTglJatuhTempo().format(Ui.TGL),
                    Ui.statusPill(p, hariIni), Ui.rp(PeminjamanService.estimasiDenda(p)),
                    p.isAktif() ? Ui.Aksi.dari(new Ui.Act("Kembalikan", Ui.K.SOFT, true)) : Ui.Aksi.dari()});
        }
        riwayat.revalidate();
        riwayat.repaint();
    }

    private static void pilihSama(Ui.Combo<String> cb, String lama) {
        if (lama == null) {
            return;
        }
        String idLama = lama.split(" — ")[0];
        for (int i = 0; i < cb.getItemCount(); i++) {
            if (cb.getItemAt(i).split(" — ")[0].equals(idLama)) {
                cb.setSelectedIndex(i);
                return;
            }
        }
    }

    private static String idDari(Ui.Combo<String> cb) {
        if (cb.getSelectedIndex() <= 0) {
            return "";
        }
        return ((String) cb.getSelectedItem()).split(" — ")[0];
    }

    private void pinjam() {
        String idA = idDari(cbAnggota), idB = idDari(cbBuku);
        if (idA.isEmpty() || idB.isEmpty()) {
            Ui.toast(this, "Pilih anggota dan buku terlebih dahulu.", true);
            return;
        }
        LocalDate tgl;
        try {
            tgl = LocalDate.parse(tglPinjam.getText().trim(), Ui.TGL);
        } catch (DateTimeParseException e) {
            Ui.toast(this, "Format tanggal pinjam harus dd-MM-yyyy, mis. 02-12-2026.", true);
            return;
        }
        try {
            Peminjaman p = ctx.peminjaman.pinjam(idA, idB, tgl);
            refresh();
            Ui.toast(this, "Peminjaman berhasil. Jatuh tempo " + Ui.tgl(p.getTglJatuhTempo()) + ".", false);
        } catch (IllegalArgumentException | IllegalStateException e) {
            Ui.toast(this, e.getMessage(), true);
        }
    }

    private void kembalikan(Peminjaman lama) {
        try {
            Peminjaman p = ctx.peminjaman.kembalikan(lama.getAnggota().getId(), lama.getBuku().getId());
            refresh();
            int hari = p.hariTerlambat(LocalDate.now());
            if (hari > 0) {
                String pesan = "Terlambat " + hari + " hari. Denda: " + Ui.rp(p.getDenda()) + ".";
                if (p.getAnggota().isBlacklist()) {
                    pesan += "\n\nAnggota otomatis masuk daftar blacklist.";
                }
                Ui.info(this, "Pengembalian terlambat", pesan);
            } else {
                Ui.toast(this, "Pengembalian tepat waktu. Tidak ada denda.", false);
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            Ui.toast(this, e.getMessage(), true);
        }
    }
}
