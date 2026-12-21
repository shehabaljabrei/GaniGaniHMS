package com.ganigani.patient;

import java.io.File;
import java.io.FileWriter;
import java.util.Locale;
import java.io.IOException;
import java.time.*;
import java.util.ArrayList;

public class PatientService {
    public static final int SLOT_MINUTES = 30;
    private PatientStore store;
    private String patientId;

    public PatientService(PatientStore store, String patientId) throws IOException {
        this.store = store;
        this.patientId = patientId;
        getPatient();
    }

    public LocalDate today() {
        return LocalDate.now();
    }

    private LocalDateTime now() {
        return LocalDateTime.now();
    }

    public static String register(PatientStore store, String name, String email, String password, String phone, String dob) throws IOException {
        name = Validation.text(name, "Name", 80);
        email = Validation.email(email);
        password = Validation.password(password);
        phone = Validation.phone(phone);
        dob = Validation.birthDate(dob, LocalDate.now());
        ArrayList<String[]> users = store.read("ganigani_users.txt", 6);
        checkEmail(users, email, "");
        String id = store.nextId(users, "U");
        users.add(new String[] {
            id, "Patient", name, email, password, phone, dob, "SELF", "-"
        });
        store.write("ganigani_users.txt", users);
        return id;
    }

    private static void checkEmail(ArrayList<String[]> users, String email, String exceptId) {
        for (String[] row : users) {
            if (!row[0].equals(exceptId) && row[3].equalsIgnoreCase(email)) {
                throw new IllegalArgumentException("That email address is already in use.");
            }
        }
    }

    public Patient getPatient() throws IOException {
        for (String[] row : store.read("ganigani_users.txt", 6)) {
            if (row[0].equals(patientId) && row[1].equals("Patient")) {
                return Patient.fromRow(row);
            }
        }
        throw new IllegalArgumentException("Patient account does not exist.");
    }

    public void updateProfile(String name, String email, String phone, String dob, String currentPassword, String newPassword, String confirmation) throws IOException {
        name = Validation.text(name, "Name", 80);
        email = Validation.email(email);
        phone = Validation.phone(phone);
        dob = Validation.birthDate(dob, today());
        ArrayList<String[]> users = store.read("ganigani_users.txt", 6);
        checkEmail(users, email, patientId);
        boolean found = false;
        for (int i = 0; i < users.size(); i++) {
            String[] row = users.get(i);
            if (row[0].equals(patientId) && row[1].equals("Patient")) {
                if (row.length == 6) {
                    row = new String[] {
                        row[0], row[1], row[2], row[3], row[4], row[5], "-", "-", "-"
                    };
                }
                if (!newPassword.isEmpty() || !confirmation.isEmpty()) {
                    if (!row[4].equals(currentPassword)) {
                        throw new IllegalArgumentException("Current password is incorrect.");
                    }
                    if (!newPassword.equals(confirmation)) {
                        throw new IllegalArgumentException("New passwords do not match.");
                    }
                    row[4] = Validation.password(newPassword);
                }
                row[2] = name;
                row[3] = email;
                row[5] = phone;
                row[6] = dob;
                // Leave insurance and medical history for hospital staff to update.
                users.set(i, row);
                found = true;
            }
        }
        if (!found) {
            throw new IllegalArgumentException("Patient account no longer exists.");
        }
        store.write("ganigani_users.txt", users);
    }

    public String doctorName(String id) throws IOException {
        for (String[] user : store.read("ganigani_users.txt", 6)) {
            if (user[0].equals(id) && user[1].equals("Doctor")) {
                return user[2];
            }
        }
        return id + " (unavailable)";
    }

    private ArrayList<Appointment> allAppointments() throws IOException {
        ArrayList<Appointment> result = new ArrayList<>();
        for (String[] row : store.read("ganigani_appointments.txt", 5)) {
            try {
                result.add(new Appointment(row));
            } catch (DateTimeException | IllegalArgumentException ex) {
                throw new IOException("Invalid appointment " + row[0] + ": " + ex.getMessage(), ex);
            }
        }
        return result;
    }

