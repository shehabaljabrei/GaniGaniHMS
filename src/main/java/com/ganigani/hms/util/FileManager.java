package com.ganigani.hms.util;

import java.io.*;
import java.util.*;

public class FileManager {
    private static final String DATA_DIR = System.getProperty("hms.dataDir", "data");
    private static File path(String filename) {
        return new File(DATA_DIR, filename);
    }

    private static void ensureFile(String filename) {
        try {
            File folder = new File(DATA_DIR);
            if (!folder.isDirectory() && !folder.mkdirs()) {
                throw new IOException("Cannot create data folder.");
            }
            File file = path(filename);
            if (!file.exists() && !file.createNewFile()) {
                throw new IOException("Cannot create data file.");
            }
        } catch (IOException ex) {
            throw new RuntimeException("Cannot prepare data file: " + filename, ex);
        }
    }

    public static List<String> readLines(String filename) {
        ensureFile(filename);
        ArrayList<String> lines = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(path(filename)))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.trim().isEmpty()) {
                    lines.add(line);
                }
            }
            return lines;
        } catch (IOException ex) {
            throw new IllegalStateException("Cannot read " + filename, ex);
        }
    }

    public static void writeLine(String filename, String record) {
        ensureFile(filename);
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(path(filename), true))) {
            writer.write(record);
            writer.newLine();
        } catch (IOException ex) {
            throw new RuntimeException("Cannot write to " + filename, ex);
        }
    }

    public static void overwrite(String filename, List<String> lines) {
        ensureFile(filename);
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(path(filename)))) {
            for (String line : lines) {
                writer.write(line);
                writer.newLine();
            }
        } catch (IOException ex) {
            throw new RuntimeException("Cannot update " + filename, ex);
        }
    }

    public static void updateLine(String filename, int index, String record) {
        List<String> lines = readLines(filename);
        if (index >= 0 && index < lines.size()) {
            lines.set(index, record);
            overwrite(filename, lines);
        }
    }

    public static void deleteLine(String filename, int index) {
        List<String> lines = readLines(filename);
        if (index >= 0 && index < lines.size()) {
            lines.remove(index);
            overwrite(filename, lines);
        }
    }
}
