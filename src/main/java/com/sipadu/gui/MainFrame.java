package com.sipadu.gui;

import javax.swing.ImageIcon;
import javax.swing.JFrame;
import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.net.URL;

class MainFrame extends JFrame {

    MainFrame(AppContext ctx, Peran peran, String nama) {
        super("SIPADU - Sistem Perpustakaan Terpadu");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        URL u = Ui.class.getResource("icon.png");
        if (u != null) {
            setIconImage(new ImageIcon(u).getImage());
        }
        setContentPane(new Shell(ctx, peran, nama, () -> {
            LoginFrame f = new LoginFrame(ctx);
            f.setLocationRelativeTo(null);
            f.setVisible(true);
            dispose();
        }));
        Rectangle layar = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.min(1440, layar.width), Math.min(900, layar.height));
        setMinimumSize(new Dimension(1000, 620));
        setLocationRelativeTo(null);
    }
}
