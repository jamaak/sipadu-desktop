package com.sipadu.gui;

import com.sipadu.model.Peminjaman;
import com.sipadu.service.PeminjamanService;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JPanel;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.TreeSet;

/** Data Peminjam (Kepala Operasional): pantau status, keterlambatan, dan denda. */
class DataPeminjamPanel extends Halaman {
    private final AppContext ctx;
    private final Ui.Field cari = Ui.kolomIsi("Cari nama peminjam, ID anggota, atau judul buku...");
    private final Ui.Combo<String> cbStatus = Ui.pilihan("Status: Semua", "Status: Terlambat",
            "Status: Dipinjam", "Status: Dikembalikan");
    private final Ui.Combo<String> cbPeriode = Ui.pilihan("Periode: Semua", "Periode: Hari Ini",
            "Periode: Minggu Ini", "Periode: Bulan Ini");
    private final Ui.Combo<String> cbKategori = new Ui.Combo<>();
    private final DefaultTableModel model = Ui.model("Peminjam", "Buku", "Tgl Pinjam", "Jatuh Tempo", "Status",
            "Keterlambatan", "Denda");
    private final Ui.Tabel tabel = Ui.tabel(model);
    private final Kecil cTerlambat = new Kecil("Total Terlambat", "Orang", "Membutuhkan tindakan teguran/denda",
            "warn", Ui.MERAH);
    private final Kecil cHariIni = new Kecil("Jatuh Tempo Hari Ini", "Buku", "Batas akhir 23:59",
            "cal", new Color(0x7A5200));
    private final Kecil cAktif = new Kecil("Sedang Dipinjam", "Buku", "Total sirkulasi aktif seluruh unit",
            "book", Ui.BLUE);
    private final javax.swing.JLabel info = Ui.lbl(" ", Ui.f(13), Ui.MUTED);
    private final JPanel kotakPeringatan = new JPanel(new BorderLayout());
    private final Ui.Card daftar = new Ui.Card();
    private boolean menyusun;

