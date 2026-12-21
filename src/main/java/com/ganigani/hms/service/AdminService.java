package com.ganigani.hms.service;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import com.ganigani.hms.util.TextStore;
import com.ganigani.hms.model.*;
import com.ganigani.hms.integration.AdminOperations;
import com.ganigani.hms.integration.SharedDoctorStore;
import com.ganigani.doctor.MedicalRequest;
import com.ganigani.patient.PatientStore;
import com.ganigani.patient.Validation;

public class AdminService {
    private TextStore store;
    private SharedDoctorStore clinical;
    private PatientStore ids;

    public AdminService(java.nio.file.Path directory) throws IOException {
        store = new TextStore(directory);
        clinical = new SharedDoctorStore(directory);
        ids = new PatientStore(directory);
    }

    public List<String[]> users() throws IOException {
        return store.read("ganigani_users.txt", 6);
    }

    public List<String[]> assets() throws IOException {
        return store.read("ganigani_assets.txt", 5);
    }

    public List<String[]> assignments() throws IOException {
        return store.read("ganigani_assignments.txt", 2);
    }

    public List<String[]> rates() throws IOException {
        return store.read("ganigani_rates.txt", 3);
    }

    public List<String[]> insurance() throws IOException {
        return store.read("ganigani_insurance.txt", 3);
    }

    public List<String[]> departments() throws IOException {
        return store.read("ganigani_departments.txt", 3);
    }

    public List<String[]> allocations() throws IOException {
        return store.read("ganigani_allocations.txt", 5);
    }

    public ArrayList<MedicalRequest> requests() throws IOException {
        return clinical.loadRequests();
    }

    private String nextId(List<String[]> rows, String prefix) {
        return ids.nextId(new ArrayList<>(rows), prefix);
    }

    public String saveUser(String id, String role, String name, String email, String password, String phone) throws IOException {
        if (id.isEmpty()) {
            id = nextId(users(), "U");
        } else if (password.isEmpty()) {
            password = AdminOperations.user(id)[4];
        }
        password = Validation.password(password);
        AdminOperations.saveUser(id, role, name, email, password, phone);
        return id;
    }

    public void deleteUser(String id, String currentId) throws IOException {
        if (id.equals(currentId)) {
            throw new IllegalArgumentException("You cannot delete the account you are using.");
        }
        for (String[] row : allocations()) {
            if (row[1].equals(id)) {
                throw new IllegalArgumentException("Keep this patient account because it has allocation history.");
            }
        }
        for (String[] row : store.read("ganigani_feedback.txt", 8)) {
            if (row[2].equals(id) || row[3].equals(id)) {
                throw new IllegalArgumentException("Keep this account because it has feedback history.");
            }
        }
        AdminOperations.deleteUser(id);
    }

    private String[] asset(String id) throws IOException {
        for (String[] row : assets()) {
            if (row[0].equals(id)) {
                return row;
            }
        }
        throw new IllegalArgumentException("Asset does not exist.");
    }

    private int usedCapacity(String assetId) throws IOException {
        int used = 0;
        for (String[] row : allocations()) {
            if (row[2].equals(assetId) && row[3].equals("Active")) {
                used++;
            }
        }
        for (MedicalRequest request : requests()) {
            if (request.getStatus().equals("Allocated") && request.getFacility().startsWith(assetId + " - ")) {
                used++;
            }
        }
        return used;
    }

