package com.ganigani.hms.integration;

import com.ganigani.hms.model.CheckupType;
import java.nio.file.Path;
import java.io.IOException;
import com.ganigani.hms.util.TextStore;
import com.ganigani.doctor.Consultation;

public class SharedClinicalData implements ClinicalDataProvider {
    private Path directory;

    public SharedClinicalData(Path directory) {
        this.directory = directory;
    }

    private String[] find(String id, String role) {
        try {
            for (String[] user : new TextStore(directory).read("ganigani_users.txt", 6)) {
                if (user[0].equals(id) && user[1].equals(role)) {
                    return user;
                }
            }
        } catch (IOException ex) {
            throw new IllegalArgumentException(ex.getMessage(), ex);
        }
        return null;
    }

    @Override
    public String departmentForDoctor(String id) {
        String[] doctor = find(id, "Doctor");
        return doctor != null && doctor.length == 9 && !doctor[7].equals("-") ? doctor[7] : null;
    }

    @Override
    public String insuranceForPatient(String id) {
        String[] patient = find(id, "Patient");
        if (patient == null || patient.length != 9 || patient[7].equals("-")) {
            return null;
        }
        return patient[7].equals("SELF") ? "" : patient[7];
    }

    @Override
    public double assessedRate(String appointmentId, double configuredRate) {
        Consultation record = consultationFor(appointmentId);
        return configuredRate + checkupFee(record.getCheckupTypeId()) + gradeSurcharge(record.getGrade());
    }

    public Consultation consultationFor(String appointmentId) {
        try {
            for (Consultation record : new SharedDoctorStore(directory).loadConsultations()) {
                if (record.getAppointmentId().equals(appointmentId)) {
                    return record;
                }
            }
        } catch (IOException ex) {
            throw new IllegalArgumentException(ex.getMessage());
        }
        throw new IllegalArgumentException("Save the doctor's consultation before billing this appointment.");
    }

    public double checkupFee(String id) {
        try {
            for (String[] row : new TextStore(directory).read("ganigani_checkuptypes.txt", 3)) {
                if (row[0].equals(id)) {
                    return CheckupType.fromRow(row).getFee();
                }
            }
        } catch (IOException ex) {
            throw new IllegalArgumentException(ex.getMessage());
        }
        throw new IllegalArgumentException("Check-up type no longer exists.");
    }

    public static double gradeSurcharge(String grade) {
        if (grade.equals("Normal")) {
            return 0;
        }
        if (grade.equals("Moderate")) {
            return 30;
        }
        if (grade.equals("Critical")) {
            return 80;
        }
        throw new IllegalArgumentException("Unknown medical grade.");
    }
}
