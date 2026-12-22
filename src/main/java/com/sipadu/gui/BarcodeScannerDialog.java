package com.sipadu.gui;

import com.sipadu.model.Anggota;
import com.sipadu.model.Buku;
import com.sipadu.service.BarcodeService;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Window;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.util.function.Consumer;

/**
 * Dialog pemindaian barcode anggota dan/atau buku.
 * Mendukung dua mode input: perangkat USB barcode scanner (otomatis tekan Enter)
 * dan pembacaan file gambar kartu/label PNG/JPG menggunakan ZXing.
 */
class BarcodeScannerDialog extends JDialog {
    private final AppContext ctx;
    private final BarcodeService barcodeService;
    private final Consumer<Anggota> saatAnggota;
    private final Consumer<Buku> saatBuku;
    private final Ui.Field inputScan;
    private final JLabel statusLbl;
    private final JLabel hasilNama = Ui.lbl("-", Ui.fh(20), Ui.INK);
    private final JLabel hasilDetail = Ui.lbl("Belum ada barcode dipindai.", Ui.f(13), Ui.MUTED);
    private final Ui.Btn tombolTampil;
    private final PanelHasil boxHasil = new PanelHasil();
    private Anggota anggotaTerpindai;
    private Buku bukuTerpindai;

    /** Mode khusus kartu anggota (dipakai di AnggotaPanel). */
    BarcodeScannerDialog(Window owner, AppContext ctx, BarcodeService barcodeService, Consumer<Anggota> saatAnggota) {
        this(owner, ctx, barcodeService, saatAnggota, null);
    }

