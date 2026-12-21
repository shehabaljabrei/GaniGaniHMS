package com.ganigani.hms.gui;

import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.plaf.FontUIResource;

public class AppStyle {
    public static final Color BACKGROUND = new Color(0xF4F1EC);
    public static final Color PANEL = Color.WHITE;
    public static final Color PRIMARY = new Color(0x2F5D62);
    public static final Color SECONDARY = new Color(0x8C6A4A);
    public static final Color TEXT = new Color(0x222222);
    public static final Color MUTED = new Color(0x6B6B6B);
    public static final Color LIGHT = new Color(0xE7E2DB);
    public static final Color LINE = new Color(0xD4CEC5);
    public static final Color ERROR = new Color(0xA65353);
    public static final Color SELECTION = new Color(0xD8E4E1);
    private static String fontName = "SansSerif";

    public static void apply() {
        for (String name : GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()) {
            if (name.equals("Segoe UI")) {
                fontName = name;
            }
        }
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ex) {
            // It should keep the default look if this one is unavailable.
        }
        String[] keys = {
            "Label.font", "Button.font", "TextField.font", "PasswordField.font",
            "TextArea.font", "ComboBox.font", "Table.font", "TableHeader.font",
            "TabbedPane.font", "Spinner.font", "FormattedTextField.font", "CheckBox.font"
        };
        for (String key : keys) {
            UIManager.put(key, new FontUIResource(fontName, Font.PLAIN, 13));
        }
        UIManager.put("Panel.background", BACKGROUND);
        UIManager.put("Label.foreground", TEXT);
        UIManager.put("TabbedPane.selected", PANEL);
        UIManager.put("TabbedPane.contentAreaColor", PANEL);
        UIManager.put("TabbedPane.borderHightlightColor", LINE);
        UIManager.put("TabbedPane.darkShadow", LINE);
        UIManager.put("TextField.selectionBackground", SELECTION);
        UIManager.put("ComboBox.selectionBackground", SELECTION);
        UIManager.put("ComboBox.selectionForeground", TEXT);
    }

    public static void panels(JPanel[] panels) {
        for (JPanel panel : panels) {
            panel.setBackground(PANEL);
        }
    }

    public static void heading(JLabel label) {
        label.setFont(new Font(fontName, Font.BOLD, 19));
        label.setForeground(PRIMARY);
    }

    public static void section(JComponent component, String title) {
        Border line = BorderFactory.createLineBorder(LINE);
        Border heading = BorderFactory.createTitledBorder(line, title,
                javax.swing.border.TitledBorder.LEADING, javax.swing.border.TitledBorder.TOP,
                new Font(fontName, Font.BOLD, 13), PRIMARY);
        component.setBorder(BorderFactory.createCompoundBorder(heading,
                BorderFactory.createEmptyBorder(5, 8, 8, 8)));
    }

    public static void buttons(JButton[] buttons, Color colour, Color text) {
        for (JButton button : buttons) {
            button.setBackground(colour);
            button.setForeground(text);
            button.setFont(new Font(fontName, Font.BOLD, 12));
            button.setFocusPainted(false);
            button.setContentAreaFilled(false);
            button.setOpaque(true);
            button.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(colour.equals(LIGHT) ? LINE : colour),
                    BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        }
    }

    public static void table(JTable table) {
        table.setFont(new Font(fontName, Font.PLAIN, 12));
        table.setRowHeight(28);
        table.setBackground(PANEL);
        table.setForeground(TEXT);
        table.setGridColor(LINE);
        table.setSelectionBackground(SELECTION);
        table.setSelectionForeground(TEXT);
        table.getTableHeader().setFont(new Font(fontName, Font.BOLD, 12));
        table.getTableHeader().setBackground(LIGHT);
        table.getTableHeader().setForeground(TEXT);
        table.getTableHeader().setPreferredSize(new java.awt.Dimension(0, 29));
    }

    public static void tabs(JTabbedPane tabs) {
        tabs.setFont(new Font(fontName, Font.PLAIN, 13));
        tabs.setBackground(LIGHT);
        tabs.setForeground(TEXT);
    }
}
