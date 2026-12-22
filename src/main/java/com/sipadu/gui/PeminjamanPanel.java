package com.sipadu.gui;

import com.sipadu.model.Anggota;
import com.sipadu.model.Buku;
import com.sipadu.model.Peminjaman;
import com.sipadu.service.BarcodeService;
import com.sipadu.service.PeminjamanService;

import javax.swing.BoxLayout;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Window;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

class PeminjamanPanel extends Halaman {
    private final AppContext ctx;
    private final BarcodeService barcodeService = new BarcodeService();
    private final Ui.Combo<String> cbAnggota = new Ui.Combo<>();
    private final Ui.Combo<String> cbBuku = new Ui.Combo<>();
    private final Ui.Field tglPinjam = Ui.kolomIsi("dd-MM-yyyy");
    private final Ui.Field tglTempo = Ui.kolomIsi("");
    private final DefaultTableModel model = Ui.model("Anggota / Buku", "Tanggal pinjam", "Jatuh tempo", "Status",
            "Denda", "Aksi");
    private final Ui.Tabel tabel = Ui.tabel(model);
    private final Ui.Card riwayat = new Ui.Card();
    private List<Peminjaman> tampil = new ArrayList<>();

    PeminjamanPanel(AppContext ctx) {
        super(null, "Peminjaman & Pengembalian",
                "Catat peminjaman baru (manual atau scan barcode) dan proses pengembalian beserta perhitungan denda otomatis.",
                null);
        this.ctx = ctx;
        ringkas("Peminjaman & Pengembalian",
                "Catat peminjaman baru (manual atau scan barcode) dan proses pengembalian beserta perhitungan denda otomatis.");
        tabel.ringan();

        Ui.Card form = new Ui.Card();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        Ui.Btn pindaiBtn = new Ui.Btn("Pindai Barcode", Ui.K.SOFT, true);
        pindaiBtn.addActionListener(e -> bukaScanner());
        form.add(Ui.kiri(Ui.judulKartu("Peminjaman Baru", pindaiBtn)));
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
        int[] lebar = {220, 100, 100, 150, 80, 120};
        for (int i = 0; i < lebar.length; i++) {
            tabel.getColumnModel().getColumn(i).setPreferredWidth(lebar[i]);
        }
        tabel.lebarResponsif(new int[]{0, 118, 100, 136, 78, 106}, new int[]{0, 90, 90, 126, 68, 106});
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
                    p.isAktif() ? Ui.Aksi.dari(new Ui.Act("Kembalikan",
                            telat ? Ui.K.DANGER_SOLID : Ui.K.PRIMARY, true)) : Ui.Aksi.dari()});
        }
        riwayat.revalidate();
        riwayat.repaint();
    }

    private void bukaScanner() {
        Window owner = SwingUtilities.getWindowAncestor(this);
        BarcodeScannerDialog dialog = new BarcodeScannerDialog(owner, ctx, barcodeService,
                anggota -> {
                    pilihSama(cbAnggota, anggota.getId());
                    Ui.toast(this, anggota.isBlacklist()
                            ? "Anggota " + anggota.getId() + " dipilih (berstatus Blacklist)."
                            : "Anggota dipilih: " + anggota.getId() + " — " + anggota.getNama() + ".",
                            anggota.isBlacklist());
                },
                buku -> {
                    if (pilihSama(cbBuku, buku.getId())) {
                        Ui.toast(this, "Buku dipilih: " + buku.getId() + " — " + buku.getJudul() + ".", false);
                    } else {
                        Ui.toast(this, "Stok buku " + buku.getId() + " habis.", true);
                    }
                });
        dialog.setVisible(true);
    }

    private static boolean pilihSama(Ui.Combo<String> cb, String lama) {
        if (lama == null) {
            return false;
        }
        String idLama = lama.split(" — ")[0];
        for (int i = 0; i < cb.getItemCount(); i++) {
            if (cb.getItemAt(i).split(" — ")[0].equals(idLama)) {
                cb.setSelectedIndex(i);
                return true;
            }
        }
        return false;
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
                Ui.Card merah = new Ui.Card(new java.awt.Color(0xFDECEA), Ui.MERAH);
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
