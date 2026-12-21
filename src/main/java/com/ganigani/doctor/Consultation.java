package com.ganigani.doctor;

public class Consultation {
    private String id;
    private String appointmentId;
    private String patientId;
    private String doctorId;
    private String date;
    private double temperature;
    private int pulse;
    private int systolic;
    private int diastolic;
    private String notes;
    private String checkupTypeId;
    private String grade;

    public Consultation(String id, String appointmentId, String patientId, String doctorId, 
            String date, double temperature, int pulse, int systolic, int diastolic, String notes, String checkupTypeId, String grade) {
        this.id = id;
        this.appointmentId = appointmentId;
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.date = date;
        this.temperature = temperature;
        this.pulse = pulse;
        this.systolic = systolic;
        this.diastolic = diastolic;
        this.notes = notes;
        this.checkupTypeId = checkupTypeId;
        this.grade = grade;
    }

    public String getId() {
        return id;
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

    public double getTemperature() {
        return temperature;
    }

    public int getPulse() {
        return pulse;
    }

    public int getSystolic() {
        return systolic;
    }

    public int getDiastolic() {
        return diastolic;
    }

    public String getNotes() {
        return notes;
    }

    public String toLine() {
        return id + "|" + appointmentId + "|" + patientId + "|" + doctorId + "|" + date + "|" + temperature + "|" + pulse + "|" + systolic + "|" + diastolic + "|" + notes + "|" + checkupTypeId + "|" + grade;
    }

    public String getCheckupTypeId() {
        return checkupTypeId;
    }

    public String getGrade() {
        return grade;
    }

    public static String getVitalStatus(double temp, int pulse, int systolic) {
        if (temp >= 39 || pulse > 120 || systolic >= 180) {
            return "Critical";
        }
        if (temp >= 37.5 || pulse > 100 || systolic >= 140) {
            return "Moderate";
        }
        return "Normal";
    }
}
