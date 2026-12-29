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
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/** Halaman gulir dengan judul bagian di atas latar terang. */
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
            teks.add(Ui.kiri(Ui.lbl(eyebrow, Ui.fs(13), Ui.AKSEN)));
            teks.add(Ui.jarak(6));
        }
        teks.add(Ui.kiri(Ui.lbl(judul, Ui.fh(28), Ui.INK)));
        teks.add(Ui.jarak(6));
        teks.add(Ui.kiri(Ui.lbl(sub, Ui.f(14), Ui.MUTED)));
        judulBaris.setOpaque(false);
        judulBaris.setBorder(BorderFactory.createEmptyBorder());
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

    /** Membuat latar halaman tembus pandang agar foto di belakangnya terlihat. */
    void tembus() {
        setOpaque(false);
        getViewport().setOpaque(false);
        getViewport().setScrollMode(javax.swing.JViewport.SIMPLE_SCROLL_MODE);
        isi.setOpaque(false);
        getVerticalScrollBar().setOpaque(false);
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
            thumbColor = Ui.gelap ? Ui.LINE : new Color(0xB9C3E0);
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
