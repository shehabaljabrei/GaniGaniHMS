package com.ganigani.doctor;

import java.time.LocalTime;
import java.time.LocalDate;

public class Appointment {
    private String id;
    private String patientId;
    private String patientName;
    private String doctorId;
    private String date;
    private String time;
    private String status;

    public Appointment(String id, String patientId, String patientName, String doctorId, String date, String time, String status) {
        this.id = Validation.text(id, "id");
        this.patientId = Validation.text(patientId, "patientId");
        this.patientName = Validation.text(patientName, "patientName");
        this.doctorId = Validation.text(doctorId, "doctorId");
        this.date = Validation.text(date, "date");
        this.time = Validation.text(time, "time");
        this.status = Validation.text(status, "status");
        LocalDate.parse(date);
        LocalTime.parse(time);
        if (!status.equals("Booked") && !status.equals("Cancelled") && !status.equals("Completed")) {
            throw new IllegalArgumentException("Unknown appointment status.");
        }
    }

    public String getId() {
        return id;
    }

    public String getPatientId() {
        return patientId;
    }

    public String getPatientName() {
        return patientName;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public String getDate() {
        return date;
    }

    public String getTime() {
        return time;
    }

    public String getStatus() {
        return status;
    }

    public String toLine() {
        return id + "|" + patientId + "|" + patientName + "|" + doctorId + "|" + date + "|" + time + "|" + status;
    }

    public void complete() {
        status = "Completed";
    }

    public boolean isBooked() {
        return status.equals("Booked");
    }

    @Override
    public String toString() {
        return id + " - " + patientName + " - " + date + " " + time;
    }
}
