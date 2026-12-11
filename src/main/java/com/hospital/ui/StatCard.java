package com.hospital.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Gradient KPI tile for the dashboard. */
public class StatCard extends JPanel {
    private final JLabel value = new JLabel("0");
    private final Color c1, c2;

    public StatCard(String icon, String title, Color c1, Color c2) {
        super(new BorderLayout());
        this.c1 = c1;
        this.c2 = c2;
        setOpaque(false);
        setBorder(new EmptyBorder(18, 22, 18, 22));

        JLabel t = new JLabel(title);
        t.setForeground(new Color(255, 255, 255, 220));
        value.setForeground(Color.WHITE);
        value.setFont(value.getFont().deriveFont(Font.BOLD, 30f));
        JPanel text = new JPanel(new GridLayout(2, 1));
        text.setOpaque(false);
        text.add(t);
        text.add(value);

        JLabel ic = new JLabel(icon);
        ic.setForeground(new Color(255, 255, 255, 200));
        ic.setFont(ic.getFont().deriveFont(34f));

        add(text, BorderLayout.CENTER);
        add(ic, BorderLayout.EAST);
    }

    public void setValue(String v) { value.setText(v); }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setPaint(new GradientPaint(0, 0, c1, getWidth(), getHeight(), c2));
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
        g2.dispose();
        super.paintComponent(g);
    }
}
