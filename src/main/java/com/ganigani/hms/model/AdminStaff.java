package com.ganigani.hms.model;

public class AdminStaff extends User {
    public AdminStaff(String id, String name, String email, String password, String contact) {
        super(id, name, email, password, contact);
    }

    @Override
    public String getDashboardTitle() {
        return "Admin Staff Dashboard";
    }

    @Override
    public String getRole() {
        return "AdminStaff";
    }
}