    public String saveAsset(String id, String type, String name, String status, String capacityText) throws IOException {
        name = Validation.text(name, "Asset name", 80);
        if (!type.equals("ConsultationRoom") && !type.equals("Ward") && !type.equals("Lab") && !type.equals("XrayRoom")) {
            throw new IllegalArgumentException("Unknown asset type.");
        }
        if (!status.equals("Available") && !status.equals("Occupied") && !status.equals("Maintenance")) {
            throw new IllegalArgumentException("Unknown asset status.");
        }
        int capacity;
        try {
            capacity = Integer.parseInt(capacityText.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Capacity must be a positive whole number.");
        }
        if (capacity < 1) {
            throw new IllegalArgumentException("Capacity must be a positive whole number.");
        }
        List<String[]> rows = assets();
        if (id.isEmpty()) {
            id = nextId(rows, "AS");
        } else {
            String[] old = asset(id);
            int used = usedCapacity(id);
            if (used > capacity) {
                throw new IllegalArgumentException("Capacity cannot be below the current number of allocations.");
            }
            if (used > 0 && (!type.equals(old[1]) || !status.equals(old[3]))) {
                throw new IllegalArgumentException("Release active allocations before changing type or status.");
            }
        }
        HospitalAsset saved;
        if (type.equals("ConsultationRoom")) {
            saved = new ConsultationRoom(id, name, status, capacity);
        } else if (type.equals("Ward")) {
            saved = new Ward(id, name, status, capacity);
        } else if (type.equals("Lab")) {
            saved = new Lab(id, name, status, capacity);
        } else {
            saved = new XrayRoom(id, name, status, capacity);
        }
        replace(rows, new String[] {
            saved.getAssetId(), saved.getAssetType(), saved.getName(), saved.getStatus(), String.valueOf(saved.getCapacity())
        });
        store.write("ganigani_assets.txt", rows);
        return id;
    }

    public void deleteAsset(String id) throws IOException {
        for (String[] row : allocations()) {
            if (row[2].equals(id)) {
                throw new IllegalArgumentException("Asset has allocation history; keep it and change its status if needed.");
            }
        }
        for (MedicalRequest request : requests()) {
            if (request.getFacility().startsWith(id + " - ")) {
                throw new IllegalArgumentException("Asset is linked to a medical request; keep its history.");
            }
        }
        List<String[]> rows = assets();
        boolean found = false;
        for (int i = rows.size() - 1; i >= 0; i--) {
            if (rows.get(i)[0].equals(id)) {
                rows.remove(i);
                found = true;
            }
        }
        if (!found) {
            throw new IllegalArgumentException("Asset no longer exists.");
        }
        store.write("ganigani_assets.txt", rows);
    }

    private void checkCapacity(String[] asset) throws IOException {
        if (!asset[3].equals("Available")) {
            throw new IllegalArgumentException("Asset is not marked Available.");
        }
        if (usedCapacity(asset[0]) >= Integer.parseInt(asset[4])) {
            throw new IllegalArgumentException("Asset is at capacity. Release/complete an allocation first.");
        }
    }

    public void allocateTest(String requestId, String assetId) throws IOException {
        checkCapacity(asset(assetId));
        AdminOperations.allocate(requestId, assetId);
    }

    public void allocateRoom(String patientId, String assetId) throws IOException {
        if (!AdminOperations.user(patientId)[1].equals("Patient")) {
            throw new IllegalArgumentException("Choose a patient account.");
        }
        String[] asset = asset(assetId);
        if (!asset[1].equals("Ward") && !asset[1].equals("ConsultationRoom")) {
            throw new IllegalArgumentException("Choose a ward or consultation room.");
        }
        checkCapacity(asset);
        List<String[]> rows = allocations();
        for (String[] row : rows) {
            if (row[1].equals(patientId) && row[2].equals(assetId) && row[3].equals("Active")) {
                throw new IllegalArgumentException("This patient already has an active allocation here.");
            }
        }
        rows.add(new String[] {
            nextId(rows, "AL"), patientId, assetId, "Active", LocalDateTime.now().toString()
        });
        store.write("ganigani_allocations.txt", rows);
    }

    public void releaseRoom(String id) throws IOException {
        List<String[]> rows = allocations();
        for (String[] row : rows) {
            if (row[0].equals(id)) {
                if (!row[3].equals("Active")) {
                    throw new IllegalArgumentException("Allocation is already released.");
                }
                row[3] = "Released";
                store.write("ganigani_allocations.txt", rows);
                return;
            }
        }
        throw new IllegalArgumentException("Allocation not found.");
    }

    private void replace(List<String[]> rows, String[] next) {
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i)[0].equals(next[0])) {
                rows.set(i, next);
                return;
            }
        }
        rows.add(next);
    }

    public void saveRate(String departmentId, String amount) throws IOException {
        boolean found = false;
        for (String[] row : departments()) {
            if (row[0].equals(departmentId)) {
                found = true;
            }
        }
        if (!found) {
            throw new IllegalArgumentException("Choose an existing department.");
        }
        double rate;
        try {
            if (!amount.trim().matches("[+-]?(\\d+(\\.\\d*)?|\\.\\d+)([eE][+-]?\\d+)?")) {
                throw new NumberFormatException();
            }
            rate = Double.parseDouble(amount.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Enter a valid rate.");
        }
        if (!Double.isFinite(rate) || rate < 0 || hasExtraDecimals(amount)) {
            throw new IllegalArgumentException("Rate must be non-negative with at most two decimal places.");
        }
        List<String[]> rows = rates();
        replace(rows, new String[] {
            departmentId, String.format(java.util.Locale.US, "%.2f", rate), "MYR"
        });
        store.write("ganigani_rates.txt", rows);
    }

    public void saveInsurance(String name, String percent, String accepted) throws IOException {
        name = Validation.text(name, "Provider name", 80);
        double coverage;
        try {
            if (!percent.trim().matches("[+-]?(\\d+(\\.\\d*)?|\\.\\d+)([eE][+-]?\\d+)?")) {
                throw new NumberFormatException();
            }
            coverage = Double.parseDouble(percent.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Enter a valid coverage percentage.");
        }
        if (!Double.isFinite(coverage) || coverage < 0 || coverage > 100 || hasExtraDecimals(percent)) {
            throw new IllegalArgumentException("Coverage must be 0 to 100 with at most two decimal places.");
        }
        if (!accepted.equals("true") && !accepted.equals("false")) {
            throw new IllegalArgumentException("Choose true or false.");
        }
        List<String[]> rows = insurance();
        for (String[] row : rows) {
            if (row[0].equalsIgnoreCase(name)) {
                name = row[0];
            }
        }
        replace(rows, new String[] {
            name, String.format(java.util.Locale.US, "%.2f", coverage), accepted
        });
        store.write("ganigani_insurance.txt", rows);
    }

    private boolean hasExtraDecimals(String text) {
        // (long) 1.234e2, the exponent moves the decimal point to give 123.4 so its easy to understand
        String[] parts = text.trim().toLowerCase(java.util.Locale.ROOT).split("e");
        int point = parts[0].indexOf('.');
        int decimals = point < 0 ? 0 : parts[0].length() - point - 1;
        int exponent = 0;
        if (parts.length == 2) {
            exponent = Integer.parseInt(parts[1]);
        }
        return decimals - exponent > 2;
    }
}
