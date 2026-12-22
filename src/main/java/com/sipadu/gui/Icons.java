package com.sipadu.gui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/** Ikon garis sederhana (viewBox 24x24) yang digambar langsung dengan Java2D. */
final class Icons {
    private Icons() {
    }

    static void draw(Graphics2D g0, String nama, double x, double y, double ukuran, Color warna) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.translate(x, y);
        double s = ukuran / 24.0;
        g.scale(s, s);
        g.setColor(warna);
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (nama) {
            case "dash" -> {
                g.draw(new RoundRectangle2D.Double(3, 3, 7, 9, 1.5, 1.5));
                g.draw(new RoundRectangle2D.Double(14, 3, 7, 5, 1.5, 1.5));
                g.draw(new RoundRectangle2D.Double(14, 12, 7, 9, 1.5, 1.5));
                g.draw(new RoundRectangle2D.Double(3, 16, 7, 5, 1.5, 1.5));
            }
            case "group" -> {
                g.draw(new Ellipse2D.Double(5, 3, 8, 8));
                Path2D p = new Path2D.Double();
                p.moveTo(2, 21);
                p.lineTo(2, 19);
                p.curveTo(2, 16.8, 3.8, 15, 6, 15);
                p.lineTo(12, 15);
                p.curveTo(14.2, 15, 16, 16.8, 16, 19);
                p.lineTo(16, 21);
                g.draw(p);
                g.draw(new Arc2D.Double(12, 3.1, 8, 7.8, 90, -180, Arc2D.OPEN));
                Path2D q = new Path2D.Double();
                q.moveTo(22, 21);
                q.lineTo(22, 19);
                q.curveTo(22, 17.4, 21, 16, 19, 15.2);
                g.draw(q);
            }
            case "book" -> {
                Path2D p = new Path2D.Double();
                p.moveTo(4, 19.5);
                p.curveTo(4, 18.1, 5.1, 17, 6.5, 17);
                p.lineTo(20, 17);
                g.draw(p);
                Path2D b = new Path2D.Double();
                b.moveTo(20, 22);
                b.lineTo(6.5, 22);
                b.curveTo(5.1, 22, 4, 20.9, 4, 19.5);
                b.lineTo(4, 4.5);
                b.curveTo(4, 3.1, 5.1, 2, 6.5, 2);
                b.lineTo(20, 2);
                b.closePath();
                g.draw(b);
            }
            case "cal" -> {
                g.draw(new RoundRectangle2D.Double(3, 4, 18, 18, 4, 4));
                g.draw(new Line2D.Double(8, 2, 8, 6));
                g.draw(new Line2D.Double(16, 2, 16, 6));
                g.draw(new Line2D.Double(3, 10, 21, 10));
                Path2D c = new Path2D.Double();
                c.moveTo(9, 16);
                c.lineTo(11, 18);
                c.lineTo(15, 14);
                g.draw(c);
            }
            case "swap" -> {
                g.draw(new Line2D.Double(4, 8, 20, 8));
                Path2D a = new Path2D.Double();
                a.moveTo(16, 4);
                a.lineTo(20, 8);
                a.lineTo(16, 12);
                g.draw(a);
                g.draw(new Line2D.Double(20, 16, 4, 16));
                Path2D b = new Path2D.Double();
                b.moveTo(8, 12);
                b.lineTo(4, 16);
                b.lineTo(8, 20);
                g.draw(b);
            }
            case "idcard" -> {
                g.draw(new RoundRectangle2D.Double(3, 5, 18, 14, 3, 3));
                g.draw(new Ellipse2D.Double(7, 9, 4, 4));
                g.draw(new Line2D.Double(14, 10, 18, 10));
                g.draw(new Line2D.Double(14, 14, 18, 14));
            }
            case "user" -> {
                g.draw(new Ellipse2D.Double(8, 4, 8, 8));
                Path2D p = new Path2D.Double();
                p.moveTo(4, 21);
                p.lineTo(4, 20);
                p.curveTo(4, 16.7, 7.6, 14, 12, 14);
                p.curveTo(16.4, 14, 20, 16.7, 20, 20);
                p.lineTo(20, 21);
                g.draw(p);
            }
            case "logout" -> {
                Path2D d = new Path2D.Double();
                d.moveTo(9, 21);
                d.lineTo(5, 21);
                d.curveTo(3.9, 21, 3, 20.1, 3, 19);
                d.lineTo(3, 5);
                d.curveTo(3, 3.9, 3.9, 3, 5, 3);
                d.lineTo(9, 3);
                g.draw(d);
                Path2D a = new Path2D.Double();
                a.moveTo(16, 17);
                a.lineTo(21, 12);
                a.lineTo(16, 7);
                g.draw(a);
                g.draw(new Line2D.Double(21, 12, 9, 12));
            }
            case "search" -> {
                g.draw(new Ellipse2D.Double(3, 3, 15, 15));
                g.draw(new Line2D.Double(16.5, 16.5, 21, 21));
            }
            case "ok" -> {
                g.draw(new Ellipse2D.Double(2, 2, 20, 20));
                Path2D c = new Path2D.Double();
                c.moveTo(8, 12);
                c.lineTo(11, 15);
                c.lineTo(16, 10);
                g.draw(c);
            }
            case "err" -> {
                g.draw(new Ellipse2D.Double(2, 2, 20, 20));
                g.draw(new Line2D.Double(15, 9, 9, 15));
                g.draw(new Line2D.Double(9, 9, 15, 9 + 6));
            }
            case "warn" -> {
                Path2D t = new Path2D.Double();
                t.moveTo(12, 3);
                t.lineTo(22, 20);
                t.lineTo(2, 20);
                t.closePath();
                g.draw(t);
                g.draw(new Line2D.Double(12, 9, 12, 14));
                g.draw(new Line2D.Double(12, 17, 12, 17.01));
            }
            case "down" -> {
                g.draw(new Line2D.Double(12, 3, 12, 15));
                Path2D a = new Path2D.Double();
                a.moveTo(7, 11);
                a.lineTo(12, 16);
                a.lineTo(17, 11);
                g.draw(a);
                g.draw(new Line2D.Double(4, 21, 20, 21));
            }
            case "open" -> {
                Path2D p = new Path2D.Double();
                p.moveTo(2, 5); p.curveTo(5, 3.5, 9, 3.5, 12, 6); p.curveTo(15, 3.5, 19, 3.5, 22, 5);
                p.lineTo(22, 19); p.curveTo(19, 17.5, 15, 17.5, 12, 20); p.curveTo(9, 17.5, 5, 17.5, 2, 19);
                p.closePath();
                g.draw(p);
                g.draw(new Line2D.Double(12, 6, 12, 20));
            }
            case "hadir" -> {
                g.draw(new Ellipse2D.Double(5, 3, 8, 8));
                Path2D p = new Path2D.Double();
                p.moveTo(2, 21); p.curveTo(2, 13, 14, 13, 15, 18);
                g.draw(p);
                Path2D c = new Path2D.Double();
                c.moveTo(15, 12); c.lineTo(17.5, 14.5); c.lineTo(22, 9.5);
                g.draw(c);
            }
            case "lock" -> {
                g.draw(new RoundRectangle2D.Double(5, 11, 14, 10, 3, 3));
                g.draw(new Arc2D.Double(8, 3, 8, 9, 0, 180, Arc2D.OPEN));
                g.draw(new Line2D.Double(8, 7.5, 8, 11));
                g.draw(new Line2D.Double(16, 7.5, 16, 11));
            }
            case "arrow" -> {
                g.draw(new Line2D.Double(4, 12, 20, 12));
                Path2D a = new Path2D.Double();
                a.moveTo(13, 5); a.lineTo(20, 12); a.lineTo(13, 19);
                g.draw(a);
            }
            case "shield" -> {
                Path2D p = new Path2D.Double();
                p.moveTo(12, 2); p.lineTo(20, 5); p.lineTo(20, 11);
                p.curveTo(20, 16.5, 16, 20.5, 12, 22); p.curveTo(8, 20.5, 4, 16.5, 4, 11); p.lineTo(4, 5);
                p.closePath();
                g.draw(p);
                Path2D c = new Path2D.Double();
                c.moveTo(9, 11.5); c.lineTo(11, 13.5); c.lineTo(15, 9.5);
                g.draw(c);
            }
            case "clock" -> {
                g.draw(new Ellipse2D.Double(2, 2, 20, 20));
                g.draw(new Line2D.Double(12, 7, 12, 12));
                g.draw(new Line2D.Double(12, 12, 16, 14));
            }
            case "books" -> {
                g.draw(new RoundRectangle2D.Double(7, 3, 14, 14, 3, 3));
                Path2D p = new Path2D.Double();
                p.moveTo(3, 7); p.lineTo(3, 21); p.lineTo(17, 21);
                g.draw(p);
                g.draw(new Line2D.Double(11, 8, 17, 8));
                g.draw(new Line2D.Double(11, 12, 17, 12));
            }
            case "info" -> {
                g.draw(new Ellipse2D.Double(2, 2, 20, 20));
                g.draw(new Line2D.Double(12, 11, 12, 16));
                g.draw(new Line2D.Double(12, 8, 12, 8.01));
            }
            case "ban" -> {
                g.draw(new Ellipse2D.Double(2, 2, 20, 20));
                g.draw(new Line2D.Double(5, 5, 19, 19));
            }
            case "money" -> {
                g.draw(new RoundRectangle2D.Double(2, 6, 20, 12, 3, 3));
                g.draw(new Ellipse2D.Double(9.5, 9.5, 5, 5));
            }
            case "box" -> {
                g.draw(new RoundRectangle2D.Double(3, 4, 18, 5, 2, 2));
                g.draw(new RoundRectangle2D.Double(5, 9, 14, 11, 2, 2));
                g.draw(new Line2D.Double(10, 13, 14, 13));
            }
            default -> {
            }
        }
        g.dispose();
    }
}
