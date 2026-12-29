package com.sipadu.gui;

import com.sipadu.model.Peminjaman;
import com.sipadu.service.PeminjamanService;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JRootPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.ComboPopup;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GraphicsEnvironment;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

/** Tema & komponen visual SIPADU (disamakan dengan tampilan versi Electron "Ruang Baca Malam"). */
final class Ui {
    // ---- palet warna (dari theme.css versi Electron) ----
    // Warna yang sama di kedua mode (isian pekat).
    static final Color GELAP = new Color(0x0E1A3D);
    static final Color NAVY = new Color(0x1A2A8A);
    static final Color BLUE = new Color(0x0077CC);
    static final Color VIOLET = new Color(0x5B3FE0);
    static final Color GOLD = new Color(0xFFC107);
    static final Color GOLD_SOFT = new Color(0xFFD36B);
    static final Color TEAL = new Color(0x0A6E70);

    // Warna yang mengikuti mode terang/gelap; diisi oleh pakaiTema().
    static boolean gelap;
    static Color INK, TEXT, MUTED, AKSEN, HIJAU, MERAH, BG, CARD, LINE, ALT, HOVER, SELECT;

    private static final java.util.prefs.Preferences PREF =
            java.util.prefs.Preferences.userRoot().node("sipadu");

    static {
        pakaiTema(PREF.getBoolean("modeGelap", false));
    }

    static void pakaiTema(boolean g) {
        gelap = g;
        INK = warna(0x0E1A3D, 0xF1F5F9);
        TEXT = warna(0x1B2540, 0xE2E8F0);
        MUTED = warna(0x56617A, 0x9FACC0);
        AKSEN = warna(0x0077CC, 0x4DB5FF);
        HIJAU = warna(0x0B6B3A, 0x6EE7A8);
        MERAH = warna(0xB42318, 0xFF9B91);
        BG = warna(0xFFFFFF, 0x0F1624);
        CARD = warna(0xFFFFFF, 0x182234);
        LINE = warna(0xE4E7EF, 0x2C3A52);
        ALT = warna(0xF4F6FD, 0x1D293D);
        HOVER = warna(0xF1F4FD, 0x23314A);
        SELECT = warna(0xE3E9FF, 0x2A3F66);
        for (String k : new String[]{"Panel", "OptionPane"}) {
            javax.swing.UIManager.put(k + ".background", new javax.swing.plaf.ColorUIResource(CARD));
        }
        javax.swing.UIManager.put("OptionPane.messageForeground", new javax.swing.plaf.ColorUIResource(TEXT));
    }

    static void gantiTema() {
        pakaiTema(!gelap);
        PREF.putBoolean("modeGelap", gelap);
    }

    private static Color warna(int terang, int malam) {
        return new Color(gelap ? malam : terang);
    }

    /** Latar lembut (hijau/merah/kuning muda): di mode gelap menjadi versi pekat dengan rona sama. */
    static Color latar(int rgb) {
        Color c = new Color(rgb);
        if (!gelap) {
            return c;
        }
        float[] h = Color.RGBtoHSB(c.getRed(), c.getGreen(), c.getBlue(), null);
        return Color.getHSBColor(h[0], Math.min(0.55f, h[1] * 4), 0.25f);
    }

    /** Teks berwarna di atas latar lembut: diterangkan di mode gelap. */
    static Color tinta(int rgb) {
        Color c = new Color(rgb);
        if (!gelap) {
            return c;
        }
        float[] h = Color.RGBtoHSB(c.getRed(), c.getGreen(), c.getBlue(), null);
        return Color.getHSBColor(h[0], h[1] * 0.45f, 0.97f);
    }

    static final DateTimeFormatter TGL = DateTimeFormatter.ofPattern("dd-MM-yyyy");
    static final DateTimeFormatter WAKTU = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");
    static final DateTimeFormatter JAM = DateTimeFormatter.ofPattern("HH:mm");
    private static final String[] BLN = {"Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des"};

    // ---- font (Inter & Plus Jakarta Sans dibundel di dalam JAR) ----
    private static final Font REG = muatFont("Inter-Regular", "Segoe UI", Font.PLAIN);
    private static final Font SEMI = muatFont("Inter-SemiBold", "Segoe UI Semibold", Font.BOLD);
    private static final Font BOLD = muatFont("Inter-Bold", "Segoe UI", Font.BOLD);
    private static final Font HEAD = muatFont("Jakarta-Bold", "Segoe UI", Font.BOLD);

    private Ui() {
    }

    private static Font muatFont(String berkas, String cadangan, int gaya) {
        try (InputStream in = Ui.class.getResourceAsStream("font/" + berkas + ".ttf")) {
            if (in != null) {
                return Font.createFont(Font.TRUETYPE_FONT, in).deriveFont(14f);
            }
        } catch (Exception ignored) {
            // pakai font cadangan
        }
        return new Font(cadangan, gaya, 14);
    }

    static Font f(float s) {
        return REG.deriveFont(s);
    }

    static Font fs(float s) {
        return SEMI.deriveFont(s);
    }

    static Font fb(float s) {
        return BOLD.deriveFont(s);
    }

    static Font fh(float s) {
        return HEAD.deriveFont(s);
    }

    static Graphics2D aa(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        return g2;
    }

    static Color alpha(Color c, int a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
    }

    // ---- format ----
    static String rp(int nilai) {
        return "Rp" + String.format("%,d", nilai).replace(',', '.');
    }

    static String tgl(LocalDate d) {
        return String.format("%02d %s %d", d.getDayOfMonth(), BLN[d.getMonthValue() - 1], d.getYear());
    }

    static String inisial(String nama) {
        StringBuilder sb = new StringBuilder();
        for (String w : nama.trim().split("\\s+")) {
            if (!w.isEmpty() && sb.length() < 2) {
                sb.append(Character.toUpperCase(w.charAt(0)));
            }
        }
        return sb.toString();
    }