    public ArrayList<Appointment> getAppointments() throws IOException {
        getPatient();
        ArrayList<Appointment> result = new ArrayList<>();
        for (Appointment appointment : allAppointments()) {
            if (appointment.getPatientId().equals(patientId)) {
                result.add(appointment);
            }
        }
        return result;
    }

    private Appointment ownAppointment(String id) throws IOException {
        for (Appointment appointment : getAppointments()) {
            if (appointment.getId().equals(id)) {
                return appointment;
            }
        }
        throw new IllegalArgumentException("Select one of your own appointments.");
    }

    private void canChange(Appointment appointment) throws IOException {
        if (!appointment.isActive()) {
            throw new IllegalArgumentException("Only Booked or Rescheduled appointments can be changed.");
        }
        if (!appointment.getDateTime().isAfter(now())) {
            throw new IllegalArgumentException("Past or started appointments cannot be changed.");
        }
        for (String[] row : store.read("consultations.txt", 12)) {
            if (row[1].equals(appointment.getId())) {
                throw new IllegalArgumentException("The doctor has already saved a consultation for this visit.");
            }
        }
    }

    private boolean isFree(String doctorId, LocalDateTime start, String ignoredId, ArrayList<Appointment> appointments) {
        LocalDateTime end = start.plusMinutes(SLOT_MINUTES);
        for (Appointment appointment : appointments) {
            if (appointment.getId().equals(ignoredId) || appointment.getStatus().equals("Cancelled")) {
                continue;
            }
            if (appointment.getDoctorId().equals(doctorId) || appointment.getPatientId().equals(patientId)) {
                LocalDateTime booked = appointment.getDateTime();
                if (start.isBefore(booked.plusMinutes(SLOT_MINUTES)) && booked.isBefore(end)) {
                    return false;
                }
            }
        }
        return true;
    }

    public ArrayList<DoctorSlot> availableSlots(LocalDate date) throws IOException {
        return availableSlots(date, "");
    }

    private ArrayList<DoctorSlot> availableSlots(LocalDate date, String ignoredId) throws IOException {
        getPatient();
        if (date.isBefore(today())) {
            throw new IllegalArgumentException("Choose today or a future date.");
        }
        ArrayList<DoctorSlot> result = new ArrayList<>();
        ArrayList<String[]> users = store.read("ganigani_users.txt", 6);
        ArrayList<Appointment> appointments = allAppointments();
        for (String[] shift : store.read("ganigani_shiftroster.txt", 4)) {
            addShiftSlots(result, date, shift, users, appointments, ignoredId);
        }
        return result;
    }

    private void addShiftSlots(ArrayList<DoctorSlot> result, LocalDate date, String[] shift, ArrayList<String[]> users, ArrayList<Appointment> appointments, String ignoredId) throws IOException {
        DayOfWeek day;
        LocalTime start;
        LocalTime end;
        try {
            day = DayOfWeek.valueOf(shift[1]);
            start = LocalTime.parse(shift[2]);
            end = LocalTime.parse(shift[3]);
            if (!end.isAfter(start)) {
                throw new IllegalArgumentException("Shift end must follow start.");
            }
        } catch (DateTimeException | IllegalArgumentException ex) {
            throw new IOException("Invalid shift for " + shift[0]);
        }
        if (day != date.getDayOfWeek()) {
            return;
        }
        String[] doctor = null;
        for (String[] user : users) {
            if (user[0].equals(shift[0]) && user[1].equals("Doctor")) {
                doctor = user;
            }
        }
        if (doctor == null) {
            return;
        }
        for (LocalDateTime time = date.atTime(start); !time.plusMinutes(SLOT_MINUTES).isAfter(date.atTime(end)); time = time.plusMinutes(SLOT_MINUTES)) {
            if (time.isAfter(now())
                    && isFree(doctor[0], time, ignoredId, appointments)
                    && !hasSlot(result, doctor[0], time)) {
                result.add(new DoctorSlot(doctor[0], doctor[2], doctor.length == 9 ? doctor[6] : "Not assigned", time));
            }
        }
    }

