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
    private final Ui.Field scanBuku = Ui.kolomIsi("Scan barcode buku atau ketik ID, mis. B001");
    private final Ui.Field tglPinjam = Ui.kolomIsi("dd-MM-yyyy");
    private final Ui.Field tglTempo = Ui.kolomIsi("");
    private final DefaultTableModel model = Ui.model("Anggota / Buku", "Tanggal pinjam", "Jatuh tempo", "Status",
            "Denda", "Aksi");
    private final Ui.Tabel tabel = Ui.tabel(model);
    private final Ui.Card riwayat = new Ui.Card();
    private List<Peminjaman> tampil = new ArrayList<>();
    private final Ui.Card antrean = new Ui.Card();

    PeminjamanPanel(AppContext ctx) {
        super(null, "Peminjaman & Pengembalian", "Catat peminjaman baru dan proses pengembalian beserta perhitungan denda otomatis.", null);
        this.ctx = ctx;
        ringkas("Peminjaman & Pengembalian", "Catat peminjaman baru dan proses pengembalian beserta perhitungan denda otomatis.");
        tabel.ringan();

        Ui.Card form = new Ui.Card();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.add(Ui.kiri(Ui.lbl("Peminjaman Baru", Ui.fh(18), Ui.INK)));
        form.add(Ui.kiri(Ui.labelForm("Scan Barcode Buku")));
        scanBuku.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        form.add(Ui.kiri(scanBuku));
        scanBuku.addActionListener(e -> pilihBukuDariBarcode());
        JPanel pilih = new JPanel(new GridLayout(1, 2, 14, 0));
        pilih.setOpaque(false);
        for (Object[] r : new Object[][]{{"Anggota", cbAnggota}, {"Buku", cbBuku}}) {
            JPanel k = new JPanel(new java.awt.BorderLayout());
            k.setOpaque(false);
            k.add(Ui.labelForm((String) r[0]), java.awt.BorderLayout.NORTH);
            Ui.Combo<?> cb = (Ui.Combo<?>) r[1];
            cb.setPreferredSize(new Dimension(100, 44));
            k.add(cb, java.awt.BorderLayout.CENTER);
            pilih.add(k);
        }
        pilih.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));
        form.add(Ui.kiri(pilih));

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
        tanggal.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));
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
        Ui.Btn pinjam = Ui.tombol("+ Pinjamkan Buku", Ui.K.PRIMARY);
        pinjam.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        form.add(Ui.kiri(pinjam));
        pinjam.addActionListener(e -> pinjam());

        Ui.Card aturan = new Ui.Card() {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(0, getWidth() > 0 && getWidth() < 300 ? 404 : 318);
            }
        };
        aturan.setLayout(new BoxLayout(aturan, BoxLayout.Y_AXIS));
        aturan.add(Ui.kiri(Ui.lbl("Ketentuan Peminjaman", Ui.fh(18), Ui.INK)));
        aturan.add(Ui.jarak(4));
        String[][] butir = {
                {"ok", "Masa peminjaman " + PeminjamanService.LAMA_PINJAM + " hari sejak tanggal pinjam."},
                {"ok", "Maksimal " + Anggota.MAX_PINJAM + " buku aktif per anggota."},
                {"money", "Denda keterlambatan " + Ui.rp(PeminjamanService.DENDA_PER_HARI) + " per hari."},
                {"ban", "Terlambat lebih dari " + PeminjamanService.BATAS_BLACKLIST + " hari otomatis blacklist."},
                {"warn", "Anggota blacklist atau punya buku terlambat tidak dapat meminjam."},
                {"box", "Stok habis tidak dapat dipinjam."},
                {"swap", "Buku yang sama harus dikembalikan dulu sebelum dipinjam ulang."}};
        for (String[] b : butir) {
            javax.swing.JComponent t = Ui.teks(b[1]);
            t.setFont(Ui.f(12.5f));
            t.setBorder(new IkonTepi(b[0]));
            aturan.add(Ui.jarak(6));
            aturan.add(Ui.kiri(t));
        }

        JPanel dua = new JPanel(new java.awt.GridBagLayout());
        dua.setOpaque(false);
        java.awt.GridBagConstraints gc = new java.awt.GridBagConstraints();
        gc.fill = java.awt.GridBagConstraints.BOTH;
        gc.weighty = 1;
        gc.weightx = 0.6;
        form.setPreferredSize(new Dimension(0, form.getPreferredSize().height));
        dua.add(form, gc);
        gc.weightx = 0.4;
        gc.insets = new java.awt.Insets(0, 18, 0, 0);
        dua.add(aturan, gc);
        tambah(dua);
        tambah(Ui.jarakKomponen(10));

        riwayat.setLayout(new BoxLayout(riwayat, BoxLayout.Y_AXIS));
        riwayat.add(Ui.kiri(Ui.lbl("Riwayat Peminjaman", Ui.fh(18), Ui.INK)));
        riwayat.add(Ui.jarak(14));
        riwayat.add(Ui.kiri(Ui.kotakTabel(tabel)));
        int[] lebar = {200, 96, 96, 140, 72, 200};
        for (int i = 0; i < lebar.length; i++) {
            tabel.getColumnModel().getColumn(i).setPreferredWidth(lebar[i]);
        }
        tabel.lebarResponsif(new int[]{0, 96, 94, 148, 68, 196}, new int[]{0, 84, 84, 120, 64, 190});
        Ui.padaAksi(tabel, 5, (baris, tombol) -> {
            if (tombol == 0) {
                kembalikan(tampil.get(baris));
            } else {
                perpanjang(tampil.get(baris));
            }
        });
        tambah(riwayat);
        antrean.setLayout(new BoxLayout(antrean, BoxLayout.Y_AXIS));
        tambah(Ui.jarakKomponen(10));
        tambah(antrean);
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
            cbAnggota.addItem(a.getId() + " — " + a.getNama() + (a.isBlacklist() ? " (Blacklist)" : " (Aktif)"));
        }
        cbBuku.removeAllItems();
        cbBuku.addItem("Pilih buku tersedia");
        for (Buku b : ctx.buku.semua()) {
            if (b.getStok() > 0) {
                cbBuku.addItem(b.getId() + " — " + b.getJudul() + " (Stok " + b.getStok() + ")");
            }
        }
        pilihSama(cbAnggota, ta);
        pilihSama(cbBuku, tb);

        tampil = new ArrayList<>(ctx.laporan.semuaPeminjaman());
        tampil.sort(Comparator.comparingInt(Peminjaman::getId).reversed());
        model.setRowCount(0);
        LocalDate hariIni = LocalDate.now();
        for (Peminjaman p : tampil) {
            boolean telat = p.isAktif() && p.isTerlambat(hariIni);
            Ui.Pill status = !p.isAktif() ? new Ui.Pill("Dikembalikan", Ui.Warna.HIJAU)
                    : telat ? new Ui.Pill("Terlambat " + p.hariTerlambat(hariIni) + " hari", Ui.Warna.MERAH)
                    : new Ui.Pill("Dipinjam", Ui.Warna.BIRU, "clock");
            model.addRow(new Object[]{new Ui.Dua(p.getAnggota().getNama() + " (" + p.getAnggota().getId() + ")",
                    p.getBuku().getJudul()), p.getTglPinjam().format(Ui.TGL), p.getTglJatuhTempo().format(Ui.TGL),
                    status, Ui.rp(PeminjamanService.estimasiDenda(p)),
                    aksi(p, telat)});
        }
        isiAntrean();
        riwayat.revalidate();
        riwayat.repaint();
    }

    private Object aksi(Peminjaman p, boolean telat) {
        if (!p.isAktif()) {
            return Ui.Aksi.dari();
        }
        Ui.Act kembali = new Ui.Act("Kembalikan", telat ? Ui.K.DANGER_SOLID : Ui.K.PRIMARY, true);
        return ctx.peminjaman.alasanTolakPerpanjang(p) != null ? Ui.Aksi.dari(kembali)
                : Ui.Aksi.dari(kembali, new Ui.Act("Perpanjang", Ui.K.GHOST, true));
    }

    private void perpanjang(Peminjaman p) {
        try {
            ctx.peminjaman.perpanjang(p);
            refresh();
            Ui.toast(this, "Diperpanjang. Jatuh tempo baru " + Ui.tgl(p.getTglJatuhTempo()) + ".", false);
        } catch (IllegalStateException e) {
            Ui.toast(this, e.getMessage(), true);
        }
    }

    private void isiAntrean() {
        antrean.removeAll();
        antrean.add(Ui.kiri(Ui.lbl("Antrean Reservasi", Ui.fh(18), Ui.INK)));
        antrean.add(Ui.jarak(8));
        var daftar = ctx.reservasi.semua();
        if (daftar.isEmpty()) {
            antrean.add(Ui.kiri(Ui.lbl("Belum ada reservasi.", Ui.f(13), Ui.MUTED)));
        }
        for (var r : daftar) {
            Buku b = ctx.buku.semua().stream().filter(x -> x.getId().equals(r.idBuku())).findFirst().orElseThrow();
            int nomor = ctx.reservasi.antrean(r.idBuku()).indexOf(r) + 1;
            String nama = ctx.anggota.semua().stream().filter(a -> a.getId().equals(r.idAnggota()))
                    .map(Anggota::getNama).findFirst().orElse(r.idAnggota());
            JPanel baris = new JPanel(new java.awt.BorderLayout(12, 0));
            baris.setOpaque(false);
            baris.add(Ui.lbl(b.getJudul() + ": antrean " + nomor + ", " + nama + " (" + r.idAnggota() + ")"
                    + (b.getStok() >= nomor ? ", buku siap dipinjam" : ""), Ui.f(13), Ui.TEXT));
            Ui.Btn batal = new Ui.Btn("Batalkan", Ui.K.GHOST, true);
            batal.addActionListener(e -> {
                ctx.reservasi.hapus(r.idAnggota(), r.idBuku());
                refresh();
            });
            baris.add(batal, java.awt.BorderLayout.EAST);
            baris.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
            antrean.add(Ui.kiri(baris));
            antrean.add(Ui.jarak(6));
        }
        antrean.revalidate();
        antrean.repaint();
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

    /** Scanner USB bertindak seperti keyboard: hasil scan ID buku masuk lalu diakhiri Enter. */
    private void pilihBukuDariBarcode() {
        String kode = scanBuku.getText() == null ? "" : scanBuku.getText().trim().toUpperCase();
        if (kode.isEmpty()) return;
        for (int i = 1; i < cbBuku.getItemCount(); i++) {
            String item = cbBuku.getItemAt(i);
            if (item != null && item.split(" — ")[0].equalsIgnoreCase(kode)) {
                cbBuku.setSelectedIndex(i);
                scanBuku.setText("");
                Ui.toast(this, "Buku " + kode + " dipilih dari barcode.", false);
                return;
            }
        }
        Ui.toast(this, "Barcode " + kode + " tidak ditemukan atau stok buku habis.", true);
        scanBuku.selectAll();
        scanBuku.requestFocusInWindow();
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
                Ui.Card merah = new Ui.Card(Ui.latar(0xFDECEA), Ui.MERAH);
                merah.arc = 14;
                merah.setBorder(Ui.pad(12, 16, 16, 16));
                merah.setLayout(new java.awt.BorderLayout());
                merah.add(Ui.teks(pesan));
                merah.setPreferredSize(new Dimension(420, p.getAnggota().isBlacklist() ? 100 : 60));
                Ui.modal(this, "Pengembalian terlambat", merah, null, Ui.K.PRIMARY, null);
            } else {
                Ui.toast(this, "Pengembalian tepat waktu. Tidak ada denda.", false);
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            Ui.toast(this, e.getMessage(), true);
        }
    }

    /** Ikon kecil di tepi kiri teks ketentuan. */
    private static final class IkonTepi extends javax.swing.border.EmptyBorder {
        private final String ikon;

        IkonTepi(String ikon) {
            super(0, 22, 0, 0);
            this.ikon = ikon;
        }

        @Override
        public void paintBorder(java.awt.Component c, java.awt.Graphics g, int x, int y, int w, int h) {
            java.awt.Graphics2D g2 = Ui.aa(g);
            Icons.draw(g2, ikon, x, y + 2, 14, ikon.equals("ban") || ikon.equals("warn") ? Ui.MERAH : Ui.BLUE);
            g2.dispose();
        }
    }
}
