package com.ganigani.hms.service;

import com.ganigani.doctor.Consultation;
import com.ganigani.hms.model.*;
import com.ganigani.hms.util.*;
import com.ganigani.hms.integration.*;
import java.util.*;
import java.io.*;

public class ManagerService {
    private TextStore store;
    private ClinicalDataProvider clinical;

    public ManagerService(TextStore store, ClinicalDataProvider clinical) {
        this.store = store;
        this.clinical = clinical;
    }

    public List<String[]> users() throws IOException {
        return store.read("ganigani_users.txt", 6);
    }

    public List<String[]> appointments() throws IOException {
        return store.read("ganigani_appointments.txt", 5);
    }

    public List<String[]> bills() throws IOException {
        return store.read("ganigani_billing.txt", 9);
    }

    public List<Department> departments() throws IOException {
        List<Department> result = new ArrayList<>();
        for (String[] r : store.read("ganigani_departments.txt", 3)) {
            List<String> ids = new ArrayList<>();
            for (String[] u : users()) {
                if (u[1].equals("Doctor") && r[0].equals(clinical.departmentForDoctor(u[0]))) {
                    ids.add(u[0]);
                }
            }
            result.add(new Department(r[0], r[1], r[2], ids));
        }
        return result;
    }

    public void saveDepartment(Department d) throws IOException {
        List<String[]> rows = store.read("ganigani_departments.txt", 3);
        boolean found = false;
        for (int i = 0; i < rows.size(); i++) {
            String[] r = rows.get(i);
            if (!r[0].equals(d.getDeptId()) && r[1].equalsIgnoreCase(d.getDeptName())) {
                throw new IllegalArgumentException("Department name already exists.");
            }
            if (r[0].equals(d.getDeptId())) {
                rows.set(i, d.toLine().split("\\|", -1));
                found = true;
            }
        }
        if (!found) {
            rows.add(d.toLine().split("\\|", -1));
        }
        store.write("ganigani_departments.txt", rows);
    }

    public void deleteDepartment(String id) throws IOException {
        for (Department d : departments()) {
            if (d.getDeptId().equals(id) && !d.getDoctorIds().isEmpty()) {
                throw new IllegalArgumentException("Reassign department doctors before deletion.");
            }
        }
        for (String[] r : store.read("ganigani_rates.txt", 3)) {
            if (r[0].equals(id)) {
                throw new IllegalArgumentException("Ask Admin to remove the department rate first.");
            }
        }
        List<String[]> rows = store.read("ganigani_departments.txt", 3);
        boolean removed = false;
        for (int i = rows.size() - 1; i >= 0; i--) {
            if (rows.get(i)[0].equals(id)) {
                rows.remove(i);
                removed = true;
            }
        }
        if (!removed) {
            throw new IllegalArgumentException("Department no longer exists.");
        }
        store.write("ganigani_departments.txt", rows);
    }

    public List<ShiftRoster> shifts() throws IOException {
        List<ShiftRoster> result = new ArrayList<>();
        for (String[] r : store.read("ganigani_shiftroster.txt", 4)) {
            result.add(ShiftRoster.from(r));
        }
        return result;
    }

    public void saveShift(ShiftRoster original, ShiftRoster next) throws IOException {
        requireRole(next.getDoctorId(), "Doctor");
        List<ShiftRoster> current = shifts();
        if (original != null && !removeShift(current, original)) {
            throw new IllegalArgumentException("Shift changed; refresh first.");
        }
        for (ShiftRoster s : current) {
            if (s.overlaps(next)) {
                throw new IllegalArgumentException("This shift overlaps an existing shift for the doctor.");
            }
        }
        current.add(next);
        if (original != null) {
            protectBookedVisits(original, current);
        }
        writeShifts(current);
    }

