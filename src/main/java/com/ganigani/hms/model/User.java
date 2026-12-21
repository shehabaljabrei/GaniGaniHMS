package com.ganigani.hms.model;

import com.ganigani.patient.Patient;
import com.ganigani.doctor.Doctor;

public abstract class User {
    private String userId;
    private String name;
    private String email;
    private String password;
    private String contactNo;

    public User(String userId, String name, String email, String password, String contactNo) {
        this.userId = userId;
        this.name = name;
        this.email = email;
        this.password = password;
        this.contactNo = contactNo;
    }

    public String getUserId() {
        return userId;
    }

    public String getName() {
        return name;
    }

    public void setName(String value) {
        name = value;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String value) {
        email = value;
    }

    public String getContactNo() {
        return contactNo;
    }

    public void setContactNo(String value) {
        contactNo = value;
    }

    public boolean login(String email, String password) {
        return this.email.equalsIgnoreCase(email) && this.password.equals(password);
    }

    public abstract String getDashboardTitle();
    public abstract String getRole();
    public static User fromRow(String[] row) {
        if (row.length != 6 && row.length != 9) {
            throw new IllegalArgumentException("User record must have 6 or 9 fields.");
        }
        switch (row[1]) {
            case "AdminStaff":
                return new AdminStaff(row[0], row[2], row[3], row[4], row[5]);
            case "MedicalManager":
                return new MedicalManager(row[0], row[2], row[3], row[4], row[5]);
            case "Doctor":
                return new Doctor(row[0], row[2], row[3], row[4], row[5], row.length == 9 ? row[6] : "Not assigned");
            case "Patient":
                return Patient.fromRow(row);
            default:
                throw new IllegalArgumentException("Unknown account role: " + row[1]);
        }
    }
}
