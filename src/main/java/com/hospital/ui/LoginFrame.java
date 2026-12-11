package com.hospital.ui;

import com.hospital.db.Db;
import com.hospital.util.Audit;
import com.hospital.util.Security;
import com.hospital.util.Session;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;

public class LoginFrame extends JFrame {
    private static final int MAX_ATTEMPTS = 5;
    private static final int LOCK_MINUTES = 5;

    private final JTextField userField = new JTextField();
    private final JPasswordField passField = new JPasswordField();
    private final JLabel error = new JLabel(" ");

    public LoginFrame() {
        setTitle("MediCare HMS - Sign in");
        setIconImage(UI.appIcon());
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(900, 560);
        setResizable(false);
        setLocationRelativeTo(null);
        setLayout(new GridLayout(1, 2));
        add(brandPanel());
        add(formPanel());
    }

    private JPanel brandPanel() {
        JPanel p = new JPanel(new GridBagLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, new Color(0x0B6E63), getWidth(), getHeight(), new Color(0x16C2AA)));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(new Color(255, 255, 255, 28));
                g2.fillOval(-120, getHeight() - 220, 380, 380);
                g2.fillOval(getWidth() - 160, -120, 300, 300);
                int cx = getWidth() / 2, cy = 175;
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(cx - 17, cy - 52, 34, 104, 12, 12);
                g2.fillRoundRect(cx - 52, cy - 17, 104, 34, 12, 12);
                g2.dispose();
            }
        };
        JPanel text = new JPanel(new GridLayout(3, 1, 0, 6));
        text.setOpaque(false);
        JLabel t = UI.heading("MediCare HMS", 32f);
        t.setForeground(Color.WHITE);
        t.setHorizontalAlignment(SwingConstants.CENTER);
        JLabel s = new JLabel("Hospital Management System", SwingConstants.CENTER);
        s.setForeground(new Color(255, 255, 255, 220));
        JLabel s2 = new JLabel("Patients  |  Doctors  |  Appointments  |  Billing", SwingConstants.CENTER);
        s2.setForeground(new Color(255, 255, 255, 170));
        text.add(t); text.add(s); text.add(s2);
        text.setBorder(new EmptyBorder(190, 0, 0, 0));
        p.add(text);
        return p;
    }

    private JPanel formPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(new EmptyBorder(30, 60, 30, 60));
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0; g.fill = GridBagConstraints.HORIZONTAL; g.weightx = 1; g.insets = new Insets(5, 0, 5, 0);

        g.gridy = 0; p.add(UI.heading("Welcome back", 28f), g);
        g.gridy = 1; p.add(new UI.MutedLabel("Sign in to continue"), g);
        g.gridy = 2; g.insets = new Insets(22, 0, 2, 0); p.add(new JLabel("Username"), g);
        g.gridy = 3; g.insets = new Insets(2, 0, 5, 0);
        userField.putClientProperty("JTextField.placeholderText", "Enter your username");
        userField.setPreferredSize(new Dimension(300, 40));
        p.add(userField, g);
        g.gridy = 4; g.insets = new Insets(8, 0, 2, 0); p.add(new JLabel("Password"), g);
        g.gridy = 5; g.insets = new Insets(2, 0, 5, 0);
        passField.putClientProperty("JTextField.placeholderText", "Enter your password");
        passField.putClientProperty("JTextField.showRevealButton", true);
        passField.setPreferredSize(new Dimension(300, 40));
        p.add(passField, g);

        error.setForeground(UI.DANGER);
        g.gridy = 6; g.insets = new Insets(4, 0, 4, 0); p.add(error, g);

        JButton login = UI.primary("Sign In");
        login.setPreferredSize(new Dimension(300, 44));
        login.addActionListener(e -> authenticate());
        g.gridy = 7; g.insets = new Insets(6, 0, 6, 0); p.add(login, g);
        getRootPane().setDefaultButton(login);

        if (firstRunHint()) {
            JLabel hint = new UI.MutedLabel("<html>First run: sign in with <b>admin</b> / <b>admin123</b>. "
                    + "You will be asked to choose a new password.</html>");
            g.gridy = 8; g.insets = new Insets(16, 0, 0, 0); p.add(hint, g);
        }
        return p;
    }

    private boolean firstRunHint() {
        try { return Db.count("SELECT COUNT(*) FROM users WHERE username='admin' AND must_change=1") > 0; }
        catch (SQLException e) { return false; }
    }

    private void fail(String msg) { error.setText(msg); }

    private void authenticate() {
        String u = userField.getText().trim();
        char[] pw = passField.getPassword();
        try {
            if (u.isEmpty() || pw.length == 0) { fail("Please enter username and password."); return; }
            List<Object[]> rs = Db.query("SELECT id, username, password_hash, full_name, role, failed_attempts, "
                    + "IF(locked_until IS NOT NULL AND locked_until > NOW(), 1, 0), must_change FROM users WHERE username=?", u);
            if (rs.isEmpty()) {
                Security.dummyVerify(pw);                        // keep timing identical for unknown users
                Audit.logAs(u, "LOGIN_FAILED", "Unknown username");
                fail("Invalid username or password.");
                return;
            }
            Object[] r = rs.get(0);
            int id = ((Number) r[0]).intValue();
            if (((Number) r[6]).intValue() == 1) {
                Audit.logAs(u, "LOGIN_BLOCKED", "Account is locked");
                fail("Account locked after too many attempts. Try again in a few minutes.");
                return;
            }
            if (Security.verify(pw, (String) r[2])) {
                Db.update("UPDATE users SET failed_attempts=0, locked_until=NULL WHERE id=?", id);
                Session.start(id, (String) r[1], (String) r[3], (String) r[4], ((Number) r[7]).intValue() == 1);
                Audit.log("LOGIN", "Signed in");
                dispose();
                new MainFrame().setVisible(true);
            } else {
                int fails = ((Number) r[5]).intValue() + 1;
                if (fails >= MAX_ATTEMPTS) {
                    Db.update("UPDATE users SET failed_attempts=0, locked_until=DATE_ADD(NOW(), INTERVAL " + LOCK_MINUTES + " MINUTE) WHERE id=?", id);
                    Audit.logAs(u, "ACCOUNT_LOCKED", MAX_ATTEMPTS + " failed attempts");
                    fail("Too many failed attempts. Account locked for " + LOCK_MINUTES + " minutes.");
                } else {
                    Db.update("UPDATE users SET failed_attempts=? WHERE id=?", fails, id);
                    Audit.logAs(u, "LOGIN_FAILED", "Wrong password (" + fails + ")");
                    fail("Invalid username or password.");
                }
            }
        } catch (SQLException ex) {
            fail("<html>Database error: " + ex.getMessage().replace("<", "&lt;") + "</html>");
        } finally {
            Arrays.fill(pw, '\0');
            passField.setText("");
        }
    }
}
