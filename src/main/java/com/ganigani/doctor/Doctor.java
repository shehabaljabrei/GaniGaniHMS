package com.ganigani.doctor;

import com.ganigani.hms.model.User;

public class Doctor extends User {
    private String specialty;

    public Doctor(String id, String name, String email, String password, String phone, String specialty) {
        super(id, name, email, password, phone);
        this.specialty = Validation.text(specialty, "Specialty");
    }

    @Override
    public String getRole() {
        return "Doctor";
    }

    public String getSpecialty() {
        return specialty;
    }

    public void updateProfile(String name, String email, String phone) {
        // need to check all the fields before any changes to profile 
        String checkedName = Validation.text(name, "Name");
        String checkedEmail = Validation.email(email);
        String checkedPhone = Validation.phone(phone);
        setName(checkedName);
        setEmail(checkedEmail);
        setContactNo(checkedPhone);
    }

    public String getId() {
        return getUserId();
    }

    public String getPhone() {
        return getContactNo();
    }

    @Override
    public String getDashboardTitle() {
        return "Doctor Dashboard";
    }

    public String toLine() {
        return getUserId() + "|" + getName() + "|" + getEmail() + "|" + getContactNo() + "|" + specialty;
    }
}
