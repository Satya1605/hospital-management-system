package com.hospital.ui;

import javax.swing.*;
import java.awt.*;
import java.util.Arrays;

/** Tiny custom bar chart (no external chart library needed). */
public class BarChart extends JPanel {
    private String[] labels = {};
    private int[] values = {};

    public BarChart() { setOpaque(false); }

    public void setData(String[] labels, int[] values) {
        this.labels = labels;
        this.values = values;
        repaint();
    }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int n = values.length, w = getWidth(), h = getHeight();
        if (n == 0) { g.dispose(); return; }
        int top = 24, bottom = 28;
        int max = Math.max(1, Arrays.stream(values).max().orElse(1));
        int slot = w / n, bw = Math.min(42, slot - 14);
        Color fg = UIManager.getColor("Label.foreground");
        if (fg == null) fg = Color.DARK_GRAY;
        g.setFont(getFont().deriveFont(12f));
        FontMetrics fm = g.getFontMetrics();
        for (int i = 0; i < n; i++) {
            int bh = (int) ((h - top - bottom) * (values[i] / (double) max));
            int x = i * slot + (slot - bw) / 2;
            int y = h - bottom - Math.max(bh, 4);
            g.setColor(values[i] == 0 ? new Color(128, 128, 128, 60) : UI.ACCENT);
            g.fillRoundRect(x, y, bw, Math.max(bh, 4), 10, 10);
            g.setColor(fg);
            String v = String.valueOf(values[i]);
            g.drawString(v, x + (bw - fm.stringWidth(v)) / 2, y - 6);
            g.drawString(labels[i], x + (bw - fm.stringWidth(labels[i])) / 2, h - 8);
        }
        g.dispose();
    }
}
