package com.ganigani.hms.util;

import java.io.*;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class TextStore {
    private Path directory;

    public TextStore(Path directory) throws IOException {
        this.directory = directory;
        File folder = directory.toFile();
        if (!folder.isDirectory() && !folder.mkdirs()) {
            throw new IOException("Cannot create data folder: " + directory);
        }
    }

    public List<String[]> read(String file, int columns) throws IOException {
        File source = new File(directory.toFile(), file);
        if (!source.exists()) {
            throw new IOException("Missing data file: " + file);
        }
        ArrayList<String[]> result = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(source))) {
            String text;
            int line = 0;
            while ((text = reader.readLine()) != null) {
                line++;
                if (text.trim().isEmpty()) {
                    continue;
                }
                String[] row = text.split("\\|", -1);
                boolean valid = row.length == columns;
                if (file.equals("ganigani_users.txt")) {
                    valid = row.length == 6 || row.length == 9;
                }
                if (!valid) {
                    throw new IOException(file + " line " + line + ": expected " + columns + " fields.");
                }
                result.add(row);
            }
        }
        return result;
    }

    public void write(String file, List<String[]> rows) throws IOException {
        // Check the fields before overwriting the file.
        for (String[] row : rows) {
            for (String value : row) {
                if (value == null || value.contains("|") || value.contains("\n") || value.contains("\r")) {
                    throw new IOException("Invalid text field.");
                }
            }
        }
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(new File(directory.toFile(), file)))) {
            for (String[] row : rows) {
                writer.write(String.join("|", row));
                writer.newLine();
            }
        }
    }

    public void initializeOwnedFiles() throws IOException {
        String[] names = {
            "departments", "shiftroster", "billing"
        };
        for (String name : names) {
            File file = new File(directory.toFile(), "ganigani_" + name + ".txt");
            if (!file.exists() && !file.createNewFile()) {
                throw new IOException("Cannot create " + file.getName());
            }
        }
    }

    public Path getDirectory() {
        return directory;
    }
}
