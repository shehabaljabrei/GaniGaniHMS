package com.ganigani.patient;

import java.time.LocalDateTime;

public class Appointment {
    private String id;
    private String patientId;
    private String doctorId;
    private LocalDateTime dateTime;
    private String status;

    public Appointment(String[] row) {
        id = row[0];
        patientId = row[1];
        doctorId = row[2];
        dateTime = LocalDateTime.parse(row[3]);
        status = row[4];
        if (!status.equals("Booked")
                && !status.equals("Rescheduled")
                && !status.equals("Cancelled")
                && !status.equals("Completed")) {
            throw new IllegalArgumentException("Unknown appointment status: " + status);
        }
    }

    public String getId() {
        return id;
    }

    public String getPatientId() {
        return patientId;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public LocalDateTime getDateTime() {
        return dateTime;
    }

    public String getStatus() {
        return status;
    }

    public boolean isActive() {
        return status.equals("Booked") || status.equals("Rescheduled");
    }

    public void reschedule(LocalDateTime value) {
        dateTime = value;
        status = "Rescheduled";
    }

    public void cancel() {
        status = "Cancelled";
    }

    public String[] toRow() {
        return new String[] {
            id, patientId, doctorId, dateTime.toString(), status
        };
    }
}
