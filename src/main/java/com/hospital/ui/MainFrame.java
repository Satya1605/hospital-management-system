package com.hospital.ui;

import com.hospital.modules.*;
import com.hospital.util.Audit;
import com.hospital.util.Session;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainFrame extends JFrame {
    private static final int IDLE_MINUTES = 15;
    private static final Color SIDEBAR = new Color(0x0B3B36);

    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final JLabel pageTitle = UI.heading("", 22f);
    private final JButton themeBtn = UI.secondary("\uD83C\uDF19");
    private final Map<String, Refreshable> pages = new HashMap<>();
    private final Map<String, NavButton> navs = new HashMap<>();
    private final JPanel sidebarNav = new JPanel(new GridLayout(0, 1, 0, 6));
    private javax.swing.Timer idleTimer;
    private AWTEventListener idleListener;

    public MainFrame() {
        setTitle("MediCare HMS");
        setIconImage(UI.appIcon());
        setSize(1320, 800);
        setMinimumSize(new Dimension(1100, 680));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) {
                if (UI.confirm(MainFrame.this, "Exit MediCare HMS?")) { Audit.log("LOGOUT", "Application closed"); System.exit(0); }
            }
        });
        setLayout(new BorderLayout());
        add(buildSidebar(), BorderLayout.WEST);

        JPanel right = new JPanel(new BorderLayout());
        right.add(buildHeader(), BorderLayout.NORTH);
        right.add(content, BorderLayout.CENTER);
        add(right, BorderLayout.CENTER);

        addPage("dashboard", "\uD83C\uDFE0  Dashboard", "Dashboard", new DashboardPanel());
        addPage("patients", "\uD83D\uDC64  Patients", "Patients", new PatientsPanel());
        addPage("doctors", "\uD83E\uDE7A  Doctors", "Doctors", new DoctorsPanel());
        addPage("appointments", "\uD83D\uDCC5  Appointments", "Appointments", new AppointmentsPanel());
        addPage("billing", "\uD83D\uDCB3  Billing", "Billing", new BillingPanel());
        if (Session.isAdmin()) {
            addPage("users", "\uD83D\uDD11  Users", "User Accounts", new UsersPanel());
            addPage("audit", "\uD83D\uDCDC  Audit Log", "Audit Log", new AuditPanel());
        }
        show("dashboard");
        startIdleWatch();

        if (Session.mustChange) {
            SwingUtilities.invokeLater(() -> {
                UI.info(this, "For security, please choose a new password before continuing.");
                if (!ChangePasswordDialog.show(this, true)) logout(false);
            });
        }
    }


    private JPanel buildSidebar() {
        JPanel s = new JPanel(new BorderLayout());
        s.setBackground(SIDEBAR);
        s.setPreferredSize(new Dimension(240, 0));
        s.setBorder(new EmptyBorder(24, 16, 20, 16));

        JLabel logo = new JLabel("\u271A  MediCare HMS");
        logo.setForeground(Color.WHITE);
        logo.setFont(logo.getFont().deriveFont(Font.BOLD, 20f));
        logo.setBorder(new EmptyBorder(0, 8, 24, 0));
        s.add(logo, BorderLayout.NORTH);

        sidebarNav.setOpaque(false);
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.add(sidebarNav, BorderLayout.NORTH);
        s.add(wrap, BorderLayout.CENTER);

        JLabel who = new JLabel("<html><b>" + esc(Session.fullName) + "</b><br><span style='font-size:11px'>"
                + Session.role + "</span></html>");
        who.setForeground(new Color(255, 255, 255, 200));
        who.setBorder(new EmptyBorder(0, 8, 0, 0));
        s.add(who, BorderLayout.SOUTH);
        return s;
    }

    private static String esc(String s) { return s == null ? "" : s.replace("<", "&lt;"); }

    private JPanel buildHeader() {
        JPanel h = new JPanel(new BorderLayout());
        h.setBorder(new EmptyBorder(18, 24, 10, 24));
        h.add(pageTitle, BorderLayout.WEST);

        themeBtn.addActionListener(e -> {
            ThemeManager.toggle();
            themeBtn.setText(ThemeManager.isDark() ? "\u2600" : "\uD83C\uDF19");
        });
        JButton account = UI.secondary("\uD83D\uDC64  " + Session.fullName + "  \u25BE");
        JPopupMenu menu = new JPopupMenu();
        JMenuItem pw = new JMenuItem("Change password");
        pw.addActionListener(e -> ChangePasswordDialog.show(this, false));
        JMenuItem out = new JMenuItem("Sign out");
        out.addActionListener(e -> logout(true));
        menu.add(pw);
        menu.addSeparator();
        menu.add(out);
        account.addActionListener(e -> menu.show(account, 0, account.getHeight() + 4));

        JPanel r = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        r.setOpaque(false);
        r.add(themeBtn);
        r.add(account);
        h.add(r, BorderLayout.EAST);
        return h;
    }

    private <T extends JPanel & Refreshable> void addPage(String key, String nav, String title, T panel) {
        content.add(panel, key);
        pages.put(key, panel);
        NavButton b = new NavButton(nav);
        b.addActionListener(e -> show(key));
        navs.put(key, b);
        sidebarNav.add(b);
        b.putClientProperty("title", title);
    }

    private void show(String key) {
        cards.show(content, key);
        for (Map.Entry<String, NavButton> e : navs.entrySet()) e.getValue().setSelectedNav(e.getKey().equals(key));
        pageTitle.setText((String) navs.get(key).getClientProperty("title"));
        pages.get(key).refresh();
    }


    private void startIdleWatch() {
        idleTimer = new javax.swing.Timer(IDLE_MINUTES * 60 * 1000, e -> {
            logout(false);
            JOptionPane.showMessageDialog(null, "You were signed out after " + IDLE_MINUTES + " minutes of inactivity.");
        });
        idleTimer.setRepeats(false);
        idleTimer.start();
        idleListener = ev -> idleTimer.restart();
        Toolkit.getDefaultToolkit().addAWTEventListener(idleListener,
                AWTEvent.MOUSE_EVENT_MASK | AWTEvent.KEY_EVENT_MASK | AWTEvent.MOUSE_MOTION_EVENT_MASK);
    }

    private void logout(boolean ask) {
        if (ask && !UI.confirm(this, "Sign out now?")) return;
        Audit.log("LOGOUT", "Signed out");
        idleTimer.stop();
        Toolkit.getDefaultToolkit().removeAWTEventListener(idleListener);
        Session.clear();
        dispose();
        new LoginFrame().setVisible(true);
    }


    private static class NavButton extends JButton {
        private boolean selectedNav, hover;

        NavButton(String text) {
            super(text);
            setHorizontalAlignment(SwingConstants.LEFT);
            setForeground(Color.WHITE);
            setFont(getFont().deriveFont(Font.PLAIN, 15f));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setMargin(new Insets(10, 16, 10, 16));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }

        void setSelectedNav(boolean s) { selectedNav = s; repaint(); }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (selectedNav) { g2.setColor(new Color(255, 255, 255, 45)); g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.setColor(UI.ACCENT); g2.fillRoundRect(0, 8, 4, getHeight() - 16, 4, 4); }
            else if (hover) { g2.setColor(new Color(255, 255, 255, 22)); g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12); }
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
