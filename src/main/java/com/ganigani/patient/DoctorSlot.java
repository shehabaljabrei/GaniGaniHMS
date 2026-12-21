package com.ganigani.patient;

import java.time.LocalDateTime;

public class DoctorSlot {
    private String doctorId;
    private String doctorName;
    private String specialty;
    private LocalDateTime dateTime;

    public DoctorSlot(String id, String name, String specialty, LocalDateTime time) {
        doctorId = id;
        doctorName = name;
        this.specialty = specialty;
        dateTime = time;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public String getDoctorName() {
        return doctorName;
    }

    public String getSpecialty() {
        return specialty;
    }

    public LocalDateTime getDateTime() {
        return dateTime;
    }
}