    // ---- label ----
    static JLabel lbl(String teks, Font font, Color warna) {
        JLabel l = new JLabel(teks);
        l.setFont(font);
        l.setForeground(warna);
        return l;
    }

    static JLabel kecil(String teks) {
        return lbl(teks, fs(12), MUTED);
    }

    static JPanel kolom() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        return p;
    }

    static <T extends JComponent> T kiri(T c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    static Component jarak(int h) {
        return Box.createRigidArea(new Dimension(0, h));
    }

    // =====================================================================
    // KARTU
    // =====================================================================
    static class Card extends JPanel {
        Color isi = CARD;
        Color garis = LINE;
        int arc = 20;

        Card() {
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(22, 22, 30, 22));
        }

        Card(Color isi, Color garis) {
            this();
            this.isi = isi;
            this.garis = garis;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = aa(g);
            int w = getWidth() - 1, h = getHeight() - 9;
            for (int i = 6; i >= 1; i--) {
                g2.setColor(new Color(14, 26, 61, 3));
                g2.fill(new RoundRectangle2D.Double(i, i + 3, w - 2 * i, h - i + 1, arc, arc));
            }
            g2.setColor(isi);
            g2.fill(new RoundRectangle2D.Double(0, 0, w, h, arc, arc));
            if (garis != null) {
                g2.setColor(garis);
                g2.draw(new RoundRectangle2D.Double(0.5, 0.5, w - 1, h - 1, arc, arc));
            }
            g2.dispose();
        }
    }

    /** Panel dengan latar gradien diagonal (135 derajat) dan sudut membulat. */
    static class Grad extends JPanel {
        final Color a;
        final Color b;
        final int arc;

        Grad(Color a, Color b, int arc) {
            this.a = a;
            this.b = b;
            this.arc = arc;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = aa(g);
            int w = getWidth(), h = getHeight();
            g2.setPaint(new GradientPaint(0, 0, a, w, h, b));
            g2.fill(new RoundRectangle2D.Double(0, 0, w, h, arc, arc));
            g2.dispose();
        }
    }

    // =====================================================================
    // TOMBOL
    // =====================================================================
    enum K { PRIMARY, GOLD, GHOST, SOFT, DANGER, DANGER_SOLID }

    static class Btn extends JButton {
        private final K jenis;
        private boolean hover;
        private final boolean mungil;
        String ikon;
        int arc = 12;

        Btn(String teks, K jenis) {
            this(teks, jenis, false);
        }

        Btn(String teks, K jenis, boolean mungil) {
            super(teks);
            this.jenis = jenis;
            this.mungil = mungil;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setFont(fs(mungil ? 12 : 14));
            setMargin(new Insets(0, 0, 0, 0));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hover = false;
                    repaint();
                }
            });
        }

        @Override
        public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(getFont());
            int padX = mungil ? 12 : 22;
            return new Dimension(fm.stringWidth(getText()) + 2 * padX + (ikon == null ? 0 : 26), mungil ? 30 : 44);
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(super.getMaximumSize().width, getPreferredSize().height);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = aa(g);
            int w = getWidth(), h = getHeight();
            if (!isEnabled()) {
                g2.setComposite(AlphaComposite.SrcOver.derive(0.4f));
            }
            int dy = getModel().isPressed() ? 1 : 0;
            RoundRectangle2D r = new RoundRectangle2D.Double(0, dy, w, h - 1, arc, arc);
            Color teks;
            switch (jenis) {
                case PRIMARY -> {
                    g2.setColor(BLUE);
                    g2.fill(r);
                    teks = Color.WHITE;
                }
                case GOLD -> {
                    g2.setColor(GOLD);
                    g2.fill(r);
                    teks = GELAP;
                }
                case SOFT -> {
                    g2.setColor(latar(0xEAF0FF));
                    g2.fill(r);
                    teks = tinta(0x244DE3);
                }
                case DANGER -> {
                    g2.setColor(latar(0xFFF0F0));
                    g2.fill(r);
                    teks = tinta(0xC24141);
                }
                case DANGER_SOLID -> {
                    g2.setColor(new Color(0xBA1A1A));
                    g2.fill(r);
                    teks = Color.WHITE;
                }
                default -> {
                    g2.setColor(CARD);
                    g2.fill(r);
                    g2.setColor(hover && isEnabled() ? GOLD : LINE);
                    g2.draw(new RoundRectangle2D.Double(0.5, dy + 0.5, w - 1, h - 2, arc, arc));
                    teks = TEXT;
                }
            }
            if (hover && isEnabled() && jenis != K.GHOST) {
                g2.setColor(new Color(255, 255, 255, 38));
                g2.fill(r);
            }
            g2.setFont(getFont());
            g2.setColor(teks);
            FontMetrics fm = g2.getFontMetrics();
            int geser = ikon == null ? 0 : 26;
            float tx = (w - fm.stringWidth(getText()) - geser) / 2f;
            if (ikon != null) {
                Icons.draw(g2, ikon, tx, dy + (h - 18) / 2.0, 18, teks);
            }
            g2.drawString(getText(), tx + geser, dy + (h + fm.getAscent() - fm.getDescent()) / 2f - 0.5f);
            if (isFocusOwner()) {
                g2.setStroke(new java.awt.BasicStroke(2f));
                g2.setColor(jenis == K.PRIMARY ? Color.WHITE : jenis == K.GOLD ? GELAP : AKSEN);
                g2.draw(new RoundRectangle2D.Double(3, 3, w - 7, h - 7, 9, 9));
            }
            g2.dispose();
        }
    }

    static Btn tombol(String teks, K jenis) {
        return new Btn(teks, jenis);
    }

    // =====================================================================
    // KOLOM ISIAN
    // =====================================================================
    private static void gambarKolom(Graphics g, JTextField c, String petunjuk) {
        Graphics2D g2 = aa(g);
        int w = c.getWidth(), h = c.getHeight();
        boolean fokus = c.hasFocus();
        if (fokus) {
            g2.setColor(new Color(35, 71, 214, 50));
            g2.fill(new RoundRectangle2D.Double(0, 0, w, h, 14, 14));
        }
        g2.setColor(c.isEditable() ? CARD : ALT);
        g2.fill(new RoundRectangle2D.Double(2, 2, w - 4, h - 4, 12, 12));
        g2.setColor(fokus ? BLUE : LINE);
        g2.draw(new RoundRectangle2D.Double(2.5, 2.5, w - 5, h - 5, 12, 12));
        g2.dispose();
    }

    static class Field extends JTextField {
        private final String petunjuk;

        /** Menampilkan ikon di sisi kiri kolom. */
        void ikonCari() {
            setBorder(BorderFactory.createEmptyBorder(11, 42, 11, 16));
            cari = true;
        }

        private boolean cari;

        Field(String petunjuk) {
            this.petunjuk = petunjuk;
            siapkan(this);
        }

        @Override
        protected void paintComponent(Graphics g) {
            gambarKolom(g, this, petunjuk);
            super.paintComponent(g);
            if (cari) {
                Graphics2D g3 = aa(g);
                Icons.draw(g3, "search", 15, (getHeight() - 16) / 2.0, 16, MUTED);
                g3.dispose();
            }
            if (getText().isEmpty() && petunjuk != null && !petunjuk.isEmpty()) {
                Graphics2D g2 = aa(g);
                g2.setFont(getFont());
                g2.setColor(new Color(0x6B7590));
                Insets in = getInsets();
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(petunjuk, in.left, (getHeight() + fm.getAscent() - fm.getDescent()) / 2f);
                g2.dispose();
            }
        }
    }

    static class Sandi extends JPasswordField {
        Sandi() {
            siapkan(this);
        }

        @Override
        protected void paintComponent(Graphics g) {
            gambarKolom(g, this, null);
            super.paintComponent(g);
        }
    }

    private static void siapkan(JTextField t) {
        t.setOpaque(false);
        t.setFont(f(14));
        t.setForeground(TEXT);
        t.setCaretColor(AKSEN);
        t.setSelectionColor(latar(0xCFD9FF));
        t.setSelectedTextColor(INK);
        t.setBorder(BorderFactory.createEmptyBorder(11, 16, 11, 16));
        t.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                t.repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                t.repaint();
            }
        });
    }

    static Field kolomIsi(String petunjuk) {
        return new Field(petunjuk);
    }

    /** Label kecil di atas kolom isian, mengikuti gaya form versi Electron. */
    static JLabel labelForm(String teks) {
        JLabel l = lbl(teks, fs(12), INK);
        l.setBorder(BorderFactory.createEmptyBorder(14, 2, 6, 0));
        return l;
    }

    // =====================================================================
    // COMBO BOX
    // =====================================================================
    static class Combo<E> extends JComboBox<E> {
        Combo() {
            setUI(new PilihUI());
            setOpaque(false);
            setFont(f(14));
            setForeground(TEXT);
            setBackground(CARD);
            setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 0));
            setRenderer((JList<? extends E> list, E value, int index, boolean sel, boolean fokus) -> {
                JLabel l = new JLabel(value == null ? "" : value.toString());
                l.setFont(f(14));
                l.setOpaque(index >= 0);
                l.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
                l.setBackground(sel ? SELECT : CARD);
                l.setForeground(TEXT);
                return l;
            });
            setPreferredSize(new Dimension(220, 46));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = aa(g);
            int w = getWidth(), h = getHeight();
            g2.setColor(CARD);
            g2.fill(new RoundRectangle2D.Double(2, 2, w - 4, h - 4, 12, 12));
            g2.setColor(hasFocus() ? BLUE : LINE);
            g2.draw(new RoundRectangle2D.Double(2.5, 2.5, w - 5, h - 5, 12, 12));
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static final class PilihUI extends BasicComboBoxUI {
        @Override
        protected JButton createArrowButton() {
            JButton b = new JButton() {
                @Override
                public void paint(Graphics g) {
                    Graphics2D g2 = aa(g);
                    g2.setColor(MUTED);
                    g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    int cx = getWidth() / 2, cy = getHeight() / 2;
                    g2.drawLine(cx - 4, cy - 2, cx, cy + 2);
                    g2.drawLine(cx, cy + 2, cx + 4, cy - 2);
                    g2.dispose();
                }
            };
            b.setBorder(BorderFactory.createEmptyBorder());
            b.setContentAreaFilled(false);
            b.setFocusPainted(false);
            b.setPreferredSize(new Dimension(34, 30));
            return b;
        }

        @Override
        public void paintCurrentValueBackground(Graphics g, java.awt.Rectangle bounds, boolean hasFocus) {
            // latar digambar oleh Combo
        }

        @Override
        protected ComboPopup createPopup() {
            BasicComboPopup p = new BasicComboPopup(comboBox);
            p.setBorder(BorderFactory.createLineBorder(LINE));
            return p;
        }
    }

    static Combo<String> pilihan(String... isi) {
        Combo<String> c = new Combo<>();
        for (String s : isi) {
            c.addItem(s);
        }
        return c;
    }

    // =====================================================================
    // TABEL
    // =====================================================================
    record Dua(String atas, String bawah) {
        @Override
        public String toString() {
            return atas;
        }
    }

    enum Warna { BIRU, MERAH, HIJAU, KUNING, ABU }

    record Pill(String teks, Warna warna, String ikon) {
        Pill(String teks, Warna warna) {
            this(teks, warna, null);
        }

        @Override
        public String toString() {
            return teks;
        }
    }

    record Act(String label, K jenis, boolean aktif) {
    }

    record Aksi(List<Act> daftar) {
        static Aksi dari(Act... a) {
            return new Aksi(List.of(a));
        }

        @Override
        public String toString() {
            return "";
        }
    }

    static DefaultTableModel model(String... kolom) {
        return new DefaultTableModel(kolom, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            /** Tipe kolom mengikuti isi sel pertama agar renderer Dua/Pill/Aksi terpakai. */
            @Override
            public Class<?> getColumnClass(int kolom) {
                for (int r = 0; r < getRowCount(); r++) {
                    Object v = getValueAt(r, kolom);
                    if (v != null) {
                        return v.getClass();
                    }
                }
                return Object.class;
            }
        };
    }

    static class Tabel extends JTable {
        int hover = -1;
        boolean padat;
        boolean terang;

        Tabel(DefaultTableModel m) {
            super(m);
            setRowHeight(56);
            setShowVerticalLines(false);
            setShowHorizontalLines(true);
            setGridColor(LINE);
            setIntercellSpacing(new Dimension(0, 1));
            setFillsViewportHeight(false);
            setAutoCreateRowSorter(true);
            setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            setSelectionBackground(SELECT);
            setSelectionForeground(INK);
            setFont(f(14));
            setForeground(TEXT);
            setBackground(CARD);
            setFocusable(false);
            setRowSelectionAllowed(false);
            getTableHeader().setReorderingAllowed(false);
            getTableHeader().setResizingAllowed(false);
            getTableHeader().setDefaultRenderer(new TableCellRenderer() {
                @Override
                public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                    JLabel l = new JLabel(String.valueOf(v).toUpperCase());
                    l.setFont(fb(11));
                    l.setForeground(Color.WHITE);
                    l.setOpaque(true);
                    l.setBackground(GELAP);
                    l.setBorder(BorderFactory.createEmptyBorder(0, 16, 0, 12));
                    return l;
                }
            });
            getTableHeader().setPreferredSize(new Dimension(100, 44));
            setDefaultRenderer(Object.class, new TeksRenderer());
            setDefaultRenderer(Dua.class, new DuaRenderer());
            setDefaultRenderer(Pill.class, new PillRenderer());
            setDefaultRenderer(Aksi.class, new AksiRenderer());
            addMouseMotionListener(new MouseAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    int r = rowAtPoint(e.getPoint());
                    if (r != hover) {
                        hover = r;
                        repaint();
                    }
                    int c = columnAtPoint(e.getPoint());
                    boolean tangan = r >= 0 && c >= 0 && getValueAt(r, c) instanceof Aksi a
                            && indeksAksi(a, e, r, c) >= 0;
                    setCursor(Cursor.getPredefinedCursor(tangan ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
                }
            });
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseExited(MouseEvent e) {
                    hover = -1;
                    repaint();
                }
            });
        }

        /** Gaya tabel desain Stitch untuk halaman Admin. */
        void ringan() {
            terang = true;
            setRowHeight(50);
            setGridColor(LINE);
            setDefaultRenderer(Integer.class, new TeksRenderer());
            getTableHeader().setPreferredSize(new Dimension(100, 44));
            getTableHeader().setDefaultRenderer((t, v, s, fk, r, c) -> {
                JLabel l = new JLabel("<html>" + v + "</html>");
                if ("Aksi".equals(v)) {
                    l.setText("Aksi");
                    l.setHorizontalAlignment(JLabel.RIGHT);
                }
                l.setFont(fs(12));
                l.setForeground(INK);
                l.setOpaque(true);
                l.setBackground(ALT);
                l.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, LINE));
                l.setBorder(BorderFactory.createCompoundBorder(l.getBorder(),
                        BorderFactory.createEmptyBorder(0, 12, 0, 12)));
                return l;
            });
        }

        /** Lebar kolom berbeda untuk tabel sempit (jendela kecil). */
        void lebarResponsif(int[] lega, int[] sempit) {
            lebarTetap(lega);
            addComponentListener(new java.awt.event.ComponentAdapter() {
                @Override
                public void componentResized(java.awt.event.ComponentEvent e) {
                    lebarTetap(getWidth() < 750 ? sempit : lega);
                }
            });
        }

        /** Mengunci lebar kolom; nilai 0 berarti kolom mengisi sisa ruang. */
        void lebarTetap(int... lebar) {
            for (int i = 0; i < lebar.length; i++) {
                if (lebar[i] > 0) {
                    getColumnModel().getColumn(i).setMinWidth(lebar[i]);
                    getColumnModel().getColumn(i).setMaxWidth(lebar[i]);
                }
            }
        }

        int indeksAksi(Aksi a, MouseEvent e, int r, int c) {
            java.awt.Rectangle cell = getCellRect(r, c, false);
            FontMetrics fm = getFontMetrics(fs(12));
            int tinggi = terang ? 32 : 40, isi = terang ? 18 : 24, sela = terang ? 4 : 16;
            int x = e.getX() - cell.x - (terang ? cell.width - 12 - lebarAksi(a, fm) : 12);
            int y = e.getY() - cell.y;
            int bTop = (cell.height - tinggi) / 2;
            if (y < bTop || y > bTop + tinggi) {
                return -1;
            }
            int pos = 0;
            for (int i = 0; i < a.daftar().size(); i++) {
                Act act = a.daftar().get(i);
                int lebar = fm.stringWidth(act.label()) + isi;
                if (x >= pos && x <= pos + lebar) {
                    return act.aktif() ? i : -1;
                }
                pos += lebar + sela;
            }
            return -1;
        }

        @Override
        public Component prepareRenderer(TableCellRenderer renderer, int row, int column) {
            Component c = super.prepareRenderer(renderer, row, column);
            c.setBackground(row == hover ? HOVER : (!terang && row % 2 == 1 ? ALT : CARD));
            return c;
        }

        @Override
        public void doLayout() {
            super.doLayout();
        }
    }

    static int lebarAksi(Aksi a, FontMetrics fm) {
        int total = 0;
        for (Act act : a.daftar()) {
            total += fm.stringWidth(act.label()) + 18 + 4;
        }
        return Math.max(0, total - 4);
    }

    static Tabel tabel(DefaultTableModel m) {
        return new Tabel(m);
    }

    private static class TeksRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
            super.getTableCellRendererComponent(t, v, false, false, r, c);
            boolean k = t instanceof Tabel x && x.padat;
            setFont(f(k ? 12 : 14));
            setForeground(TEXT);
            setHorizontalAlignment(LEFT);
            setBorder(BorderFactory.createEmptyBorder(0, k ? 4 : 16, 0, k ? 0 : 12));
            if (t instanceof Tabel x && x.terang) {
                String isi = String.valueOf(v);
                boolean gawat = v instanceof Integer i && i == 0 || isi.startsWith("Rp") && !isi.equals("Rp0");
                setFont(gawat || v instanceof Integer || c == 0 ? fs(12.5f) : f(12.5f));
                setForeground(gawat ? MERAH : INK);
                setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 4));
            }
            return this;
        }
    }

    private static class DuaRenderer extends JPanel implements TableCellRenderer {
        private Dua nilai = new Dua("", "");
        private boolean k;
        private int x0;

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
            k = t instanceof Tabel x && x.padat;
            nilai = v instanceof Dua d ? d : new Dua(String.valueOf(v), "");
            x0 = k ? 4 : t instanceof Tabel x && x.terang ? 12 : 16;
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = aa(g);
            g2.setColor(getBackground());
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setFont(fs(k ? 12 : 14));
            g2.setColor(TEXT);
            FontMetrics fm = g2.getFontMetrics();
            boolean dua = nilai.bawah() != null && !nilai.bawah().isEmpty();
            int y = dua ? getHeight() / 2 - 3 : (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
            g2.drawString(potong(nilai.atas(), fm, getWidth() - x0 - 6), x0, y);
            if (dua) {
                g2.setFont(f(12));
                g2.setColor(MUTED);
                FontMetrics f2 = g2.getFontMetrics();
                g2.drawString(potong(nilai.bawah(), f2, getWidth() - x0 - 6), x0, getHeight() / 2 + 6 + f2.getAscent() - 2);
            }
            g2.dispose();
        }
    }

    static String potong(String s, FontMetrics fm, int lebar) {
        if (fm.stringWidth(s) <= lebar) {
            return s;
        }
        String t = s;
        while (t.length() > 1 && fm.stringWidth(t + "…") > lebar) {
            t = t.substring(0, t.length() - 1);
        }
        return t + "…";
    }

    static Color latarPill(Warna w) {
        return switch (w) {
            case MERAH -> latar(0xFFE1DC);
            case HIJAU -> latar(0xD6F5E3);
            case KUNING -> latar(0xFFEFC2);
            case ABU -> latar(0xE9EDF5);
            default -> latar(0xE3E9FB);
        };
    }

    static Color tintaPill(Warna w) {
        return switch (w) {
            case MERAH -> MERAH;
            case HIJAU -> HIJAU;
            case KUNING -> tinta(0x8A5A00);
            case ABU -> MUTED;
            default -> tinta(0x1B35A8);
        };
    }

    private static class PillRenderer extends JPanel implements TableCellRenderer {
        private Pill nilai = new Pill("", Warna.BIRU);
        private int x0 = 16;
        private boolean polos;
        private boolean terang;

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
            terang = t instanceof Tabel x && x.terang;
            x0 = t instanceof Tabel x && x.padat ? 4 : terang ? 12 : 16;
            polos = !(v instanceof Pill);
            nilai = v instanceof Pill p ? p : new Pill(String.valueOf(v), Warna.BIRU);
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = aa(g);
            g2.setColor(getBackground());
            g2.fillRect(0, 0, getWidth(), getHeight());
            if (polos) {
                g2.setFont(f(x0 == 4 ? 12 : 14));
                g2.setColor(TEXT);
                g2.drawString(nilai.teks(), x0, getHeight() / 2 + 5);
                g2.dispose();
                return;
            }
            if (terang) {
                boolean adaIkon = nilai.ikon() == null || !nilai.ikon().isEmpty();
                String ikon = nilai.ikon() != null ? nilai.ikon() : nilai.warna() == Warna.MERAH ? "warn" : "ok";
                Color bg = latar(switch (nilai.warna()) {
                    case MERAH -> 0xFDECEA;
                    case HIJAU -> 0xE8F5EE;
                    case KUNING -> 0xFFF0D6;
                    default -> 0xEEEDFD;
                });
                Color tx = nilai.warna() == Warna.BIRU ? AKSEN : tintaPill(nilai.warna());
                g2.setFont(fs(11));
                int isi = adaIkon ? 17 : 0;
                int w = Math.min(getWidth() - x0 - 2, g2.getFontMetrics().stringWidth(nilai.teks()) + 16 + isi);
                int y = (getHeight() - 22) / 2;
                g2.setColor(bg);
                g2.fillRoundRect(x0, y, w, 22, 22, 22);
                if (adaIkon) {
                    Icons.draw(g2, ikon, x0 + 8, y + 5, 12, tx);
                }
                g2.setColor(tx);
                g2.drawString(potong(nilai.teks(), g2.getFontMetrics(), w - 14 - isi), x0 + 8 + isi, y + 15);
                g2.dispose();
                return;
            }
            g2.setFont(fb(12));
            FontMetrics fm = g2.getFontMetrics();
            int w = fm.stringWidth(nilai.teks()) + 37, h = 26;
            int y = (getHeight() - h) / 2;
            g2.setColor(latarPill(nilai.warna()));
            g2.fill(new RoundRectangle2D.Double(x0, y, w, h, h, h));
            g2.setColor(tintaPill(nilai.warna()));
            Icons.draw(g2, nilai.warna() == Warna.MERAH || nilai.warna() == Warna.KUNING ? "warn" : "ok",
                    x0 + 9, y + 6.5, 13, tintaPill(nilai.warna()));
            g2.drawString(nilai.teks(), x0 + 26, y + (h + fm.getAscent() - fm.getDescent()) / 2f);
            g2.dispose();
        }
    }

    private static class AksiRenderer extends JPanel implements TableCellRenderer {
        private Aksi nilai = new Aksi(List.of());
        private boolean terang;

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
            nilai = v instanceof Aksi a ? a : new Aksi(List.of());
            terang = t instanceof Tabel x && x.terang;
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = aa(g);
            g2.setColor(getBackground());
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setFont(fs(12));
            FontMetrics fm = g2.getFontMetrics();
            if (terang) {
                if (nilai.daftar().isEmpty()) {
                    g2.setColor(MUTED);
                    g2.drawString("Selesai", getWidth() - 12 - fm.stringWidth("Selesai"), getHeight() / 2 + 4);
                }
                int x = getWidth() - 12 - lebarAksi(nilai, fm), y = (getHeight() - 32) / 2;
                for (Act a : nilai.daftar()) {
                    int w = fm.stringWidth(a.label()) + 18;
                    int[] c = !a.aktif() ? gelap ? new int[]{0x1D293D, 0x2C3A52, 0x7C8AA0} : new int[]{0xF5F7FC, 0xD9E0F1, 0x56617A} : switch (a.jenis()) {
                        case PRIMARY -> new int[]{0x2347D6, 0x2347D6, 0xFFFFFF};
                        case DANGER_SOLID -> new int[]{0xB42318, 0xB42318, 0xFFFFFF};
                        case DANGER -> gelap ? new int[]{0x3F1D1D, 0x7F3430, 0xFF9B91} : new int[]{0xFDECEA, 0xB42318, 0xB42318};
                        case GOLD -> gelap ? new int[]{0x3D3018, 0x8A6A20, 0xFFD36B} : new int[]{0xFFF0D6, 0x7A5200, 0x7A5200};
                        default -> gelap ? new int[]{0x23314A, 0x3A4C6B, 0x8CCBFF} : new int[]{0xFFFFFF, 0xD9E0F1, 0x2347D6};
                    };
                    g2.setColor(new Color(c[0]));
                    g2.fillRoundRect(x, y, w, 31, 14, 14);
                    g2.setColor(new Color(c[1]));
                    g2.drawRoundRect(x, y, w - 1, 31, 14, 14);
                    g2.setColor(new Color(c[2]));
                    g2.drawString(a.label(), x + 9, y + 20);
                    x += w + 4;
                }
                g2.dispose();
                return;
            }
            int x = 12, y = (getHeight() - 40) / 2;
            for (Act a : nilai.daftar()) {
                int w = fm.stringWidth(a.label()) + 24;
                boolean bahaya = a.jenis() == K.DANGER;
                RoundRectangle2D r = new RoundRectangle2D.Double(x + 0.5, y + 0.5, w - 1, 39, 12, 12);
                g2.setColor(a.aktif() ? CARD : ALT);
                g2.fill(r);
                g2.setStroke(a.aktif() ? new java.awt.BasicStroke(1.5f) : new java.awt.BasicStroke(1.5f, 0, 0, 10f,
                        new float[]{4f, 3f}, 0f));
                g2.setColor(!a.aktif() ? new Color(0x8591B0) : bahaya ? MERAH : new Color(0xB9C5EC));
                g2.draw(r);
                g2.setColor(!a.aktif() ? MUTED : bahaya ? MERAH : AKSEN);
                g2.drawString(a.label(), x + 12, y + (40 + fm.getAscent() - fm.getDescent()) / 2f);
                x += w + 16;
            }
            g2.dispose();
        }
    }

    /** Menjalankan aksi saat tombol mini di sel Aksi diklik: (indeks baris model, indeks tombol). */
    static void padaAksi(Tabel t, int kolom, BiConsumer<Integer, Integer> aksi) {
        t.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int r = t.rowAtPoint(e.getPoint());
                int c = t.columnAtPoint(e.getPoint());
                if (r < 0 || c != kolom || !(t.getValueAt(r, c) instanceof Aksi a)) {
                    return;
                }
                int i = t.indeksAksi(a, e, r, c);
                if (i >= 0) {
                    aksi.accept(t.convertRowIndexToModel(r), i);
                }
            }
        });
    }

    /** Membungkus tabel + headernya (tanpa scroll internal) dengan sudut atas membulat. */
    static JComponent kotakTabel(Tabel t) {
        JPanel p = new JPanel(new BorderLayout()) {
            @Override
            public void paint(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.clip(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight() + 20, 14, 14));
                super.paint(g2);
                g2.dispose();
            }
        };
        p.setOpaque(true);
        p.setBackground(CARD);
        JTableHeader h = t.getTableHeader();
        p.add(h, BorderLayout.NORTH);
        p.add(t, BorderLayout.CENTER);
        return p;
    }

    /** Memperbarui isi model lalu mengatur ulang tinggi tabel. */
    static void segarkan(Tabel t) {
        t.revalidate();
        t.repaint();
    }

    static void isiPeminjaman(DefaultTableModel m, List<Peminjaman> list) {
        m.setRowCount(0);
        LocalDate hariIni = LocalDate.now();
        for (Peminjaman p : list) {
            m.addRow(new Object[]{new Dua(p.getAnggota().getNama(), p.getBuku().getJudul()),
                    p.getTglPinjam().format(TGL), p.getTglJatuhTempo().format(TGL), statusPill(p, hariIni),
                    rp(PeminjamanService.estimasiDenda(p))});
        }
    }

    static Pill statusPill(Peminjaman p, LocalDate hariIni) {
        if (!p.isAktif()) {
            return new Pill("Dikembalikan", Warna.HIJAU);
        }
        if (p.isTerlambat(hariIni)) {
            return new Pill("Terlambat · " + p.hariTerlambat(hariIni) + " hari", Warna.MERAH);
        }
        return new Pill("Dipinjam", Warna.BIRU);
    }

    // =====================================================================
    // MODAL & TOAST
    // =====================================================================
    /**
     * Dialog modal bergaya Electron. {@code onOk} mengembalikan null bila sukses (dialog ditutup)
     * atau pesan kesalahan (ditampilkan sebagai toast, dialog tetap terbuka).
     */
    static boolean modal(Component induk, String judul, JComponent isi, String labelOk, K jenisOk,
                         Supplier<String> onOk) {
        Window pemilik = induk == null ? null : SwingUtilities.getWindowAncestor(induk);
        JDialog d = new JDialog(pemilik, java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        d.setUndecorated(true);
        boolean tembus = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice()
                .isWindowTranslucencySupported(java.awt.GraphicsDevice.WindowTranslucency.PERPIXEL_TRANSLUCENT);
        if (tembus) {
            d.setBackground(new Color(0, 0, 0, 0));
        }
        boolean[] hasil = {false};

        Card kartu = new Card();
        kartu.setBorder(BorderFactory.createEmptyBorder(26, 28, 36, 28));
        kartu.setLayout(new BorderLayout(0, 14));
        kartu.add(lbl(judul, fh(20), INK), BorderLayout.NORTH);
        kartu.add(isi, BorderLayout.CENTER);

        JPanel bawah = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        bawah.setOpaque(false);
        bawah.setBorder(BorderFactory.createEmptyBorder(14, 0, 0, 0));
        Btn batal = new Btn(labelOk == null ? "Tutup" : "Batal", K.GHOST);
        batal.addActionListener(e -> d.dispose());
        bawah.add(batal);
        if (labelOk != null) {
            Btn ok = new Btn(labelOk, jenisOk);
            ok.addActionListener(e -> {
                String err = onOk.get();
                if (err == null) {
                    hasil[0] = true;
                    d.dispose();
                } else {
                    toast(d.getRootPane(), err, true);
                }
            });
            bawah.add(ok);
            if (jenisOk == K.DANGER_SOLID) {
                d.addWindowListener(new java.awt.event.WindowAdapter() {
                    @Override
                    public void windowOpened(java.awt.event.WindowEvent e) {
                        batal.requestFocusInWindow();
                    }
                });
            } else {
                d.getRootPane().setDefaultButton(ok);
            }
        }
        kartu.add(bawah, BorderLayout.SOUTH);

        JPanel luar = new JPanel(new BorderLayout());
        luar.setOpaque(false);
        luar.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        luar.add(kartu);
        d.setContentPane(luar);
        d.getRootPane().registerKeyboardAction(e -> d.dispose(), KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        d.pack();
        d.setSize(Math.max(d.getWidth(), 480), d.getHeight());
        d.setLocationRelativeTo(pemilik);
        d.setVisible(true);
        return hasil[0];
    }

    /** Area teks pembungkus yang tingginya mengikuti lebar yang tersedia. */
    static final class Teks extends javax.swing.JTextArea {
        private int lebarTerakhir = -1;

        Teks(String isi) {
            super(isi);
            addComponentListener(new java.awt.event.ComponentAdapter() {
                @Override
                public void componentResized(java.awt.event.ComponentEvent e) {
                    if (Math.abs(getWidth() - lebarTerakhir) > 2) {
                        revalidate();
                    }
                }
            });
        }

        @Override
        public Dimension getPreferredSize() {
            int w = getWidth() > 0 ? getWidth()
                    : (getParent() != null && getParent().getWidth() > 0 ? getParent().getWidth() : 420);
            lebarTerakhir = w;
            setSize(w, Short.MAX_VALUE);
            Dimension d = super.getPreferredSize();
            return new Dimension(w, d.height);
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }
    }

    static JComponent teks(String isi) {
        javax.swing.JTextArea a = new Teks(isi);
        a.setOpaque(false);
        a.setEditable(false);
        a.setFocusable(false);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        a.setFont(f(14));
        a.setForeground(TEXT);
        return a;
    }

    private static Timer pewaktuToast;

    static void toast(Component dari, String pesan, boolean galat) {
        JRootPane root = dari instanceof JRootPane r ? r : SwingUtilities.getRootPane(dari);
        if (root == null) {
            return;
        }
        JLayeredPane lapis = root.getLayeredPane();
        for (Component c : lapis.getComponents()) {
            if ("sp-toast".equals(c.getName())) {
                lapis.remove(c);
            }
        }
        if (pewaktuToast != null) {
            pewaktuToast.stop();
        }
        JPanel t = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = aa(g);
                g2.setColor(new Color(14, 26, 61, 40));
                g2.fill(new RoundRectangle2D.Double(2, 6, getWidth() - 4, getHeight() - 6, 14, 14));
                g2.setColor(galat ? new Color(0xBA1A1A) : GELAP);
                g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight() - 6, 14, 14));
                Icons.draw(g2, galat ? "warn" : "ok", 16, (getHeight() - 24) / 2.0, 18, Color.WHITE);
                g2.dispose();
            }
        };
        t.setName("sp-toast");
        t.setOpaque(false);
        javax.swing.JTextArea a = new javax.swing.JTextArea(pesan);
        a.setOpaque(false);
        a.setEditable(false);
        a.setFocusable(false);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        a.setFont(fs(14));
        a.setForeground(Color.WHITE);
        a.setBorder(BorderFactory.createEmptyBorder(12, 44, 18, 18));
        int lebarMaks = Math.min(560, lapis.getWidth() - 40);
        a.setSize(new Dimension(lebarMaks, 1000));
        Dimension pref = a.getPreferredSize();
        int lebar = Math.min(lebarMaks, Math.max(pref.width, 180));
        a.setSize(new Dimension(lebar, 1000));
        pref = a.getPreferredSize();
        t.add(a);
        t.setSize(lebar, pref.height);
        t.setLocation((lapis.getWidth() - lebar) / 2, lapis.getHeight() - pref.height - 20);
        lapis.add(t, JLayeredPane.POPUP_LAYER);
        lapis.repaint();
        pewaktuToast = new Timer(4200, e -> {
            lapis.remove(t);
            lapis.repaint();
        });
        pewaktuToast.setRepeats(false);
        pewaktuToast.start();
    }

    static void info(Component induk, String judul, String pesan) {
        modal(induk, judul, teks(pesan), null, K.PRIMARY, null);
    }

    static boolean konfirmasi(Component induk, String judul, String pesan, String labelOk) {
        return modal(induk, judul, teks(pesan), labelOk, K.DANGER_SOLID, () -> null);
    }

    static Point2D titik(double x, double y) {
        return new Point2D.Double(x, y);
    }

    static Shape bulat(double x, double y, double w, double h, double arc) {
        return new RoundRectangle2D.Double(x, y, w, h, arc, arc);
    }

    static Border pad(int a, int b, int c, int d) {
        return BorderFactory.createEmptyBorder(a, b, c, d);
    }

    static LocalDateTime sekarang() {
        return LocalDateTime.now();
    }

    /** Panel yang tingginya tidak pernah melebihi ukuran pilihannya (tidak ikut melar di BoxLayout). */
    static class Baris extends JPanel {
        Baris(java.awt.LayoutManager lm) {
            super(lm);
            setOpaque(false);
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }
    }

    /** Lencana kecil membulat (mis. "8 buku") seperti kelas .badge pada versi Electron. */
    static JComponent lencana(String teks, Warna warna) {
        return new JComponent() {
            @Override
            public Dimension getPreferredSize() {
                FontMetrics fm = getFontMetrics(fb(12));
                return new Dimension(fm.stringWidth(teks) + 24, 26);
            }

            @Override
            public Dimension getMaximumSize() {
                return getPreferredSize();
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = aa(g);
                g2.setColor(latarPill(warna));
                g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), getHeight(), getHeight()));
                g2.setFont(fb(12));
                g2.setColor(tintaPill(warna));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(teks, 12, (getHeight() + fm.getAscent() - fm.getDescent()) / 2f);
                g2.dispose();
            }
        };
    }

    /** Baris judul kartu: teks tebal di kiri, komponen opsional di kanan. */
    static JPanel judulKartu(String teks, JComponent kanan) {
        JPanel p = new Baris(new BorderLayout());
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(0, 0, 14, 0));
        p.add(lbl(teks, fh(18), INK), BorderLayout.WEST);
        if (kanan != null) {
            JPanel k = new JPanel(new java.awt.GridBagLayout());
            k.setOpaque(false);
            k.add(kanan);
            p.add(k, BorderLayout.EAST);
        }
        return p;
    }

    /** Kartu filter pencarian (Cari berdasarkan + Kata kunci + tombol) yang dipakai Katalog & Manajemen Buku. */
    static Card kartuFilter(Combo<String> jenis, Field kata, Btn cari, Btn semua) {
        Card filter = new Card();
        filter.setLayout(new BorderLayout(14, 0));
        JPanel kiri = new JPanel(new BorderLayout());
        kiri.setOpaque(false);
        kiri.add(labelForm("Cari berdasarkan"), BorderLayout.NORTH);
        kiri.add(jenis, BorderLayout.CENTER);
        JPanel tengah = new JPanel(new BorderLayout());
        tengah.setOpaque(false);
        tengah.add(labelForm("Kata kunci"), BorderLayout.NORTH);
        tengah.add(kata, BorderLayout.CENTER);
        JPanel kanan = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        kanan.setOpaque(false);
        kanan.add(cari);
        kanan.add(semua);
        JPanel bawahKanan = new JPanel(new BorderLayout());
        bawahKanan.setOpaque(false);
        bawahKanan.add(jarak(30), BorderLayout.NORTH);
        bawahKanan.add(kanan, BorderLayout.CENTER);
        JPanel kiriGabung = new JPanel(new BorderLayout(14, 0));
        kiriGabung.setOpaque(false);
        kiriGabung.add(kiri, BorderLayout.WEST);
        kiriGabung.add(tengah, BorderLayout.CENTER);
        filter.add(kiriGabung, BorderLayout.CENTER);
        filter.add(bawahKanan, BorderLayout.EAST);
        return filter;
    }

    static Card kartuCatatan(String judul, String... baris) {
        Card c = new Card(latar(0xFFF3D1), latar(0xF2D58A));
        c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        c.add(kiri(lbl(judul, fb(14), tinta(0x6B5200))));
        for (String b : baris) {
            c.add(jarak(6));
            JComponent t = teks(b);
            t.setForeground(tinta(0x6B5200));
            c.add(kiri(t));
        }
        return c;
    }

    static JLabel teksLabel() {
        JLabel l = new JLabel(" ");
        l.setFont(f(14));
        l.setForeground(TEXT);
        return l;
    }

    static JComponent jarakKomponen(int tinggi) {
        JComponent c = new JComponent() {
        };
        c.setPreferredSize(new Dimension(1, tinggi));
        return c;
    }

    static final KeyStroke ENTER = KeyStroke.getKeyStroke("ENTER");

    static AbstractAction aksi(java.util.function.Consumer<ActionEvent> f) {
        return new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                f.accept(e);
            }
        };
    }
}