    public void deleteShift(ShiftRoster selected) throws IOException {
        List<ShiftRoster> current = shifts();
        if (!removeShift(current, selected)) {
            throw new IllegalArgumentException("Shift no longer exists.");
        }
        protectBookedVisits(selected, current);
        writeShifts(current);
    }
    // Keep a shift available for appointments already booked.
    private void protectBookedVisits(ShiftRoster original, List<ShiftRoster> remaining) throws IOException {
        for (String[] row : appointments()) {
            if (!row[2].equals(original.getDoctorId())) {
                continue;
            }
            if (!row[4].equals("Booked") && !row[4].equals("Rescheduled")) {
                continue;
            }
            java.time.LocalDateTime visit = java.time.LocalDateTime.parse(row[3]);
            if (!visit.isAfter(java.time.LocalDateTime.now())) {
                continue;
            }
            java.time.LocalTime start = visit.toLocalTime();
            java.time.LocalTime end = start.plusMinutes(30);
            if (visit.getDayOfWeek() != original.getDayOfWeek()) {
                continue;
            }
            if (start.isBefore(original.getStartTime()) || !start.isBefore(original.getEndTime())) {
                continue;
            }
            boolean covered = false;
            for (ShiftRoster shift : remaining) {
                if (shift.getDoctorId().equals(row[2])
                        && shift.getDayOfWeek() == visit.getDayOfWeek()
                        && !start.isBefore(shift.getStartTime())
                        && !end.isAfter(shift.getEndTime())) {
                    covered = true;
                }
            }
            if (!covered) {
                throw new IllegalArgumentException("Shift change would leave booked appointment " + row[0] + " without a doctor shift. Reschedule/cancel that visit first.");
            }
        }
    }

    private boolean removeShift(List<ShiftRoster> shifts, ShiftRoster selected) {
        boolean found = false;
        for (int i = shifts.size() - 1; i >= 0; i--) {
            if (shifts.get(i).toLine().equals(selected.toLine())) {
                shifts.remove(i);
                found = true;
            }
        }
        return found;
    }

    private void writeShifts(List<ShiftRoster> list) throws IOException {
        List<String[]> rows = new ArrayList<>();
        for (ShiftRoster s : list) {
            rows.add(s.toLine().split("\\|", -1));
        }
        store.write("ganigani_shiftroster.txt", rows);
    }

    private void requireRole(String id, String role) throws IOException {
        for (String[] u : users()) {
            if (u[0].equals(id) && u[1].equals(role)) {
                return;
            }
        }
        throw new IllegalArgumentException("Unknown " + role + ": " + id);
    }

    public void updateProfile(MedicalManager manager, String name, String email, String contact) throws IOException {
        name = Validation.field(name, "Name");
        email = Validation.email(email);
        contact = com.ganigani.patient.Validation.phone(contact);
        if (!contact.matches("[+0-9 ()-]{6,25}")) {
            throw new IllegalArgumentException("Enter a valid contact number.");
        }
        List<String[]> rows = users();
        String[] target = null;
        for (String[] r : rows) {
            if (r[0].equals(manager.getUserId()) && r[1].equals("MedicalManager")) {
                target = r;
            } else if (r[3].equalsIgnoreCase(email)) {
                throw new IllegalArgumentException("Email already used.");
            }
        }
        if (target == null) {
            throw new IllegalArgumentException("Manager account not found.");
        }
        target[2] = name;
        target[3] = email;
        target[5] = contact;
        store.write("ganigani_users.txt", rows);
        manager.setName(name);
        manager.setEmail(email);
        manager.setContactNo(contact);
    }

    public Billing createBill(String appointmentId) throws IOException {
        Billing bill = prepareBill(appointmentId, true);
        savePreparedBill(bill);
        return bill;
    }

