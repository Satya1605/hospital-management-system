package com.hospital.ui;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.*;
import java.awt.*;
import java.util.Collections;

/** Applies the FlatLaf look & feel and handles light/dark switching. */
public final class ThemeManager {
    private ThemeManager() {}

    private static boolean dark = false;

    public static void init() {
        FlatLaf.setGlobalExtraDefaults(Collections.singletonMap("@accentColor", "#0E9F8E"));
        UIManager.put("Button.arc", 12);
        UIManager.put("Component.arc", 10);
        UIManager.put("TextComponent.arc", 10);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.thumbInsets", new Insets(2, 2, 2, 2));
        apply();
    }

    private static void apply() {
        if (dark) FlatDarkLaf.setup(); else FlatLightLaf.setup();
        Font base = UIManager.getFont("defaultFont");
        if (base != null) UIManager.put("defaultFont", base.deriveFont(14f));
        UIManager.put("Table.alternateRowColor", dark ? new Color(0x2B2D30) : new Color(0xF5F8FA));
    }

    public static void toggle() {
        dark = !dark;
        apply();
        FlatLaf.updateUI();
    }

    public static boolean isDark() { return dark; }
}