    private boolean hasSlot(ArrayList<DoctorSlot> slots, String doctorId, LocalDateTime time) {
        for (DoctorSlot slot : slots) {
            if (slot.getDoctorId().equals(doctorId) && slot.getDateTime().equals(time)) {
                return true;
            }
        }
        return false;
    }

    private void checkSlot(String doctorId, LocalDateTime time, String ignoredId) throws IOException {
        for (DoctorSlot slot : availableSlots(time.toLocalDate(), ignoredId)) {
            if (slot.getDoctorId().equals(doctorId) && slot.getDateTime().equals(time)) {
                return;
            }
        }
        throw new IllegalArgumentException("That slot is unavailable. Refresh slots and choose another time.");
    }

    public String book(String doctorId, LocalDateTime time) throws IOException {
        checkSlot(doctorId, time, "");
        ArrayList<String[]> rows = store.read("ganigani_appointments.txt", 5);
        String id = store.nextId(rows, "A");
        rows.add(new String[] {
            id, patientId, doctorId, time.toString(), "Booked"
        });
        store.write("ganigani_appointments.txt", rows);
        return id;
    }

    public void reschedule(String id, String doctorId, LocalDateTime time) throws IOException {
        Appointment appointment = ownAppointment(id);
        canChange(appointment);
        if (!appointment.getDoctorId().equals(doctorId)) {
            throw new IllegalArgumentException("Choose a new slot with the same doctor, or cancel and make a new booking.");
        }
        if (appointment.getDateTime().equals(time)) {
            throw new IllegalArgumentException("Choose a different appointment time.");
        }
        checkSlot(doctorId, time, id);
        appointment.reschedule(time);
        saveAppointment(appointment);
    }

    public void cancel(String id) throws IOException {
        Appointment appointment = ownAppointment(id);
        canChange(appointment);
        appointment.cancel();
        saveAppointment(appointment);
    }

