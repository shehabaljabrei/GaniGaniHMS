package com.ganigani.patient;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

public class Validation {
    private Validation() {
    }

    public static String text(String value, String label, int maximum) {
        value = value == null ? "" : value.trim();
        if (value.isEmpty()) {
            throw new IllegalArgumentException(label + " is required.");
        }
        if (value.length() > maximum) {
            throw new IllegalArgumentException(label + " is too long (maximum " + maximum + ").");
        }
        if (value.contains("|") || value.contains("\n") || value.contains("\r")) {
            throw new IllegalArgumentException(label + " must be one line and cannot contain |.");
        }
        return value;
    }

    public static String email(String value) {
        value = text(value, "Email", 120);
        if (!value.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {
            throw new IllegalArgumentException("Enter a valid email address.");
        }
        return value;
    }

    public static String phone(String value) {
        value = text(value, "Phone", 20);
        if (!value.matches("[+0-9 ()-]{7,20}") || value.replaceAll("[^0-9]", "").length() < 7) {
            throw new IllegalArgumentException("Enter a valid phone number (at least 7 digits).");
        }
        return value;
    }

    public static String password(String value) {
        value = text(value, "Password", 60);
        if (value.length() < 4) {
            throw new IllegalArgumentException("Password must have at least 4 characters.");
        }
        return value;
    }

    public static LocalDate date(String value, String label) {
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException(label + " must be a real date in YYYY-MM-DD format.");
        }
    }

    public static String birthDate(String value, LocalDate today) {
        LocalDate date = date(value, "Date of birth");
        if (date.isAfter(today) || date.isBefore(today.minusYears(130))) {
            throw new IllegalArgumentException("Date of birth must be within the last 130 years.");
        }
        return date.toString();
    }

    public static LocalDateTime dateTime(String value) {
        try {
            return LocalDateTime.parse(value);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Invalid appointment date/time.");
        }
    }
}
