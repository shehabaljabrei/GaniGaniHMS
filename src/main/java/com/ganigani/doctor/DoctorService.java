package com.ganigani.doctor;

import java.util.Locale;
import com.ganigani.hms.model.CheckupType;
import com.ganigani.hms.model.Billing;
import com.ganigani.hms.util.TextStore;
import com.ganigani.hms.service.ManagerService;
import com.ganigani.hms.integration.SharedClinicalData;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.ArrayList;

public class DoctorService {
    private DoctorStore store;
    private String doctorId;

    public DoctorService(DoctorStore store, String doctorId) throws IOException {
        this.store = store;
        this.doctorId = doctorId;
        getDoctor();
    }

    public Doctor getDoctor() throws IOException {
        for (Doctor doctor : store.loadDoctors()) {
            if (doctor.getId().equals(doctorId)) {
                return doctor;
            }
        }
        throw new IllegalArgumentException("Doctor ID not found: " + doctorId);
    }

    public ArrayList<Appointment> getAppointments() throws IOException {
        ArrayList<Appointment> result = new ArrayList<Appointment>();
        for (Appointment appointment : store.loadAppointments()) {
            if (appointment.getDoctorId().equals(doctorId)) {
                result.add(appointment);
            }
        }
        return result;
    }

    public Appointment getAppointment(String id) throws IOException {
        for (Appointment appointment : getAppointments()) {
            if (appointment.getId().equals(id)) {
                return appointment;
            }
        }
        throw new IllegalArgumentException("Appointment not found for this doctor.");
    }

    public Appointment requireBooked(String id) throws IOException {
        Appointment appointment = getAppointment(id);
        if (!appointment.isBooked()) {
            throw new IllegalArgumentException("Please select a booked appointment.");
        }
        return appointment;
    }

    public ArrayList<Consultation> getConsultations() throws IOException {
        ArrayList<Consultation> result = new ArrayList<Consultation>();
        for (Consultation record : store.loadConsultations()) {
            if (record.getDoctorId().equals(doctorId)) {
                result.add(record);
            }
        }
        return result;
    }

    public Consultation findConsultation(String appointmentId) throws IOException {
        getAppointment(appointmentId);
        for (Consultation record : getConsultations()) {
            if (record.getAppointmentId().equals(appointmentId)) {
                return record;
            }
        }
        return null;
    }

    private String nextId(ArrayList<String> ids, String prefix) {
        int maximum = 0;
        for (String id : ids) {
            if (id.startsWith(prefix)) {
                try {
                    maximum = Math.max(maximum, Integer.parseInt(id.substring(prefix.length())));
                } catch (NumberFormatException ex) {
                    throw new IllegalArgumentException("Unable to create a new record ID.");
                }
            }
        }
        return prefix + String.format("%03d", maximum + 1);
    }

    public Consultation saveConsultation(String appointmentId, String temperature, String pulse, String systolic, String diastolic, String notes, String checkupTypeId) throws IOException {
        Appointment appointment = requireBooked(appointmentId);
        if (LocalDate.parse(appointment.getDate()).isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("You can only consult today or past appointments.");
        }
        boolean foundType = false;
        for (CheckupType type : getCheckupTypes()) {
            if (type.getTypeId().equals(checkupTypeId)) {
                foundType = true;
            }
        }
        if (!foundType) {
            throw new IllegalArgumentException("Choose an existing check-up type.");
        }
        double temp = Validation.decimal(temperature, "Temperature", 20, 50);
        int heartRate = Validation.integer(pulse, "Heart rate", 1, 300);
        int upper = Validation.integer(systolic, "Systolic pressure", 1, 300);
        int lower = Validation.integer(diastolic, "Diastolic pressure", 1, 250);
        Validation.bloodPressure(upper, lower);
        String checkedNotes = Validation.text(notes, "Consultation notes");
        ArrayList<Consultation> records = store.loadConsultations();
        ArrayList<String> ids = new ArrayList<String>();
        int existingIndex = -1;
        for (int i = 0; i < records.size(); i++) {
            Consultation current = records.get(i);
            ids.add(current.getId());
            if (current.getAppointmentId().equals(appointmentId)) {
                if (!current.getDoctorId().equals(doctorId) || !current.getPatientId().equals(appointment.getPatientId())) {
                    throw new IllegalArgumentException("Unable to load this consultation.");
                }
                if (existingIndex != -1) {
                    throw new IllegalArgumentException("A consultation already exists for this appointment.");
                }
                existingIndex = i;
            }
        }
        String id = existingIndex == -1 ? nextId(ids, "C") : records.get(existingIndex).getId();
        // Keep the consultation ID when updating; the date is the last save time.
        Consultation record = new Consultation(id, appointmentId, appointment.getPatientId(), doctorId, LocalDateTime.now().withNano(0).toString(), temp, heartRate, upper, lower, checkedNotes, checkupTypeId, Consultation.getVitalStatus(temp, heartRate, upper));
        if (existingIndex == -1) {
            records.add(record);
        } else {
            records.set(existingIndex, record);
        }
        store.saveConsultations(records);
        return record;
    }

