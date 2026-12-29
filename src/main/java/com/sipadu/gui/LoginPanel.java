package com.sipadu.gui;

import com.sipadu.model.Staf;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.SwingUtilities;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.image.BufferedImage;
import java.awt.image.ConvolveOp;
import java.awt.image.Kernel;
import java.awt.GridBagLayout;

/** Isi halaman masuk; dipisah dari JFrame agar mudah diuji. */
class LoginPanel extends JPanel {
    private final AppContext ctx;
    private final java.util.function.BiConsumer<Peran, String> buka;
    private final CardLayout kartuPindah = new CardLayout();
    private final JPanel isiKartu = new JPanel(kartuPindah);
    private final JLabel judulForm = Ui.lbl("Login", Ui.fh(26), TEKS);
    private final JLabel galat = new JLabel();
    private final Ui.Field user = Ui.kolomIsi("Masukkan username");
    private final Ui.Sandi pass = new Ui.Sandi();
    private Peran peranDipilih;

    private static final Image FOTO = new ImageIcon(Ui.class.getResource("login_bg.jpg")).getImage();
    private static final Color TEKS = Color.WHITE;
    private static final Color TEKS_LEMBUT = new Color(0xF1E9E3);

    private BufferedImage latar, buram; // dibuat ulang hanya saat ukuran jendela berubah

    private static Color putih(int a) {
        return new Color(255, 255, 255, a);
    }

    /** Lapisan kaca bening: isi tipis, kilau di atas, dan garis tepi terang. */
    private static void kaca(Graphics2D g2, Shape r, int h, boolean sorot, boolean fokus) {
        g2.setColor(putih(sorot ? 55 : 22));
        g2.fill(r);
        g2.setPaint(new GradientPaint(0, 0, putih(48), 0, h * 0.55f, putih(0)));
        g2.fill(r);
        g2.setStroke(new java.awt.BasicStroke(fokus ? 2.5f : 1.2f));
        g2.setPaint(new GradientPaint(0, 0, putih(fokus || sorot ? 240 : 170), 0, h, putih(fokus || sorot ? 190 : 70)));
        g2.draw(r);
    }

