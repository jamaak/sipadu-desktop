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
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.geom.Point2D;

/** Halaman dengan pita judul gradien di belakang judul, seperti body::before pada tema Electron. */
abstract class Halaman extends JScrollPane implements Refreshable {
    private final Isi isi = new Isi();
    private final JPanel judulBaris = new JPanel(new BorderLayout(20, 0));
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
        teks.add(Ui.kiri(Ui.lbl(judul, Ui.fh(34), Color.WHITE)));
        teks.add(Ui.jarak(6));
        teks.add(Ui.kiri(Ui.lbl(sub, Ui.f(14), new Color(255, 255, 255, 205))));
        judulBaris.setOpaque(false);
        judulBaris.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
        judulBaris.add(teks, BorderLayout.CENTER);
        if (kanan != null) {
            JPanel k = new JPanel(new java.awt.GridBagLayout());
            k.setOpaque(false);
            k.add(kanan);
            judulBaris.add(k, BorderLayout.EAST);
        }
        isi.tambahTanpaJarak(judulBaris);
        isi.add(Box.createRigidArea(new Dimension(0, 18)));
    }

    /** Menambah komponen ke badan halaman (melebar penuh, tinggi sesuai isi). */
    void tambah(JComponent c) {
        isi.tambahTanpaJarak(c);
        isi.add(Box.createRigidArea(new Dimension(0, 4)));
    }

    void selesai() {
        isi.add(Box.createVerticalGlue());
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
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = Ui.aa(g);
            int w = getWidth(), h = 270;
            g2.setPaint(new GradientPaint(0, 0, new Color(0x0E1A3D), w, h, new Color(0x2347D6)));
            g2.fillRect(0, 0, w, h);
            g2.setPaint(new RadialGradientPaint(new Point2D.Double(w * 0.88, 0), 330f, new float[]{0f, 1f},
                    new Color[]{new Color(242, 176, 30, 150), new Color(242, 176, 30, 0)}));
            g2.fillRect(0, 0, w, h);
            g2.setPaint(new RadialGradientPaint(new Point2D.Double(w * 0.08, h), 360f, new float[]{0f, 1f},
                    new Color[]{new Color(122, 63, 242, 140), new Color(122, 63, 242, 0)}));
            g2.fillRect(0, 0, w, h);
            g2.dispose();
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