    public void completeAppointment(String appointmentId) throws IOException {
        requireBooked(appointmentId);
        if (findConsultation(appointmentId) == null) {
            throw new IllegalArgumentException("Save a consultation before completing the appointment.");
        }
        Path directory = Paths.get(store.getPath());
        TextStore data = new TextStore(directory);
        ManagerService billing = new ManagerService(data, new SharedClinicalData(directory));
        Billing bill = billing.prepareBill(appointmentId, false);
        ArrayList<Appointment> appointments = store.loadAppointments();
        billing.savePreparedBill(bill);
        for (Appointment appointment : appointments) {
            if (appointment.getId().equals(appointmentId)) {
                appointment.complete();
            }
        }
        store.saveAppointments(appointments);
    }

    public ArrayList<Prescription> getPrescriptions() throws IOException {
        ArrayList<Prescription> result = new ArrayList<Prescription>();
        for (Prescription prescription : store.loadPrescriptions()) {
            if (prescription.getDoctorId().equals(doctorId)) {
                result.add(prescription);
            }
        }
        return result;
    }

    public Prescription issuePrescription(String appointmentId, String medicine, String dosage, String frequency, String duration, String instructions) throws IOException {
        Appointment appointment = requireBooked(appointmentId);
        Consultation consultation = findConsultation(appointmentId);
        if (consultation == null) {
            throw new IllegalArgumentException("Save the consultation before issuing a prescription.");
        }
        medicine = Validation.text(medicine, "Medicine");
        dosage = Validation.text(dosage, "Dosage");
        frequency = Validation.text(frequency, "Frequency");
        duration = Validation.text(duration, "Duration");
        instructions = Validation.text(instructions, "Instructions");
        ArrayList<Prescription> records = store.loadPrescriptions();
        ArrayList<String> ids = new ArrayList<String>();
        for (Prescription p : records) {
            ids.add(p.getId());
            if (p.getAppointmentId().equals(appointmentId) && p.getMedicine().equalsIgnoreCase(medicine)) {
                throw new IllegalArgumentException("This medicine is already added.");
            }
        }
        Prescription prescription = new Prescription(nextId(ids, "P"), consultation.getId(), appointmentId, appointment.getPatientId(), doctorId, LocalDateTime.now().withNano(0).toString(), medicine, dosage, frequency, duration, instructions);
        records.add(prescription);
        store.savePrescriptions(records);
        return prescription;
    }

    public ArrayList<MedicalRequest> getRequests() throws IOException {
        ArrayList<MedicalRequest> result = new ArrayList<MedicalRequest>();
        for (MedicalRequest request : store.loadRequests()) {
            if (request.getDoctorId().equals(doctorId)) {
                result.add(request);
            }
        }
        return result;
    }