    public Billing prepareBill(String appointmentId, boolean requireCompleted) throws IOException {
        for (String[] row : bills()) {
            if (row[1].equals(appointmentId)) {
                throw new IllegalArgumentException("This appointment already has a bill.");
            }
        }
        String[] appointment = null;
        for (String[] row : appointments()) {
            if (row[0].equals(appointmentId)) {
                appointment = row;
            }
        }
        if (appointment == null || (requireCompleted && !appointment[4].equals("Completed"))) {
            throw new IllegalArgumentException("Select a completed appointment.");
        }
        requireRole(appointment[1], "Patient");
        requireRole(appointment[2], "Doctor");
        String department = clinical.departmentForDoctor(appointment[2]);
        boolean found = false;
        for (Department item : departments()) {
            if (item.getDeptId().equals(department)) {
                found = true;
            }
        }
        if (!found) {
            throw new IllegalArgumentException("Doctor department does not exist.");
        }
        double base = -1;
        for (String[] row : store.read("ganigani_rates.txt", 3)) {
            if (row[0].equals(department)) {
                if (!row[2].equals("MYR")) {
                    throw new IllegalArgumentException("Only MYR is supported.");
                }
                base = Double.parseDouble(row[1]);
            }
        }
        if (!Double.isFinite(base) || base < 0) {
            throw new IllegalArgumentException("No valid consultation rate configured.");
        }
        String provider = clinical.insuranceForPatient(appointment[1]);
        if (provider == null) {
            throw new IllegalArgumentException("Patient insurance link is unavailable; ask Admin to update it.");
        }
        double coverage = 0;
        found = provider.isEmpty();
        for (String[] row : store.read("ganigani_insurance.txt", 3)) {
            if (row[0].equals(provider)) {
                found = true;
                double percent = Double.parseDouble(row[1]);
                if (!Double.isFinite(percent) || percent < 0 || percent > 100) {
                    throw new IllegalArgumentException("Invalid insurance percentage.");
                }
                if (!row[2].equals("true") && !row[2].equals("false")) {
                    throw new IllegalArgumentException("Invalid insurance acceptance flag.");
                }
                if (row[2].equals("true")) {
                    coverage = percent;
                }
            }
        }
        if (!found) {
            throw new IllegalArgumentException("Insurance provider is unknown.");
        }
        SharedClinicalData details = new SharedClinicalData(store.getDirectory());
        Consultation record = details.consultationFor(appointmentId);
        double assessed = clinical.assessedRate(appointmentId, base);
        double fee = details.checkupFee(record.getCheckupTypeId());
        double surcharge = SharedClinicalData.gradeSurcharge(record.getGrade());
        if (!Double.isFinite(assessed)) {
            throw new IllegalArgumentException("Invalid assessed fee.");
        }
        int maximum = 0;
        for (String[] row : bills()) {
            if (row[0].matches("B[0-9]+")) {
                maximum = Math.max(maximum, Integer.parseInt(row[0].substring(1)));
            }
        }
        return new Billing(String.format("B%04d", maximum + 1), appointmentId, appointment[1], base, fee, surcharge, coverage, record.getGrade());
    }

    public void savePreparedBill(Billing bill) throws IOException {
        List<String[]> rows = bills();
        for (String[] row : rows) {
            if (row[1].equals(bill.getAppointmentId())) {
                throw new IllegalArgumentException("This appointment already has a bill.");
            }
        }
        rows.add(bill.toLine().split("\\|", -1));
        store.write("ganigani_billing.txt", rows);
    }

    public ArrayList<CheckupType> checkupTypes() throws IOException {
        ArrayList<CheckupType> result = new ArrayList<>();
        for (String[] row : store.read("ganigani_checkuptypes.txt", 3)) {
            result.add(CheckupType.fromRow(row));
        }
        return result;
    }

    public void saveCheckupType(String id, String name, String feeText) throws IOException {
        double fee;
        try {
            fee = Double.parseDouble(feeText.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Fee must be a number greater than or equal to zero.");
        }
        List<String[]> rows = store.read("ganigani_checkuptypes.txt", 3);
        if (id.isEmpty()) {
            int maximum = 0;
            for (String[] row : rows) {
                maximum = Math.max(maximum, Integer.parseInt(row[0].substring(2)));
            }
            id = String.format("CT%03d", maximum + 1);
        }
        CheckupType type = new CheckupType(id, name, fee);
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i)[0].equals(id)) {
                rows.set(i, type.toFileString().split("\\|", -1));
                store.write("ganigani_checkuptypes.txt", rows);
                return;
            }
        }
        rows.add(type.toFileString().split("\\|", -1));
        store.write("ganigani_checkuptypes.txt", rows);
    }

    public void deleteCheckupType(String id) throws IOException {
        for (Consultation record : new SharedDoctorStore(store.getDirectory()).loadConsultations()) {
            if (record.getCheckupTypeId().equals(id)) {
                throw new IllegalArgumentException("This check-up type is used by a consultation and cannot be deleted.");
            }
        }
        List<String[]> rows = store.read("ganigani_checkuptypes.txt", 3);
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i)[0].equals(id)) {
                rows.remove(i);
                store.write("ganigani_checkuptypes.txt", rows);
                return;
            }
        }
        throw new IllegalArgumentException("Check-up type no longer exists.");
    }
}
