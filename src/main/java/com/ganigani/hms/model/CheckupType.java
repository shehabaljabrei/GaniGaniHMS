package com.ganigani.hms.model;

public class CheckupType {
    private String typeId;
    private String name;
    private double fee;

    public CheckupType(String typeId, String name, double fee) {
        this.typeId = com.ganigani.patient.Validation.text(typeId, "Type ID", 30);
        this.name = com.ganigani.patient.Validation.text(name, "Check-up name", 80);
        if (!Double.isFinite(fee) || fee < 0) {
            throw new IllegalArgumentException("Fee must be a number greater than or equal to zero.");
        }
        this.fee = Math.round(fee * 100.0) / 100.0;
    }

    public String getTypeId() {
        return typeId;
    }

    public String getName() {
        return name;
    }

    public double getFee() {
        return fee;
    }

    public String toFileString() {
        return typeId + "|" + name + "|" + String.format(java.util.Locale.US, "%.2f", fee);
    }

    public static CheckupType fromRow(String[] row) {
        if (row.length != 3) {
            throw new IllegalArgumentException("Invalid check-up type record.");
        }
        return new CheckupType(row[0], row[1], Double.parseDouble(row[2]));
    }
}
