package com.ganigani.doctor;

public class Validation {
    public static String text(String value, String label) {
        if (value == null) {
            throw new IllegalArgumentException(label + " is required.");
        }
        value = value.replace('\r', ' ').replace('\n', ' ').trim();
        if (value.isEmpty()) {
            throw new IllegalArgumentException(label + " is required.");
        }
        if (value.contains("|")) {
            throw new IllegalArgumentException(label + " cannot contain |.");
        }
        if (value.length() > 4000) {
            throw new IllegalArgumentException(label + " is too long (maximum 4000 characters).");
        }
        return value;
    }

    public static double decimal(String value, String label, double min, double max) {
        try {
            double number = Double.parseDouble(value.trim());
            if (!Double.isFinite(number) || number < min || number > max) {
                throw new NumberFormatException();
            }
            return number;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(label + " must be a number from " + min + " to " + max + ".");
        }
    }

    public static int integer(String value, String label, int min, int max) {
        try {
            int number = Integer.parseInt(value.trim());
            if (number < min || number > max) {
                throw new NumberFormatException();
            }
            return number;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(label + " must be a whole number from " + min + " to " + max + ".");
        }
    }

    public static String email(String value) {
        value = text(value, "Email");
        if (!value.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {
            throw new IllegalArgumentException("Enter a valid email address.");
        }
        return value;
    }

    public static String phone(String value) {
        value = text(value, "Phone");
        if (!value.matches("[+0-9 ()-]{7,25}")) {
            throw new IllegalArgumentException("Enter a phone number using digits, spaces, +, - or parentheses.");
        }
        String digits = value.replaceAll("[^0-9]", "");
        if (digits.length() < 7 || digits.length() > 15) {
            throw new IllegalArgumentException("Phone must contain 7 to 15 digits.");
        }
        return value;
    }

    public static void bloodPressure(int systolic, int diastolic) {
        if (systolic <= diastolic) {
            throw new IllegalArgumentException("Systolic pressure must exceed diastolic pressure.");
        }
    }

    public static String priority(String value) {
        if (!"Routine".equals(value) && !"Urgent".equals(value)) {
            throw new IllegalArgumentException("Choose Routine or Urgent priority.");
        }
        return value;
    }

    public static void requestStatus(String status, String facility, String result) {
        if (!status.equals("Pending") && !status.equals("Allocated")
                && !status.equals("Completed") && !status.equals("Cancelled")) {
            throw new IllegalArgumentException("Unknown request status.");
        }
        if ((status.equals("Allocated") || status.equals("Completed")) && facility.equals("-")) {
            throw new IllegalArgumentException("Allocated request needs a facility.");
        }
        if (status.equals("Completed") && result.equals("-")) {
            throw new IllegalArgumentException("Completed request needs a result.");
        }
    }

}
