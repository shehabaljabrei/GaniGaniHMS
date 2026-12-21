package com.ganigani.hms.gui;

import java.text.SimpleDateFormat;
import java.text.ParseException;
import java.util.Date;
import java.util.Calendar;
import java.time.LocalDate;
import javax.swing.JFormattedTextField;
import javax.swing.JSpinner;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import com.ganigani.hms.util.TextStore;

public class ScreenSupport {
    private ScreenSupport() {
    }

    public static Path dataDirectory() {
        return Paths.get(System.getProperty("hms.dataDir", "data"));
    }

    public static TextStore store() throws IOException {
        return new TextStore(dataDirectory());
    }

    public static void tables(JTable[] tables) {
        for (JTable table : tables) {
            table.setRowHeight(27);
            table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            table.getTableHeader().setReorderingAllowed(false);
            table.setFillsViewportHeight(true);
            AppStyle.table(table);
            for (int i = 0; i < table.getColumnCount(); i++) {
                String title = table.getColumnName(i).toLowerCase();
                int width = 100;
                if (title.contains("name") || title.contains("doctor") || title.contains("medicine")) {
                    width = 150;
                }
                if (title.contains("date") || title.contains("saved") || title.contains("email")) {
                    width = 170;
                }
                if (title.contains("notes")
                        || title.contains("comment")
                        || title.contains("details")
                        || title.contains("message")) {
                    width = 300;
                }
                table.getColumnModel().getColumn(i).setPreferredWidth(width);
            }
            ((JScrollPane) table.getParent().getParent()).setColumnHeaderView(table.getTableHeader());
        }
    }

    public static DefaultTableModel model(JTable table) {
        return (DefaultTableModel) table.getModel();
    }

    public static String selectedId(JTable table) {
        int row = table.getSelectedRow();
        if (row < 0) {
            throw new IllegalArgumentException("Select a row first.");
        }
        return table.getValueAt(row, 0).toString();
    }

    public static String comboId(JComboBox<String> box) {
        Object item = box.getSelectedItem();
        if (item == null) {
            throw new IllegalArgumentException("Select an item first.");
        }
        String value = item.toString();
        int separator = value.indexOf(" - ");
        return separator < 0 ? value : value.substring(0, separator);
    }

    public static void configureDate(JSpinner spinner, LocalDate date) {
        JSpinner.DateEditor editor = new JSpinner.DateEditor(spinner, "dd/MM/yyyy");
        editor.getFormat().setLenient(false);
        editor.getTextField().setFocusLostBehavior(JFormattedTextField.PERSIST);
        spinner.setEditor(editor);
        setDate(spinner, date);
    }

    public static void setDate(JSpinner spinner, LocalDate date) {
        Calendar calendar = Calendar.getInstance();
        calendar.set(date.getYear(), date.getMonthValue() - 1, date.getDayOfMonth(), 0, 0, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        spinner.setValue(calendar.getTime());
        ((JSpinner.DateEditor) spinner.getEditor()).getTextField().setValue(calendar.getTime());
    }

    public static LocalDate readDate(JSpinner spinner, String label) {
        try {
            spinner.commitEdit();
        } catch (ParseException ex) {
            throw new IllegalArgumentException(label + " must be a real date in dd/MM/yyyy format.");
        }
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd");
        return LocalDate.parse(format.format((Date) spinner.getValue()));
    }

    public static String errorMessage(Exception ex) {
        if (ex instanceof NumberFormatException) {
            return "Please enter a valid number.";
        }
        if (ex instanceof java.time.DateTimeException) {
            return "Please enter a valid date or time.";
        }
        if (ex instanceof IllegalArgumentException && ex.getMessage() != null) {
            return ex.getMessage();
        }
        return "Unable to load or save this record. Please try again.";
    }

}
