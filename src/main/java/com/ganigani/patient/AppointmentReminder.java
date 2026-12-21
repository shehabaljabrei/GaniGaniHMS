package com.ganigani.patient;

public class AppointmentReminder extends Notification {
    public AppointmentReminder(String appointmentId, String message) {
        super(appointmentId, message);
    }

    @Override
    public String getNotificationType() {
        return "Appointment reminder";
    }
}
