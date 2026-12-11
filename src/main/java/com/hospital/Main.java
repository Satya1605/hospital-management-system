package com.hospital;

import com.hospital.db.Db;
import com.hospital.ui.LoginFrame;
import com.hospital.ui.ThemeManager;

import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        ThemeManager.init();
        SwingUtilities.invokeLater(() -> {
            try {
                Db.init();                       // creates DB + tables + first admin on first run
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(null,
                        "Could not connect to MySQL.\n\n" + ex.getMessage()
                        + "\n\nChecklist:\n 1. Is MySQL running?\n 2. Are db.user / db.password correct in config.properties?",
                        "Database error", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
            new LoginFrame().setVisible(true);
        });
    }
}
