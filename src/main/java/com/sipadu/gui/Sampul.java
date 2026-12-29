package com.sipadu.gui;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Gambar sampul berdasarkan ID buku: folder "sampul/" (mis. sampul/B009.jpg) didahulukan,
 * lalu gambar bawaan di dalam JAR. Buku tanpa gambar memakai sampul warna.
 */
final class Sampul {
    private static final Map<String, BufferedImage> CACHE = new HashMap<>();

    private Sampul() {
    }

    static BufferedImage ambil(String id) {
        if (!CACHE.containsKey(id)) {
            CACHE.put(id, muat(id));
        }
        return CACHE.get(id);
    }

    private static BufferedImage muat(String id) {
        for (String ext : new String[]{".jpg", ".png"}) {
            try {
                File f = new File("sampul", id + ext);
                if (f.isFile()) {
                    BufferedImage g = ImageIO.read(f);
                    if (g != null) {
                        return g;
                    }
                }
            } catch (Exception ignored) {
                // coba sumber berikutnya
            }
        }
        try (InputStream in = Sampul.class.getResourceAsStream("sampul/" + id + ".jpg")) {
            return in == null ? null : ImageIO.read(in);
        } catch (Exception e) {
            return null;
        }
    }

    /** Menggambar sampul utuh (tidak terpotong) di tengah kotak x,y,w,h. */
    static void gambar(Graphics2D g, BufferedImage img, int x, int y, int w, int h) {
        double s = Math.min(w / (double) img.getWidth(), h / (double) img.getHeight());
        int lw = (int) Math.round(img.getWidth() * s), lh = (int) Math.round(img.getHeight() * s);
        int lx = x + (w - lw) / 2, ly = y + (h - lh) / 2;
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.clip(new java.awt.geom.RoundRectangle2D.Double(lx, ly, lw, lh, 14, 14));
        g2.drawImage(img, lx, ly, lw, lh, null);
        g2.setColor(new Color(0, 0, 0, 30));
        g2.drawRoundRect(lx, ly, lw - 1, lh - 1, 14, 14);
        g2.dispose();
    }
}