    public MedicalRequest createRequest(String appointmentId, String type, String reason, String priority) throws IOException {
        Appointment appointment = requireBooked(appointmentId);
        reason = Validation.text(reason, "Reason / test details");
        priority = Validation.priority(priority);
        ArrayList<MedicalRequest> records = store.loadRequests();
        ArrayList<String> ids = new ArrayList<String>();
        for (MedicalRequest request : records) {
            ids.add(request.getId());
            if (request.getAppointmentId().equals(appointmentId)
                    && request.getRequestType().equals(type)
                    && request.getReason().equalsIgnoreCase(reason)
                    && !request.getStatus().equals("Cancelled")) {
                throw new IllegalArgumentException("This request already exists.");
            }
        }
        String id = nextId(ids, "R");
        String date = LocalDateTime.now().withNano(0).toString();
        MedicalRequest request;
        if (type.equals("Lab Test")) {
            request = new LabRequest(id, appointmentId, appointment.getPatientId(), doctorId, date, reason, "Pending", "-", "-", priority);
        } else if (type.equals("X-Ray")) {
            request = new XrayRequest(id, appointmentId, appointment.getPatientId(), doctorId, date, reason, "Pending", "-", "-", priority);
        } else if (type.equals("Imaging")) {
            request = new ImagingRequest(id, appointmentId, appointment.getPatientId(), doctorId, date, reason, "Pending", "-", "-", priority);
        } else {
            throw new IllegalArgumentException("Choose Lab Test, X-Ray or Imaging.");
        }
        records.add(request);
        store.saveRequests(records);
        return request;
    }

    public void recordResult(String requestId, String result) throws IOException {
        ArrayList<MedicalRequest> records = store.loadRequests();
        for (MedicalRequest request : records) {
            if (request.getId().equals(requestId) && request.getDoctorId().equals(doctorId)) {
                Appointment appointment = getAppointment(request.getAppointmentId());
                if (appointment.getStatus().equals("Cancelled")) {
                    throw new IllegalArgumentException("Cannot record results for a cancelled appointment.");
                }
                request.recordResult(result);
                store.saveRequests(records);
                return;
            }
        }
        throw new IllegalArgumentException("Request not found for this doctor.");
    }

    public void cancelRequest(String requestId) throws IOException {
        ArrayList<MedicalRequest> records = store.loadRequests();
        for (MedicalRequest request : records) {
            if (request.getId().equals(requestId) && request.getDoctorId().equals(doctorId)) {
                request.cancel();
                store.saveRequests(records);
                return;
            }
        }
        throw new IllegalArgumentException("Request not found for this doctor.");
    }

    public void updateProfile(String name, String email, String phone) throws IOException {
        ArrayList<Doctor> records = store.loadDoctors();
        for (Doctor doctor : records) {
            if (doctor.getId().equals(doctorId)) {
                doctor.updateProfile(name, email, phone);
                store.saveDoctors(records);
                return;
            }
        }
        throw new IllegalArgumentException("Doctor no longer exists.");
    }

    public ArrayList<CheckupType> getCheckupTypes() throws IOException {
        ArrayList<CheckupType> result = new ArrayList<>();
        TextStore data = new TextStore(Paths.get(store.getPath()));
        for (String[] row : data.read("ganigani_checkuptypes.txt", 3)) {
            result.add(CheckupType.fromRow(row));
        }
        return result;
    }

    public ArrayList<String[]> getFeedback() throws IOException {
        ArrayList<String[]> result = new ArrayList<>();
        TextStore data = new TextStore(Paths.get(store.getPath()));
        for (String[] row : data.read("ganigani_feedback.txt", 8)) {
            if (row[3].equals(doctorId)) {
                result.add(row);
            }
        }
        return result;
    }

    public ArrayList<Appointment> getAppointments(String date, String status, String search) throws IOException {
        ArrayList<Appointment> result = new ArrayList<>();
        search = search.trim().toLowerCase(Locale.ROOT);
        for (Appointment appointment : getAppointments()) {
            boolean sameDate = appointment.getDate().equals(date);
            boolean sameStatus = status.equals("All") || appointment.getStatus().equalsIgnoreCase(status);
            boolean samePatient = appointment.getPatientName().toLowerCase(Locale.ROOT).contains(search)
                    || appointment.getPatientId().toLowerCase(Locale.ROOT).contains(search);
            if (sameDate && sameStatus && samePatient) {
                result.add(appointment);
            }
        }
        return result;
    }

    public ArrayList<Consultation> getPatientHistory(String appointmentId) throws IOException {
        Appointment appointment = getAppointment(appointmentId);
        ArrayList<Consultation> history = new ArrayList<>();
        for (Consultation record : store.loadConsultations()) {
            if (record.getPatientId().equals(appointment.getPatientId())
                    && !record.getAppointmentId().equals(appointmentId)) {
                history.add(record);
            }
        }
        return history;
    }

}
