package com.ganigani.hms.integration;

public interface ClinicalDataProvider {
    String departmentForDoctor(String doctorId);
    String insuranceForPatient(String patientId);
    // Charge before the insurance discount.
    double assessedRate(String appointmentId, double configuredRate);
}
