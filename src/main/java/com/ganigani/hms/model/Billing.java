package com.ganigani.hms.model;

public class Billing {
    private String billingId;
    private String appointmentId;
    private String patientId;
    private double baseRate;
    private double checkupFee;
    private double gradeSurcharge;
    private double insuranceDiscount;
    private double finalAmount;
    private String grade;

    public Billing(String id, String appointment, String patient, double base, double fee, double surcharge, double coverage, String grade) {
        if (!Double.isFinite(base)
                || !Double.isFinite(fee)
                || !Double.isFinite(surcharge)
                || !Double.isFinite(coverage)
                || base < 0
                || fee < 0
                || surcharge < 0
                || coverage < 0
                || coverage > 100) {
            throw new IllegalArgumentException("Invalid rate or coverage.");
        }
        billingId = id;
        appointmentId = appointment;
        patientId = patient;
        baseRate = round(base);
        checkupFee = round(fee);
        gradeSurcharge = round(surcharge);
        this.grade = grade;
        insuranceDiscount = round((baseRate + checkupFee + gradeSurcharge) * coverage / 100.0);
        finalAmount = calculateFinalAmount();
    }

    public static double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    public String getBillingId() {
        return billingId;
    }

    public String getAppointmentId() {
        return appointmentId;
    }

    public String getPatientId() {
        return patientId;
    }

    public double getBaseRate() {
        return baseRate;
    }

    public double getCheckupFee() {
        return checkupFee;
    }

    public double getGradeSurcharge() {
        return gradeSurcharge;
    }

    public double getInsuranceDiscount() {
        return insuranceDiscount;
    }

    public double getFinalAmount() {
        return finalAmount;
    }

    public String getGrade() {
        return grade;
    }

    public double calculateFinalAmount() {
        return round(baseRate + checkupFee + gradeSurcharge - insuranceDiscount);
    }

    public String toLine() {
        return billingId + "|" + appointmentId + "|" + patientId + "|" + String.format(java.util.Locale.US, "%.2f|%.2f|%.2f|%.2f|%.2f", baseRate, checkupFee, gradeSurcharge, insuranceDiscount, finalAmount) + "|" + grade;
    }
}
