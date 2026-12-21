package com.ganigani.hms.integration;

import com.ganigani.hms.util.*;
import com.ganigani.doctor.*;
import java.util.*;
import java.nio.file.*;
import java.io.IOException;

public class AdminOperations {
    private static Path folder() {
        return Paths.get(System.getProperty("hms.dataDir", "data"));
    }

    private static TextStore store() throws IOException {
        return new TextStore(folder());
    }

    public static String[] user(String id) throws IOException {
        for (String[] row : store().read("ganigani_users.txt", 6)) {
            if (row[0].equals(id)) {
                return row;
            }
        }
        throw new IllegalArgumentException("User not found: " + id);
    }

    public static void saveUser(String id, String role, String name, String email, String password, String contact) throws IOException {
        name = com.ganigani.doctor.Validation.text(name, "Name");
        email = com.ganigani.doctor.Validation.email(email);
        password = com.ganigani.doctor.Validation.text(password, "Password");
        contact = com.ganigani.doctor.Validation.phone(contact);
        if (!role.equals("AdminStaff")
                && !role.equals("MedicalManager")
                && !role.equals("Doctor")
                && !role.equals("Patient")) {
            throw new IllegalArgumentException("Unknown role.");
        }
        List<String[]> rows = store().read("ganigani_users.txt", 6);
        String[] target = null;
        for (String[] row : rows) {
            if (row[0].equals(id)) {
                target = row;
            } else if (row[3].equalsIgnoreCase(email)) {
                throw new IllegalArgumentException("Email already exists.");
            }
        }
        if (target != null && !target[1].equals(role)) {
            throw new IllegalArgumentException("You cannot change this account's role because other records use it.");
        }
        if (target == null) {
            target = role.equals("Doctor") || role.equals("Patient") ? new String[9] : new String[6];
            for (int i = 0; i < target.length; i++) {
                target[i] = "-";
            }
            target[0] = id;
            target[1] = role;
            rows.add(target);
        }
        target[2] = name;
        target[3] = email;
        target[4] = password;
        target[5] = contact;
        store().write("ganigani_users.txt", rows);
    }

