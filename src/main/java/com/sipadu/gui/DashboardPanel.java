package com.sipadu.gui;

import com.sipadu.model.Anggota;
import com.sipadu.model.Kunjungan;
import com.sipadu.model.Peminjaman;
import com.sipadu.service.PeminjamanService;
import com.sipadu.service.PenyimpananCsv;

import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JPanel;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Dashboard Pelaporan (Kepala Operasional). */
class DashboardPanel extends Halaman {
    private final AppContext ctx;
    private final Runnable bukaData;
    private final Stat sKunjungan = new Stat("Jumlah Kunjungan", "group", Ui.BLUE, Ui.VIOLET, Color.WHITE);
    private final Stat sAnggota = new Stat("Jumlah Anggota Terdaftar", "idcard", Ui.TEAL, new Color(0x1BB58C),
            Color.WHITE);
    private final Stat sPinjam = new Stat("Jumlah Peminjam Aktif", "book", Ui.GOLD, new Color(0xFF8A3D), Ui.INK);

    private final DefaultTableModel mTerlambat = Ui.model("Peminjam / Buku", "Jatuh tempo", "Keterlambatan", "Denda");
    private final Ui.Tabel tTerlambat = Ui.tabel(mTerlambat);
    private final DefaultTableModel mKunjungan = Ui.model("Waktu", "Nama", "Status");
    private final Ui.Tabel tKunjungan = Ui.tabel(mKunjungan);
    private final DefaultTableModel mBlacklist = Ui.model("ID Anggota", "Nama");
    private final Ui.Tabel tBlacklist = Ui.tabel(mBlacklist);
    private final Populer populer = new Populer();
    private final JComponent teksPeringatan = Ui.teks(" ");
    private final JPanel kartuPeringatan;
    private final JPanel judulTerlambat = new Ui.Baris(new BorderLayout());

    DashboardPanel(AppContext ctx, Runnable bukaData) {
        super("SIPADU  •  MONITORING EKSEKUTIF", "Dashboard Pelaporan",
                "Ringkasan operasional dan tren aktivitas perpustakaan terkini.",
                Ui.tombol("Unduh Ringkasan", Ui.K.GOLD));
        this.ctx = ctx;
        this.bukaData = bukaData;
        ((Ui.Btn) aksiKanan).addActionListener(e -> unduh());

        JPanel tiga = new JPanel(new GridLayout(1, 3, 24, 0));
        tiga.setOpaque(false);
        tiga.add(sKunjungan);
        tiga.add(sAnggota);
        tiga.add(sPinjam);
        tambah(tiga);
        tambah(Ui.jarakKomponen(24));

        // terlambat (kiri, lebar) + buku terpopuler (kanan)
        Ui.Card kTerlambat = new Ui.Card();
        kTerlambat.setLayout(new BoxLayout(kTerlambat, BoxLayout.Y_AXIS));
        judulTerlambat.setOpaque(false);
        kTerlambat.add(Ui.kiri(judulTerlambat));
        kTerlambat.add(Ui.kiri(Ui.kotakTabel(tTerlambat)));
        kTerlambat.add(javax.swing.Box.createVerticalGlue());
        tTerlambat.setRowHeight(56);
        Ui.Card kPopuler = new Ui.Card();
        kPopuler.setLayout(new BoxLayout(kPopuler, BoxLayout.Y_AXIS));
        kPopuler.add(Ui.kiri(Ui.judulKartu("Buku Terpopuler", null)));
        kPopuler.add(Ui.kiri(Ui.kecil("Berdasarkan jumlah peminjaman")));
        kPopuler.add(Ui.jarak(8));
        kPopuler.add(Ui.kiri(populer));
        kPopuler.add(javax.swing.Box.createVerticalGlue());

        JPanel baris1 = new JPanel(new GridBagLayout());
        baris1.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.BOTH;
        c.weighty = 1;
        c.gridy = 0;
        c.gridx = 0;
        c.weightx = 2;
        baris1.add(kTerlambat, c);
        c.gridx = 1;
        c.weightx = 1;
        c.insets = new java.awt.Insets(0, 24, 0, 0);
        baris1.add(kPopuler, c);
        tambah(baris1);
        tambah(Ui.jarakKomponen(24));

        Ui.Card kKunjungan = new Ui.Card();
        kKunjungan.setLayout(new BoxLayout(kKunjungan, BoxLayout.Y_AXIS));
        kKunjungan.add(Ui.kiri(Ui.judulKartu("Kunjungan Terbaru", null)));
        kKunjungan.add(Ui.kiri(Ui.kotakTabel(tKunjungan)));
        kKunjungan.add(javax.swing.Box.createVerticalGlue());
        Ui.Card kBlacklist = new Ui.Card();
        kBlacklist.setLayout(new BoxLayout(kBlacklist, BoxLayout.Y_AXIS));
        kBlacklist.add(Ui.kiri(Ui.judulKartu("Anggota Di-blacklist", null)));
        kBlacklist.add(Ui.kiri(Ui.kotakTabel(tBlacklist)));
        kBlacklist.add(javax.swing.Box.createVerticalGlue());
        JPanel baris2 = new JPanel(new GridBagLayout());
        baris2.setOpaque(false);
        c = new GridBagConstraints();
        c.fill = GridBagConstraints.BOTH;
        c.weighty = 1;
        c.weightx = 1;
        baris2.add(kKunjungan, c);
        c.insets = new java.awt.Insets(0, 24, 0, 0);
        baris2.add(kBlacklist, c);
        tambah(baris2);
        tambah(Ui.jarakKomponen(24));

        // banner perhatian
        Ui.Card p = new Ui.Card(new Color(0xFFF3D1), new Color(0xF2D58A));
        p.setLayout(new BorderLayout(20, 0));
        JPanel t = Ui.kolom();
        t.add(Ui.kiri(Ui.lbl("Perhatian Operasional Sirkulasi", Ui.fh(16), new Color(0x6B5200))));
        t.add(Ui.jarak(6));
        teksPeringatan.setForeground(new Color(0x6B5200));
        t.add(Ui.kiri(teksPeringatan));
        p.add(t, BorderLayout.CENTER);
        Ui.Btn buka = Ui.tombol("Buka Data Peminjam  →", Ui.K.GHOST);
        buka.addActionListener(e -> this.bukaData.run());
        JPanel ke = new JPanel(new GridBagLayout());
        ke.setOpaque(false);
        ke.add(buka);
        p.add(ke, BorderLayout.EAST);
        kartuPeringatan = p;
        tambah(p);
        selesai();
        refresh();
    }

