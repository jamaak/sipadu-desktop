package com.sipadu.gui;

import com.sipadu.model.Anggota;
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
import java.awt.Window;
import java.awt.geom.RoundRectangle2D;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.io.File;
import java.util.function.Consumer;

/**
 * Dialog pemindaian barcode anggota.
 * Mendukung dua mode: perangkat USB barcode scanner (otomatis tekan Enter)
 * dan pembacaan file gambar kartu/barcode PNG/JPG menggunakan ZXing.
 */
class BarcodeScannerDialog extends JDialog {
    private final AppContext ctx;
    private final BarcodeService barcodeService;
    private final Consumer<Anggota> saatDipilih;
    private final Ui.Field inputScan = Ui.kolomIsi("Arahkan scanner ke barcode atau ketik ID (mis. AGT001)");
    private final JLabel statusLbl = Ui.lbl("Siap memindai. Hubungkan USB scanner lalu arahkan ke kartu anggota.", Ui.f(13), Ui.MUTED);
    private final JLabel hasilNama = Ui.lbl("-", Ui.fh(20), Ui.INK);
    private final JLabel hasilDetail = Ui.lbl("Belum ada kartu dipindai.", Ui.f(13), Ui.MUTED);
    private final Ui.Btn tombolTampil = Ui.tombol("Tampilkan Kartu", Ui.K.PRIMARY);
    private final PanelHasil boxHasil = new PanelHasil();
    private Anggota anggotaTerpindai;

    BarcodeScannerDialog(Window owner, AppContext ctx, BarcodeService barcodeService, Consumer<Anggota> saatDipilih) {
        super(owner, "Pindai Barcode Kartu Anggota", ModalityType.APPLICATION_MODAL);
        this.ctx = ctx;
        this.barcodeService = barcodeService;
        this.saatDipilih = saatDipilih;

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
            if (anggotaTerpindai != null && saatDipilih != null) {
                saatDipilih.accept(anggotaTerpindai);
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
        try {
            String kodeBersih = barcodeService.normalisasiIdAnggota(kodeMentah);
            Anggota ditemukan = barcodeService.cariDariScan(ctx.anggota, kodeBersih);
            inputScan.setText(kodeBersih);
            if (ditemukan == null) {
                anggotaTerpindai = null;
                tombolTampil.setEnabled(false);
                boxHasil.setStatus(false);
                hasilNama.setText("Anggota tidak ditemukan");
                hasilDetail.setText("Kode terbaca (" + sumber + "): " + kodeBersih);
                statusLbl.setText("Pastikan kartu sudah terdaftar di data anggota SIPADU.");
                return;
            }
            anggotaTerpindai = ditemukan;
            tombolTampil.setEnabled(true);
            boxHasil.setStatus(true);
            hasilNama.setText(ditemukan.getNama() + " (" + ditemukan.getId() + ")");
            String status = ditemukan.isBlacklist() ? "Blacklist" : "Aktif";
            hasilDetail.setText("Status: " + status + " • Terdaftar " + Ui.tgl(ditemukan.getTanggalDaftar())
                    + " • Sumber: " + sumber);
            statusLbl.setText("Barcode berhasil dipindai dan cocok dengan data anggota.");
        } catch (IllegalArgumentException ex) {
            anggotaTerpindai = null;
            tombolTampil.setEnabled(false);
            boxHasil.setStatus(false);
            hasilNama.setText("Gagal membaca kode");
            hasilDetail.setText(ex.getMessage());
        }
        SwingUtilities.invokeLater(() -> {
            inputScan.requestFocusInWindow();
            inputScan.selectAll();
        });
    }

    private void pilihDanScanGambar() {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Pilih Gambar Kartu atau Barcode");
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
            tombolTampil.setEnabled(false);
            boxHasil.setStatus(false);
            hasilNama.setText("Barcode tidak terdeteksi");
            hasilDetail.setText(ex.getMessage());
            statusLbl.setText("Coba gunakan file PNG hasil export kartu anggota.");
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
