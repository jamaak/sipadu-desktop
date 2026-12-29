package com.sipadu.gui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/** Logo SIPADU: buku terbuka dengan pita emas. Digambar sebagai vektor pada kanvas 100 x 100. */
final class Logo {
    private Logo() {
    }

    static void gambar(Graphics2D asal, double x, double y, double ukuran) {
        Graphics2D g = (Graphics2D) asal.create();
        g.translate(x, y);
        g.scale(ukuran / 100, ukuran / 100);

        g.setPaint(new GradientPaint(0, 0, new Color(0x1599F0), 85, 100, new Color(0x0B1A4A)));
        g.fill(new RoundRectangle2D.Double(0, 0, 100, 100, 30, 30));
        g.setPaint(new GradientPaint(0, 0, new Color(255, 255, 255, 190), 0, 100, new Color(255, 209, 102, 150)));
        g.setStroke(new BasicStroke(2f));
        g.draw(new RoundRectangle2D.Double(1, 1, 98, 98, 28, 28));

        // sampul emas di bawah halaman
        g.setColor(new Color(0xF2B01E));
        g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D sampul = new Path2D.Double();
        sampul.moveTo(14, 70);
        sampul.quadTo(34, 66, 50, 81);
        sampul.quadTo(66, 66, 86, 70);
        g.draw(sampul);

        g.setColor(Color.WHITE);
        g.fill(halaman(1));
        g.setColor(new Color(0xD9E8FF));
        g.fill(halaman(-1));

        // pita pembatas
        Path2D pita = new Path2D.Double();
        pita.moveTo(60, 14);
        pita.lineTo(74, 12);
        pita.lineTo(74, 49);
        pita.lineTo(67, 43);
        pita.lineTo(60, 51);
        pita.closePath();
        g.setPaint(new GradientPaint(60, 12, new Color(0xFFD86B), 74, 50, new Color(0xEE9B0C)));
        g.fill(pita);
        g.dispose();
    }

    /** Satu sisi halaman; arah 1 = kiri, -1 = cerminannya di kanan. */
    private static Path2D halaman(int arah) {
        Path2D p = new Path2D.Double();
        p.moveTo(50 - arah * 2, 35);
        p.curveTo(50 - arah * 13, 22, 50 - arah * 27, 22, 50 - arah * 34, 26);
        p.lineTo(50 - arah * 34, 63);
        p.curveTo(50 - arah * 24, 60, 50 - arah * 12, 62, 50 - arah * 2, 73);
        p.closePath();
        return p;
    }
}
