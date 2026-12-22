package com.sipadu.gui;

import com.sipadu.model.Staf;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.RadialGradientPaint;
import java.awt.geom.Point2D;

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

    // tinggi & warna tiap "punggung buku" di dasar halaman masuk
    private static final int[][] BUKU = {{50, 0x2347D6}, {72, 0x5B3FE0}, {42, 0x0F8B8D}, {57, 0xF2B01E},
            {72, 0x1B2A55}, {43, 0x0B6B3A}, {57, 0x2347D6}, {43, 0xB42318}, {72, 0x5B3FE0}, {50, 0x0F8B8D},
            {57, 0xF2B01E}, {43, 0x1B2A55}, {72, 0x2347D6}, {57, 0x0B6B3A}, {57, 0x5B3FE0}, {50, 0x0F8B8D},
            {57, 0x1B2A55}, {43, 0xF2B01E}};

    LoginPanel(AppContext ctx, java.util.function.BiConsumer<Peran, String> buka) {
        super(new GridBagLayout());
        this.ctx = ctx;
        this.buka = buka;

        Ui.Card kartu = new Ui.Card(Color.WHITE, null) {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(470, peranDipilih == null ? 440 : 530);
            }

            @Override
            protected void paintChildren(Graphics g) {
                super.paintChildren(g);
                Graphics2D g2 = Ui.aa(g); // pita pembatas di pojok kartu
                int x = getWidth() - 46;
                g2.setColor(Ui.GOLD);
                g2.fillRoundRect(x, -4, 22, 34, 8, 8);
                g2.setColor(Ui.INK);
                g2.drawPolygon(new int[]{x + 7, x + 15, x + 15, x + 11, x + 7}, new int[]{13, 13, 24, 21, 24}, 5);
                g2.dispose();
            }
        };
        kartu.arc = 28;
        kartu.setBorder(BorderFactory.createEmptyBorder(28, 30, 38, 30));
        kartu.setLayout(new BorderLayout(0, 14));
        kartu.add(kepala(), BorderLayout.NORTH);
        isiKartu.setOpaque(false);
        isiKartu.add(halamanPilih(), "pilih");
        isiKartu.add(halamanForm(), "form");
        kartu.add(isiKartu, BorderLayout.CENTER);
        add(kartu);
    }

    private void cahaya(Graphics2D g2, double x, double y, Color c) {
        g2.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), 520f, new float[]{0f, 1f},
                new Color[]{c, Ui.alpha(c, 0)}));
        g2.fillRect(0, 0, getWidth(), getHeight());
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Ui.aa(g);
        int w = getWidth(), h = getHeight();
        g2.setColor(Ui.INK);
        g2.fillRect(0, 0, w, h);
        cahaya(g2, w * 0.17, h * 0.22, new Color(242, 176, 30, 60));
        cahaya(g2, w * 0.84, h * 0.20, new Color(91, 63, 224, 90));
        cahaya(g2, w * 0.50, h * 0.92, new Color(35, 71, 214, 75));
        int[] lebar = {32, 25, 36, 29, 36, 29, 32, 25, 40, 29, 29, 36, 29, 32, 25, 36, 29, 36};
        int x = (w - 628) / 2;
        for (int i = 0; i < BUKU.length; i++) {
            g2.setColor(new Color(BUKU[i][1]));
            g2.fillRoundRect(x, h - BUKU[i][0], lebar[i], BUKU[i][0] + 8, 10, 10);
            x += lebar[i] + 4;
        }
        g2.dispose();
    }

    private JComponent kepala() {
        JComponent p = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = Ui.aa(g);
                int x = (getWidth() - 220) / 2;
                g2.setColor(Ui.INK);
                g2.fillRoundRect(x, 4, 42, 42, 14, 14);
                Icons.draw(g2, "open", x + 10, 14, 22, Color.WHITE);
                g2.setColor(Ui.GOLD);
                g2.fillRoundRect(x + 33, 0, 4, 8, 2, 2);
                g2.setColor(Ui.INK);
                g2.setFont(Ui.fh(20));
                g2.drawString("SIPADU", x + 50, 23);
                g2.setColor(Ui.MUTED);
                g2.setFont(Ui.f(13));
                g2.drawString("Sistem Perpustakaan Terpadu", x + 50, 41);
                g2.dispose();
            }
        };
        p.setPreferredSize(new Dimension(400, 46));
        return p;
    }

    private JPanel halamanPilih() {
        JPanel p = Ui.kolom();
        p.add(Ui.kiri(judulPilih()));
        p.add(Ui.jarak(20));
        p.add(Ui.kiri(new Peranan(Peran.PENGUNJUNG, "Langsung masuk, tanpa password", "user", true)));
        p.add(Ui.jarak(12));
        JPanel staf = new JPanel(new java.awt.GridLayout(1, 2, 12, 0));
        staf.setOpaque(false);
        staf.add(new Peranan(Peran.ADMIN, "Perlu password", "shield", false));
        staf.add(new Peranan(Peran.KEPALA, "Perlu password", "group", false));
        staf.setMaximumSize(new Dimension(Integer.MAX_VALUE, 122));
        p.add(Ui.kiri(staf));
        return p;
    }

    private JLabel judulPilih() {
        JLabel l = Ui.lbl("Selamat datang. Anda siapa?", Ui.fh(24), Ui.INK);
        l.setHorizontalAlignment(JLabel.CENTER);
        l.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        return l;
    }

    /** Kartu pilihan peran; kartu Pengunjung bergaya kartu perpustakaan. */
    private final class Peranan extends javax.swing.JButton {
        private final boolean utama;
        private final String judul, ket, ikon;

        Peranan(Peran peran, String ket, String ikon, boolean utama) {
            this.judul = peran.label;
            this.ket = ket;
            this.ikon = ikon;
            this.utama = utama;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            getAccessibleContext().setAccessibleName("Masuk sebagai " + judul + ". " + ket);
            setPreferredSize(new Dimension(utama ? 410 : 198, utama ? 130 : 122));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, utama ? 130 : 122));
            addActionListener(e -> pilih(peran));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = Ui.aa(g);
            int w = getWidth(), h = getHeight();
            java.awt.geom.RoundRectangle2D r = new java.awt.geom.RoundRectangle2D.Double(1, 1, w - 3, h - 3, 24, 24);
            boolean sorot = isFocusOwner() || getModel().isRollover();
            g2.setColor(sorot ? Ui.HOVER : utama ? new Color(0xF5F7FC) : Color.WHITE);
            g2.fill(r);
            g2.setStroke(new java.awt.BasicStroke(isFocusOwner() ? 2.5f : 1f));
            g2.setColor(sorot ? Ui.BLUE : Ui.LINE);
            g2.draw(r);
            if (utama) {
                Icons.draw(g2, "idcard", 22, 22, 16, Ui.BLUE);
                g2.setFont(Ui.fs(12));
                g2.setColor(Ui.BLUE);
                g2.drawString("KARTU PERPUSTAKAAN", 42, 34);
                String cepat = "Akses Cepat";
                int lp = g2.getFontMetrics().stringWidth(cepat) + 24;
                g2.setColor(new Color(0xE8F5EE));
                g2.fillRoundRect(w - 22 - lp, 19, lp, 22, 22, 22);
                g2.setColor(Ui.HIJAU);
                g2.drawString(cepat, w - 10 - lp, 34);
                g2.setColor(Ui.LINE);
                g2.fillRect(22, 50, w - 44, 1);
                g2.setColor(Ui.BLUE);
                g2.fillRoundRect(22, 62, 46, 46, 16, 16);
                Icons.draw(g2, ikon, 34, 74, 22, Color.WHITE);
                Icons.draw(g2, "arrow", w - 44, 74, 22, Ui.BLUE);
                g2.setColor(Ui.INK);
                g2.setFont(Ui.fh(19));
                g2.drawString(judul, 82, 80);
                g2.setColor(Ui.MUTED);
                g2.setFont(Ui.f(13));
                g2.drawString(ket, 82, 103);
            } else {
                g2.setColor(judul.equals("Admin") ? Ui.INK : Ui.VIOLET);
                g2.fillRoundRect(15, 15, 36, 36, 14, 14);
                Icons.draw(g2, ikon, 23, 23, 20, Color.WHITE);
                Icons.draw(g2, "lock", w - 32, 24, 16, Ui.MUTED);
                g2.setColor(Ui.INK);
                g2.setFont(Ui.fh(15));
                g2.drawString(judul, 15, 82);
                g2.setColor(Ui.MUTED);
                g2.setFont(Ui.f(12));
                g2.drawString(ket, 15, 104);
            }
            g2.dispose();
        }
    }

    private JPanel halamanForm() {
        JPanel p = Ui.kolom();
        p.add(Ui.kiri(judulForm));
        p.add(Ui.jarak(4));
        p.add(Ui.kiri(Ui.lbl("Masukkan akun yang diberikan pengelola perpustakaan.", Ui.f(13), Ui.MUTED)));
        user.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        pass.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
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
            peranDipilih = null;
            kartuPindah.show(isiKartu, "pilih");
            revalidate();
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
        revalidate();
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