    public static void deleteUser(String id) throws IOException {
        TextStore data = store();
        String[][] refs = {
            {
                "ganigani_appointments.txt", "5", "1", "2"
            }, {
                "ganigani_assignments.txt", "2", "0", "1"
            }, {
                "ganigani_shiftroster.txt", "4", "0"
            }
        };
        for (String[] ref : refs) {
            for (String[] row : data.read(ref[0], Integer.parseInt(ref[1]))) {
                for (int i = 2; i < ref.length; i++) {
                    if (row[Integer.parseInt(ref[i])].equals(id)) {
                        throw new IllegalArgumentException("User is referenced by " + ref[0] + "; keep this account so its linked records stay available.");
                    }
                }
            }
        }
        List<String[]> rows = data.read("ganigani_users.txt", 6);
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i)[0].equals(id)) {
                rows.remove(i);
                data.write("ganigani_users.txt", rows);
                return;
            }
        }
        throw new IllegalArgumentException("User not found.");
    }

    public static void assign(String doctorId, String managerId) throws IOException {
        if (doctorId == null || managerId == null) {
            throw new IllegalArgumentException("Select a doctor and manager.");
        }
        if (!user(doctorId)[1].equals("Doctor") || !user(managerId)[1].equals("MedicalManager")) {
            throw new IllegalArgumentException("Invalid roles.");
        }
        upsert("ganigani_assignments.txt", doctorId + "|" + managerId);
    }

    public static void upsert(String file, String line) {
        String[] fields = line.split("\\|", -1);
        int expected = file.equals("ganigani_assignments.txt") ? 2 : 3;
        if (fields.length != expected) {
            throw new IllegalArgumentException("Do not use | inside fields.");
        }
        for (String value : fields) {
            com.ganigani.doctor.Validation.text(value, "Value");
        }
        List<String> lines = FileManager.readLines(file);
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).split("\\|", -1)[0].equals(fields[0])) {
                lines.set(i, line);
                FileManager.overwrite(file, lines);
                return;
            }
        }
        lines.add(line);
        FileManager.overwrite(file, lines);
    }

    public static void saveLinks(String id, String department, String insurance) throws IOException {
        List<String[]> rows = store().read("ganigani_users.txt", 6);
        for (int i = 0; i < rows.size(); i++) {
            String[] row = rows.get(i);
            if (!row[0].equals(id.trim())) {
                continue;
            }
            if (!row[1].equals("Doctor") && !row[1].equals("Patient")) {
                throw new IllegalArgumentException("Select a doctor or patient account.");
            }
            if (row.length == 6) {
                row = Arrays.copyOf(row, 9);
                row[6] = "-";
                row[7] = "-";
                row[8] = "-";
                rows.set(i, row);
            }
            if (row[1].equals("Doctor")) {
                boolean found = false;
                for (String[] d : store().read("ganigani_departments.txt", 3)) {
                    if (d[0].equals(department.trim())) {
                        row[7] = d[0];
                        row[6] = d[2];
                        found = true;
                    }
                }
                if (!found) {
                    throw new IllegalArgumentException("Department ID does not exist.");
                }
            } else {
                insurance = insurance.trim();
                boolean found = insurance.equals("SELF");
                for (String[] p : store().read("ganigani_insurance.txt", 3)) {
                    if (p[0].equals(insurance)) {
                        found = true;
                    }
                }
                if (!found) {
                    throw new IllegalArgumentException("Use an existing provider name or SELF.");
                }
                row[7] = insurance;
            }
            store().write("ganigani_users.txt", rows);
            return;
        }
        throw new IllegalArgumentException("User not found.");
    }

    public static void allocate(String requestId, String assetId) throws IOException {
        if (requestId == null || assetId == null) {
            throw new IllegalArgumentException("Select a pending request and available facility.");
        }
        String[] facility = null;
        for (String[] asset : store().read("ganigani_assets.txt", 5)) {
            if (asset[0].equals(assetId)) {
                facility = asset;
            }
        }
        if (facility == null || !facility[3].equals("Available")) {
            throw new IllegalArgumentException("Facility is not available.");
        }
        SharedDoctorStore data = new SharedDoctorStore(folder());
        ArrayList<MedicalRequest> requests = data.loadRequests();
        for (int i = 0; i < requests.size(); i++) {
            MedicalRequest r = requests.get(i);
            if (!r.getId().equals(requestId)) {
                continue;
            }
            if (!r.getStatus().equals("Pending")) {
                throw new IllegalArgumentException("Request is no longer pending.");
            }
            String expected = r.getRequestType().equals("Lab Test") ? "Lab" : "XrayRoom";
            if (!facility[1].equals(expected)) {
                throw new IllegalArgumentException("Choose a " + expected + " facility for this request.");
            }
            MedicalRequest allocated;
            if (r.getRequestType().equals("Lab Test")) {
                allocated = new LabRequest(r.getId(), r.getAppointmentId(), r.getPatientId(), r.getDoctorId(), r.getDate(), r.getReason(), "Allocated", facility[0] + " - " + facility[2], "-", r.getPriority());
            } else if (r.getRequestType().equals("X-Ray")) {
                allocated = new XrayRequest(r.getId(), r.getAppointmentId(), r.getPatientId(), r.getDoctorId(), r.getDate(), r.getReason(), "Allocated", facility[0] + " - " + facility[2], "-", r.getPriority());
            } else {
                allocated = new ImagingRequest(r.getId(), r.getAppointmentId(), r.getPatientId(), r.getDoctorId(), r.getDate(), r.getReason(), "Allocated", facility[0] + " - " + facility[2], "-", r.getPriority());
            }
            requests.set(i, allocated);
            data.saveRequests(requests);
            return;
        }
        throw new IllegalArgumentException("Request not found.");
    }
}
