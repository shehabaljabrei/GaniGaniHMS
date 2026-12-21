package com.ganigani.doctor;

public class Prescription {
    private String id;
    private String consultationId;
    private String appointmentId;
    private String patientId;
    private String doctorId;
    private String date;
    private String medicine;
    private String dosage;
    private String frequency;
    private String duration;
    private String instructions;

    public Prescription(String id, String consultationId, String appointmentId, String patientId, String doctorId, String date, String medicine, String dosage, String frequency, String duration, String instructions) {
        this.id = id;
        this.consultationId = consultationId;
        this.appointmentId = appointmentId;
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.date = date;
        this.medicine = medicine;
        this.dosage = dosage;
        this.frequency = frequency;
        this.duration = duration;
        this.instructions = instructions;
    }

    public String getId() {
        return id;
    }

    public String getConsultationId() {
        return consultationId;
    }

    public String getAppointmentId() {
        return appointmentId;
    }

    public String getPatientId() {
        return patientId;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public String getDate() {
        return date;
    }

    public String getMedicine() {
        return medicine;
    }

    public String getDosage() {
        return dosage;
    }

    public String getFrequency() {
        return frequency;
    }

    public String getDuration() {
        return duration;
    }

    public String getInstructions() {
        return instructions;
    }

    public String toLine() {
        return id + "|" + consultationId + "|" + appointmentId + "|" + patientId + "|" + doctorId + "|" + date + "|" + medicine + "|" + dosage + "|" + frequency + "|" + duration + "|" + instructions;
    }
}
