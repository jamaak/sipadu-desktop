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
    private final Stat sAnggota = new Stat("Jumlah Anggota Terdaftar", "user", new Color(0x075A5D), new Color(0x0D7A72),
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
    private Ui.Card kartuPeringatan;
    private JPanel isiTabel;
    private JComponent kosong;
    private Ui.Card kTerlambat;
    private Color garisAtas = Ui.MERAH;
    private boolean aman;
    private final JPanel judulTerlambat = new Ui.Baris(new BorderLayout());

    DashboardPanel(AppContext ctx, Runnable bukaData) {
        super(null, "Dashboard Pelaporan",
                "Ringkasan operasional dan tren aktivitas perpustakaan terkini.",
                Ui.tombol("Unduh Ringkasan", Ui.K.GOLD));
        this.ctx = ctx;
        this.bukaData = bukaData;
        ringkas("Dashboard Pelaporan", "Ringkasan operasional dan tren aktivitas perpustakaan terkini.");
        Ui.Card p = new Ui.Card();
        p.setLayout(new BorderLayout(14, 0));
        p.setBorder(Ui.pad(12, 18, 20, 16));
        JComponent tanda = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = Ui.aa(g);
                Icons.draw(g2, aman ? "ok" : "warn", 0, (getHeight() - 24) / 2.0, 24, teksPeringatan.getForeground());
                g2.dispose();
            }
        };
        tanda.setPreferredSize(new Dimension(24, 24));
        JPanel t = Ui.kolom();
        t.add(Ui.kiri(Ui.lbl("Perhatian Operasional Sirkulasi", Ui.fh(16), Ui.INK)));
        t.add(Ui.jarak(2));
        t.add(Ui.kiri(teksPeringatan));
        Ui.Btn buka = Ui.tombol("Buka Data Peminjam", Ui.K.GHOST);
        buka.addActionListener(e -> this.bukaData.run());
        JPanel ke = new JPanel(new GridBagLayout());
        ke.setOpaque(false);
        ke.add(buka);
        p.add(tanda, BorderLayout.WEST);
        p.add(t, BorderLayout.CENTER);
        p.add(ke, BorderLayout.EAST);
        kartuPeringatan = p;
        tambah(p);
        tambah(Ui.jarakKomponen(12));
        ((Ui.Btn) aksiKanan).addActionListener(e -> unduh());

        JPanel tiga = new JPanel(new GridLayout(1, 3, 16, 0));
        tiga.setOpaque(false);
        tiga.add(sKunjungan);
        tiga.add(sAnggota);
        tiga.add(sPinjam);
        tambah(tiga);
        tambah(Ui.jarakKomponen(12));

        // terlambat (kiri, lebar) + buku terpopuler (kanan)
        kTerlambat = new Ui.Card() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = Ui.aa(g);
                g2.clip(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 9, arc, arc));
                g2.setColor(garisAtas);
                g2.fillRect(0, 0, getWidth(), 4);
                g2.dispose();
            }
        };
        kTerlambat.setLayout(new BoxLayout(kTerlambat, BoxLayout.Y_AXIS));
        judulTerlambat.setOpaque(false);
        kTerlambat.add(Ui.kiri(judulTerlambat));
        isiTabel = new Ui.Baris(new BorderLayout());
        isiTabel.setOpaque(false);
        kosong = Ui.teks("Tidak ada peminjaman yang melewati batas waktu pengembalian saat ini.");
        kTerlambat.add(Ui.kiri(isiTabel));
        tTerlambat.ringan();
        tKunjungan.ringan();
        tBlacklist.ringan();
        kTerlambat.add(javax.swing.Box.createVerticalGlue());
        tTerlambat.setRowHeight(56);
        Ui.Card kPopuler = new Ui.Card();
        kPopuler.setLayout(new BoxLayout(kPopuler, BoxLayout.Y_AXIS));
        kPopuler.add(Ui.kiri(Ui.judulKartu("Buku Terpopuler", null)));
        kPopuler.add(Ui.kiri(Ui.kecil("Berdasarkan jumlah peminjaman")));
        kPopuler.add(Ui.jarak(8));
        kPopuler.add(Ui.kiri(populer));
        kPopuler.add(javax.swing.Box.createVerticalGlue());

        JPanel baris1 = new JPanel(new Lajur(2));
        baris1.setOpaque(false);
        tambah(baris1);
        tambah(Ui.jarakKomponen(12));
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
        JPanel baris2 = new JPanel(new Lajur(1.6));
        baris2.setOpaque(false);
        tambah(baris2);
        baris1.add(kTerlambat);
        baris1.add(kPopuler);
        baris2.add(kKunjungan);
        baris2.add(kBlacklist);
        addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                baris1.revalidate();
                baris2.revalidate();
            }
        });
        selesai();
        refresh();
    }

    /** Dua kartu berdampingan menurut rasio; menjadi satu kolom bila sempit. */
    private static final class Lajur implements java.awt.LayoutManager {
        private final double rasio;

        Lajur(double rasio) {
            this.rasio = rasio;
        }

        private Dimension atur(java.awt.Container p, boolean pasang) {
            int w = p.getWidth() > 0 ? p.getWidth() : 1100;
            JComponent a = (JComponent) p.getComponent(0);
            JComponent b = (JComponent) p.getComponent(1);
            boolean satu = w < 850;
            int wa = satu ? w : (int) ((w - 16) * rasio / (rasio + 1));
            int wb = satu ? w : w - 16 - wa;
            int ha = a.getPreferredSize().height;
            int hb = b.getPreferredSize().height;
            int h = satu ? ha + 12 + hb : Math.max(ha, hb);
            if (pasang) {
                a.setBounds(0, 0, wa, satu ? ha : h);
                b.setBounds(satu ? 0 : wa + 16, satu ? ha + 12 : 0, wb, satu ? hb : h);
            }
            return new Dimension(100, h);
        }

        @Override
        public Dimension preferredLayoutSize(java.awt.Container p) {
            return atur(p, false);
        }

        @Override
        public Dimension minimumLayoutSize(java.awt.Container p) {
            return atur(p, false);
        }

        @Override
        public void layoutContainer(java.awt.Container p) {
            atur(p, true);
        }

        @Override
        public void addLayoutComponent(String n, java.awt.Component c) {
        }

        @Override
        public void removeLayoutComponent(java.awt.Component c) {
        }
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
            mBlacklist.addRow(new Object[]{new Ui.Pill(a.getId(), Ui.Warna.MERAH), a.getNama()});
        }
        aman = terlambat.isEmpty();
        garisAtas = aman ? Ui.HIJAU : Ui.MERAH;
        isiTabel.removeAll();
        isiTabel.add(aman ? kosong : Ui.kotakTabel(tTerlambat));
        kartuPeringatan.isi = new Color(aman ? 0xE7F5ED : 0xFFF3D1);
        kartuPeringatan.garis = aman ? Ui.HIJAU : new Color(0xD9A520);
        teksPeringatan.setForeground(aman ? Ui.HIJAU : new Color(0x6B5200));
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
            return new Dimension(200, 168);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = Ui.aa(g);
            int w = getWidth() - 1, h = getHeight() - 12;
            for (int i = 6; i >= 1; i--) {
                g2.setColor(new Color(14, 26, 61, 4));
                g2.fill(new RoundRectangle2D.Double(i, i + 5, w - 2 * i, h - i + 3, 20, 20));
            }
            g2.setPaint(new GradientPaint(0, 0, a, w, h, b));
            g2.fill(new RoundRectangle2D.Double(0, 0, w, h, 20, 20));
            g2.setColor(tinta);
            Icons.draw(g2, ikon, w - 42, 18, 22, tinta);
            g2.setFont(Ui.fs(13));
            FontMetrics fm = g2.getFontMetrics();
            int pisah = label.lastIndexOf(' ');
            boolean dua = fm.stringWidth(label) > w - 70;
            g2.drawString(dua ? label.substring(0, pisah) : label, 20, 30);
            if (dua) {
                g2.drawString(label.substring(pisah + 1), 20, 46);
            }
            g2.setFont(Ui.fh(46));
            g2.drawString(nilai, 20, 96);
            g2.setFont(Ui.fb(13));
            g2.drawString(lencana, 20, h - 30);
            g2.setFont(Ui.f(12));
            g2.drawString(sub, 20, h - 12);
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
            return new Dimension(100, Math.max(1, data.size()) * 42 + 4);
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
            for (int i = 0; i < data.size(); i++) {
                int y = i * 42;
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
                g2.fill(new RoundRectangle2D.Double(0, y + 27, w, 8, 8, 8));
                g2.setPaint(new GradientPaint(0, 0, Ui.BLUE, w, 0, Ui.VIOLET));
                g2.fill(new RoundRectangle2D.Double(0, y + 27, Math.max(10, w * (e.getValue() / (double) maks)), 8, 8, 8));
            }
            g2.dispose();
        }
    }
}
