package com.ganigani.patient;

import com.ganigani.hms.model.User;

public class Patient extends User {
    private String dateOfBirth;
    private String insurance;
    private String history;

    public Patient(String id, String name, String email, String password, String phone, String dateOfBirth, String insurance, String history) {
        super(id, name, email, password, phone);
        this.dateOfBirth = dateOfBirth;
        this.insurance = insurance;
        this.history = history;
    }

    public static Patient fromRow(String[] row) {
        if (row.length != 6 && row.length != 9) {
            throw new IllegalArgumentException("Patient record must have 6 or 9 fields.");
        }
        return new Patient(row[0], row[2], row[3], row[4], row[5], row.length == 9 ? row[6] : "-", row.length == 9 ? row[7] : "-", row.length == 9 ? row[8] : "-");
    }

    @Override
    public String getRole() {
        return "Patient";
    }

    @Override
    public String getDashboardTitle() {
        return "Patient Dashboard";
    }

    public String getDateOfBirth() {
        return dateOfBirth;
    }

    public String getInsurance() {
        return insurance;
    }

    public String getHistory() {
        return history;
    }
}