    /** Mode ganda anggota + buku (dipakai di PeminjamanPanel). */
    BarcodeScannerDialog(Window owner, AppContext ctx, BarcodeService barcodeService,
                         Consumer<Anggota> saatAnggota, Consumer<Buku> saatBuku) {
        super(owner,
                saatBuku == null ? "Pindai Barcode Kartu Anggota" : "Pindai Barcode Anggota / Buku",
                ModalityType.APPLICATION_MODAL);
        this.ctx = ctx;
        this.barcodeService = barcodeService;
        this.saatAnggota = saatAnggota;
        this.saatBuku = saatBuku;

        boolean modeBuku = saatBuku != null;
        this.inputScan = Ui.kolomIsi(modeBuku
                ? "Scan barcode anggota (AGT001) atau buku (B001)"
                : "Arahkan scanner ke barcode atau ketik ID (mis. AGT001)");
        this.statusLbl = Ui.lbl(modeBuku
                ? "Siap memindai kartu anggota atau label buku via USB scanner / file gambar."
                : "Siap memindai. Hubungkan USB scanner lalu arahkan ke kartu anggota.",
                Ui.f(13), Ui.MUTED);
        this.tombolTampil = Ui.tombol(modeBuku ? "Pilih di Form" : "Tampilkan Kartu", Ui.K.PRIMARY);

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(580, 445);
        setResizable(false);
        setLocationRelativeTo(owner);

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(Ui.BG);
        root.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        Ui.Card card = new Ui.Card();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.add(Ui.kiri(Ui.lbl("Pemindaian Barcode Code 128", Ui.fh(18), Ui.INK)));
        card.add(Ui.jarak(6));
        card.add(Ui.kiri(statusLbl));
        card.add(Ui.jarak(12));

        inputScan.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        card.add(Ui.kiri(inputScan));
        card.add(Ui.jarak(12));

        JPanel barisBtn = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        barisBtn.setOpaque(false);
        barisBtn.setPreferredSize(new Dimension(500, 48));
        barisBtn.setMinimumSize(new Dimension(0, 48));
        barisBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        Ui.Btn tombolCari = Ui.tombol("Cari Kode", Ui.K.PRIMARY);
        Ui.Btn tombolFile = Ui.tombol("Scan dari File Gambar...", Ui.K.SOFT);
        barisBtn.add(tombolCari);
        barisBtn.add(tombolFile);
        card.add(Ui.kiri(barisBtn));
        card.add(Ui.jarak(16));

        boxHasil.setLayout(new BoxLayout(boxHasil, BoxLayout.Y_AXIS));
        boxHasil.add(Ui.kiri(hasilNama));
        boxHasil.add(Ui.jarak(4));
        boxHasil.add(Ui.kiri(hasilDetail));
        card.add(Ui.kiri(boxHasil));

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        footer.setOpaque(false);
        Ui.Btn tombolTutup = Ui.tombol("Tutup", Ui.K.GHOST);
        tombolTampil.setEnabled(false);
        footer.add(tombolTutup);
        footer.add(tombolTampil);

        root.add(card, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);
        setContentPane(root);

        inputScan.addActionListener(e -> prosesKode(inputScan.getText(), "scanner"));
        tombolCari.addActionListener(e -> prosesKode(inputScan.getText(), "input manual"));
        tombolFile.addActionListener(e -> pilihDanScanGambar());
        tombolTutup.addActionListener(e -> dispose());
        tombolTampil.addActionListener(e -> {
            if (anggotaTerpindai != null && saatAnggota != null) {
                saatAnggota.accept(anggotaTerpindai);
            } else if (bukuTerpindai != null && saatBuku != null) {
                saatBuku.accept(bukuTerpindai);
            }
            dispose();
        });

        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowOpened(java.awt.event.WindowEvent e) {
                SwingUtilities.invokeLater(inputScan::requestFocusInWindow);
            }
        });
    }

    private void prosesKode(String kodeMentah, String sumber) {
        anggotaTerpindai = null;
        bukuTerpindai = null;
        try {
            String kodeBersih = barcodeService.normalisasiIdAnggota(kodeMentah);
            if (kodeBersih.isEmpty()) {
                throw new IllegalArgumentException("Kode barcode kosong. Silakan pindai ulang.");
            }
            inputScan.setText(kodeBersih);

            Anggota a = saatAnggota == null ? null : ctx.anggota.cari(kodeBersih);
            if (a != null) {
                anggotaTerpindai = a;
                tombolTampil.setEnabled(true);
                boxHasil.setStatus(!a.isBlacklist() || saatBuku == null);
                hasilNama.setText(a.getNama() + " (" + a.getId() + ")");
                String status = a.isBlacklist() ? "Blacklist" : "Aktif";
                hasilDetail.setText("Anggota • Status: " + status + " • Terdaftar " + Ui.tgl(a.getTanggalDaftar())
                        + " • Sumber: " + sumber);
                statusLbl.setText(a.isBlacklist() && saatBuku != null
                        ? "Perhatian: anggota ini berstatus blacklist dan tidak dapat meminjam."
                        : "Barcode anggota berhasil dipindai.");
                return;
            }

            Buku b = saatBuku == null ? null : ctx.buku.cari(kodeBersih);
            if (b != null) {
                bukuTerpindai = b;
                boolean tersedia = b.getStok() > 0;
                tombolTampil.setEnabled(tersedia);
                boxHasil.setStatus(tersedia);
                hasilNama.setText(b.getJudul() + " (" + b.getId() + ")");
                hasilDetail.setText("Buku • Kategori: " + b.getKategori() + " • Stok tersedia: " + b.getStok()
                        + " • Sumber: " + sumber);
                statusLbl.setText(tersedia
                        ? "Barcode buku berhasil dipindai dan siap dipilih."
                        : "Stok buku habis (0) sehingga tidak dapat dipinjam.");
                return;
            }

            tombolTampil.setEnabled(false);
            boxHasil.setStatus(false);
            hasilNama.setText(saatBuku == null ? "Anggota tidak ditemukan" : "Data tidak ditemukan");
            hasilDetail.setText("Kode terbaca (" + sumber + "): " + kodeBersih);
            statusLbl.setText(saatBuku == null
                    ? "Pastikan kartu sudah terdaftar di data anggota SIPADU."
                    : "Pastikan ID anggota atau ID buku sudah terdaftar di SIPADU.");
        } catch (IllegalArgumentException ex) {
            tombolTampil.setEnabled(false);
            boxHasil.setStatus(false);
            hasilNama.setText("Gagal membaca kode");
            hasilDetail.setText(ex.getMessage());
        } finally {
            SwingUtilities.invokeLater(() -> {
                inputScan.requestFocusInWindow();
                inputScan.selectAll();
            });
        }
    }

    private void pilihDanScanGambar() {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle(saatBuku == null ? "Pilih Gambar Kartu atau Barcode" : "Pilih Gambar Kartu / Label Buku");
        fc.setFileFilter(new FileNameExtensionFilter("Gambar Barcode (PNG, JPG, BMP)", "png", "jpg", "jpeg", "bmp"));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = fc.getSelectedFile();
        try {
            String kode = barcodeService.decodeBarcode(file);
            prosesKode(kode, "ZXing • " + file.getName());
        } catch (IllegalArgumentException | IllegalStateException ex) {
            anggotaTerpindai = null;
            bukuTerpindai = null;
            tombolTampil.setEnabled(false);
            boxHasil.setStatus(false);
            hasilNama.setText("Barcode tidak terdeteksi");
            hasilDetail.setText(ex.getMessage());
            statusLbl.setText(saatBuku == null
                    ? "Coba gunakan file PNG hasil export kartu anggota."
                    : "Coba gunakan file PNG hasil export kartu anggota atau label buku.");
        }
    }

    private static final class PanelHasil extends JPanel {
        private Boolean sukses;

        PanelHasil() {
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
            setPreferredSize(new Dimension(100, 78));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 84));
        }

        void setStatus(boolean ok) {
            this.sukses = ok;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = Ui.aa(g);
            int w = getWidth(), h = getHeight();
            Color bg;
            Color border;
            if (sukses == null) {
                bg = Ui.ALT;
                border = Ui.LINE;
            } else if (sukses) {
                bg = new Color(0xECFDF5);
                border = new Color(0xA7F3D0);
            } else {
                bg = new Color(0xFEF2F2);
                border = new Color(0xFECACA);
            }
            g2.setColor(bg);
            g2.fill(new RoundRectangle2D.Double(0, 0, w, h, 14, 14));
            g2.setColor(border);
            g2.draw(new RoundRectangle2D.Double(0.5, 0.5, w - 1, h - 1, 14, 14));
            g2.dispose();
        }
    }
}
