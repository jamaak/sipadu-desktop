package com.sipadu.gui;

import com.sipadu.model.Staf;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.Image;
import java.awt.RadialGradientPaint;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.net.URL;

/** Isi halaman masuk; dipisah dari JFrame agar mudah diuji. */
class LoginPanel extends JPanel {
    private final AppContext ctx;
    private final java.util.function.BiConsumer<Peran, String> buka;
    private final CardLayout kartuPindah = new CardLayout();
    private final JPanel isiKartu = new JPanel(kartuPindah);
    private final JLabel judulForm = Ui.lbl("Login", Ui.fh(26), Ui.INK);
    private final JLabel galat = new JLabel();
    private final Ui.Field user = Ui.kolomIsi("Masukkan username");
    private final Ui.Sandi pass = new Ui.Sandi();
    private Peran peranDipilih;

    // posisi (persen) dan tinggi puncak "deretan buku" di bagian bawah halaman masuk
    private static final double[][] SIL = {{0, 38}, {5, 38}, {5, 12}, {8, 12}, {8, 52}, {14, 52}, {14, 20}, {18, 20},
            {18, 62}, {22, 62}, {22, 8}, {29, 8}, {29, 45}, {32, 45}, {32, 25}, {38, 25}, {38, 58}, {41, 58},
            {41, 15}, {47, 15}, {47, 48}, {51, 48}, {51, 28}, {54, 28}, {54, 6}, {61, 6}, {61, 55}, {65, 55},
            {65, 22}, {71, 22}, {71, 42}, {75, 42}, {75, 10}, {78, 10}, {78, 60}, {84, 60}, {84, 30}, {88, 30},
            {88, 50}, {94, 50}, {94, 18}, {100, 18}, {100, 100}, {0, 100}};
    private static final int[] WARNA = {0x2347D6, 0xF2B01E, 0x0F8B8D, 0x7A3FF2, 0xD9482B, 0x1B2A6B, 0xF2B01E, 0x2347D6,
            0x0F8B8D, 0x7A3FF2, 0xD9482B, 0xF2B01E, 0x1B2A6B, 0x2347D6, 0x0F8B8D, 0x7A3FF2, 0xF2B01E, 0xD9482B,
            0x1B2A6B, 0x2347D6, 0x0F8B8D};
    private static final double[] BATAS = {0, 5, 8, 14, 18, 22, 29, 32, 38, 41, 47, 51, 54, 61, 65, 71, 75, 78, 84, 88,
            94, 100};

    LoginPanel(AppContext ctx, java.util.function.BiConsumer<Peran, String> buka) {
        super(new GridBagLayout());
        this.ctx = ctx;
        this.buka = buka;

        Ui.Card kartu = new Ui.Card(Color.WHITE, null);
        kartu.arc = 22;
        kartu.setBorder(BorderFactory.createEmptyBorder(34, 36, 44, 36));
        kartu.setLayout(new BorderLayout(0, 22));
        kartu.add(kepala(), BorderLayout.NORTH);
        isiKartu.setOpaque(false);
        isiKartu.add(halamanPilih(), "pilih");
        isiKartu.add(halamanForm(), "form");
        kartu.add(isiKartu, BorderLayout.CENTER);
        kartu.setPreferredSize(new Dimension(450, 520));
        add(kartu);
    }

    @Override
    protected void paintComponent(Graphics g) {
                Graphics2D g2 = Ui.aa(g);
                int w = getWidth(), h = getHeight();
                g2.setColor(Ui.INK);
                g2.fillRect(0, 0, w, h);
                g2.setPaint(new RadialGradientPaint(new Point2D.Double(w * 0.88, -h * 0.04), 480f,
                        new float[]{0f, 1f}, new Color[]{new Color(242, 176, 30, 110), new Color(242, 176, 30, 0)}));
                g2.fillRect(0, 0, w, h);
                g2.setPaint(new RadialGradientPaint(new Point2D.Double(0, h), 460f, new float[]{0f, 1f},
                        new Color[]{new Color(122, 63, 242, 100), new Color(122, 63, 242, 0)}));
                g2.fillRect(0, 0, w, h);
                // deretan punggung buku di bagian bawah
                int tinggi = 150;
                Path2D bentuk = new Path2D.Double();
                for (int i = 0; i < SIL.length; i++) {
                    double x = w * SIL[i][0] / 100.0, y = h - tinggi + tinggi * SIL[i][1] / 100.0;
                    if (i == 0) {
                        bentuk.moveTo(x, y);
                    } else {
                        bentuk.lineTo(x, y);
                    }
                }
                bentuk.closePath();
                g2.setClip(bentuk);
                for (int i = 0; i < WARNA.length; i++) {
                    g2.setColor(new Color((WARNA[i] & 0xFFFFFF) | 0xE6000000, true));
                    g2.fillRect((int) (w * BATAS[i] / 100.0), h - tinggi,
                            (int) Math.ceil(w * (BATAS[i + 1] - BATAS[i]) / 100.0) + 1, tinggi);
                }
                g2.dispose();
    }

