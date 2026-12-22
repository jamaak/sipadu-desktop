package com.sipadu.gui;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/** Halaman dengan pita judul gradien di belakang judul, seperti body::before pada tema Electron. */
abstract class Halaman extends JScrollPane implements Refreshable {
    private final Isi isi = new Isi();
    private final Pita judulBaris = new Pita();
    protected final JComponent aksiKanan;

    Halaman(String eyebrow, String judul, String sub, JComponent kanan) {
        super(VERTICAL_SCROLLBAR_AS_NEEDED, HORIZONTAL_SCROLLBAR_NEVER);
        this.aksiKanan = kanan;
        setBorder(BorderFactory.createEmptyBorder());
        getViewport().setView(isi);
        getViewport().setBackground(Ui.BG);
        getVerticalScrollBar().setUnitIncrement(24);
        getVerticalScrollBar().setUI(new TipisUI());
        getVerticalScrollBar().setPreferredSize(new Dimension(10, 10));

        JPanel teks = Ui.kolom();
        if (eyebrow != null) {
            teks.add(Ui.kiri(Ui.lbl(eyebrow, Ui.fs(12), Ui.GOLD_SOFT)));
            teks.add(Ui.jarak(6));
        }
        teks.add(Ui.kiri(Ui.lbl(judul, Ui.fh(28), Color.WHITE)));
        teks.add(Ui.jarak(6));
        teks.add(Ui.kiri(Ui.lbl(sub, Ui.f(14), new Color(0xEAF0FF))));
        judulBaris.setOpaque(false);
        judulBaris.setBorder(BorderFactory.createEmptyBorder(22, 24, 22, 24));
        judulBaris.hiasan = kanan == null;
        judulBaris.add(teks, BorderLayout.CENTER);
        if (kanan != null) {
            JPanel k = new JPanel(new java.awt.GridBagLayout());
            k.setOpaque(false);
            k.add(kanan);
            judulBaris.add(k, BorderLayout.EAST);
        }
        isi.tambahTanpaJarak(judulBaris);
        isi.add(Box.createRigidArea(new Dimension(0, 22)));
    }

    /** Kepala halaman ringkas tanpa pita gradien, untuk halaman kerja padat data. */
    void ringkas(String judul, String sub) {
        JPanel teks = Ui.kolom();
        teks.add(Ui.kiri(Ui.lbl(judul, Ui.fh(28), Ui.INK)));
        JComponent ket = Ui.teks(sub);
        ket.setForeground(Ui.TEXT);
        ket.setFont(Ui.f(14));
        teks.add(Ui.kiri(ket));
        judulBaris.polos = true;
        judulBaris.remove(0);
        judulBaris.add(teks, BorderLayout.CENTER, 0);
        judulBaris.setBorder(BorderFactory.createEmptyBorder());
        isi.setBorder(BorderFactory.createEmptyBorder(20, 24, 24, 24));
    }

    /** Menambah komponen ke badan halaman (melebar penuh, tinggi sesuai isi). */
    void tambah(JComponent c) {
        isi.tambahTanpaJarak(c);
        isi.add(Box.createRigidArea(new Dimension(0, 4)));
    }

    void selesai() {
        isi.add(Box.createVerticalGlue());
    }

    /** Pita judul gradien dengan tiga "punggung buku" di kanan. */
    private static final class Pita extends JPanel {
        boolean polos;
        boolean hiasan;

        Pita() {
            super(new BorderLayout(20, 0));
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (polos) {
                return;
            }
            Graphics2D g2 = Ui.aa(g);
            int w = getWidth(), h = getHeight();
            g2.setPaint(new GradientPaint(0, 0, Ui.INK, w, 0, Ui.BLUE));
            g2.fillRoundRect(0, 0, w, h, 24, 24);
            if (hiasan) {
                Color[] c = {Ui.GOLD, Ui.VIOLET, new Color(0x0F8B8D)};
                int[] t = {32, 24, 48};
                for (int i = 0; i < 3; i++) {
                    g2.setColor(c[i]);
                    g2.fillRoundRect(w - 56 + i * 12, (h - t[i]) / 2, 8, t[i], 4, 4);
                }
            }
            g2.dispose();
        }
    }

    private static final class Isi extends JPanel implements Scrollable {
        Isi() {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setOpaque(true);
            setBackground(Ui.BG);
            setBorder(BorderFactory.createEmptyBorder(32, 32, 32, 32));
        }

        void tambahTanpaJarak(JComponent c) {
            JPanel baris = new JPanel(new BorderLayout()) {
                @Override
                public Dimension getMaximumSize() {
                    return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
                }
            };
            baris.setOpaque(false);
            baris.setAlignmentX(Component.LEFT_ALIGNMENT);
            baris.add(c);
            add(baris);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle r, int o, int d) {
            return 24;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle r, int o, int d) {
            return r.height - 40;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    private static final class TipisUI extends BasicScrollBarUI {
        @Override
        protected void configureScrollBarColors() {
            thumbColor = new Color(0xB9C3E0);
            trackColor = Ui.BG;
        }

        @Override
        protected javax.swing.JButton createDecreaseButton(int o) {
            return nol();
        }

        @Override
        protected javax.swing.JButton createIncreaseButton(int o) {
            return nol();
        }

        private javax.swing.JButton nol() {
            javax.swing.JButton b = new javax.swing.JButton();
            b.setPreferredSize(new Dimension(0, 0));
            return b;
        }

        @Override
        protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
            Graphics2D g2 = Ui.aa(g);
            g2.setColor(thumbColor);
            g2.fillRoundRect(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 8, 8);
            g2.dispose();
        }

        @Override
        protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
            g.setColor(trackColor);
            g.fillRect(r.x, r.y, r.width, r.height);
        }
    }

    static JScrollBar dummy() {
        return null;
    }
}
