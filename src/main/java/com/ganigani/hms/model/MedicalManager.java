package com.ganigani.hms.model;

public class MedicalManager extends User {
    public MedicalManager(String id, String name, String email, String password, String contact) {
        super(id, name, email, password, contact);
    }

    @Override
    public String getDashboardTitle() {
        return "Medical Manager Dashboard";
    }

    @Override
    public String getRole() {
        return "MedicalManager";
    }
}
