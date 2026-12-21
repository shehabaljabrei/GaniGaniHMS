package com.ganigani.doctor;

import java.io.*;
import java.util.ArrayList;

public class TextFiles {
    private File directory;

    public TextFiles(File directory) throws IOException {
        this.directory = directory;
        if (!directory.isDirectory()) {
            throw new IOException("Data folder does not exist: " + directory.getAbsolutePath());
        }
    }

    public String getPath() {
        return directory.getAbsolutePath();
    }

    public ArrayList<String[]> read(String name, String header) throws IOException {
        File file = new File(directory, name);
        ArrayList<String[]> rows = new ArrayList<String[]>();
        ArrayList<String> ids = new ArrayList<String>();
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            if (!header.equals(reader.readLine())) {
                throw new IOException("Incorrect header in " + name);
            }
            String line;
            int number = 1;
            while ((line = reader.readLine()) != null) {
                number++;
                if (line.trim().isEmpty()) {
                    continue;
                }
                String[] parts = line.split("\\|", -1);
                if (parts.length != header.split("\\|").length) {
                    throw new IOException("Incorrect field count in " + name + " at line " + number);
                }
                for (String value : parts) {
                    if (value.trim().isEmpty()) {
                        throw new IOException("Empty field in " + name + " at line " + number + ". Use - for optional fields.");
                    }
                }
                if (ids.contains(parts[0])) {
                    throw new IOException("Duplicate ID in " + name + " at line " + number);
                }
                ids.add(parts[0]);
                rows.add(parts);
            }
        }
        return rows;
    }

    public void write(String name, String header, ArrayList<String> lines) throws IOException {
        File file = new File(directory, name);
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            writer.write(header);
            writer.newLine();
            for (String line : lines) {
                writer.write(line);
                writer.newLine();
            }
        }
    }
}