    LoginPanel(AppContext ctx, java.util.function.BiConsumer<Peran, String> buka) {
        super(new GridBagLayout());
        this.ctx = ctx;
        this.buka = buka;

        Ui.Card kartu = new Ui.Card(Ui.CARD, Ui.LINE) {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(470, peranDipilih == null ? 440 : 530);
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = Ui.aa(g);
                int w = getWidth() - 1, h = getHeight() - 9;
                Shape r = new java.awt.geom.RoundRectangle2D.Double(0.5, 0.5, w - 1, h - 1, arc, arc);
                Graphics2D g3 = (Graphics2D) g2.create();
                g3.clip(r);
                g3.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                if (buram != null) {
                    java.awt.Point o = SwingUtilities.convertPoint(this, 0, 0, LoginPanel.this);
                    g3.drawImage(buram, -o.x, -o.y, LoginPanel.this.getWidth(), LoginPanel.this.getHeight(), null);
                }
                g3.setColor(new Color(20, 10, 6, Ui.gelap ? 130 : 80));
                g3.fill(r);
                g3.dispose();
                kaca(g2, r, h, false, false);
                g2.dispose();
            }

            @Override
            protected void paintChildren(Graphics g) {
                super.paintChildren(g);
                Graphics2D g2 = Ui.aa(g); // pita pembatas di pojok kartu
                int x = getWidth() - 46;
                g2.setColor(Ui.GOLD);
                g2.fillRoundRect(x, -4, 22, 34, 8, 8);
                g2.setColor(new Color(0x3A2410));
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
        Ui.Btn tema = tombolKaca(Ui.gelap ? "Mode terang" : "Mode gelap");
        tema.setFocusable(false);
        tema.addActionListener(e -> {
            Ui.gantiTema();
            javax.swing.JRootPane akar = javax.swing.SwingUtilities.getRootPane(this);
            akar.setContentPane(new LoginPanel(ctx, buka));
            akar.revalidate();
            akar.repaint();
        });
        java.awt.GridBagConstraints letak = new java.awt.GridBagConstraints();
        letak.gridy = 1;
        letak.insets = new java.awt.Insets(8, 0, 0, 0);
        add(kartu);
        add(tema, letak);
    }

    private static Ui.Btn tombolKaca(String teks) {
        return new Ui.Btn(teks, Ui.K.GHOST) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = Ui.aa(g);
                int w = getWidth(), h = getHeight();
                Shape r = new java.awt.geom.RoundRectangle2D.Double(1, 1, w - 3, h - 3, 14, 14);
                g2.setColor(new Color(20, 10, 6, 110));
                g2.fill(r);
                kaca(g2, r, h, getModel().isRollover(), isFocusOwner());
                g2.setColor(TEKS);
                g2.setFont(getFont());
                java.awt.FontMetrics fm = g2.getFontMetrics();
                g2.drawString(getText(), (w - fm.stringWidth(getText())) / 2,
                        (h + fm.getAscent() - fm.getDescent()) / 2);
                g2.dispose();
            }
        };
    }

    private void siapkanLatar(int w, int h) {
        if (latar != null && latar.getWidth() == w && latar.getHeight() == h) {
            return;
        }
        latar = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = latar.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        double skala = Math.max(w / (double) FOTO.getWidth(null), h / (double) FOTO.getHeight(null));
        int lw = (int) Math.ceil(FOTO.getWidth(null) * skala), lh = (int) Math.ceil(FOTO.getHeight(null) * skala);
        g.drawImage(FOTO, (w - lw) / 2, (h - lh) / 2, lw, lh, null);
        g.setColor(new Color(10, 5, 3, Ui.gelap ? 100 : 30));
        g.fillRect(0, 0, w, h);
        g.dispose();

        BufferedImage kecil = new BufferedImage(Math.max(3, w / 4), Math.max(3, h / 4), BufferedImage.TYPE_INT_RGB);
        Graphics2D k = kecil.createGraphics();
        k.drawImage(latar.getScaledInstance(kecil.getWidth(), kecil.getHeight(), Image.SCALE_AREA_AVERAGING), 0, 0, null);
        k.dispose();
        float[] inti = new float[9];
        java.util.Arrays.fill(inti, 1f / 9);
        buram = new ConvolveOp(new Kernel(3, 3, inti), ConvolveOp.EDGE_NO_OP, null).filter(kecil, null);
    }

    @Override
    protected void paintComponent(Graphics g) {
        siapkanLatar(Math.max(1, getWidth()), Math.max(1, getHeight()));
        g.drawImage(latar, 0, 0, null);
    }

    private JComponent kepala() {
        JComponent p = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = Ui.aa(g);
                int x = (getWidth() - 220) / 2;
                Logo.gambar(g2, x, 2, 44);
                g2.setColor(TEKS);
                g2.setFont(Ui.fh(20));
                g2.drawString("SIPADU", x + 50, 23);
                g2.setColor(TEKS_LEMBUT);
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
        JLabel l = Ui.lbl("Selamat datang. Anda siapa?", Ui.fh(24), TEKS);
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
            kaca(g2, r, h, sorot, isFocusOwner());
            if (utama) {
                Icons.draw(g2, "idcard", 22, 22, 16, new Color(0xFFD57A));
                g2.setFont(Ui.fs(12));
                g2.setColor(new Color(0xFFD57A));
                g2.drawString("KARTU PERPUSTAKAAN", 42, 34);
                String cepat = "Akses Cepat";
                int lp = g2.getFontMetrics().stringWidth(cepat) + 24;
                g2.setColor(putih(215));
                g2.fillRoundRect(w - 22 - lp, 19, lp, 22, 22, 22);
                g2.setColor(new Color(0x0B6B3A));
                g2.drawString(cepat, w - 10 - lp, 34);
                g2.setColor(putih(80));
                g2.fillRect(22, 50, w - 44, 1);
                g2.setColor(Ui.BLUE);
                g2.fillRoundRect(22, 62, 46, 46, 16, 16);
                Icons.draw(g2, ikon, 34, 74, 22, Color.WHITE);
                Icons.draw(g2, "arrow", w - 44, 74, 22, new Color(0xFFD57A));
                g2.setColor(TEKS);
                g2.setFont(Ui.fh(19));
                g2.drawString(judul, 82, 80);
                g2.setColor(TEKS_LEMBUT);
                g2.setFont(Ui.f(13));
                g2.drawString(ket, 82, 103);
            } else {
                g2.setColor(judul.equals("Admin") ? Ui.GELAP : Ui.VIOLET);
                g2.fillRoundRect(15, 15, 36, 36, 14, 14);
                Icons.draw(g2, ikon, 23, 23, 20, Color.WHITE);
                Icons.draw(g2, "lock", w - 32, 24, 16, TEKS_LEMBUT);
                g2.setColor(TEKS);
                g2.setFont(Ui.fh(15));
                g2.drawString(judul, 15, 82);
                g2.setColor(TEKS_LEMBUT);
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
        p.add(Ui.kiri(Ui.lbl("Masukkan akun yang diberikan pengelola perpustakaan.", Ui.f(13), TEKS_LEMBUT)));
        user.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        pass.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        JLabel lUsername = Ui.labelForm("Username");
        lUsername.setForeground(TEKS);
        p.add(Ui.kiri(lUsername));
        p.add(Ui.kiri(user));
        JLabel lPassword = Ui.labelForm("Password");
        lPassword.setForeground(TEKS);
        p.add(Ui.kiri(lPassword));
        p.add(Ui.kiri(pass));
        galat.setFont(Ui.fs(13));
        galat.setForeground(new Color(0xFFC2BC));
        galat.setBorder(BorderFactory.createEmptyBorder(10, 2, 0, 0));
        p.add(Ui.kiri(galat));
        p.add(Ui.jarak(14));
        Ui.Btn masuk = new Ui.Btn("Masuk", Ui.K.PRIMARY);
        Ui.Btn kembali = tombolKaca("Kembali");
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
