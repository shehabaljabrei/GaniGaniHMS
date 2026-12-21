package com.ganigani.patient;

public abstract class Notification {
    private String appointmentId;
    private String message;
    private String dateCreated;

    public Notification(String appointmentId, String message) {
        this.appointmentId = appointmentId;
        this.message = message;
        this.dateCreated = java.time.LocalDateTime.now().toString();
    }

    public String getAppointmentId() {
        return appointmentId;
    }

    public String getMessage() {
        return message;
    }

    public abstract String getNotificationType();
    public String getDateCreated() {
        return dateCreated;
    }
}
