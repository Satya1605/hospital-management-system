package com.hospital.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

/** Reusable styled components and dialogs. */
public final class UI {
    private UI() {}

    public static final Color ACCENT = new Color(0x0E9F8E);
    public static final Color DANGER = new Color(0xE5484D);
    public static final Color SUCCESS = new Color(0x2E9E5B);
    public static final Color INFO = new Color(0x3B82F6);
    public static final Color WARN = new Color(0xE08A00);


    public static class RoundButton extends JButton {
        private final Color base;

        public RoundButton(String text, Color base, Color fg) {
            super(text);
            this.base = base;
            if (fg != null) setForeground(fg);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setFont(getFont().deriveFont(Font.BOLD));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setMargin(new Insets(8, 16, 8, 16));
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color c = base;
            if (!isEnabled()) c = new Color(base.getRed(), base.getGreen(), base.getBlue(), Math.min(base.getAlpha(), 70));
            else if (getModel().isPressed()) c = darker(base);
            else if (getModel().isRollover()) c = lighter(base);
            g2.setColor(c);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
            g2.dispose();
            super.paintComponent(g);
        }

        @Override public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            return new Dimension(Math.max(d.width, 88), Math.max(d.height, 36));
        }
    }

    private static Color lighter(Color c) {
        return new Color(Math.min(255, c.getRed() + 22), Math.min(255, c.getGreen() + 22),
                Math.min(255, c.getBlue() + 22), Math.min(255, c.getAlpha() + 30));
    }

    private static Color darker(Color c) {
        return new Color(Math.max(0, c.getRed() - 25), Math.max(0, c.getGreen() - 25),
                Math.max(0, c.getBlue() - 25), c.getAlpha());
    }

    public static JButton primary(String t)   { return new RoundButton(t, ACCENT, Color.WHITE); }
    public static JButton danger(String t)    { return new RoundButton(t, DANGER, Color.WHITE); }
    public static JButton success(String t)   { return new RoundButton(t, SUCCESS, Color.WHITE); }
    public static JButton info(String t)      { return new RoundButton(t, INFO, Color.WHITE); }
    public static JButton secondary(String t) { return new RoundButton(t, new Color(128, 128, 128, 45), null); }


    /** Grey helper text that follows the active theme. */
    public static class MutedLabel extends JLabel {
        public MutedLabel(String t) { super(t); }
        @Override public void updateUI() {
            super.updateUI();
            Color c = UIManager.getColor("Label.disabledForeground");
            if (c != null) setForeground(c);
        }
    }

    public static JLabel heading(String text, float size) {
        JLabel l = new JLabel(text);
        l.setFont(l.getFont().deriveFont(Font.BOLD, size));
        return l;
    }

    /** Rounded "card" container that adapts to light/dark themes. */
    public static class Card extends JPanel {
        public Card(LayoutManager lm) {
            super(lm);
            setOpaque(false);
            setBorder(new EmptyBorder(16, 16, 16, 16));
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color bg = UIManager.getColor("TextField.background");
            Color border = UIManager.getColor("Component.borderColor");
            g2.setColor(bg == null ? Color.WHITE : bg);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
            if (border != null) { g2.setColor(border); g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16); }
            g2.dispose();
            super.paintComponent(g);
        }
    }


    public static void styleTable(JTable t) {
        t.setRowHeight(36);
        t.setShowHorizontalLines(true);
        t.setShowVerticalLines(false);
        t.setIntercellSpacing(new Dimension(0, 1));
        t.setFillsViewportHeight(true);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.getTableHeader().setReorderingAllowed(false);
        t.getTableHeader().setPreferredSize(new Dimension(0, 38));
        t.getTableHeader().setFont(t.getTableHeader().getFont().deriveFont(Font.BOLD));
        t.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tb, Object v, boolean sel, boolean foc, int r, int c) {
                super.getTableCellRendererComponent(tb, v, sel, foc, r, c);
                setBorder(new EmptyBorder(0, 10, 0, 10));
                return this;
            }
        });
    }

    /** Colours Scheduled / Completed / Cancelled / Paid / Unpaid. */
    public static class StatusRenderer extends DefaultTableCellRenderer {
        @Override public Component getTableCellRendererComponent(JTable tb, Object v, boolean sel, boolean foc, int r, int c) {
            super.getTableCellRendererComponent(tb, v, sel, foc, r, c);
            setBorder(new EmptyBorder(0, 10, 0, 10));
            setFont(getFont().deriveFont(Font.BOLD));
            if (!sel) {
                Color col;
                switch (String.valueOf(v)) {
                    case "Completed", "Paid" -> col = SUCCESS;
                    case "Cancelled", "Yes" -> col = DANGER;
                    case "Scheduled" -> col = INFO;
                    case "Unpaid" -> col = WARN;
                    default -> col = tb.getForeground();
                }
                setForeground(col);
            }
            return this;
        }
    }


    private static final ZoneId ZONE = ZoneId.systemDefault();

    public static JSpinner dateSpinner(LocalDate d) {
        JSpinner s = new JSpinner(new SpinnerDateModel(Date.from(d.atStartOfDay(ZONE).toInstant()), null, null, Calendar.DAY_OF_MONTH));
        s.setEditor(new JSpinner.DateEditor(s, "yyyy-MM-dd"));
        return s;
    }

    public static LocalDate getDate(JSpinner s) {
        return ((Date) s.getValue()).toInstant().atZone(ZONE).toLocalDate();
    }

    /** 15-minute slots between 08:00 and 20:00. */
    public static JComboBox<String> timeSlots(LocalTime selected) {
        List<String> slots = new ArrayList<>();
        for (LocalTime t = LocalTime.of(8, 0); !t.isAfter(LocalTime.of(19, 45)); t = t.plusMinutes(15)) slots.add(t.toString());
        JComboBox<String> box = new JComboBox<>(slots.toArray(new String[0]));
        String sel = selected.withSecond(0).withNano(0).toString();
        if (!slots.contains(sel)) box.addItem(sel);
        box.setSelectedItem(sel);
        return box;
    }


    public static void info(Component parent, String msg) {
        JOptionPane.showMessageDialog(parent, msg, "MediCare HMS", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void error(Component parent, String msg) {
        JOptionPane.showMessageDialog(parent, msg, "MediCare HMS", JOptionPane.ERROR_MESSAGE);
    }

    public static boolean confirm(Component parent, String msg) {
        return JOptionPane.showConfirmDialog(parent, msg, "Please confirm", JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }


    public static Image appIcon() {
        BufferedImage img = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(ACCENT);
        g.fillRoundRect(0, 0, 64, 64, 18, 18);
        g.setColor(Color.WHITE);
        g.fillRoundRect(25, 12, 14, 40, 4, 4);
        g.fillRoundRect(12, 25, 40, 14, 4, 4);
        g.dispose();
        return img;
    }
}