    @Override
    public void refresh() {
        LocalDate hariIni = LocalDate.now();
        long aktif = ctx.laporan.jumlahPeminjamanAktif();
        List<Peminjaman> terlambat = ctx.laporan.daftarTerlambat();
        List<Anggota> bl = ctx.laporan.daftarBlacklist();
        int totalAnggota = ctx.anggota.semua().size();
        int total = ctx.laporan.totalPengunjung();
        long hariIniK = ctx.laporan.pengunjungHariIni();

        sKunjungan.isi(String.valueOf(total), hariIniK + " hari ini",
                "Rata-rata " + Math.round(total / (double) ctx.laporan.hariKunjunganUnik()) + "/hari");
        sAnggota.isi(String.valueOf(totalAnggota), (totalAnggota - bl.size()) + " aktif",
                bl.size() + " anggota di-blacklist");
        sPinjam.isi(String.valueOf(aktif), terlambat.size() + " terlambat",
                ctx.laporan.semuaPeminjaman().size() + " transaksi tercatat");

        judulTerlambat.removeAll();
        judulTerlambat.add(Ui.judulKartu("Peminjaman Terlambat",
                Ui.lencana(terlambat.size() + " peminjaman", terlambat.isEmpty() ? Ui.Warna.HIJAU : Ui.Warna.MERAH)));
        judulTerlambat.revalidate();
        mTerlambat.setRowCount(0);
        for (Peminjaman p : terlambat) {
            mTerlambat.addRow(new Object[]{new Ui.Dua(p.getAnggota().getNama(), p.getBuku().getJudul()),
                    p.getTglJatuhTempo().format(Ui.TGL),
                    new Ui.Pill(p.hariTerlambat(hariIni) + " hari", Ui.Warna.MERAH),
                    Ui.rp(PeminjamanService.estimasiDenda(p))});
        }

        mKunjungan.setRowCount(0);
        ctx.laporan.daftarKunjungan().stream()
                .sorted(Comparator.comparing(Kunjungan::getWaktu).reversed()).limit(8)
                .forEach(k -> mKunjungan.addRow(new Object[]{k.getWaktu().format(Ui.WAKTU), k.getNama(),
                        k.isAnggota() ? new Ui.Pill("Anggota · " + k.getIdAnggota(), Ui.Warna.BIRU)
                                : new Ui.Pill("Non-Anggota", Ui.Warna.ABU)}));
        mBlacklist.setRowCount(0);
        for (Anggota a : bl) {
            mBlacklist.addRow(new Object[]{a.getId(), a.getNama()});
        }
        populer.isi(ctx.laporan.bukuTerpopuler(5));

        ((javax.swing.text.JTextComponent) teksPeringatan).setText(terlambat.isEmpty()
                ? "Tidak ada peminjaman yang melewati batas waktu pengembalian saat ini."
                : terlambat.size() + " peminjaman melewati batas waktu pengembalian. Segera tindak lanjuti "
                + "pengingat ke anggota terkait.");
        revalidate();
        repaint();
    }

