package com.ganigani.hms.util;

public class Validation {
    private Validation() {
    }

    public static String field(String value, String label) {
        if (value == null || value.trim().isEmpty() || value.contains("|") || value.contains("\n") || value.contains("\r")) {
            throw new IllegalArgumentException(label + " is required and cannot contain pipes or line breaks.");
        }
        return value.trim();
    }

    public static String email(String value) {
        String s = field(value, "Email");
        if (!s.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {
            throw new IllegalArgumentException("Enter a valid email.");
        }
        return s;
    }
}
