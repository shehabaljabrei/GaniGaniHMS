package com.ganigani.hms.model;

import java.util.*;
import com.ganigani.hms.util.Validation;

public class Department {
    private String deptId;
    private String deptName;
    private String specialty;
    private List<String> doctorIds;

    public Department(String id, String name, String specialty, List<String> doctors) {
        deptId = Validation.field(id, "Department ID");
        deptName = Validation.field(name, "Department name");
        this.specialty = Validation.field(specialty, "Specialty");
        doctorIds = new ArrayList<>(doctors);
    }

    public String getDeptId() {
        return deptId;
    }

    public String getDeptName() {
        return deptName;
    }

    public String getSpecialty() {
        return specialty;
    }

    public List<String> getDoctorIds() {
        return new ArrayList<>(doctorIds);
    }

    public String toLine() {
        return deptId + "|" + deptName + "|" + specialty;
    }
}
