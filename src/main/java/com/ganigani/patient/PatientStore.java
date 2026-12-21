package com.ganigani.patient;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;

public class PatientStore {
    private Path directory;

    public PatientStore(Path directory) {
        this.directory = directory;
    }

    public Path getDirectory() {
        return directory;
    }

    public ArrayList<String[]> read(String filename, int columns) throws IOException {
        ArrayList<String[]> rows = new ArrayList<>();
        File file = new File(directory.toFile(), filename);
        if (!file.exists() && filename.equals("ganigani_feedback.txt")) {
            return rows;
        }
        boolean clinical = filename.equals("consultations.txt")
                || filename.equals("prescriptions.txt")
                || filename.equals("requests.txt");
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                if (clinical && line.startsWith("id|")) {
                    continue;
                }
                String[] row = line.split("\\|", -1);
                boolean valid = row.length == columns;
                if (filename.equals("ganigani_users.txt")) {
                    valid = row.length == 6 || row.length == 9;
                }
                if (!valid) {
                    throw new IOException("Invalid field count in " + filename);
                }
                rows.add(row);
            }
        }
        return rows;
    }

    public void write(String filename, ArrayList<String[]> rows) throws IOException {
        File file = new File(directory.toFile(), filename);
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            for (String[] row : rows) {
                writer.write(String.join("|", row));
                writer.newLine();
            }
        }
    }

    public String nextId(ArrayList<String[]> rows, String prefix) {
        int largest = 0;
        for (String[] row : rows) {
            if (row[0].startsWith(prefix)) {
                try {
                    largest = Math.max(largest, Integer.parseInt(row[0].substring(prefix.length())));
                } catch (NumberFormatException ex) {
                    // Skip IDs with a different format.
                }
            }
        }
        if (largest == Integer.MAX_VALUE) {
            throw new IllegalArgumentException("No more IDs available.");
        }
        return prefix + String.format("%03d", largest + 1);
    }
}
