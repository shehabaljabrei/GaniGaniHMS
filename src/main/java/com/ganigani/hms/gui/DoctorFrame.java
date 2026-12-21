package com.ganigani.hms.gui;

import java.time.LocalDate;
import com.ganigani.doctor.*;
import java.io.IOException;
import java.util.ArrayList;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class DoctorFrame extends JFrame {
    private DoctorService service;
    private Runnable onLogout;
    private Appointment selectedAppointment;
    private String savedConsultationFields = "";
    private String savedProfileFields = "";
    private ArrayList<Consultation> consultations;
    private ArrayList<Prescription> prescriptions;
    private ArrayList<MedicalRequest> requests;
    
    public DoctorFrame() {
        initComponents();
        applyStyle();
        ScreenSupport.configureDate(spnAppointmentDate, LocalDate.now());
        setTitle("Gani Gani Hospital - Doctor");
        setSize(1180, 720);
        setMinimumSize(new java.awt.Dimension(1040, 720));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent event) {
                logout();
            }
        });
    }

    public DoctorFrame(DoctorService service) throws IOException {
        this();
        this.service = service;
        loadCheckups();
        JTable[] tables = {
            tblAppointments, tblConsultations, tblPrescriptions, tblRequests, tblFeedback, tblPatientHistory
        };
        ScreenSupport.tables(tables);
        loadProfile();
        clearConsultation();
        refreshAll();
    }

    protected void showMessage(String message, boolean error) {
        JOptionPane.showMessageDialog(this, message, error ? "Please check" : "Doctor Module", error ? JOptionPane.ERROR_MESSAGE : JOptionPane.INFORMATION_MESSAGE);
    }

    protected boolean confirm(String message) {
        return JOptionPane.showConfirmDialog(this, message, "Confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    protected void showDetails(String title, String text) {
        JTextArea details = new JTextArea(text, 18, 65);
        details.setEditable(false);
        details.setLineWrap(true);
        details.setWrapStyleWord(true);
        details.setCaretPosition(0);
        JOptionPane.showMessageDialog(this, new JScrollPane(details), title, JOptionPane.INFORMATION_MESSAGE);
    }

    private void refreshAll() throws IOException {
        
        ScreenSupport.model(tblFeedback).setRowCount(0);
        for (String[] row : service.getFeedback()) {
            ScreenSupport.model(tblFeedback).addRow(new Object[] {
                row[0], row[1], row[4], row[5], row[6], row[7]
            });
        }
        ArrayList<Appointment> appointments = service.getAppointments();
        ArrayList<Consultation> loadedConsultations = service.getConsultations();
        ArrayList<Prescription> loadedPrescriptions = service.getPrescriptions();
        ArrayList<MedicalRequest> loadedRequests = service.getRequests();
        DefaultTableModel model = (DefaultTableModel) tblAppointments.getModel();
        model.setRowCount(0);
        for (Appointment a : service.getAppointments(ScreenSupport.readDate(spnAppointmentDate, "Appointment date").toString(), cmbAppointmentStatus.getSelectedItem().toString(), txtPatientSearch.getText())) {
            model.addRow(new Object[] {
                a.getId(), a.getPatientId(), a.getPatientName(), a.getDate(), a.getTime(), a.getStatus()
            });
        }
        consultations = loadedConsultations;
        model = (DefaultTableModel) tblConsultations.getModel();
        model.setRowCount(0);
        for (Consultation c : consultations) {
            model.addRow(new Object[] {
                c.getId(), c.getAppointmentId(), c.getPatientId(), c.getDate(), c.getTemperature(), c.getPulse(), c.getSystolic() + "/" + c.getDiastolic()
            });
        }
        prescriptions = loadedPrescriptions;
        model = (DefaultTableModel) tblPrescriptions.getModel();
        model.setRowCount(0);
        for (Prescription p : prescriptions) {
            model.addRow(new Object[] {
                p.getId(), p.getAppointmentId(), p.getPatientId(), p.getMedicine(), p.getDosage(), p.getDate()
            });
        }
        requests = loadedRequests;
        model = (DefaultTableModel) tblRequests.getModel();
        model.setRowCount(0);
        for (MedicalRequest r : requests) {
            model.addRow(new Object[] {
                r.getId(), r.getPatientId(), r.getRequestType(), r.getReason(), r.getPriority(), r.getStatus(), r.getDate(), r.getFacility()
            });
        }
        updateSummary(appointments, loadedRequests);
        if (selectedAppointment != null) {
            loadPatientHistory();
            selectedAppointment = service.getAppointment(selectedAppointment.getId());
            updateContext();
        }
        lblStatus.setText("Records refreshed.");
    }

    private String selectedId(JTable table) {
        int row = table.getSelectedRow();
        if (row == -1) {
            throw new IllegalArgumentException("Select a row first.");
        }
        return table.getValueAt(row, 0).toString();
    }

    private String currentAppointmentId() {
        if (selectedAppointment == null) {
            throw new IllegalArgumentException("Open a patient from Appointments first.");
        }
        return selectedAppointment.getId();
    }

    private String consultationFields() {
        return txtTemperature.getText() + "|" + txtPulse.getText() + "|" + txtSystolic.getText() + "|" + txtDiastolic.getText() + "|" + txtNotes.getText() + "|" + cmbCheckup.getSelectedItem();
    }

    public boolean hasUnsavedConsultation() {
        return selectedAppointment != null && !consultationFields().equals(savedConsultationFields);
    }

    private boolean hasPrescriptionDraft() {
        return !txtMedicine.getText().trim().isEmpty()
                || !txtDosage.getText().trim().isEmpty()
                || !txtFrequency.getText().trim().isEmpty()
                || !txtDuration.getText().trim().isEmpty()
                || !txtInstructions.getText().trim().isEmpty();
    }

    public boolean hasUnsavedChanges() {
        return hasUnsavedConsultation()
                || hasPrescriptionDraft()
                || !txtReason.getText().trim().isEmpty()
                || !txtResult.getText().trim().isEmpty()
                || !(txtName.getText() + "|" + txtEmail.getText() + "|" + txtPhone.getText()).equals(savedProfileFields);
    }

    private void openAppointment() throws IOException {
        String id = selectedId(tblAppointments);
        if (hasUnsavedConsultation() && !confirm("Discard the unsaved consultation changes and open this patient?")) {
            return;
        }
        if ((hasPrescriptionDraft()
                || !txtReason.getText().trim().isEmpty())
                && !confirm("Opening a patient clears the unfinished prescription and request fields. Continue?")) {
            return;
        }
        Appointment appointment = service.getAppointment(id);
        Consultation consultation = service.findConsultation(id);
        selectedAppointment = appointment;
        loadPatientHistory();
        fillConsultation(consultation);
        clearPrescription();
        txtReason.setText("");
        updateContext();
        tabDoctor.setSelectedIndex(1);
    }

    private void updateContext() {
        lblContext.setText("Patient: " + selectedAppointment.getPatientName() + " (" + selectedAppointment.getPatientId() + ")  |  Appointment: " + selectedAppointment.getId() + "  |  " + selectedAppointment.getStatus());
        lblVisitDate.setText("Appointment Date / Time: " + selectedAppointment.getDate() + "  " + selectedAppointment.getTime());
        boolean editable = selectedAppointment.isBooked();
        txtTemperature.setEditable(editable);
        txtPulse.setEditable(editable);
        txtSystolic.setEditable(editable);
        txtDiastolic.setEditable(editable);
        txtNotes.setEditable(editable);
        cmbCheckup.setEnabled(editable);
        btnSaveConsultation.setEnabled(editable);
        btnIssue.setEnabled(editable);
        btnRequest.setEnabled(editable);
        btnCompleteVisit.setEnabled(editable);
        cmbPriority.setEnabled(editable);
    }

    private void clearConsultation() {
        fillConsultation(null);
        btnSaveConsultation.setEnabled(false);
        btnIssue.setEnabled(false);
        btnRequest.setEnabled(false);
        btnCompleteVisit.setEnabled(false);
    }

    private void fillConsultation(Consultation c) {
        txtTemperature.setText(c == null ? "" : String.valueOf(c.getTemperature()));
        txtPulse.setText(c == null ? "" : String.valueOf(c.getPulse()));
        txtSystolic.setText(c == null ? "" : String.valueOf(c.getSystolic()));
        txtDiastolic.setText(c == null ? "" : String.valueOf(c.getDiastolic()));
        txtNotes.setText(c == null ? "" : c.getNotes());
        lblGrade.setText(c == null ? "Vital Status: not saved" : "Vital Status: " + c.getGrade());
        if (c != null) {
            for (int i = 0; i < cmbCheckup.getItemCount(); i++) {
                if (cmbCheckup.getItemAt(i).startsWith(c.getCheckupTypeId() + " - ")) {
                    cmbCheckup.setSelectedIndex(i);
                }
            }
        }
        savedConsultationFields = consultationFields();
    }

    private void reloadConsultation() throws IOException {
        String id = currentAppointmentId();
        if (hasUnsavedConsultation() && !confirm("Discard changes and reload the saved consultation?")) {
            return;
        }
        fillConsultation(service.findConsultation(id));
    }

    private void saveConsultation() throws IOException {
        Consultation c = service.saveConsultation(currentAppointmentId(), txtTemperature.getText(), txtPulse.getText(), txtSystolic.getText(), txtDiastolic.getText(), txtNotes.getText(), ScreenSupport.comboId(cmbCheckup));
        fillConsultation(c);
        refreshAll();
        showMessage("Consultation saved. Vital Status: " + c.getGrade(), false);
    }

    private void completeAppointment() throws IOException {
        String id;
        if (tabDoctor.getSelectedIndex() == 0) {
            id = selectedId(tblAppointments);
        } else {
            id = currentAppointmentId();
        }
        if (hasUnsavedConsultation()) {
            throw new IllegalArgumentException("Save or reload your consultation changes before completing an appointment.");
        }
        if (!confirm("Complete " + id + "? Its consultation and prescriptions will become read-only. Issue all prescriptions first.")) {
            return;
        }
        service.completeAppointment(id);
        refreshAll();
        showMessage("Appointment completed and bill created.", false);
    }

    private String consultationDescription(Consultation c) {
        return "Consultation: " + c.getId() + "\nAppointment: " + c.getAppointmentId() + "\nPatient: " + c.getPatientId() + "\nDoctor: " + c.getDoctorId() + "\nLast saved: " + c.getDate() + "\nTemperature: " + c.getTemperature() + " C\nPulse: " + c.getPulse() + " bpm\nBlood pressure: " + c.getSystolic() + "/" + c.getDiastolic() + " mmHg\nCheck-up type: " + c.getCheckupTypeId() + "\nVital Status: " + c.getGrade() + "\n\nNotes:\n" + c.getNotes();
    }

    private void viewConsultation() {
        String id = selectedId(tblConsultations);
        for (Consultation c : consultations) {
            if (c.getId().equals(id)) {
                showDetails("Consultation", consultationDescription(c));
                return;
            }
        }
    }

    private void showHistory() throws IOException {
        currentAppointmentId();
        String patientId = selectedAppointment.getPatientId();
        StringBuilder history = new StringBuilder("Records entered by this doctor for " + selectedAppointment.getPatientName() + "\n\n");
        for (Consultation c : service.getConsultations()) {
            if (c.getPatientId().equals(patientId)) {
                history.append(consultationDescription(c)).append("\n\n");
            }
        }
        history.append("PRESCRIPTIONS\n");
        for (Prescription p : service.getPrescriptions()) {
            if (p.getPatientId().equals(patientId)) {
                history.append(p.getDate()).append(" | ").append(p.getMedicine()).append(" | ").append(p.getDosage()).append(" | ").append(p.getFrequency()).append(" | ").append(p.getDuration()).append(" | ").append(p.getInstructions()).append("\n");
            }
        }
        history.append("\nTEST REQUESTS\n");
        for (MedicalRequest r : service.getRequests()) {
            if (r.getPatientId().equals(patientId)) {
                history.append(r.getId()).append(" | ").append(r.getRequestType()).append(" | ").append(r.getStatus()).append(" | ").append(r.getReason()).append(" | Result: ").append(r.getResult()).append("\n");
            }
        }
        showDetails("Patient history", history.toString());
    }

    private void clearPrescription() {
        txtMedicine.setText("");
        txtDosage.setText("");
        txtFrequency.setText("");
        txtDuration.setText("");
        txtInstructions.setText("");
    }

    private void issuePrescription() throws IOException {
        if (hasUnsavedConsultation()) {
            throw new IllegalArgumentException("Save the latest consultation changes first.");
        }
        service.issuePrescription(currentAppointmentId(), txtMedicine.getText(), txtDosage.getText(), txtFrequency.getText(), txtDuration.getText(), txtInstructions.getText());
        clearPrescription();
        refreshAll();
        showMessage("Prescription saved.", false);
    }

    private void viewPrescription() {
        String id = selectedId(tblPrescriptions);
        for (Prescription p : prescriptions) {
            if (p.getId().equals(id)) {
                showDetails("Prescription " + id, "Patient: " + p.getPatientId() + "\nAppointment: " + p.getAppointmentId() + "\nConsultation: " + p.getConsultationId() + "\nDoctor: " + p.getDoctorId() + "\nIssued: " + p.getDate() + "\n\nMedication: " + p.getMedicine() + "\nDosage: " + p.getDosage() + "\nFrequency: " + p.getFrequency() + "\nDuration: " + p.getDuration() + "\nInstructions: " + p.getInstructions());
                return;
            }
        }
    }

    private void sendRequest() throws IOException {
        service.createRequest(currentAppointmentId(), cmbType.getSelectedItem().toString(), txtReason.getText(), cmbPriority.getSelectedItem().toString());
        txtReason.setText("");
        refreshAll();
        showMessage("Test request created.", false);
    }

    private void saveResult() throws IOException {
        String id = selectedId(tblRequests);
        if (!confirm("Save this result for request " + id + " and mark the request Completed?")) {
            return;
        }
        service.recordResult(id, txtResult.getText());
        txtResult.setText("");
        refreshAll();
        showMessage("Test result saved.", false);
    }

    private void viewRequest() {
        String id = selectedId(tblRequests);
        for (MedicalRequest r : requests) {
            if (r.getId().equals(id)) {
                showDetails("Request " + id, "Type: " + r.getRequestType() + "\nPatient: " + r.getPatientId() + "\nAppointment: " + r.getAppointmentId() + "\nRequested: " + r.getDate() + "\nStatus: " + r.getStatus() + "\nFacility: " + r.getFacility() + "\nReason: " + r.getReason() + "\n\nResult: " + r.getResult());
                return;
            }
        }
    }

    private void cancelRequest() throws IOException {
        String id = selectedId(tblRequests);
        if (!confirm("Cancel pending request " + id + "?")) {
            return;
        }
        service.cancelRequest(id);
        refreshAll();
        showMessage("Request cancelled.", false);
    }

    private void loadProfile() throws IOException {
        Doctor doctor = service.getDoctor();
        lblDoctor.setText(doctor.getRole() + ": " + doctor.getName() + " (" + doctor.getId() + ")");
        lblProfileId.setText("Doctor ID: " + doctor.getId());
        lblSpecialty.setText("Specialty: " + doctor.getSpecialty());
        txtName.setText(doctor.getName());
        txtEmail.setText(doctor.getEmail());
        txtPhone.setText(doctor.getPhone());
        savedProfileFields = txtName.getText() + "|" + txtEmail.getText() + "|" + txtPhone.getText();
    }

    private void saveProfile() throws IOException {
        service.updateProfile(txtName.getText(), txtEmail.getText(), txtPhone.getText());
        loadProfile();
        showMessage("Profile saved.", false);
    }

    public DoctorFrame(String userId, Runnable onLogout) throws IOException {
        this(new DoctorService(new com.ganigani.hms.integration.SharedDoctorStore(ScreenSupport.dataDirectory()), userId));
        this.onLogout = onLogout;
    }

    private void logout() {
        if (hasUnsavedChanges() && !confirm("Discard unfinished changes and log out?")) {
            return;
        }
        dispose();
        if (onLogout != null) {
            onLogout.run();
        }
    }

    private void btnLogoutActionPerformed(java.awt.event.ActionEvent event) {//GEN-FIRST:event_btnLogoutActionPerformed
        logout();
    }//GEN-LAST:event_btnLogoutActionPerformed
    @SuppressWarnings("unchecked") // <editor-fold defaultstate="collapsed" desc="Generated Code">
    private void initComponents() {//GEN-BEGIN:initComponents

        pnlCheckupChoice = new javax.swing.JPanel();
        pnlClinicalFields = new javax.swing.JPanel();
        pnlPreviousVisits = new javax.swing.JPanel();




        btnPrescriptionTab = new javax.swing.JButton();
        btnRequestTab = new javax.swing.JButton();
        btnCompleteVisit = new javax.swing.JButton();
        btnPrescriptionTab.setText("Prescriptions");
        btnPrescriptionTab.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnPrescriptionTabActionPerformed(evt);
            }
        });
        btnRequestTab.setText("Test Requests");
        btnRequestTab.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRequestTabActionPerformed(evt);
            }
        });
        btnCompleteVisit.setText("Complete Consultation");
        btnCompleteVisit.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCompleteActionPerformed(evt);
            }
        });
        lblVisitDate = new javax.swing.JLabel();
        lblVisitDate.setText("Appointment Date / Time: \u2014");
        pnlAppointmentFilters = new javax.swing.JPanel();
        lblAppointmentDate = new javax.swing.JLabel();
        spnAppointmentDate = new javax.swing.JSpinner();
        lblAppointmentStatus = new javax.swing.JLabel();
        cmbAppointmentStatus = new javax.swing.JComboBox<String>();
        lblPatientSearch = new javax.swing.JLabel();
        txtPatientSearch = new javax.swing.JTextField();
        btnShowAppointments = new javax.swing.JButton();
        btnToday = new javax.swing.JButton();
        pnlSummary = new javax.swing.JPanel();
        lblTodayTotal = new javax.swing.JLabel();
        lblTodayCompleted = new javax.swing.JLabel();
        lblTodayBooked = new javax.swing.JLabel();
        lblPendingTests = new javax.swing.JLabel();
        lblPatientHistory = new javax.swing.JLabel();
        scrtblPatientHistory = new javax.swing.JScrollPane();
        tblPatientHistory = new javax.swing.JTable();
        lblPriority = new javax.swing.JLabel();
        cmbPriority = new javax.swing.JComboBox<String>();
        lblAppointmentDate.setText("Date:");
        spnAppointmentDate.setModel(new javax.swing.SpinnerDateModel());
        spnAppointmentDate.setEditor(new javax.swing.JSpinner.DateEditor(spnAppointmentDate, "dd/MM/yyyy"));
        lblAppointmentStatus.setText("Status:");
        cmbAppointmentStatus.setModel(new javax.swing.DefaultComboBoxModel<String>(new String[] {"All", "Booked", "Completed", "Cancelled"}));
        lblPatientSearch.setText("Search Patient:");
        btnShowAppointments.setText("Search");
        btnShowAppointments.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnShowAppointmentsActionPerformed(evt);
            }
        });
        btnToday.setText("Today");
        btnToday.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnTodayActionPerformed(evt);
            }
        });
        lblTodayTotal.setText("Today's appointments: 0");
        lblTodayCompleted.setText("Completed today: 0");
        lblTodayBooked.setText("Booked today: 0");
        lblPendingTests.setText("Pending tests: 0");
        lblPatientHistory.setText("Previous Visits");
        tblPatientHistory.setModel(new javax.swing.table.DefaultTableModel(new Object[][] {}, new String[] {"Record ID", "Date", "Doctor ID", "Vital Status", "Notes"}) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        });
        lblPriority.setText("Priority:");
        cmbPriority.setModel(new javax.swing.DefaultComboBoxModel<String>(new String[] {"Routine", "Urgent"}));
        scrtblPatientHistory.setViewportView(tblPatientHistory);
        javax.swing.GroupLayout pnlSummaryLayout = new javax.swing.GroupLayout(pnlSummary);
        pnlSummary.setLayout(pnlSummaryLayout);
        pnlSummaryLayout.setHorizontalGroup(pnlSummaryLayout.createSequentialGroup().addComponent(lblTodayTotal, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblTodayCompleted, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblTodayBooked, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblPendingTests, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE));
        pnlSummaryLayout.setVerticalGroup(pnlSummaryLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblTodayTotal, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblTodayCompleted, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblTodayBooked, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblPendingTests, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE));
        javax.swing.GroupLayout pnlAppointmentFiltersLayout = new javax.swing.GroupLayout(pnlAppointmentFilters);
        pnlAppointmentFilters.setLayout(pnlAppointmentFiltersLayout);
        pnlAppointmentFiltersLayout.setHorizontalGroup(pnlAppointmentFiltersLayout.createSequentialGroup().addComponent(lblAppointmentDate, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(spnAppointmentDate, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblAppointmentStatus, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(cmbAppointmentStatus, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblPatientSearch, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtPatientSearch, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnShowAppointments, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnToday, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE));
        pnlAppointmentFiltersLayout.setVerticalGroup(pnlAppointmentFiltersLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblAppointmentDate, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(spnAppointmentDate, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblAppointmentStatus, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(cmbAppointmentStatus, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblPatientSearch, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtPatientSearch, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnShowAppointments, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnToday, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE));
        lblTitle = new javax.swing.JLabel();
        lblDoctor = new javax.swing.JLabel();
        lblContext = new javax.swing.JLabel();
        tabDoctor = new javax.swing.JTabbedPane();
        pnlAppointments = new javax.swing.JPanel();
        lblAppointmentsHelp = new javax.swing.JLabel();
        scrtblAppointments = new javax.swing.JScrollPane();
        tblAppointments = new javax.swing.JTable();
        pnlAppointmentButtons = new javax.swing.JPanel();
        btnOpen = new javax.swing.JButton();
        btnComplete = new javax.swing.JButton();
        btnRefresh = new javax.swing.JButton();
        pnlConsultation = new javax.swing.JPanel();
        lblConsultationHelp = new javax.swing.JLabel();
        pnlVitals = new javax.swing.JPanel();
        lblTemperature = new javax.swing.JLabel();
        txtTemperature = new javax.swing.JTextField();
        lblPulse = new javax.swing.JLabel();
        txtPulse = new javax.swing.JTextField();
        pnlPressure = new javax.swing.JPanel();
        lblSystolic = new javax.swing.JLabel();
        txtSystolic = new javax.swing.JTextField();
        lblDiastolic = new javax.swing.JLabel();
        txtDiastolic = new javax.swing.JTextField();
        lblNotes = new javax.swing.JLabel();
        scrtxtNotes = new javax.swing.JScrollPane();
        txtNotes = new javax.swing.JTextArea();
        pnlConsultationButtons = new javax.swing.JPanel();
        btnSaveConsultation = new javax.swing.JButton();
        btnReloadConsultation = new javax.swing.JButton();
        btnHistory = new javax.swing.JButton();
        lblHistory = new javax.swing.JLabel();
        scrtblConsultations = new javax.swing.JScrollPane();
        tblConsultations = new javax.swing.JTable();
        btnViewConsultation = new javax.swing.JButton();
        lblCheckup = new javax.swing.JLabel();
        cmbCheckup = new javax.swing.JComboBox<String>();
        lblGrade = new javax.swing.JLabel();
        pnlPrescriptions = new javax.swing.JPanel();
        lblPrescriptionHelp = new javax.swing.JLabel();
        pnlMedicine = new javax.swing.JPanel();
        lblMedicine = new javax.swing.JLabel();
        txtMedicine = new javax.swing.JTextField();
        lblDosage = new javax.swing.JLabel();
        txtDosage = new javax.swing.JTextField();
        pnlFrequency = new javax.swing.JPanel();
        lblFrequency = new javax.swing.JLabel();
        txtFrequency = new javax.swing.JTextField();
        lblDuration = new javax.swing.JLabel();
        txtDuration = new javax.swing.JTextField();
        lblInstructions = new javax.swing.JLabel();
        scrtxtInstructions = new javax.swing.JScrollPane();
        txtInstructions = new javax.swing.JTextArea();
        pnlPrescriptionButtons = new javax.swing.JPanel();
        btnIssue = new javax.swing.JButton();
        btnClearPrescription = new javax.swing.JButton();
        scrtblPrescriptions = new javax.swing.JScrollPane();
        tblPrescriptions = new javax.swing.JTable();
        btnViewPrescription = new javax.swing.JButton();
        pnlRequests = new javax.swing.JPanel();
        lblRequestHelp = new javax.swing.JLabel();
        pnlRequestType = new javax.swing.JPanel();
        lblType = new javax.swing.JLabel();
        cmbType = new javax.swing.JComboBox<String>();
        lblReason = new javax.swing.JLabel();
        txtReason = new javax.swing.JTextField();
        btnRequest = new javax.swing.JButton();
        scrtblRequests = new javax.swing.JScrollPane();
        tblRequests = new javax.swing.JTable();
        lblResult = new javax.swing.JLabel();
        scrtxtResult = new javax.swing.JScrollPane();
        txtResult = new javax.swing.JTextArea();
        pnlResultButtons = new javax.swing.JPanel();
        btnRecordResult = new javax.swing.JButton();
        btnViewRequest = new javax.swing.JButton();
        btnCancelRequest = new javax.swing.JButton();
        pnlProfile = new javax.swing.JPanel();
        lblProfileId = new javax.swing.JLabel();
        lblSpecialty = new javax.swing.JLabel();
        lblName = new javax.swing.JLabel();
        txtName = new javax.swing.JTextField();
        lblEmail = new javax.swing.JLabel();
        txtEmail = new javax.swing.JTextField();
        lblPhone = new javax.swing.JLabel();
        txtPhone = new javax.swing.JTextField();
        pnlProfileButtons = new javax.swing.JPanel();
        btnSaveProfile = new javax.swing.JButton();
        btnReloadProfile = new javax.swing.JButton();
        lblProfileHelp = new javax.swing.JLabel();
        pnlFeedback = new javax.swing.JPanel();
        lblFeedbackHelp = new javax.swing.JLabel();
        scrtblFeedback = new javax.swing.JScrollPane();
        tblFeedback = new javax.swing.JTable();
        lblStatus = new javax.swing.JLabel();
        btnLogout = new javax.swing.JButton();
        setDefaultCloseOperation(0);
        setTitle("Gani Gani Hospital - Doctor");
        lblTitle.setText("Gani Gani Hospital Management System");
        lblDoctor.setText("Doctor");
        lblContext.setText("Choose an appointment to start a consultation.");
        lblAppointmentsHelp.setText("Choose a date, status and patient. Completed or cancelled visits can only be viewed.");
        tblAppointments.setModel(new javax.swing.table.DefaultTableModel(new Object[][] {
        }, new String[] {
            "ID", "Patient ID", "Patient", "Date", "Time", "Status"
        }) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        });
        btnOpen.setText("Start Consultation");
        btnOpen.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnOpenActionPerformed(evt);
            }
        });
        btnComplete.setText("Complete Consultation");
        btnComplete.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCompleteActionPerformed(evt);
            }
        });
        btnRefresh.setText("Refresh");
        btnRefresh.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRefreshActionPerformed(evt);
            }
        });
        lblConsultationHelp.setText("Enter vital signs and notes. Save before issuing a prescription.");
        lblTemperature.setText("Temperature (\u00b0C)");
        lblPulse.setText("Heart Rate (bpm)");
        lblSystolic.setText("Systolic BP (mmHg)");
        lblDiastolic.setText("Diastolic BP (mmHg)");
        lblNotes.setText("Consultation Notes");
        txtNotes.setLineWrap(true);
        txtNotes.setWrapStyleWord(true);
        btnSaveConsultation.setText("Save Consultation");
        btnSaveConsultation.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSaveConsultationActionPerformed(evt);
            }
        });
        btnReloadConsultation.setText("Reload Consultation");
        btnReloadConsultation.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnReloadConsultationActionPerformed(evt);
            }
        });
        btnHistory.setText("Patient History");
        btnHistory.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnHistoryActionPerformed(evt);
            }
        });
        lblHistory.setText("Your saved consultations");
        tblConsultations.setModel(new javax.swing.table.DefaultTableModel(new Object[][] {
        }, new String[] {
            "ID", "Appointment", "Patient ID", "Saved at", "Temperature", "Pulse", "BP"
        }) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        });
        btnViewConsultation.setText("View Record");
        btnViewConsultation.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnViewConsultationActionPerformed(evt);
            }
        });
        lblCheckup.setText("Check-up type");
        cmbCheckup.setModel(new javax.swing.DefaultComboBoxModel<String>(new String[] {
        }));
        lblGrade.setText("Vital Status: not saved");
        lblPrescriptionHelp.setText("Select the patient in Appointments and save the consultation first.");
        lblMedicine.setText("Medication");
        lblDosage.setText("Dosage");
        lblFrequency.setText("Frequency");
        lblDuration.setText("Duration");
        lblInstructions.setText("Instructions");
        txtInstructions.setLineWrap(true);
        txtInstructions.setWrapStyleWord(true);
        btnIssue.setText("Issue Prescription");
        btnIssue.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnIssueActionPerformed(evt);
            }
        });
        btnClearPrescription.setText("Clear Fields");
        btnClearPrescription.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnClearPrescriptionActionPerformed(evt);
            }
        });
        tblPrescriptions.setModel(new javax.swing.table.DefaultTableModel(new Object[][] {
        }, new String[] {
            "ID", "Appointment", "Patient ID", "Medication", "Dosage", "Issued at"
        }) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        });
        btnViewPrescription.setText("View Prescription");
        btnViewPrescription.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnViewPrescriptionActionPerformed(evt);
            }
        });
        lblRequestHelp.setText("Admin allocates new requests. Save results after a facility is assigned.");
        lblType.setText("Request type");
        cmbType.setModel(new javax.swing.DefaultComboBoxModel<String>(new String[] {
            "Lab Test", "X-Ray", "Imaging"
        }));
        lblReason.setText("Test name / reason / body area");
        btnRequest.setText("Create Request");
        btnRequest.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRequestActionPerformed(evt);
            }
        });
        tblRequests.setModel(new javax.swing.table.DefaultTableModel(new Object[][] {}, new String[] {"Request ID", "Patient ID", "Type", "Details", "Priority", "Status", "Date", "Facility"}) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        });
        lblResult.setText("Result for the selected request");
        txtResult.setLineWrap(true);
        txtResult.setWrapStyleWord(true);
        btnRecordResult.setText("Save Result");
        btnRecordResult.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRecordResultActionPerformed(evt);
            }
        });
        btnViewRequest.setText("View Request Details");
        btnViewRequest.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnViewRequestActionPerformed(evt);
            }
        });
        btnCancelRequest.setText("Cancel Pending Request");
        btnCancelRequest.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCancelRequestActionPerformed(evt);
            }
        });
        lblProfileId.setText("Doctor ID: -");
        lblSpecialty.setText("Specialty: -");
        lblName.setText("Name");
        lblEmail.setText("Email");
        lblPhone.setText("Phone");
        btnSaveProfile.setText("Update Profile");
        btnSaveProfile.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSaveProfileActionPerformed(evt);
            }
        });
        btnReloadProfile.setText("Reload Profile");
        btnReloadProfile.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnReloadProfileActionPerformed(evt);
            }
        });
        lblProfileHelp.setText("Your ID, department and specialty are managed by Admin.");
        lblFeedbackHelp.setText("Ratings and comments from your completed visits.");
        tblFeedback.setModel(new javax.swing.table.DefaultTableModel(new Object[][] {
        }, new String[] {
            "ID", "Appointment", "Doctor rating", "Clinic rating", "Comment", "Saved at"
        }) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        });
        lblStatus.setText("Ready");
        btnLogout.setText("Logout");
        btnLogout.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnLogoutActionPerformed(evt);
            }
        });
        scrtblAppointments.setViewportView(tblAppointments);
        javax.swing.GroupLayout pnlAppointmentButtonsLayout = new javax.swing.GroupLayout(pnlAppointmentButtons);
        pnlAppointmentButtons.setLayout(pnlAppointmentButtonsLayout);
        pnlAppointmentButtonsLayout.setHorizontalGroup(pnlAppointmentButtonsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlAppointmentButtonsLayout.createSequentialGroup().addComponent(btnOpen, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnComplete, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnRefresh, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE)));
        pnlAppointmentButtonsLayout.setVerticalGroup(pnlAppointmentButtonsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlAppointmentButtonsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(btnOpen, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnComplete, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnRefresh, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)));
        javax.swing.GroupLayout pnlAppointmentsLayout = new javax.swing.GroupLayout(pnlAppointments);
        pnlAppointments.setLayout(pnlAppointmentsLayout);
        pnlAppointmentsLayout.setHorizontalGroup(pnlAppointmentsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlAppointmentsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblAppointmentsHelp, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(pnlAppointmentFilters, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(scrtblAppointments, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(pnlAppointmentButtons, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)));
        pnlAppointmentsLayout.setVerticalGroup(pnlAppointmentsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlAppointmentsLayout.createSequentialGroup().addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 12, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblAppointmentsHelp, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(pnlAppointmentFilters, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(scrtblAppointments, 0, 330, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(pnlAppointmentButtons, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(0, 4, Short.MAX_VALUE)));
        tabDoctor.addTab("Appointments", pnlAppointments);
        javax.swing.GroupLayout pnlVitalsLayout = new javax.swing.GroupLayout(pnlVitals);
        pnlVitals.setLayout(pnlVitalsLayout);
        pnlVitalsLayout.setHorizontalGroup(pnlVitalsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlVitalsLayout.createSequentialGroup().addComponent(lblTemperature, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtTemperature, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblPulse, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtPulse, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE)));
        pnlVitalsLayout.setVerticalGroup(pnlVitalsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlVitalsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblTemperature, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtTemperature, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblPulse, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtPulse, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)));
        javax.swing.GroupLayout pnlPressureLayout = new javax.swing.GroupLayout(pnlPressure);
        pnlPressure.setLayout(pnlPressureLayout);
        pnlPressureLayout.setHorizontalGroup(pnlPressureLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlPressureLayout.createSequentialGroup().addComponent(lblSystolic, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtSystolic, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblDiastolic, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtDiastolic, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE)));
        pnlPressureLayout.setVerticalGroup(pnlPressureLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlPressureLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblSystolic, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtSystolic, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblDiastolic, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtDiastolic, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)));
        scrtxtNotes.setViewportView(txtNotes);
        javax.swing.GroupLayout pnlConsultationButtonsLayout = new javax.swing.GroupLayout(pnlConsultationButtons);
        pnlConsultationButtons.setLayout(pnlConsultationButtonsLayout);
        pnlConsultationButtonsLayout.setHorizontalGroup(pnlConsultationButtonsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlConsultationButtonsLayout.createSequentialGroup().addComponent(btnSaveConsultation, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnCompleteVisit, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnRequestTab, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnPrescriptionTab, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnReloadConsultation, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnHistory, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE)));
        pnlConsultationButtonsLayout.setVerticalGroup(pnlConsultationButtonsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlConsultationButtonsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(btnSaveConsultation, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnCompleteVisit, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnRequestTab, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnPrescriptionTab, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnReloadConsultation, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnHistory, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)));
        scrtblConsultations.setViewportView(tblConsultations);
        javax.swing.GroupLayout pnlCheckupChoiceLayout = new javax.swing.GroupLayout(pnlCheckupChoice);
        pnlCheckupChoice.setLayout(pnlCheckupChoiceLayout);
        pnlCheckupChoiceLayout.setHorizontalGroup(pnlCheckupChoiceLayout.createSequentialGroup().addComponent(lblCheckup, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(cmbCheckup, 0, 240, Short.MAX_VALUE));
        pnlCheckupChoiceLayout.setVerticalGroup(pnlCheckupChoiceLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblCheckup, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(cmbCheckup, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE));
        javax.swing.GroupLayout pnlClinicalFieldsLayout = new javax.swing.GroupLayout(pnlClinicalFields);
        pnlClinicalFields.setLayout(pnlClinicalFieldsLayout);
        pnlClinicalFieldsLayout.setHorizontalGroup(pnlClinicalFieldsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(pnlCheckupChoice, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(pnlVitals, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(pnlPressure, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(lblNotes, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(scrtxtNotes, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(lblGrade, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE));
        pnlClinicalFieldsLayout.setVerticalGroup(pnlClinicalFieldsLayout.createSequentialGroup().addComponent(pnlCheckupChoice, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(pnlVitals, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(pnlPressure, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblNotes, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 4, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(scrtxtNotes, 0, 65, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 6, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblGrade, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE));
        javax.swing.GroupLayout pnlPreviousVisitsLayout = new javax.swing.GroupLayout(pnlPreviousVisits);
        pnlPreviousVisits.setLayout(pnlPreviousVisitsLayout);
        pnlPreviousVisitsLayout.setHorizontalGroup(pnlPreviousVisitsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblPatientHistory, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(scrtblPatientHistory, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE));
        pnlPreviousVisitsLayout.setVerticalGroup(pnlPreviousVisitsLayout.createSequentialGroup().addComponent(lblPatientHistory, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(scrtblPatientHistory, 0, 220, Short.MAX_VALUE));
        javax.swing.GroupLayout pnlConsultationLayout = new javax.swing.GroupLayout(pnlConsultation);
        pnlConsultation.setLayout(pnlConsultationLayout);
        pnlConsultationLayout.setHorizontalGroup(pnlConsultationLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblConsultationHelp, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGroup(pnlConsultationLayout.createSequentialGroup().addComponent(pnlClinicalFields, 0, 610, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 16, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(pnlPreviousVisits, 0, 360, Short.MAX_VALUE)).addComponent(pnlConsultationButtons, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(lblHistory, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(scrtblConsultations, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(btnViewConsultation, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE));
        pnlConsultationLayout.setVerticalGroup(pnlConsultationLayout.createSequentialGroup().addComponent(lblConsultationHelp, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE).addGroup(pnlConsultationLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(pnlClinicalFields, 0, 250, Short.MAX_VALUE).addComponent(pnlPreviousVisits, 0, 250, Short.MAX_VALUE)).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 12, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(pnlConsultationButtons, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblHistory, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 4, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(scrtblConsultations, 0, 70, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 6, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnViewConsultation, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE));
        tabDoctor.addTab("Consultation", pnlConsultation);
        javax.swing.GroupLayout pnlMedicineLayout = new javax.swing.GroupLayout(pnlMedicine);
        pnlMedicine.setLayout(pnlMedicineLayout);
        pnlMedicineLayout.setHorizontalGroup(pnlMedicineLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlMedicineLayout.createSequentialGroup().addComponent(lblMedicine, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtMedicine, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblDosage, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtDosage, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE)));
        pnlMedicineLayout.setVerticalGroup(pnlMedicineLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlMedicineLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblMedicine, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtMedicine, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblDosage, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtDosage, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)));
        javax.swing.GroupLayout pnlFrequencyLayout = new javax.swing.GroupLayout(pnlFrequency);
        pnlFrequency.setLayout(pnlFrequencyLayout);
        pnlFrequencyLayout.setHorizontalGroup(pnlFrequencyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlFrequencyLayout.createSequentialGroup().addComponent(lblFrequency, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtFrequency, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblDuration, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtDuration, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE)));
        pnlFrequencyLayout.setVerticalGroup(pnlFrequencyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlFrequencyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblFrequency, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtFrequency, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblDuration, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtDuration, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)));
        scrtxtInstructions.setViewportView(txtInstructions);
        javax.swing.GroupLayout pnlPrescriptionButtonsLayout = new javax.swing.GroupLayout(pnlPrescriptionButtons);
        pnlPrescriptionButtons.setLayout(pnlPrescriptionButtonsLayout);
        pnlPrescriptionButtonsLayout.setHorizontalGroup(pnlPrescriptionButtonsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlPrescriptionButtonsLayout.createSequentialGroup().addComponent(btnIssue, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnClearPrescription, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE)));
        pnlPrescriptionButtonsLayout.setVerticalGroup(pnlPrescriptionButtonsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlPrescriptionButtonsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(btnIssue, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnClearPrescription, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)));
        scrtblPrescriptions.setViewportView(tblPrescriptions);
        javax.swing.GroupLayout pnlPrescriptionsLayout = new javax.swing.GroupLayout(pnlPrescriptions);
        pnlPrescriptions.setLayout(pnlPrescriptionsLayout);
        pnlPrescriptionsLayout.setHorizontalGroup(pnlPrescriptionsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlPrescriptionsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblPrescriptionHelp, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(pnlMedicine, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(pnlFrequency, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(lblInstructions, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(scrtxtInstructions, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(pnlPrescriptionButtons, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(scrtblPrescriptions, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(btnViewPrescription, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)));
        pnlPrescriptionsLayout.setVerticalGroup(pnlPrescriptionsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlPrescriptionsLayout.createSequentialGroup().addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 12, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblPrescriptionHelp, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(pnlMedicine, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(pnlFrequency, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblInstructions, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(scrtxtInstructions, 0, 70, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(pnlPrescriptionButtons, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(scrtblPrescriptions, 0, 180, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnViewPrescription, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(0, 4, Short.MAX_VALUE)));
        tabDoctor.addTab("Prescriptions", pnlPrescriptions);
        javax.swing.GroupLayout pnlRequestTypeLayout = new javax.swing.GroupLayout(pnlRequestType);
        pnlRequestType.setLayout(pnlRequestTypeLayout);
        pnlRequestTypeLayout.setHorizontalGroup(pnlRequestTypeLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlRequestTypeLayout.createSequentialGroup().addComponent(lblType, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(cmbType, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(lblPriority, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(cmbPriority, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE)));
        pnlRequestTypeLayout.setVerticalGroup(pnlRequestTypeLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlRequestTypeLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblType, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(cmbType, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblPriority, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(cmbPriority, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)));
        scrtblRequests.setViewportView(tblRequests);
        scrtxtResult.setViewportView(txtResult);
        javax.swing.GroupLayout pnlResultButtonsLayout = new javax.swing.GroupLayout(pnlResultButtons);
        pnlResultButtons.setLayout(pnlResultButtonsLayout);
        pnlResultButtonsLayout.setHorizontalGroup(pnlResultButtonsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlResultButtonsLayout.createSequentialGroup().addComponent(btnRecordResult, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnViewRequest, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnCancelRequest, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE)));
        pnlResultButtonsLayout.setVerticalGroup(pnlResultButtonsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlResultButtonsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(btnRecordResult, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnViewRequest, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnCancelRequest, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)));
        javax.swing.GroupLayout pnlRequestsLayout = new javax.swing.GroupLayout(pnlRequests);
        pnlRequests.setLayout(pnlRequestsLayout);
        pnlRequestsLayout.setHorizontalGroup(pnlRequestsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlRequestsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblRequestHelp, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(pnlRequestType, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(lblReason, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtReason, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(btnRequest, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(scrtblRequests, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(lblResult, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(scrtxtResult, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(pnlResultButtons, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)));
        pnlRequestsLayout.setVerticalGroup(pnlRequestsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlRequestsLayout.createSequentialGroup().addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 12, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblRequestHelp, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(pnlRequestType, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblReason, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtReason, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnRequest, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(scrtblRequests, 0, 140, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblResult, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(scrtxtResult, 0, 65, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(pnlResultButtons, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(0, 4, Short.MAX_VALUE)));
        tabDoctor.addTab("Test Requests", pnlRequests);
        javax.swing.GroupLayout pnlProfileButtonsLayout = new javax.swing.GroupLayout(pnlProfileButtons);
        pnlProfileButtons.setLayout(pnlProfileButtonsLayout);
        pnlProfileButtonsLayout.setHorizontalGroup(pnlProfileButtonsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlProfileButtonsLayout.createSequentialGroup().addComponent(btnSaveProfile, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnReloadProfile, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE)));
        pnlProfileButtonsLayout.setVerticalGroup(pnlProfileButtonsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlProfileButtonsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(btnSaveProfile, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnReloadProfile, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)));
        javax.swing.GroupLayout pnlProfileLayout = new javax.swing.GroupLayout(pnlProfile);
        pnlProfile.setLayout(pnlProfileLayout);
        pnlProfileLayout.setHorizontalGroup(pnlProfileLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlProfileLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblProfileId, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblSpecialty, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblName, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtName, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(lblEmail, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtEmail, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(lblPhone, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtPhone, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(pnlProfileButtons, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(lblProfileHelp, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)));
        pnlProfileLayout.setVerticalGroup(pnlProfileLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlProfileLayout.createSequentialGroup().addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 12, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblProfileId, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblSpecialty, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblName, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtName, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblEmail, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtEmail, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblPhone, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtPhone, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(pnlProfileButtons, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblProfileHelp, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(0, 4, Short.MAX_VALUE)));
        tabDoctor.addTab("My Profile", pnlProfile);
        scrtblFeedback.setViewportView(tblFeedback);
        javax.swing.GroupLayout pnlFeedbackLayout = new javax.swing.GroupLayout(pnlFeedback);
        pnlFeedback.setLayout(pnlFeedbackLayout);
        pnlFeedbackLayout.setHorizontalGroup(pnlFeedbackLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlFeedbackLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblFeedbackHelp, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(scrtblFeedback, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)));
        pnlFeedbackLayout.setVerticalGroup(pnlFeedbackLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlFeedbackLayout.createSequentialGroup().addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 12, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblFeedbackHelp, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(scrtblFeedback, 0, 330, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(0, 4, Short.MAX_VALUE)));
        tabDoctor.addTab("Patient Feedback", pnlFeedback);
        pnlHeader = new javax.swing.JPanel();
        javax.swing.GroupLayout pnlHeaderLayout = new javax.swing.GroupLayout(pnlHeader);
        pnlHeader.setLayout(pnlHeaderLayout);
        pnlHeaderLayout.setHorizontalGroup(pnlHeaderLayout.createSequentialGroup().addComponent(lblTitle, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(8, 8, Short.MAX_VALUE).addComponent(btnLogout, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE));
        pnlHeaderLayout.setVerticalGroup(pnlHeaderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblTitle, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnLogout, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE));
        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(layout.createSequentialGroup().addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 12, javax.swing.GroupLayout.PREFERRED_SIZE).addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(pnlHeader, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(lblDoctor, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(pnlSummary, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(lblContext, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblVisitDate, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(tabDoctor, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(lblStatus, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 12, javax.swing.GroupLayout.PREFERRED_SIZE));
        layout.setVerticalGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(layout.createSequentialGroup().addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 12, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(pnlHeader, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 6, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblDoctor, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 6, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(pnlSummary, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 6, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblContext, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 6, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblVisitDate, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 6, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(tabDoctor, 0, 470, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 6, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblStatus, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 6, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(0, 0, 0)));
        pnlAppointments.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));
        pnlConsultation.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));
        pnlPrescriptions.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));
        pnlRequests.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));
        pnlProfile.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));
        pnlFeedback.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));
        tblAppointments.setRowHeight(27);
        txtNotes.setLineWrap(true);
        txtNotes.setWrapStyleWord(true);
        tblConsultations.setRowHeight(27);
        tblPatientHistory.setRowHeight(27);
        txtInstructions.setLineWrap(true);
        txtInstructions.setWrapStyleWord(true);
        tblPrescriptions.setRowHeight(27);
        tblRequests.setRowHeight(27);
        txtResult.setLineWrap(true);
        txtResult.setWrapStyleWord(true);
        tblFeedback.setRowHeight(27);
        pack();
    }//GEN-END:initComponents
    // </editor-fold>
    private void btnOpenActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnOpenActionPerformed
        try {
            openAppointment();
        } catch (java.io.IOException | RuntimeException ex) {
            showMessage(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnOpenActionPerformed
    private void btnCompleteActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCompleteActionPerformed
        try {
            completeAppointment();
        } catch (java.io.IOException | RuntimeException ex) {
            showMessage(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnCompleteActionPerformed
    private void btnRefreshActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRefreshActionPerformed
        try {
            refreshAll();
        } catch (java.io.IOException | RuntimeException ex) {
            showMessage(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnRefreshActionPerformed
    private void btnSaveConsultationActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSaveConsultationActionPerformed
        try {
            saveConsultation();
        } catch (java.io.IOException | RuntimeException ex) {
            showMessage(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnSaveConsultationActionPerformed
    private void btnReloadConsultationActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnReloadConsultationActionPerformed
        try {
            reloadConsultation();
        } catch (java.io.IOException | RuntimeException ex) {
            showMessage(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnReloadConsultationActionPerformed
    private void btnHistoryActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnHistoryActionPerformed
        try {
            showHistory();
        } catch (java.io.IOException | RuntimeException ex) {
            showMessage(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnHistoryActionPerformed
    private void btnViewConsultationActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnViewConsultationActionPerformed
        try {
            viewConsultation();
        } catch (RuntimeException ex) {
            showMessage(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnViewConsultationActionPerformed
    private void btnIssueActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnIssueActionPerformed
        try {
            issuePrescription();
        } catch (java.io.IOException | RuntimeException ex) {
            showMessage(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnIssueActionPerformed
    private void btnClearPrescriptionActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnClearPrescriptionActionPerformed
        try {
            clearPrescription();
        } catch (RuntimeException ex) {
            showMessage(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnClearPrescriptionActionPerformed
    private void btnViewPrescriptionActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnViewPrescriptionActionPerformed
        try {
            viewPrescription();
        } catch (RuntimeException ex) {
            showMessage(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnViewPrescriptionActionPerformed
    private void btnRequestActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRequestActionPerformed
        try {
            sendRequest();
        } catch (java.io.IOException | RuntimeException ex) {
            showMessage(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnRequestActionPerformed
    private void btnRecordResultActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRecordResultActionPerformed
        try {
            saveResult();
        } catch (java.io.IOException | RuntimeException ex) {
            showMessage(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnRecordResultActionPerformed
    private void btnViewRequestActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnViewRequestActionPerformed
        try {
            viewRequest();
        } catch (RuntimeException ex) {
            showMessage(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnViewRequestActionPerformed
    private void btnCancelRequestActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCancelRequestActionPerformed
        try {
            cancelRequest();
        } catch (java.io.IOException | RuntimeException ex) {
            showMessage(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnCancelRequestActionPerformed
    private void btnSaveProfileActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSaveProfileActionPerformed
        try {
            saveProfile();
        } catch (java.io.IOException | RuntimeException ex) {
            showMessage(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnSaveProfileActionPerformed
    private void btnReloadProfileActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnReloadProfileActionPerformed
        try {
            loadProfile();
        } catch (java.io.IOException | RuntimeException ex) {
            showMessage(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnReloadProfileActionPerformed
    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnCancelRequest;
    private javax.swing.JButton btnClearPrescription;
    private javax.swing.JButton btnComplete;
    private javax.swing.JButton btnHistory;
    private javax.swing.JButton btnIssue;
    private javax.swing.JButton btnLogout;
    private javax.swing.JButton btnOpen;
    private javax.swing.JButton btnRecordResult;
    private javax.swing.JButton btnRefresh;
    private javax.swing.JButton btnReloadConsultation;
    private javax.swing.JButton btnReloadProfile;
    private javax.swing.JButton btnRequest;
    private javax.swing.JButton btnSaveConsultation;
    private javax.swing.JButton btnSaveProfile;
    private javax.swing.JButton btnViewConsultation;
    private javax.swing.JButton btnViewPrescription;
    private javax.swing.JButton btnViewRequest;
    private javax.swing.JComboBox<String> cmbCheckup;
    private javax.swing.JComboBox<String> cmbType;
    private javax.swing.JLabel lblAppointmentsHelp;
    private javax.swing.JLabel lblCheckup;
    private javax.swing.JLabel lblConsultationHelp;
    private javax.swing.JLabel lblContext;
    private javax.swing.JLabel lblDiastolic;
    private javax.swing.JLabel lblDoctor;
    private javax.swing.JLabel lblDosage;
    private javax.swing.JLabel lblDuration;
    private javax.swing.JLabel lblEmail;
    private javax.swing.JLabel lblFeedbackHelp;
    private javax.swing.JLabel lblFrequency;
    private javax.swing.JLabel lblGrade;
    private javax.swing.JLabel lblHistory;
    private javax.swing.JLabel lblInstructions;
    private javax.swing.JLabel lblMedicine;
    private javax.swing.JLabel lblName;
    private javax.swing.JLabel lblNotes;
    private javax.swing.JLabel lblPhone;
    private javax.swing.JLabel lblPrescriptionHelp;
    private javax.swing.JLabel lblProfileHelp;
    private javax.swing.JLabel lblProfileId;
    private javax.swing.JLabel lblPulse;
    private javax.swing.JLabel lblReason;
    private javax.swing.JLabel lblRequestHelp;
    private javax.swing.JLabel lblResult;
    private javax.swing.JLabel lblSpecialty;
    private javax.swing.JLabel lblStatus;
    private javax.swing.JLabel lblSystolic;
    private javax.swing.JLabel lblTemperature;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblType;
    private javax.swing.JPanel pnlAppointmentButtons;
    private javax.swing.JPanel pnlAppointments;
    private javax.swing.JPanel pnlConsultation;
    private javax.swing.JPanel pnlConsultationButtons;
    private javax.swing.JPanel pnlFeedback;
    private javax.swing.JPanel pnlFrequency;
    private javax.swing.JPanel pnlMedicine;
    private javax.swing.JPanel pnlPrescriptionButtons;
    private javax.swing.JPanel pnlPrescriptions;
    private javax.swing.JPanel pnlPressure;
    private javax.swing.JPanel pnlProfile;
    private javax.swing.JPanel pnlProfileButtons;
    private javax.swing.JPanel pnlRequestType;
    private javax.swing.JPanel pnlRequests;
    private javax.swing.JPanel pnlResultButtons;
    private javax.swing.JPanel pnlVitals;
    private javax.swing.JScrollPane scrtblAppointments;
    private javax.swing.JScrollPane scrtblConsultations;
    private javax.swing.JScrollPane scrtblFeedback;
    private javax.swing.JScrollPane scrtblPrescriptions;
    private javax.swing.JScrollPane scrtblRequests;
    private javax.swing.JScrollPane scrtxtInstructions;
    private javax.swing.JScrollPane scrtxtNotes;
    private javax.swing.JScrollPane scrtxtResult;
    private javax.swing.JTabbedPane tabDoctor;
    private javax.swing.JTable tblAppointments;
    private javax.swing.JTable tblConsultations;
    private javax.swing.JTable tblFeedback;
    private javax.swing.JTable tblPrescriptions;
    private javax.swing.JTable tblRequests;
    private javax.swing.JTextField txtDiastolic;
    private javax.swing.JTextField txtDosage;
    private javax.swing.JTextField txtDuration;
    private javax.swing.JTextField txtEmail;
    private javax.swing.JTextField txtFrequency;
    private javax.swing.JTextArea txtInstructions;
    private javax.swing.JTextField txtMedicine;
    private javax.swing.JTextField txtName;
    private javax.swing.JTextArea txtNotes;
    private javax.swing.JTextField txtPhone;
    private javax.swing.JTextField txtPulse;
    private javax.swing.JTextField txtReason;
    private javax.swing.JTextArea txtResult;
    private javax.swing.JTextField txtSystolic;
    private javax.swing.JTextField txtTemperature;
    private javax.swing.JPanel pnlAppointmentFilters;
    private javax.swing.JLabel lblAppointmentDate;
    private javax.swing.JSpinner spnAppointmentDate;
    private javax.swing.JLabel lblAppointmentStatus;
    private javax.swing.JComboBox<String> cmbAppointmentStatus;
    private javax.swing.JLabel lblPatientSearch;
    private javax.swing.JTextField txtPatientSearch;
    private javax.swing.JButton btnShowAppointments;
    private javax.swing.JButton btnToday;
    private javax.swing.JPanel pnlSummary;
    private javax.swing.JLabel lblTodayTotal;
    private javax.swing.JLabel lblTodayCompleted;
    private javax.swing.JLabel lblTodayBooked;
    private javax.swing.JLabel lblPendingTests;
    private javax.swing.JLabel lblPatientHistory;
    private javax.swing.JScrollPane scrtblPatientHistory;
    private javax.swing.JTable tblPatientHistory;
    private javax.swing.JLabel lblPriority;
    private javax.swing.JComboBox<String> cmbPriority;
    private javax.swing.JPanel pnlHeader;
    private javax.swing.JLabel lblVisitDate;
    private javax.swing.JButton btnPrescriptionTab;
    private javax.swing.JButton btnRequestTab;
    private javax.swing.JButton btnCompleteVisit;




    private javax.swing.JPanel pnlCheckupChoice;
    private javax.swing.JPanel pnlClinicalFields;
    private javax.swing.JPanel pnlPreviousVisits;

    // End of variables declaration//GEN-END:variables
    private void loadCheckups() throws IOException {
        cmbCheckup.removeAllItems();
        for (com.ganigani.hms.model.CheckupType type : service.getCheckupTypes()) {
            cmbCheckup.addItem(type.getTypeId() + " - " + type.getName());
        }
    }

    private void btnShowAppointmentsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnShowAppointmentsActionPerformed
        try {
            showAppointments();
        } catch (java.io.IOException | RuntimeException ex) {
            showMessage(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnShowAppointmentsActionPerformed

    private void btnTodayActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnTodayActionPerformed
        try {
            showToday();
        } catch (java.io.IOException | RuntimeException ex) {
            showMessage(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnTodayActionPerformed
    private void showAppointments() throws IOException {
        refreshAll();
    }

    private void showToday() throws IOException {
        ScreenSupport.setDate(spnAppointmentDate, LocalDate.now());
        refreshAll();
    }

    private void updateSummary(ArrayList<Appointment> appointments, ArrayList<MedicalRequest> medicalRequests) {
        int total = 0;
        int completed = 0;
        int booked = 0;
        int pending = 0;
        String today = LocalDate.now().toString();
        for (Appointment appointment : appointments) {
            if (appointment.getDate().equals(today)) {
                total++;
                if (appointment.getStatus().equals("Completed")) {
                    completed++;
                } else if (appointment.isBooked()) {
                    booked++;
                }
            }
        }
        for (MedicalRequest request : medicalRequests) {
            if (request.getStatus().equals("Pending") || request.getStatus().equals("Allocated")) {
                pending++;
            }
        }
        lblTodayTotal.setText("Today's appointments: " + total);
        lblTodayCompleted.setText("Completed today: " + completed);
        lblTodayBooked.setText("Booked today: " + booked);
        lblPendingTests.setText("Pending tests: " + pending);
    }

    private void loadPatientHistory() throws IOException {
        DefaultTableModel model = ScreenSupport.model(tblPatientHistory);
        model.setRowCount(0);
        lblPatientHistory.setText("Previous consultations for " + selectedAppointment.getPatientName());
        for (Consultation record : service.getPatientHistory(selectedAppointment.getId())) {
            model.addRow(new Object[] {
                record.getId(), record.getDate(), record.getDoctorId(), record.getGrade(), record.getNotes()
            });
        }
    }

    private void btnPrescriptionTabActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnPrescriptionTabActionPerformed
        tabDoctor.setSelectedIndex(2);
    }//GEN-LAST:event_btnPrescriptionTabActionPerformed

    private void btnRequestTabActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRequestTabActionPerformed
        tabDoctor.setSelectedIndex(3);
    }//GEN-LAST:event_btnRequestTabActionPerformed

    private void applyStyle() {
        getContentPane().setBackground(AppStyle.BACKGROUND);
        AppStyle.heading(lblTitle);
        AppStyle.panels(new JPanel[] { pnlCheckupChoice, pnlClinicalFields, pnlPreviousVisits, pnlAppointments, pnlAppointmentButtons, pnlAppointmentFilters, pnlConsultation, pnlVitals, pnlPressure, pnlConsultationButtons, pnlPrescriptions, pnlMedicine, pnlFrequency, pnlPrescriptionButtons, pnlRequests, pnlRequestType, pnlResultButtons, pnlProfile, pnlProfileButtons, pnlFeedback, pnlSummary, pnlHeader });
        AppStyle.buttons(new JButton[] { btnOpen, btnComplete, btnRefresh, btnShowAppointments, btnToday, btnSaveConsultation, btnReloadConsultation, btnHistory, btnPrescriptionTab, btnRequestTab, btnCompleteVisit, btnViewConsultation, btnIssue, btnClearPrescription, btnViewPrescription, btnRequest, btnRecordResult, btnViewRequest, btnCancelRequest, btnSaveProfile, btnReloadProfile, btnLogout }, AppStyle.LIGHT, AppStyle.TEXT);
        AppStyle.buttons(new JButton[] { btnOpen, btnSaveConsultation, btnIssue, btnRequest, btnRecordResult, btnSaveProfile, btnComplete, btnCompleteVisit }, AppStyle.PRIMARY, java.awt.Color.WHITE);
        AppStyle.buttons(new JButton[] { btnCancelRequest }, AppStyle.ERROR, java.awt.Color.WHITE);
        AppStyle.tabs(tabDoctor);
        AppStyle.table(tblAppointments);
        AppStyle.table(tblConsultations);
        AppStyle.table(tblPatientHistory);
        AppStyle.table(tblPrescriptions);
        AppStyle.table(tblRequests);
        AppStyle.table(tblFeedback);
        AppStyle.section(pnlVitals, "Vital Signs");
        AppStyle.section(scrtblPrescriptions, "Prescription History");
        AppStyle.section(scrtblRequests, "Medical Requests");
        pnlHeader.setBackground(AppStyle.BACKGROUND);
        pnlSummary.setBackground(AppStyle.BACKGROUND);
        lblStatus.setForeground(AppStyle.MUTED);
        lblDoctor.setForeground(AppStyle.MUTED);
        lblGrade.setFont(lblGrade.getFont().deriveFont(java.awt.Font.BOLD));
        lblGrade.setForeground(AppStyle.SECONDARY);
    }

}
