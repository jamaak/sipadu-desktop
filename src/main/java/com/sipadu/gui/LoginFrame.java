package com.sipadu.gui;

import javax.swing.ImageIcon;
import javax.swing.JFrame;
import java.awt.Dimension;
import java.net.URL;

class LoginFrame extends JFrame {

    LoginFrame(AppContext ctx) {
        super("SIPADU");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        URL u = Ui.class.getResource("icon.png");
        if (u != null) {
            setIconImage(new ImageIcon(u).getImage());
        }
        setContentPane(new LoginPanel(ctx, (peran, nama) -> {
            MainFrame f = new MainFrame(ctx, peran, nama);
            f.setLocationRelativeTo(null);
            f.setVisible(true);
            dispose();
        }));
        setMinimumSize(new Dimension(760, 640));
        setSize(1100, 720);
        setLocationRelativeTo(null);
    }
}