    private void unduh() {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Simpan ringkasan");
        fc.setFileFilter(new FileNameExtensionFilter("Berkas CSV (*.csv)", "csv"));
        fc.setSelectedFile(new File("ringkasan-sipadu-" + LocalDate.now() + ".csv"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File f = fc.getSelectedFile();
        if (!f.getName().toLowerCase().endsWith(".csv")) {
            f = new File(f.getParentFile(), f.getName() + ".csv");
        }
        try {
            ctx.csv.tulisBaris(f.toPath(), List.of(
                    PenyimpananCsv.baris("Ringkasan SIPADU", LocalDate.now().toString()),
                    PenyimpananCsv.baris("Jumlah kunjungan", String.valueOf(ctx.laporan.totalPengunjung())),
                    PenyimpananCsv.baris("Kunjungan hari ini", String.valueOf(ctx.laporan.pengunjungHariIni())),
                    PenyimpananCsv.baris("Jumlah anggota", String.valueOf(ctx.anggota.semua().size())),
                    PenyimpananCsv.baris("Anggota blacklist", String.valueOf(ctx.laporan.daftarBlacklist().size())),
                    PenyimpananCsv.baris("Peminjaman aktif", String.valueOf(ctx.laporan.jumlahPeminjamanAktif())),
                    PenyimpananCsv.baris("Peminjaman terlambat", String.valueOf(ctx.laporan.daftarTerlambat().size()))));
            Ui.toast(this, "Ringkasan disimpan: " + f.getName(), false);
        } catch (IOException e) {
            Ui.toast(this, "Gagal menyimpan berkas: " + e.getMessage(), true);
        }
    }

    /** Kartu statistik bergradien. */
    private static final class Stat extends JComponent {
        private final String label;
        private final String ikon;
        private final Color a;
        private final Color b;
        private final Color tinta;
        private String nilai = "0";
        private String lencana = "";
        private String sub = "";

        Stat(String label, String ikon, Color a, Color b, Color tinta) {
            this.label = label;
            this.ikon = ikon;
            this.a = a;
            this.b = b;
            this.tinta = tinta;
        }

        void isi(String nilai, String lencana, String sub) {
            this.nilai = nilai;
            this.lencana = lencana;
            this.sub = sub;
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(200, 170);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = Ui.aa(g);
            int w = getWidth() - 1, h = getHeight() - 14;
            for (int i = 8; i >= 1; i--) {
                g2.setColor(new Color(14, 26, 61, 3));
                g2.fill(new RoundRectangle2D.Double(i, i + 6, w - 2 * i, h - i + 4, 22, 22));
            }
            g2.setPaint(new GradientPaint(0, 0, a, w, h, b));
            g2.fill(new RoundRectangle2D.Double(0, 0, w, h, 22, 22));
            g2.setColor(tinta);
            g2.setFont(Ui.fs(13));
            g2.drawString(label, 24, 38);
            g2.setFont(Ui.fh(44));
            g2.drawString(nilai, 24, 92);
            g2.setColor(Ui.alpha(tinta, 56));
            g2.fill(new RoundRectangle2D.Double(w - 24 - 48, 22, 48, 48, 14, 14));
            Icons.draw(g2, ikon, w - 24 - 36, 34, 24, tinta);
            g2.setFont(Ui.fb(12));
            FontMetrics fm = g2.getFontMetrics();
            int pw = fm.stringWidth(lencana) + 22;
            g2.setColor(Ui.alpha(tinta, 56));
            g2.fill(new RoundRectangle2D.Double(24, h - 46, pw, 26, 26, 26));
            g2.setColor(tinta);
            g2.drawString(lencana, 35, h - 46 + 17);
            g2.setFont(Ui.f(12));
            g2.drawString(sub, 24 + pw + 12, h - 46 + 17);
            g2.dispose();
        }
    }

    /** Daftar buku terpopuler dengan batang proporsional. */
    private static final class Populer extends JComponent {
        private List<Map.Entry<String, Long>> data = List.of();

        void isi(List<Map.Entry<String, Long>> d) {
            data = d;
            revalidate();
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(100, Math.max(1, data.size()) * 62 + 6);
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = Ui.aa(g);
            int w = getWidth();
            if (data.isEmpty()) {
                g2.setFont(Ui.f(14));
                g2.setColor(Ui.MUTED);
                g2.drawString("Belum ada data peminjaman.", 0, 24);
            }
            long maks = data.stream().mapToLong(Map.Entry::getValue).max().orElse(1);
            Color[] warna = {Ui.BLUE, Ui.TEAL, new Color(0x7A3FF2), new Color(0xD9482B), Ui.GOLD};
            for (int i = 0; i < data.size(); i++) {
                int y = i * 62;
                Map.Entry<String, Long> e = data.get(i);
                g2.setFont(Ui.fs(14));
                g2.setColor(Ui.TEXT);
                String jdl = (i + 1) + ".  " + e.getKey();
                String n = e.getValue() + "×";
                int lebarN = g2.getFontMetrics().stringWidth(n);
                g2.drawString(Ui.potong(jdl, g2.getFontMetrics(), w - lebarN - 16), 0, y + 20);
                g2.setFont(Ui.fb(13));
                g2.drawString(n, w - lebarN, y + 20);
                g2.setColor(new Color(0xE7ECF5));
                g2.fill(new RoundRectangle2D.Double(0, y + 32, w, 10, 10, 10));
                g2.setColor(warna[i % warna.length]);
                g2.fill(new RoundRectangle2D.Double(0, y + 32, Math.max(10, w * (e.getValue() / (double) maks)), 10, 10, 10));
            }
            g2.dispose();
        }
    }
}