    private JPanel kepala() {
        JPanel p = new JPanel(new BorderLayout(14, 0));
        p.setOpaque(false);
        JLabel logo = new JLabel();
        URL u = Ui.class.getResource("icon.png");
        if (u != null) {
            logo.setIcon(new ImageIcon(new ImageIcon(u).getImage().getScaledInstance(52, 52, Image.SCALE_SMOOTH)));
        }
        JPanel t = Ui.kolom();
        t.add(Ui.lbl("SIPADU", Ui.fh(26), new Color(0x1E4FD8)));
        t.add(Ui.lbl("Sistem Perpustakaan Terpadu", Ui.f(13), Ui.MUTED));
        p.add(logo, BorderLayout.WEST);
        p.add(t, BorderLayout.CENTER);
        return p;
    }

    private JPanel halamanPilih() {
        JPanel p = Ui.kolom();
        p.add(Ui.kiri(Ui.lbl("Masuk", Ui.fh(30), Ui.INK)));
        p.add(Ui.jarak(6));
        p.add(Ui.kiri(Ui.lbl("Pilih peran untuk melanjutkan.", Ui.f(14), Ui.MUTED)));
        p.add(Ui.jarak(26));
        for (Peran pr : Peran.values()) {
            Ui.Btn b = new Ui.Btn("Masuk sebagai " + pr.label, pr == Peran.PENGUNJUNG ? Ui.K.PRIMARY : Ui.K.GHOST);
            b.setPreferredSize(new Dimension(100, 50));
            b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
            b.addActionListener(e -> pilih(pr));
            p.add(Ui.kiri(b));
            p.add(Ui.jarak(12));
        }
        return p;
    }

    private JPanel halamanForm() {
        JPanel p = Ui.kolom();
        p.add(Ui.kiri(judulForm));
        p.add(Ui.jarak(4));
        p.add(Ui.kiri(Ui.lbl("Masukkan akun yang diberikan pengelola perpustakaan.", Ui.f(13), Ui.MUTED)));
        p.add(Ui.kiri(Ui.labelForm("Username")));
        p.add(Ui.kiri(user));
        p.add(Ui.kiri(Ui.labelForm("Password")));
        p.add(Ui.kiri(pass));
        galat.setFont(Ui.fs(13));
        galat.setForeground(Ui.MERAH);
        galat.setBorder(BorderFactory.createEmptyBorder(10, 2, 0, 0));
        p.add(Ui.kiri(galat));
        p.add(Ui.jarak(14));
        Ui.Btn masuk = new Ui.Btn("Masuk", Ui.K.PRIMARY);
        Ui.Btn kembali = new Ui.Btn("Kembali", Ui.K.GHOST);
        masuk.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        kembali.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        masuk.addActionListener(e -> proses());
        pass.addActionListener(e -> proses());
        user.addActionListener(e -> pass.requestFocusInWindow());
        kembali.addActionListener(e -> {
            kartuPindah.show(isiKartu, "pilih");
            galat.setText(" ");
        });
        p.add(Ui.kiri(masuk));
        p.add(Ui.jarak(10));
        p.add(Ui.kiri(kembali));
        return p;
    }

    private void pilih(Peran peran) {
        if (peran == Peran.PENGUNJUNG) {
            buka.accept(peran, "Tamu");
            return;
        }
        peranDipilih = peran;
        judulForm.setText("Login " + peran.label);
        user.setText("");
        pass.setText("");
        galat.setText(" ");
        kartuPindah.show(isiKartu, "form");
        user.requestFocusInWindow();
    }

    private void proses() {
        Staf staf = peranDipilih == Peran.ADMIN ? ctx.admin : ctx.kepala;
        if (staf.login(user.getText().trim(), new String(pass.getPassword()))) {
            buka.accept(peranDipilih, staf.getNama());
        } else {
            galat.setText("Username atau password salah.");
            pass.setText("");
        }
    }
}