    private void saveAppointment(Appointment appointment) throws IOException {
        ArrayList<String[]> rows = store.read("ganigani_appointments.txt", 5);
        boolean found = false;
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i)[0].equals(appointment.getId())) {
                rows.set(i, appointment.toRow());
                found = true;
            }
        }
        if (!found) {
            throw new IllegalArgumentException("Appointment no longer exists.");
        }
        store.write("ganigani_appointments.txt", rows);
    }

    private ArrayList<String[]> personalRows(String filename, int columns, int patientColumn) throws IOException {
        getPatient();
        ArrayList<String[]> result = new ArrayList<>();
        for (String[] row : store.read(filename, columns)) {
            if (row[patientColumn].equals(patientId)) {
                result.add(row);
            }
        }
        return result;
    }

    public ArrayList<String[]> getConsultations() throws IOException {
        return personalRows("consultations.txt", 12, 2);
    }

    public ArrayList<String[]> getPrescriptions() throws IOException {
        return personalRows("prescriptions.txt", 11, 3);
    }

    public ArrayList<String[]> getRequests() throws IOException {
        return personalRows("requests.txt", 11, 2);
    }

    public ArrayList<String[]> getBills() throws IOException {
        return personalRows("ganigani_billing.txt", 9, 2);
    }

    public ArrayList<String[]> getFeedback() throws IOException {
        return personalRows("ganigani_feedback.txt", 8, 2);
    }

    public void saveFeedback(String appointmentId, int doctorRating, int clinicRating, String comment) throws IOException {
        Appointment appointment = ownAppointment(appointmentId);
        if (!appointment.getStatus().equals("Completed")) {
            throw new IllegalArgumentException("Feedback is available after a completed visit.");
        }
        if (doctorRating < 1 || doctorRating > 5 || clinicRating < 1 || clinicRating > 5) {
            throw new IllegalArgumentException("Rating must be from 1 to 5.");
        }
        comment = Validation.text(comment, "Comment", 500);
        ArrayList<String[]> rows = store.read("ganigani_feedback.txt", 8);
        String[] saved = null;
        for (String[] row : rows) {
            if (row[1].equals(appointmentId) && row[2].equals(patientId)) {
                saved = row;
            }
        }
        if (saved == null) {
            saved = new String[] {
                store.nextId(rows, "F"), appointmentId, patientId, appointment.getDoctorId(), "", "", "", ""
            };
            rows.add(saved);
        }
        saved[4] = String.valueOf(doctorRating);
        saved[5] = String.valueOf(clinicRating);
        saved[6] = comment;
        saved[7] = now().toString();
        store.write("ganigani_feedback.txt", rows);
    }

    public ArrayList<Notification> getNotifications() throws IOException {
        ArrayList<Notification> result = new ArrayList<>();
        ArrayList<String[]> feedback = getFeedback();
        for (Appointment appointment : getAppointments()) {
            if (appointment.isActive()
                    && appointment.getDateTime().isAfter(now())
                    && !appointment.getDateTime().isAfter(now().plusHours(24))) {
                result.add(new AppointmentReminder(appointment.getId(), "Visit with " + doctorName(appointment.getDoctorId()) + " at " + appointment.getDateTime()));
            }
            if (appointment.getStatus().equals("Completed")) {
                boolean found = false;
                for (String[] row : feedback) {
                    if (row[1].equals(appointment.getId())) {
                        found = true;
                    }
                }
                if (!found) {
                    result.add(new FeedbackPrompt(appointment.getId(), "You can rate your completed visit with " + doctorName(appointment.getDoctorId()) + "."));
                }
            }
        }
        return result;
    }

    public String printReceipt(String billId) throws IOException {
        String[] selected = null;
        for (String[] row : getBills()) {
            if (row[0].equals(billId)) {
                selected = row;
            }
        }
        if (selected == null) {
            throw new IllegalArgumentException("Select one of your own bills.");
        }
        if (!billId.matches("[A-Za-z0-9_-]+")) {
            throw new IllegalArgumentException("Invalid bill ID.");
        }
        File folder = new File(store.getDirectory().toFile().getParentFile(), "receipts");
        if (!folder.isDirectory() && !folder.mkdirs()) {
            throw new IOException("Cannot create the receipts folder.");
        }
        File receipt = new File(folder, billId + ".txt");
        Patient patient = getPatient();
        try (FileWriter writer = new FileWriter(receipt)) {
            writer.write("GANI GANI HOSPITAL - RECEIPT\n");
            writer.write("Bill: " + selected[0] + "\nAppointment: " + selected[1] + "\nPatient: " + patient.getName() + " (" + patientId + ")\n");
            writer.write("Grade: " + selected[8] + "\n");
            String[] labels = {
                "Base rate", "Check-up fee", "Grade surcharge", "Insurance discount", "Final amount"
            };
            for (int i = 0; i < labels.length; i++) {
                writer.write(labels[i] + ": MYR " + String.format(Locale.US, "%.2f", Double.parseDouble(selected[i + 3])) + "\n");
            }
            writer.write("This is a bill summary. Payment is not recorded by this system.\n");
        }
        return receipt.getAbsolutePath();
    }

    public ArrayList<String[]> getDepartments() throws IOException {
        return store.read("ganigani_departments.txt", 3);
    }

    public ArrayList<String[]> getDoctors(String departmentId) throws IOException {
        ArrayList<String[]> doctors = new ArrayList<>();
        for (String[] row : store.read("ganigani_users.txt", 6)) {
            if (row[1].equals("Doctor") && row.length == 9 && row[7].equals(departmentId)) {
                doctors.add(row);
            }
        }
        return doctors;
    }

    public String getDoctorDepartment(String doctorId) throws IOException {
        for (String[] row : store.read("ganigani_users.txt", 6)) {
            if (row[0].equals(doctorId) && row[1].equals("Doctor") && row.length == 9) {
                return row[7];
            }
        }
        throw new IllegalArgumentException("Doctor department is not assigned.");
    }

    public ArrayList<DoctorSlot> getAvailableSlots(String doctorId, LocalDate date) throws IOException {
        ArrayList<DoctorSlot> slots = new ArrayList<>();
        for (DoctorSlot slot : availableSlots(date)) {
            if (slot.getDoctorId().equals(doctorId)) {
                slots.add(slot);
            }
        }
        return slots;
    }

}
