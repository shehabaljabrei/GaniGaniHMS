package com.ganigani.doctor;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import com.ganigani.hms.model.User;
import java.nio.file.Paths;
import com.ganigani.hms.util.TextStore;
import java.io.IOException;
import java.util.ArrayList;

public class DoctorStore {
    private TextFiles files;

    public DoctorStore(TextFiles files) {
        this.files = files;
    }

    public String getPath() {
        return files.getPath();
    }

    public ArrayList<Doctor> loadDoctors() throws IOException {
        ArrayList<Doctor> result = new ArrayList<>();
        TextStore users = new TextStore(Paths.get(getPath()));
        for (String[] row : users.read("ganigani_users.txt", 6)) {
            if (row[1].equals("Doctor")) {
                result.add((Doctor) User.fromRow(row));
            }
        }
        return result;
    }

    public void saveDoctors(ArrayList<Doctor> records) throws IOException {
        ArrayList<String> lines = new ArrayList<String>();
        for (Doctor record : records) {
            lines.add(record.toLine());
        }
        files.write("doctors.txt", "id|name|email|phone|specialty", lines);
    }

    public ArrayList<Appointment> loadAppointments() throws IOException {
        ArrayList<Appointment> result = new ArrayList<Appointment>();
        try {
            for (String[] p : files.read("appointments.txt", "id|patientId|patientName|doctorId|date|time|status")) {
                result.add(new Appointment(p[0], p[1], p[2], p[3], p[4], p[5], p[6]));
            }
        } catch (IllegalArgumentException | DateTimeParseException ex) {
            throw new IOException("Invalid data in appointments.txt: " + ex.getMessage(), ex);
        }
        return result;
    }

    public void saveAppointments(ArrayList<Appointment> records) throws IOException {
        ArrayList<String> lines = new ArrayList<String>();
        for (Appointment record : records) {
            lines.add(record.toLine());
        }
        files.write("appointments.txt", "id|patientId|patientName|doctorId|date|time|status", lines);
    }

    public ArrayList<Consultation> loadConsultations() throws IOException {
        ArrayList<Consultation> result = new ArrayList<Consultation>();
        try {
            for (String[] p : files.read("consultations.txt", "id|appointmentId|patientId|doctorId|date|temperature|pulse|systolic|diastolic|notes|checkupTypeId|grade")) {
                double temperature = Validation.decimal(p[5], "Temperature", 20, 50);
                int pulse = Validation.integer(p[6], "Pulse", 1, 300);
                int systolic = Validation.integer(p[7], "Systolic pressure", 1, 300);
                int diastolic = Validation.integer(p[8], "Diastolic pressure", 1, 250);
                Validation.bloodPressure(systolic, diastolic);
                LocalDateTime.parse(p[4]);
                if (!p[11].equals("Normal") && !p[11].equals("Moderate") && !p[11].equals("Critical")) {
                    throw new IllegalArgumentException("Unknown medical grade.");
                }
                result.add(new Consultation(p[0], p[1], p[2], p[3], p[4], temperature, pulse, systolic, diastolic, p[9], p[10], p[11]));
            }
        } catch (IllegalArgumentException | DateTimeParseException ex) {
            throw new IOException("Invalid data in consultations.txt: " + ex.getMessage(), ex);
        }
        return result;
    }

    public void saveConsultations(ArrayList<Consultation> records) throws IOException {
        ArrayList<String> lines = new ArrayList<String>();
        for (Consultation record : records) {
            lines.add(record.toLine());
        }
        files.write("consultations.txt", "id|appointmentId|patientId|doctorId|date|temperature|pulse|systolic|diastolic|notes|checkupTypeId|grade", lines);
    }

    public ArrayList<Prescription> loadPrescriptions() throws IOException {
        ArrayList<Prescription> result = new ArrayList<Prescription>();
        try {
            for (String[] p : files.read("prescriptions.txt", "id|consultationId|appointmentId|patientId|doctorId|date|medicine|dosage|frequency|duration|instructions")) {
                LocalDateTime.parse(p[5]);
                result.add(new Prescription(p[0], p[1], p[2], p[3], p[4], p[5], p[6], p[7], p[8], p[9], p[10]));
            }
        } catch (IllegalArgumentException | DateTimeParseException ex) {
            throw new IOException("Invalid data in prescriptions.txt: " + ex.getMessage(), ex);
        }
        return result;
    }

    public void savePrescriptions(ArrayList<Prescription> records) throws IOException {
        ArrayList<String> lines = new ArrayList<String>();
        for (Prescription record : records) {
            lines.add(record.toLine());
        }
        files.write("prescriptions.txt", "id|consultationId|appointmentId|patientId|doctorId|date|medicine|dosage|frequency|duration|instructions", lines);
    }

    public ArrayList<MedicalRequest> loadRequests() throws IOException {
        ArrayList<MedicalRequest> result = new ArrayList<MedicalRequest>();
        try {
            for (String[] p : files.read("requests.txt", "id|appointmentId|patientId|doctorId|date|type|reason|status|facility|result|priority")) {
                LocalDateTime.parse(p[4]);
                Validation.requestStatus(p[7], p[8], p[9]);
                Validation.priority(p[10]);
                if (p[5].equals("Lab Test")) {
                    result.add(new LabRequest(p[0], p[1], p[2], p[3], p[4], p[6], p[7], p[8], p[9], p[10]));
                } else if (p[5].equals("X-Ray")) {
                    result.add(new XrayRequest(p[0], p[1], p[2], p[3], p[4], p[6], p[7], p[8], p[9], p[10]));
                } else if (p[5].equals("Imaging")) {
                    result.add(new ImagingRequest(p[0], p[1], p[2], p[3], p[4], p[6], p[7], p[8], p[9], p[10]));
                } else {
                    throw new IllegalArgumentException("Unknown request type.");
                }
            }
        } catch (IllegalArgumentException | DateTimeParseException ex) {
            throw new IOException("Invalid data in requests.txt: " + ex.getMessage(), ex);
        }
        return result;
    }

    public void saveRequests(ArrayList<MedicalRequest> records) throws IOException {
        ArrayList<String> lines = new ArrayList<String>();
        for (MedicalRequest record : records) {
            lines.add(record.toLine());
        }
        files.write("requests.txt", "id|appointmentId|patientId|doctorId|date|type|reason|status|facility|result|priority", lines);
    }
}