    DataPeminjamPanel(AppContext ctx) {
        super(null, "Data Peminjam",
                "Kelola peminjaman buku, status pengembalian, dan penanganan keterlambatan anggota.",
                Ui.tombol("Ekspor Data", Ui.K.GOLD));
        this.ctx = ctx;
        ((Ui.Btn) aksiKanan).addActionListener(e -> ekspor());

        kotakPeringatan.setOpaque(false);
        ringkas("Data Peminjam", "Kelola peminjaman buku, status pengembalian, dan penanganan keterlambatan anggota.");

        JPanel tiga = new JPanel(new GridLayout(1, 3, 16, 0));
        tiga.setOpaque(false);
        tiga.add(cTerlambat);
        tiga.add(cHariIni);
        tiga.add(cAktif);
        tambah(tiga);
        tambah(Ui.jarakKomponen(12));

        JPanel filter = new Ui.Baris(new BorderLayout(8, 8));
        filter.setOpaque(false);
        filter.add(cari, BorderLayout.CENTER);
        JPanel kanan = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        kanan.setOpaque(false);
        cbKategori.setPreferredSize(new Dimension(176, 40));
        cbStatus.setPreferredSize(new Dimension(176, 40));
        cbPeriode.setPreferredSize(new Dimension(176, 40));
        Ui.Btn reset = Ui.tombol("Reset", Ui.K.GHOST);
        kanan.add(cbStatus);
        kanan.add(cbPeriode);
        kanan.add(cbKategori);
        kanan.add(reset);
        filter.add(kanan, BorderLayout.EAST);

        cari.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                isiTabel();
            }

            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                isiTabel();
            }

            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                isiTabel();
            }
        });
        for (Ui.Combo<String> c : List.of(cbStatus, cbPeriode, cbKategori)) {
            c.addActionListener(e -> isiTabel());
        }
        reset.addActionListener(e -> {
            menyusun = true;
            cari.setText("");
            cbStatus.setSelectedIndex(0);
            cbPeriode.setSelectedIndex(0);
            cbKategori.setSelectedIndex(0);
            menyusun = false;
            isiTabel();
        });

        daftar.setLayout(new BoxLayout(daftar, BoxLayout.Y_AXIS));
        daftar.add(Ui.kiri(Ui.judulKartu("Daftar Peminjaman", info)));
        daftar.add(Ui.kiri(filter));
        daftar.add(Ui.jarak(12));
        daftar.add(Ui.kiri(Ui.kotakTabel(tabel)));
        int[] lebar = {200, 250, 135, 135, 190, 140, 100};
        for (int i = 0; i < lebar.length; i++) {
            tabel.getColumnModel().getColumn(i).setPreferredWidth(lebar[i]);
        }
        tabel.ringan();
        tambah(daftar);
        tambah(Ui.jarakKomponen(12));
        tambah(kotakPeringatan);
        Runnable atur = () -> {
            boolean sempit = getWidth() > 0 && getWidth() < 900;
            tabel.padat = sempit;
            daftar.setBorder(Ui.pad(16, sempit ? 10 : 20, 24, sempit ? 10 : 20));
            filter.remove(cari);
            filter.remove(kanan);
            kanan.setBorder(BorderFactory.createEmptyBorder(0, sempit ? -8 : 0, 0, -8));
            filter.add(cari, sempit ? BorderLayout.NORTH : BorderLayout.CENTER);
            filter.add(kanan, sempit ? BorderLayout.CENTER : BorderLayout.EAST);
            int[] l = sempit ? new int[]{90, 118, 72, 72, 112, 88, 58} : new int[]{150, 210, 95, 95, 130, 110, 80};
            for (int i = 0; i < l.length; i++) {
                tabel.getColumnModel().getColumn(i).setPreferredWidth(l[i]);
            }
            tabel.getColumnModel().getColumn(5).setHeaderValue(sempit ? "Keterlam-<br>batan" : "Keterlambatan");
            filter.revalidate();
        };
        atur.run();
        addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                atur.run();
            }
        });
        selesai();
        refresh();
    }

    /** Dipakai kolom pencarian di header (Enter) untuk melompat ke halaman ini. */
    void cari(String kata) {
        cari.setText(kata == null ? "" : kata);
        isiTabel();
    }

    @Override
    public void refresh() {
        menyusun = true;
        String lama = (String) cbKategori.getSelectedItem();
        cbKategori.removeAllItems();
        cbKategori.addItem("Kategori: Semua");
        TreeSet<String> kat = new TreeSet<>();
        ctx.buku.semua().forEach(b -> kat.add(b.getKategori()));
        kat.forEach(k -> cbKategori.addItem("Kategori: " + k));
        if (lama != null) {
            cbKategori.setSelectedItem(lama);
        }
        menyusun = false;

        LocalDate hariIni = LocalDate.now();
        List<Peminjaman> terlambat = ctx.laporan.daftarTerlambat();
        cTerlambat.isi(String.valueOf(terlambat.size()));
        cHariIni.isi(String.valueOf(ctx.laporan.jatuhTempoHariIni()));
        cAktif.isi(String.valueOf(ctx.laporan.jumlahPeminjamanAktif()));

        kotakPeringatan.removeAll();
        if (!terlambat.isEmpty()) {
            Ui.Card p = new Ui.Card(new Color(0xFFF3D1), new Color(0xF2D58A));
            p.setLayout(new BorderLayout(14, 0));
            p.setBorder(Ui.pad(12, 20, 20, 20));
            JPanel t = Ui.kolom();
            t.add(Ui.kiri(Ui.lbl("Peringatan Keterlambatan Sirkulasi", Ui.fh(16), new Color(0x6B5200))));
            t.add(Ui.jarak(4));
            JComponent isi = Ui.teks("Terdapat " + terlambat.size() + " peminjaman aktif yang melewati batas "
                    + "tempo pengembalian. Tindak lanjuti agar inventaris segera kembali.");
            isi.setForeground(new Color(0x6B5200));
            t.add(Ui.kiri(isi));
            p.add(t, BorderLayout.CENTER);
            kotakPeringatan.add(p);
            kotakPeringatan.setBorder(BorderFactory.createEmptyBorder());
        } else {
            kotakPeringatan.setBorder(BorderFactory.createEmptyBorder());
        }
        isiTabel();
    }

    private int urutStatus(Peminjaman p, LocalDate h) {
        return !p.isAktif() ? 2 : p.isTerlambat(h) ? 0 : 1;
    }

    private List<Peminjaman> saring() {
        LocalDate h = LocalDate.now();
        String q = cari.getText().trim().toLowerCase();
        int st = cbStatus.getSelectedIndex();
        int pr = cbPeriode.getSelectedIndex();
        String kt = cbKategori.getSelectedIndex() <= 0 ? null
                : ((String) cbKategori.getSelectedItem()).substring("Kategori: ".length());
        List<Peminjaman> hasil = new ArrayList<>();
        for (Peminjaman p : ctx.laporan.semuaPeminjaman()) {
            int s = urutStatus(p, h);
            if (st == 1 && s != 0 || st == 2 && s != 1 || st == 3 && s != 2) {
                continue;
            }
            if (kt != null && !p.getBuku().getKategori().equals(kt)) {
                continue;
            }
            long d = ChronoUnit.DAYS.between(p.getTglPinjam(), h);
            if (pr == 1 && d != 0 || pr == 2 && (d < 0 || d > 6)
                    || pr == 3 && (p.getTglPinjam().getMonthValue() != h.getMonthValue()
                    || p.getTglPinjam().getYear() != h.getYear())) {
                continue;
            }
            String gabung = (p.getAnggota().getNama() + " " + p.getAnggota().getId() + " " + p.getBuku().getJudul()
                    + " " + p.getBuku().getPenulis()).toLowerCase();
            if (!q.isEmpty() && !gabung.contains(q)) {
                continue;
            }
            hasil.add(p);
        }
        hasil.sort(Comparator.<Peminjaman>comparingInt(p -> urutStatus(p, h))
                .thenComparing(Comparator.comparingInt(Peminjaman::getId).reversed()));
        return hasil;
    }

    private void isiTabel() {
        if (menyusun) {
            return;
        }
        LocalDate h = LocalDate.now();
        List<Peminjaman> hasil = saring();
        model.setRowCount(0);
        for (Peminjaman p : hasil) {
            int s = urutStatus(p, h);
            Object ket = s == 0 ? new Ui.Pill(p.hariTerlambat(h) + " Hari", Ui.Warna.MERAH)
                    : s == 1 ? "Tepat Waktu" : "Selesai";
            model.addRow(new Object[]{new Ui.Dua(p.getAnggota().getNama(), p.getAnggota().getId()),
                    new Ui.Dua(p.getBuku().getJudul(), p.getBuku().getPenulis()),
                    p.getTglPinjam().format(Ui.TGL), p.getTglJatuhTempo().format(Ui.TGL),
                    s == 0 ? new Ui.Pill("Terlambat", Ui.Warna.MERAH) : Ui.statusPill(p, h), ket, Ui.rp(PeminjamanService.estimasiDenda(p))});
        }
        info.setText("Menampilkan " + hasil.size() + " dari " + ctx.laporan.semuaPeminjaman().size() + " transaksi");
        daftar.revalidate();
        daftar.repaint();
    }

    private void ekspor() {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Ekspor data peminjaman");
        fc.setFileFilter(new FileNameExtensionFilter("Berkas CSV (*.csv)", "csv"));
        fc.setSelectedFile(new File("peminjaman-sipadu-" + LocalDate.now() + ".csv"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File f = fc.getSelectedFile();
        if (!f.getName().toLowerCase().endsWith(".csv")) {
            f = new File(f.getParentFile(), f.getName() + ".csv");
        }
        try {
            ctx.csv.eksporPeminjaman(f.toPath());
            Ui.toast(this, "Data peminjaman diekspor: " + f.getName(), false);
        } catch (IOException e) {
            Ui.toast(this, "Gagal menyimpan berkas: " + e.getMessage(), true);
        }
    }

    /** Kartu statistik berpita aksen di bagian atas. */
    private static final class Kecil extends JComponent {
        private final String label;
        private final String satuan;
        private final String ket;
        private final String ikon;
        private final Color aksen;
        private String nilai = "0";

        Kecil(String label, String satuan, String ket, String ikon, Color aksen) {
            this.label = label;
            this.satuan = satuan;
            this.ket = ket;
            this.ikon = ikon;
            this.aksen = aksen;
        }

        void isi(String n) {
            nilai = n;
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(200, 122);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = Ui.aa(g);
            int w = getWidth() - 1, h = getHeight() - 8;
            g2.setColor(Color.WHITE);
            g2.fill(new RoundRectangle2D.Double(0, 0, w, h, 18, 18));
            g2.setColor(Ui.LINE);
            g2.draw(new RoundRectangle2D.Double(0, 0, w, h, 18, 18));
            g2.setColor(Ui.BG);
            g2.fill(new RoundRectangle2D.Double(14, h / 2.0 - 21, 42, 42, 12, 12));
            Icons.draw(g2, ikon, 24, h / 2.0 - 11, 22, aksen);
            g2.setColor(Ui.INK);
            g2.setFont(Ui.fs(13));
            g2.drawString(label, 68, 28);
            g2.setColor(aksen);
            g2.setFont(Ui.fh(30));
            g2.drawString(nilai, 68, 64);
            int x = 74 + g2.getFontMetrics().stringWidth(nilai);
            g2.setColor(Ui.MUTED);
            g2.setFont(Ui.f(13));
            g2.drawString(satuan, x, 64);
            g2.setFont(Ui.f(11));
            FontMetrics fm = g2.getFontMetrics();
            String satu = ket, dua = "";
            while (fm.stringWidth(satu) > w - 74 && satu.contains(" ")) {
                int i = satu.lastIndexOf(' ');
                dua = satu.substring(i + 1) + " " + dua;
                satu = satu.substring(0, i);
            }
            g2.drawString(satu, 68, 86);
            g2.drawString(dua, 68, 101);
            g2.dispose();
        }
    }
}
