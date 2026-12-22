package com.sipadu.gui;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class DesktopMain {
    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        SwingUtilities.invokeLater(() -> {
            try {
                // Look & feel lintas-platform agar komponen kustom tampil sama di semua OS
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception ignored) {
                // pakai tampilan bawaan Java
            }
            new LoginFrame(new AppContext()).setVisible(true);
        });
    }
}
