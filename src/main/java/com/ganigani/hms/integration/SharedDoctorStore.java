package com.ganigani.hms.integration;

import com.ganigani.doctor.*;
import com.ganigani.hms.util.TextStore;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class SharedDoctorStore extends DoctorStore {
    private TextStore shared;

    public SharedDoctorStore(Path directory) throws IOException {
        super(new TextFiles(directory.toFile()));
        shared = new TextStore(directory);
    }

    @Override
    public ArrayList<Doctor> loadDoctors() throws IOException {
        ArrayList<Doctor> doctors = new ArrayList<Doctor>();
        for (String[] row : shared.read("ganigani_users.txt", 6)) {
            if (row[1].equals("Doctor")) {
                doctors.add(new Doctor(row[0], row[2], row[3], row[4], row[5], row.length == 9 ? row[6] : "Not assigned"));
            }
        }
        return doctors;
    }

    @Override
    public void saveDoctors(ArrayList<Doctor> doctors) throws IOException {
        List<String[]> users = shared.read("ganigani_users.txt", 6);
        for (Doctor doctor : doctors) {
            for (String[] user : users) {
                if (!user[0].equals(doctor.getId()) && user[3].equalsIgnoreCase(doctor.getEmail())) {
                    throw new IllegalArgumentException("Email already used by another account.");
                }
            }
            for (String[] user : users) {
                if (user[0].equals(doctor.getId()) && user[1].equals("Doctor")) {
                    user[2] = doctor.getName();
                    user[3] = doctor.getEmail();
                    user[5] = doctor.getPhone();
                }
            }
        }
        shared.write("ganigani_users.txt", users);
    }

    @Override
    public ArrayList<Appointment> loadAppointments() throws IOException {
        ArrayList<Appointment> appointments = new ArrayList<Appointment>();
        List<String[]> users = shared.read("ganigani_users.txt", 6);
        for (String[] row : shared.read("ganigani_appointments.txt", 5)) {
            String patientName = null;
            for (String[] user : users) {
                if (user[0].equals(row[1]) && user[1].equals("Patient")) {
                    patientName = user[2];
                }
            }
            if (patientName == null) {
                throw new IOException("Unknown patient for appointment " + row[0]);
            }
            LocalDateTime dateTime = LocalDateTime.parse(row[3]);
            appointments.add(new Appointment(row[0], row[1], patientName, row[2], dateTime.toLocalDate().toString(), dateTime.toLocalTime().toString(), row[4].equals("Rescheduled") ? "Booked" : row[4]));
        }
        return appointments;
    }

    @Override
    public void saveAppointments(ArrayList<Appointment> appointments) throws IOException {
        List<String[]> rows = shared.read("ganigani_appointments.txt", 5);
        for (String[] row : rows) {
            for (Appointment appointment : appointments) {
                if (row[0].equals(appointment.getId()) && appointment.getStatus().equals("Completed")) {
                    row[4] = "Completed";
                }
            }
        }
        shared.write("ganigani_appointments.txt", rows);
    }
}
