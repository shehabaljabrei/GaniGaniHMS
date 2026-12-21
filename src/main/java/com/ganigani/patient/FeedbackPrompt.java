package com.ganigani.patient;

public class FeedbackPrompt extends Notification {
    public FeedbackPrompt(String appointmentId, String message) {
        super(appointmentId, message);
    }

    @Override
    public String getNotificationType() {
        return "Feedback reminder";
    }
}
