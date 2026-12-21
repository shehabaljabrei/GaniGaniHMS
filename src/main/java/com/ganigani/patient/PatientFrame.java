package com.ganigani.patient;

import com.ganigani.hms.gui.AppStyle;

import com.ganigani.hms.gui.ScreenSupport;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class PatientFrame extends javax.swing.JFrame {
    private PatientService service;
    private Runnable onLogout;
    private String rescheduleId = "";
    private String feedbackAppointmentId = "";
    private String savedProfileFields = "";

    public PatientFrame() {
        initComponents();
        applyStyle();
        ScreenSupport.configureDate(spnBookingDate, LocalDate.now());
        setSize(1180, 720);
        setMinimumSize(new java.awt.Dimension(1040, 680));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent event) {
                try {
                    logout();
                } catch (IOException ex) {
                    message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
                }
            }
        });
        JTable[] tables = {
            tblAppointments, tblSlots, tblHistory, tblPrescriptions, tblRequests, tblBills, tblFeedback, tblNotifications
        };
        ScreenSupport.tables(tables);
        tblNotifications.getColumnModel().getColumn(2).setPreferredWidth(700);
    }

    public PatientFrame(PatientService service, Runnable onLogout) throws IOException {
        this();
        this.service = service;
        this.onLogout = onLogout;
        loadDepartments();
        loadProfile();
        refreshData();
    }

    protected void message(String text, boolean error) {
        lblStatus.setText(text);
        JOptionPane.showMessageDialog(this, text, "Patient Module", error ? JOptionPane.ERROR_MESSAGE : JOptionPane.INFORMATION_MESSAGE);
    }

    protected boolean confirm(String text) {
        return JOptionPane.showConfirmDialog(this, text, "Confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    private DefaultTableModel model(JTable table) {
        return(DefaultTableModel) table.getModel();
    }

    private String selectedId(JTable table) {
        int row = table.getSelectedRow();
        if (row < 0) {
            throw new IllegalArgumentException("Select a row first.");
        }
        return table.getValueAt(row, 0).toString();
    }

    private void refreshData() throws IOException {
        DefaultTableModel appointments = model(tblAppointments);
        appointments.setRowCount(0);
        for (Appointment appointment : service.getAppointments()) {
            appointments.addRow(new Object[] {
                appointment.getId(), appointment.getDoctorId(), service.doctorName(appointment.getDoctorId()), appointment.getDateTime().toLocalDate(), appointment.getDateTime().toLocalTime(), appointment.getStatus()
            });
        }
        model(tblHistory).setRowCount(0);
        for (String[] row : service.getConsultations()) {
            model(tblHistory).addRow(new Object[] {
                row[0], row[1], service.doctorName(row[3]), row[4], row[5], row[6], row[7] + "/" + row[8]
            });
        }
        model(tblPrescriptions).setRowCount(0);
        for (String[] row : service.getPrescriptions()) {
            model(tblPrescriptions).addRow(new Object[] {
                row[0], row[2], row[6], row[7], row[5]
            });
        }
        model(tblRequests).setRowCount(0);
        for (String[] row : service.getRequests()) {
            model(tblRequests).addRow(new Object[] {
                row[0], row[1], row[5], row[10], row[7], row[8]
            });
        }
        model(tblBills).setRowCount(0);
        for (String[] row : service.getBills()) {
            model(tblBills).addRow(new Object[] {
                row[0], row[1], row[3], row[4], row[5], row[6], row[7], row[8]
            });
        }
        model(tblFeedback).setRowCount(0);
        for (String[] row : service.getFeedback()) {
            model(tblFeedback).addRow(new Object[] {
                row[0], row[1], service.doctorName(row[3]), row[4], row[5], row[6], row[7]
            });
        }
        model(tblNotifications).setRowCount(0);
        for (Notification notice : service.getNotifications()) {
            model(tblNotifications).addRow(new Object[] {
                notice.getNotificationType(), notice.getAppointmentId(), notice.getMessage()
            });
        }
        model(tblSlots).setRowCount(0);
        txtHistory.setText("");
        txtPrescription.setText("");
        txtResult.setText("");
        lblStatus.setText("Records refreshed. Select a doctor and date to view available slots.");
    }

    private void refreshConfirmed() throws IOException {
        refreshData();
        // Refresh the tables without clearing unfinished profile or feedback edits.
    }

    private void searchSlots() throws IOException {
        model(tblSlots).setRowCount(0);
        LocalDate date = ScreenSupport.readDate(spnBookingDate, "Appointment date");
        String doctorId = ScreenSupport.comboId(cmbBookingDoctor);
        ArrayList<DoctorSlot> slots = service.getAvailableSlots(doctorId, date);
        for (DoctorSlot slot : slots) {
            model(tblSlots).addRow(new Object[] {
                slot.getDoctorId(), slot.getDoctorName(), slot.getSpecialty(), slot.getDateTime().toLocalDate(), slot.getDateTime().toLocalTime()
            });
        }
        if (slots.isEmpty()) {
            lblStatus.setText("No available slots for the selected date.");
        } else {
            lblStatus.setText(slots.size() + " available slots. Select one, then Book Appointment.");
        }
    }

    private LocalDateTime selectedSlotTime() {
        LocalDate selectedDate = ScreenSupport.readDate(spnBookingDate, "Appointment date");
        int row = tblSlots.getSelectedRow();
        if (row < 0) {
            throw new IllegalArgumentException("Please select an available slot first.");
        }
        LocalDateTime time = Validation.dateTime(tblSlots.getValueAt(row, 3) + "T" + tblSlots.getValueAt(row, 4));
        String doctorId = ScreenSupport.comboId(cmbBookingDoctor);
        if (!time.toLocalDate().equals(selectedDate) || !tblSlots.getValueAt(row, 0).equals(doctorId)) {
            throw new IllegalArgumentException("Selection changed. Click View Available Slots again.");
        }
        return time;
    }

    private void book() throws IOException {
        String doctorId = selectedId(tblSlots);
        LocalDateTime time = selectedSlotTime();
        if (!confirm("Book a consultation with " + service.doctorName(doctorId) + " on " + time + "?")) {
            return;
        }
        String id = service.book(doctorId, time);
        refreshData();
        tabPatient.setSelectedComponent(pnlAppointments);
        message("Appointment " + id + " booked.", false);
    }

    private void prepareReschedule() throws IOException {
        String id = selectedId(tblAppointments);
        for (Appointment appointment : service.getAppointments()) {
            if (appointment.getId().equals(id)) {
                if (!appointment.isActive()) {
                    throw new IllegalArgumentException("Choose a Booked or Rescheduled visit.");
                }
                rescheduleId = id;
                lblSelected.setText("Rescheduling " + id + " with " + service.doctorName(appointment.getDoctorId()));
                lblReschedule.setText(lblSelected.getText() + ". Search a date, choose the same doctor, then Reschedule.");
                selectChoice(cmbDepartment, service.getDoctorDepartment(appointment.getDoctorId()));
                loadDoctors();
                selectChoice(cmbBookingDoctor, appointment.getDoctorId());
                ScreenSupport.setDate(spnBookingDate, appointment.getDateTime().toLocalDate());
                tabPatient.setSelectedComponent(pnlBooking);
                searchSlots();
                return;
            }
        }
        throw new IllegalArgumentException("Appointment no longer exists. Refresh records.");
    }

    private void reschedule() throws IOException {
        if (rescheduleId.isEmpty()) {
            throw new IllegalArgumentException("Select your visit in My Appointments and click Choose Appointment first.");
        }
        String doctorId = selectedId(tblSlots);
        LocalDateTime time = selectedSlotTime();
        if (!confirm("Move appointment " + rescheduleId + " to " + time + "?")) {
            return;
        }
        service.reschedule(rescheduleId, doctorId, time);
        rescheduleId = "";
        lblSelected.setText("Choose an appointment to reschedule.");
        lblReschedule.setText("Choose another appointment in My Appointments to reschedule.");
        refreshData();
        tabPatient.setSelectedComponent(pnlAppointments);
        message("Appointment rescheduled.", false);
    }

    private void cancel() throws IOException {
        String id = selectedId(tblAppointments);
        if (!confirm("Cancel appointment " + id + "?")) {
            return;
        }
        service.cancel(id);
        if (rescheduleId.equals(id)) {
            rescheduleId = "";
            lblSelected.setText("Choose an appointment to reschedule.");
            lblReschedule.setText("Select a visit in My Appointments to reschedule.");
        }
        refreshData();
        message("Appointment cancelled.", false);
    }

    private void viewHistory() throws IOException {
        String id = selectedId(tblHistory);
        for (String[] row : service.getConsultations()) {
            if (row[0].equals(id)) {
                txtHistory.setText("Appointment: " + row[1] + "\nDoctor: " + service.doctorName(row[3]) + "\nSaved: " + row[4] + "\nTemperature: " + row[5] + " C\nPulse: " + row[6] + " bpm\nBlood pressure: " + row[7] + "/" + row[8] + " mmHg\n\nConsultation notes:\n" + row[9] + "\nCheck-up type: " + row[10] + "\nGrade: " + row[11]);
                txtHistory.setCaretPosition(0);
                return;
            }
        }
        throw new IllegalArgumentException("Record changed. Refresh your records.");
    }

    private void viewPrescription() throws IOException {
        String id = selectedId(tblPrescriptions);
        for (String[] row : service.getPrescriptions()) {
            if (row[0].equals(id)) {
                txtPrescription.setText("Appointment: " + row[2] + "\nDoctor: " + service.doctorName(row[4]) + "\nIssued: " + row[5] + "\n\nMedicine: " + row[6] + "\nDosage: " + row[7] + "\nFrequency: " + row[8] + "\nDuration: " + row[9] + "\nInstructions: " + row[10]);
                txtPrescription.setCaretPosition(0);
                return;
            }
        }
        throw new IllegalArgumentException("Record changed. Refresh your records.");
    }

    private void viewRequest() throws IOException {
        String id = selectedId(tblRequests);
        for (String[] row : service.getRequests()) {
            if (row[0].equals(id)) {
                txtResult.setText("Appointment: " + row[1] + "\nType: " + row[5] + "\nReason: " + row[6] + "\nStatus: " + row[7] + "\nFacility: " + row[8] + "\n\nResult:\n" + (row[9].equals("-") ? "No result has been recorded yet." : row[9]));
                txtResult.setCaretPosition(0);
                return;
            }
        }
        throw new IllegalArgumentException("Record changed. Refresh your records.");
    }

    private void chooseFeedback(String id) throws IOException {
        boolean completed = false;
        for (Appointment appointment : service.getAppointments()) {
            if (appointment.getId().equals(id) && appointment.getStatus().equals("Completed")) {
                completed = true;
            }
        }
        if (!completed) {
            throw new IllegalArgumentException("Choose a completed visit to leave feedback.");
        }
        if (!txtComment.getText().trim().isEmpty() && !confirm("Replace the comment currently in the feedback form?")) {
            return;
        }
        feedbackAppointmentId = id;
        lblFeedbackVisit.setText("Feedback for appointment " + id);
        cmbRating.setSelectedItem("5");
        cmbClinicRating.setSelectedItem("5");
        txtComment.setText("");
        for (String[] row : service.getFeedback()) {
            if (row[1].equals(id)) {
                cmbRating.setSelectedItem(row[4]);
                cmbClinicRating.setSelectedItem(row[5]);
                txtComment.setText(row[6]);
            }
        }
        tabPatient.setSelectedComponent(pnlFeedback);
    }

    private void prepareFeedback() throws IOException {
        chooseFeedback(selectedId(tblAppointments));
    }

    private void editFeedback() throws IOException {
        String id = selectedId(tblFeedback);
        for (String[] row : service.getFeedback()) {
            if (row[0].equals(id)) {
                chooseFeedback(row[1]);
                return;
            }
        }
        throw new IllegalArgumentException("Feedback no longer exists. Refresh records.");
    }

    private void saveFeedback() throws IOException {
        if (feedbackAppointmentId.isEmpty()) {
            throw new IllegalArgumentException("Choose a completed appointment first.");
        }
        service.saveFeedback(feedbackAppointmentId, Integer.parseInt(cmbRating.getSelectedItem().toString()), Integer.parseInt(cmbClinicRating.getSelectedItem().toString()), txtComment.getText());
        txtComment.setText("");
        feedbackAppointmentId = "";
        lblFeedbackVisit.setText("Choose a completed visit from My Appointments.");
        refreshData();
        message("Feedback saved.", false);
    }

    private void loadProfile() throws IOException {
        Patient patient = service.getPatient();
        lblPatient.setText(patient.getName() + " | Patient | " + patient.getUserId());
        lblPatientId.setText("Patient ID: " + patient.getUserId());
        txtName.setText(patient.getName());
        txtEmail.setText(patient.getEmail());
        txtPhone.setText(patient.getContactNo());
        txtDob.setText(patient.getDateOfBirth().equals("-") ? "" : patient.getDateOfBirth());
        lblInsurance.setText("Insurance: " + patient.getInsurance() + " (contact Admin to change)");
        txtSummary.setText(patient.getHistory().equals("-") ? "No summary recorded." : patient.getHistory());
        txtCurrent.setText("");
        txtNew.setText("");
        txtConfirm.setText("");
        savedProfileFields = profileFields();
    }

    private void saveProfile() throws IOException {
        service.updateProfile(txtName.getText(), txtEmail.getText(), txtPhone.getText(), txtDob.getText(), new String(txtCurrent.getPassword()), new String(txtNew.getPassword()), new String(txtConfirm.getPassword()));
        loadProfile();
        message("Profile saved.", false);
    }

    private void reloadProfile() throws IOException {
        if (!profileChanged() || confirm("Discard your unsaved profile changes?")) {
            loadProfile();
        }
    }

    private void logout() throws IOException {
        if ((profileChanged()
                || !txtComment.getText().trim().isEmpty())
                && !confirm("Leave this screen and discard unsaved profile or feedback changes?")) {
            return;
        }
        dispose();
        if (onLogout != null) {
            onLogout.run();
        }
    }
    @SuppressWarnings("unchecked") // <editor-fold defaultstate="collapsed" desc="Generated Code">
    private void initComponents() {//GEN-BEGIN:initComponents



        pnlBookingChoices = new javax.swing.JPanel();
        lblDepartment = new javax.swing.JLabel();
        cmbDepartment = new javax.swing.JComboBox<String>();
        lblBookingDoctor = new javax.swing.JLabel();
        cmbBookingDoctor = new javax.swing.JComboBox<String>();
        lblDepartment.setText("Department:");
        cmbDepartment.setModel(new javax.swing.DefaultComboBoxModel<String>(new String[] {}));
        cmbDepartment.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cmbDepartmentActionPerformed(evt);
            }
        });
        lblBookingDoctor.setText("Doctor:");
        cmbBookingDoctor.setModel(new javax.swing.DefaultComboBoxModel<String>(new String[] {}));
        cmbBookingDoctor.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cmbBookingDoctorActionPerformed(evt);
            }
        });
        javax.swing.GroupLayout pnlBookingChoicesLayout = new javax.swing.GroupLayout(pnlBookingChoices);
        pnlBookingChoices.setLayout(pnlBookingChoicesLayout);
        pnlBookingChoicesLayout.setHorizontalGroup(pnlBookingChoicesLayout.createSequentialGroup().addComponent(lblDepartment, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(cmbDepartment, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblBookingDoctor, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(cmbBookingDoctor, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE));
        pnlBookingChoicesLayout.setVerticalGroup(pnlBookingChoicesLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblDepartment, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(cmbDepartment, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblBookingDoctor, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(cmbBookingDoctor, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE));
        lblTitle = new javax.swing.JLabel();
        pnlTop = new javax.swing.JPanel();
        lblPatient = new javax.swing.JLabel();
        btnRefresh = new javax.swing.JButton();
        btnLogout = new javax.swing.JButton();
        tabPatient = new javax.swing.JTabbedPane();
        pnlAppointments = new javax.swing.JPanel();
        lblAppointmentHelp = new javax.swing.JLabel();
        scrtblAppointments = new javax.swing.JScrollPane();
        tblAppointments = new javax.swing.JTable();
        pnlAppointmentButtons = new javax.swing.JPanel();
        btnPrepare = new javax.swing.JButton();
        btnCancel = new javax.swing.JButton();
        btnFeedbackVisit = new javax.swing.JButton();
        lblSelected = new javax.swing.JLabel();
        pnlBooking = new javax.swing.JPanel();
        lblSlotHelp = new javax.swing.JLabel();
        pnlSearch = new javax.swing.JPanel();
        lblDate = new javax.swing.JLabel();
        spnBookingDate = new javax.swing.JSpinner();
        spnBookingDate.setModel(new javax.swing.SpinnerDateModel());
        spnBookingDate.addChangeListener(new javax.swing.event.ChangeListener() {
            @Override
            public void stateChanged(javax.swing.event.ChangeEvent evt) {
                spnBookingDateStateChanged(evt);
            }
        });
        spnBookingDate.setEditor(new javax.swing.JSpinner.DateEditor(spnBookingDate, "dd/MM/yyyy"));
        btnSearch = new javax.swing.JButton();
        scrtblSlots = new javax.swing.JScrollPane();
        tblSlots = new javax.swing.JTable();
        pnlBookButtons = new javax.swing.JPanel();
        btnBook = new javax.swing.JButton();
        btnReschedule = new javax.swing.JButton();
        lblReschedule = new javax.swing.JLabel();
        pnlHistory = new javax.swing.JPanel();
        scrtblHistory = new javax.swing.JScrollPane();
        tblHistory = new javax.swing.JTable();
        btnHistory = new javax.swing.JButton();
        lblHistoryDetail = new javax.swing.JLabel();
        scrtxtHistory = new javax.swing.JScrollPane();
        txtHistory = new javax.swing.JTextArea();
        pnlPrescriptions = new javax.swing.JPanel();
        scrtblPrescriptions = new javax.swing.JScrollPane();
        tblPrescriptions = new javax.swing.JTable();
        btnPrescription = new javax.swing.JButton();
        scrtxtPrescription = new javax.swing.JScrollPane();
        txtPrescription = new javax.swing.JTextArea();
        pnlTests = new javax.swing.JPanel();
        scrtblRequests = new javax.swing.JScrollPane();
        tblRequests = new javax.swing.JTable();
        btnResult = new javax.swing.JButton();
        scrtxtResult = new javax.swing.JScrollPane();
        txtResult = new javax.swing.JTextArea();
        pnlBills = new javax.swing.JPanel();
        lblBillHelp = new javax.swing.JLabel();
        scrtblBills = new javax.swing.JScrollPane();
        tblBills = new javax.swing.JTable();
        lblBillNote = new javax.swing.JLabel();
        btnPrintReceipt = new javax.swing.JButton();
        pnlFeedback = new javax.swing.JPanel();
        lblFeedbackVisit = new javax.swing.JLabel();
        pnlRating = new javax.swing.JPanel();
        lblRating = new javax.swing.JLabel();
        cmbRating = new javax.swing.JComboBox<String>();
        lblClinicRating = new javax.swing.JLabel();
        cmbClinicRating = new javax.swing.JComboBox<String>();
        lblComment = new javax.swing.JLabel();
        txtComment = new javax.swing.JTextField();
        btnSaveFeedback = new javax.swing.JButton();
        scrtblFeedback = new javax.swing.JScrollPane();
        tblFeedback = new javax.swing.JTable();
        btnEditFeedback = new javax.swing.JButton();
        pnlProfile = new javax.swing.JPanel();
        lblPatientId = new javax.swing.JLabel();
        pnlName = new javax.swing.JPanel();
        lblName = new javax.swing.JLabel();
        txtName = new javax.swing.JTextField();
        lblPhone = new javax.swing.JLabel();
        txtPhone = new javax.swing.JTextField();
        pnlEmail = new javax.swing.JPanel();
        lblEmail = new javax.swing.JLabel();
        txtEmail = new javax.swing.JTextField();
        lblDob = new javax.swing.JLabel();
        txtDob = new javax.swing.JTextField();
        lblInsurance = new javax.swing.JLabel();
        lblSummary = new javax.swing.JLabel();
        scrtxtSummary = new javax.swing.JScrollPane();
        txtSummary = new javax.swing.JTextArea();
        lblPasswordHelp = new javax.swing.JLabel();
        pnlPassword = new javax.swing.JPanel();
        lblCurrent = new javax.swing.JLabel();
        txtCurrent = new javax.swing.JPasswordField();
        lblNew = new javax.swing.JLabel();
        txtNew = new javax.swing.JPasswordField();
        lblConfirm = new javax.swing.JLabel();
        txtConfirm = new javax.swing.JPasswordField();
        pnlProfileButtons = new javax.swing.JPanel();
        btnSaveProfile = new javax.swing.JButton();
        btnReloadProfile = new javax.swing.JButton();
        pnlNotifications = new javax.swing.JPanel();
        lblReminderHelp = new javax.swing.JLabel();
        scrtblNotifications = new javax.swing.JScrollPane();
        tblNotifications = new javax.swing.JTable();
        lblReminderNote = new javax.swing.JLabel();
        lblStatus = new javax.swing.JLabel();
        setDefaultCloseOperation(2);
        setTitle("Gani Gani Hospital - Patient");
        lblTitle.setText("Gani Gani Hospital Management System");
        lblPatient.setText("Patient");
        btnRefresh.setText("Refresh");
        btnRefresh.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRefreshActionPerformed(evt);
            }
        });
        btnLogout.setText("Logout");
        btnLogout.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnLogoutActionPerformed(evt);
            }
        });
        lblAppointmentHelp.setText("Choose an appointment to reschedule or cancel. You can rate a completed visit.");
        tblAppointments.setModel(new javax.swing.table.DefaultTableModel(new Object[][] {
        }, new String[] {
            "ID", "Doctor ID", "Doctor", "Date", "Time", "Status"
        }) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        });
        btnPrepare.setText("Choose Appointment");
        btnPrepare.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnPrepareActionPerformed(evt);
            }
        });
        btnCancel.setText("Cancel Appointment");
        btnCancel.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCancelActionPerformed(evt);
            }
        });
        btnFeedbackVisit.setText("Rate Visit");
        btnFeedbackVisit.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnFeedbackVisitActionPerformed(evt);
            }
        });
        lblSelected.setText("Choose an appointment to reschedule.");
        lblSlotHelp.setText("Choose a department, doctor and date, then show available 30-minute slots.");
        lblDate.setText("Date:");
        btnSearch.setText("View Available Slots");
        btnSearch.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSearchActionPerformed(evt);
            }
        });
        tblSlots.setModel(new javax.swing.table.DefaultTableModel(new Object[][] {
        }, new String[] {
            "Doctor ID", "Doctor", "Specialty", "Date", "Time"
        }) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        });
        btnBook.setText("Book Appointment");
        btnBook.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnBookActionPerformed(evt);
            }
        });
        btnReschedule.setText("Reschedule");
        btnReschedule.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRescheduleActionPerformed(evt);
            }
        });
        lblReschedule.setText("To reschedule, choose your appointment first, then pick a new time with the same doctor.");
        tblHistory.setModel(new javax.swing.table.DefaultTableModel(new Object[][] {
        }, new String[] {
            "Record", "Appointment", "Doctor", "Saved at", "Temperature", "Pulse", "Blood pressure"
        }) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        });
        btnHistory.setText("View Consultation Notes");
        btnHistory.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnHistoryActionPerformed(evt);
            }
        });
        lblHistoryDetail.setText("Selected consultation (read-only)");
        txtHistory.setLineWrap(true);
        txtHistory.setWrapStyleWord(true);
        txtHistory.setEditable(false);
        tblPrescriptions.setModel(new javax.swing.table.DefaultTableModel(new Object[][] {
        }, new String[] {
            "ID", "Appointment", "Medicine", "Dosage", "Issued at"
        }) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        });
        btnPrescription.setText("View Prescription");
        btnPrescription.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnPrescriptionActionPerformed(evt);
            }
        });
        txtPrescription.setLineWrap(true);
        txtPrescription.setWrapStyleWord(true);
        txtPrescription.setEditable(false);
        tblRequests.setModel(new javax.swing.table.DefaultTableModel(new Object[][] {}, new String[] {"Request ID", "Appointment", "Type", "Priority", "Status", "Facility"}) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        });
        btnResult.setText("View Request and Result");
        btnResult.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnResultActionPerformed(evt);
            }
        });
        txtResult.setLineWrap(true);
        txtResult.setWrapStyleWord(true);
        txtResult.setEditable(false);
        lblBillHelp.setText("Your bills appear here after a visit is completed.");
        tblBills.setModel(new javax.swing.table.DefaultTableModel(new Object[][] {
        }, new String[] {
            "Bill ID", "Appointment", "Base (MYR)", "Check-up fee", "Grade fee", "Discount", "Final (MYR)", "Grade"
        }) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        });
        lblBillNote.setText("A bill is not a payment receipt. Contact hospital staff about payment.");
        btnPrintReceipt.setText("Print Receipt");
        btnPrintReceipt.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnPrintReceiptActionPerformed(evt);
            }
        });
        lblFeedbackVisit.setText("Choose a completed visit from My Appointments.");
        lblRating.setText("Doctor rating (1\u20135)");
        cmbRating.setModel(new javax.swing.DefaultComboBoxModel<String>(new String[] {
            "1", "2", "3", "4", "5"
        }));
        lblClinicRating.setText("Clinic rating (1\u20135)");
        cmbClinicRating.setModel(new javax.swing.DefaultComboBoxModel<String>(new String[] {
            "1", "2", "3", "4", "5"
        }));
        lblComment.setText("Comment on your doctor and visit (one line, up to 500 characters)");
        btnSaveFeedback.setText("Save Feedback");
        btnSaveFeedback.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSaveFeedbackActionPerformed(evt);
            }
        });
        tblFeedback.setModel(new javax.swing.table.DefaultTableModel(new Object[][] {
        }, new String[] {
            "ID", "Appointment", "Doctor", "Doctor rating", "Clinic rating", "Comment", "Saved at"
        }) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        });
        btnEditFeedback.setText("Edit Feedback");
        btnEditFeedback.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnEditFeedbackActionPerformed(evt);
            }
        });
        lblPatientId.setText("Patient ID");
        lblName.setText("Name");
        lblPhone.setText("Phone");
        lblEmail.setText("Email");
        lblDob.setText("Date of birth (YYYY-MM-DD)");
        lblInsurance.setText("Insurance: - (managed by Admin)");
        lblSummary.setText("Medical history summary (managed by hospital staff)");
        txtSummary.setLineWrap(true);
        txtSummary.setWrapStyleWord(true);
        txtSummary.setEditable(false);
        lblPasswordHelp.setText("To change password, fill all three fields below. Otherwise leave them blank.");
        lblCurrent.setText("Current password");
        lblNew.setText("New password");
        lblConfirm.setText("Confirm new");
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
        lblReminderHelp.setText("Upcoming visits in the next 24 hours and completed visits you can rate.");
        tblNotifications.setModel(new javax.swing.table.DefaultTableModel(new Object[][] {
        }, new String[] {
            "Type", "Appointment", "Message"
        }) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        });
        lblReminderNote.setText("These reminders update when you log in or refresh. No emails are sent.");
        lblStatus.setText("Ready");
        javax.swing.GroupLayout pnlTopLayout = new javax.swing.GroupLayout(pnlTop);
        pnlTop.setLayout(pnlTopLayout);
        pnlTopLayout.setHorizontalGroup(pnlTopLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlTopLayout.createSequentialGroup().addComponent(lblPatient, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnRefresh, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnLogout, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE)));
        pnlTopLayout.setVerticalGroup(pnlTopLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlTopLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblPatient, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnRefresh, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnLogout, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)));
        scrtblAppointments.setViewportView(tblAppointments);
        javax.swing.GroupLayout pnlAppointmentButtonsLayout = new javax.swing.GroupLayout(pnlAppointmentButtons);
        pnlAppointmentButtons.setLayout(pnlAppointmentButtonsLayout);
        pnlAppointmentButtonsLayout.setHorizontalGroup(pnlAppointmentButtonsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlAppointmentButtonsLayout.createSequentialGroup().addComponent(btnPrepare, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnCancel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnFeedbackVisit, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE)));
        pnlAppointmentButtonsLayout.setVerticalGroup(pnlAppointmentButtonsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlAppointmentButtonsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(btnPrepare, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnCancel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnFeedbackVisit, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)));
        javax.swing.GroupLayout pnlAppointmentsLayout = new javax.swing.GroupLayout(pnlAppointments);
        pnlAppointments.setLayout(pnlAppointmentsLayout);
        pnlAppointmentsLayout.setHorizontalGroup(pnlAppointmentsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlAppointmentsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblAppointmentHelp, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(scrtblAppointments, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(pnlAppointmentButtons, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(lblSelected, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)));
        pnlAppointmentsLayout.setVerticalGroup(pnlAppointmentsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlAppointmentsLayout.createSequentialGroup().addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 12, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblAppointmentHelp, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(scrtblAppointments, 0, 290, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(pnlAppointmentButtons, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblSelected, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(0, 4, Short.MAX_VALUE)));
        tabPatient.addTab("My Appointments", pnlAppointments);
        javax.swing.GroupLayout pnlSearchLayout = new javax.swing.GroupLayout(pnlSearch);
        pnlSearch.setLayout(pnlSearchLayout);
        pnlSearchLayout.setHorizontalGroup(pnlSearchLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlSearchLayout.createSequentialGroup().addComponent(lblDate, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(spnBookingDate, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnSearch, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE)));
        pnlSearchLayout.setVerticalGroup(pnlSearchLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlSearchLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblDate, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(spnBookingDate, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnSearch, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)));
        scrtblSlots.setViewportView(tblSlots);
        javax.swing.GroupLayout pnlBookButtonsLayout = new javax.swing.GroupLayout(pnlBookButtons);
        pnlBookButtons.setLayout(pnlBookButtonsLayout);
        pnlBookButtonsLayout.setHorizontalGroup(pnlBookButtonsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlBookButtonsLayout.createSequentialGroup().addComponent(btnBook, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnReschedule, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE)));
        pnlBookButtonsLayout.setVerticalGroup(pnlBookButtonsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlBookButtonsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(btnBook, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnReschedule, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)));
        javax.swing.GroupLayout pnlBookingLayout = new javax.swing.GroupLayout(pnlBooking);
        pnlBooking.setLayout(pnlBookingLayout);
        pnlBookingLayout.setHorizontalGroup(pnlBookingLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlBookingLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblSlotHelp, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(pnlBookingChoices, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(pnlSearch, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(scrtblSlots, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(pnlBookButtons, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(lblReschedule, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)));
        pnlBookingLayout.setVerticalGroup(pnlBookingLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlBookingLayout.createSequentialGroup().addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 12, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblSlotHelp, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(pnlBookingChoices, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(pnlSearch, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(scrtblSlots, 0, 250, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(pnlBookButtons, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblReschedule, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(0, 4, Short.MAX_VALUE)));
        tabPatient.addTab("Book / Reschedule", pnlBooking);
        scrtblHistory.setViewportView(tblHistory);
        scrtxtHistory.setViewportView(txtHistory);
        javax.swing.GroupLayout pnlHistoryLayout = new javax.swing.GroupLayout(pnlHistory);
        pnlHistory.setLayout(pnlHistoryLayout);
        pnlHistoryLayout.setHorizontalGroup(pnlHistoryLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlHistoryLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(scrtblHistory, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(btnHistory, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblHistoryDetail, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(scrtxtHistory, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)));
        pnlHistoryLayout.setVerticalGroup(pnlHistoryLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlHistoryLayout.createSequentialGroup().addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 12, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(scrtblHistory, 0, 200, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnHistory, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblHistoryDetail, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(scrtxtHistory, 0, 180, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(0, 4, Short.MAX_VALUE)));
        tabPatient.addTab("Medical History", pnlHistory);
        scrtblPrescriptions.setViewportView(tblPrescriptions);
        scrtxtPrescription.setViewportView(txtPrescription);
        javax.swing.GroupLayout pnlPrescriptionsLayout = new javax.swing.GroupLayout(pnlPrescriptions);
        pnlPrescriptions.setLayout(pnlPrescriptionsLayout);
        pnlPrescriptionsLayout.setHorizontalGroup(pnlPrescriptionsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlPrescriptionsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(scrtblPrescriptions, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(btnPrescription, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(scrtxtPrescription, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)));
        pnlPrescriptionsLayout.setVerticalGroup(pnlPrescriptionsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlPrescriptionsLayout.createSequentialGroup().addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 12, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(scrtblPrescriptions, 0, 200, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnPrescription, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(scrtxtPrescription, 0, 190, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(0, 4, Short.MAX_VALUE)));
        tabPatient.addTab("Prescriptions", pnlPrescriptions);
        scrtblRequests.setViewportView(tblRequests);
        scrtxtResult.setViewportView(txtResult);
        javax.swing.GroupLayout pnlTestsLayout = new javax.swing.GroupLayout(pnlTests);
        pnlTests.setLayout(pnlTestsLayout);
        pnlTestsLayout.setHorizontalGroup(pnlTestsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlTestsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(scrtblRequests, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(btnResult, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(scrtxtResult, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)));
        pnlTestsLayout.setVerticalGroup(pnlTestsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlTestsLayout.createSequentialGroup().addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 12, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(scrtblRequests, 0, 200, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnResult, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(scrtxtResult, 0, 190, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(0, 4, Short.MAX_VALUE)));
        tabPatient.addTab("Tests / Results", pnlTests);
        scrtblBills.setViewportView(tblBills);
        javax.swing.GroupLayout pnlBillsLayout = new javax.swing.GroupLayout(pnlBills);
        pnlBills.setLayout(pnlBillsLayout);
        pnlBillsLayout.setHorizontalGroup(pnlBillsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlBillsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblBillHelp, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(scrtblBills, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(btnPrintReceipt, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblBillNote, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)));
        pnlBillsLayout.setVerticalGroup(pnlBillsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlBillsLayout.createSequentialGroup().addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 12, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblBillHelp, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(scrtblBills, 0, 330, Short.MAX_VALUE).addComponent(btnPrintReceipt, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblBillNote, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(0, 4, Short.MAX_VALUE)));
        tabPatient.addTab("My Bills", pnlBills);
        javax.swing.GroupLayout pnlRatingLayout = new javax.swing.GroupLayout(pnlRating);
        pnlRating.setLayout(pnlRatingLayout);
        pnlRatingLayout.setHorizontalGroup(pnlRatingLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlRatingLayout.createSequentialGroup().addComponent(lblRating, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(cmbRating, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(lblClinicRating, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(cmbClinicRating, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE)));
        pnlRatingLayout.setVerticalGroup(pnlRatingLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlRatingLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblRating, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(cmbRating, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblClinicRating, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(cmbClinicRating, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)));
        scrtblFeedback.setViewportView(tblFeedback);
        javax.swing.GroupLayout pnlFeedbackLayout = new javax.swing.GroupLayout(pnlFeedback);
        pnlFeedback.setLayout(pnlFeedbackLayout);
        pnlFeedbackLayout.setHorizontalGroup(pnlFeedbackLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlFeedbackLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblFeedbackVisit, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(pnlRating, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(lblComment, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtComment, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(btnSaveFeedback, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(scrtblFeedback, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(btnEditFeedback, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)));
        pnlFeedbackLayout.setVerticalGroup(pnlFeedbackLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlFeedbackLayout.createSequentialGroup().addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 12, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblFeedbackVisit, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(pnlRating, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblComment, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtComment, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnSaveFeedback, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(scrtblFeedback, 0, 220, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnEditFeedback, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(0, 4, Short.MAX_VALUE)));
        tabPatient.addTab("Feedback", pnlFeedback);
        javax.swing.GroupLayout pnlNameLayout = new javax.swing.GroupLayout(pnlName);
        pnlName.setLayout(pnlNameLayout);
        pnlNameLayout.setHorizontalGroup(pnlNameLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlNameLayout.createSequentialGroup().addComponent(lblName, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtName, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblPhone, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtPhone, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE)));
        pnlNameLayout.setVerticalGroup(pnlNameLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlNameLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblName, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtName, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblPhone, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtPhone, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)));
        javax.swing.GroupLayout pnlEmailLayout = new javax.swing.GroupLayout(pnlEmail);
        pnlEmail.setLayout(pnlEmailLayout);
        pnlEmailLayout.setHorizontalGroup(pnlEmailLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlEmailLayout.createSequentialGroup().addComponent(lblEmail, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtEmail, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblDob, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtDob, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE)));
        pnlEmailLayout.setVerticalGroup(pnlEmailLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlEmailLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblEmail, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtEmail, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblDob, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtDob, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)));
        scrtxtSummary.setViewportView(txtSummary);
        javax.swing.GroupLayout pnlPasswordLayout = new javax.swing.GroupLayout(pnlPassword);
        pnlPassword.setLayout(pnlPasswordLayout);
        pnlPasswordLayout.setHorizontalGroup(pnlPasswordLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlPasswordLayout.createSequentialGroup().addComponent(lblCurrent, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtCurrent, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblNew, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtNew, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblConfirm, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtConfirm, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE)));
        pnlPasswordLayout.setVerticalGroup(pnlPasswordLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlPasswordLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblCurrent, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtCurrent, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblNew, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtNew, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblConfirm, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtConfirm, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)));
        javax.swing.GroupLayout pnlProfileButtonsLayout = new javax.swing.GroupLayout(pnlProfileButtons);
        pnlProfileButtons.setLayout(pnlProfileButtonsLayout);
        pnlProfileButtonsLayout.setHorizontalGroup(pnlProfileButtonsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlProfileButtonsLayout.createSequentialGroup().addComponent(btnSaveProfile, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnReloadProfile, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE)));
        pnlProfileButtonsLayout.setVerticalGroup(pnlProfileButtonsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlProfileButtonsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(btnSaveProfile, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnReloadProfile, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)));
        javax.swing.GroupLayout pnlProfileLayout = new javax.swing.GroupLayout(pnlProfile);
        pnlProfile.setLayout(pnlProfileLayout);
        pnlProfileLayout.setHorizontalGroup(pnlProfileLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlProfileLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblPatientId, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(pnlName, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(pnlEmail, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(lblInsurance, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblSummary, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(scrtxtSummary, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(lblPasswordHelp, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(pnlPassword, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(pnlProfileButtons, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)));
        pnlProfileLayout.setVerticalGroup(pnlProfileLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlProfileLayout.createSequentialGroup().addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 12, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblPatientId, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(pnlName, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(pnlEmail, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblInsurance, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblSummary, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(scrtxtSummary, 0, 70, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblPasswordHelp, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(pnlPassword, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(pnlProfileButtons, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(0, 4, Short.MAX_VALUE)));
        tabPatient.addTab("My Profile", pnlProfile);
        scrtblNotifications.setViewportView(tblNotifications);
        javax.swing.GroupLayout pnlNotificationsLayout = new javax.swing.GroupLayout(pnlNotifications);
        pnlNotifications.setLayout(pnlNotificationsLayout);
        pnlNotificationsLayout.setHorizontalGroup(pnlNotificationsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlNotificationsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblReminderHelp, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(scrtblNotifications, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(lblReminderNote, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)));
        pnlNotificationsLayout.setVerticalGroup(pnlNotificationsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(pnlNotificationsLayout.createSequentialGroup().addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 12, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblReminderHelp, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(scrtblNotifications, 0, 370, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblReminderNote, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(0, 4, Short.MAX_VALUE)));
        tabPatient.addTab("Reminders", pnlNotifications);
        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(layout.createSequentialGroup().addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 12, javax.swing.GroupLayout.PREFERRED_SIZE).addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblTitle, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(pnlTop, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(tabPatient, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(lblStatus, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 12, javax.swing.GroupLayout.PREFERRED_SIZE));
        layout.setVerticalGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(layout.createSequentialGroup().addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 12, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblTitle, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(pnlTop, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(tabPatient, 0, 530, Short.MAX_VALUE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblStatus, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(0, 4, Short.MAX_VALUE)));
        pnlAppointments.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));
        pnlBooking.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));
        pnlHistory.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));
        pnlPrescriptions.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));
        pnlTests.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));
        pnlBills.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));
        pnlFeedback.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));
        pnlProfile.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));
        pnlNotifications.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));
        tblAppointments.setRowHeight(27);
        tblSlots.setRowHeight(27);
        tblHistory.setRowHeight(27);
        txtHistory.setLineWrap(true);
        txtHistory.setWrapStyleWord(true);
        tblPrescriptions.setRowHeight(27);
        txtPrescription.setLineWrap(true);
        txtPrescription.setWrapStyleWord(true);
        tblRequests.setRowHeight(27);
        txtResult.setLineWrap(true);
        txtResult.setWrapStyleWord(true);
        tblBills.setRowHeight(27);
        tblFeedback.setRowHeight(27);
        txtSummary.setLineWrap(true);
        txtSummary.setWrapStyleWord(true);
        tblNotifications.setRowHeight(27);
        pack();
    }//GEN-END:initComponents
    // </editor-fold>
    private void btnRefreshActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRefreshActionPerformed
        try {
            refreshConfirmed();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnRefreshActionPerformed
    private void btnLogoutActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnLogoutActionPerformed
        try {
            logout();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnLogoutActionPerformed
    private void btnPrepareActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnPrepareActionPerformed
        try {
            prepareReschedule();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnPrepareActionPerformed
    private void btnCancelActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCancelActionPerformed
        try {
            cancel();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnCancelActionPerformed
    private void btnFeedbackVisitActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnFeedbackVisitActionPerformed
        try {
            prepareFeedback();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnFeedbackVisitActionPerformed
    private void btnSearchActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSearchActionPerformed
        try {
            searchSlots();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnSearchActionPerformed
    private void btnBookActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnBookActionPerformed
        try {
            book();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnBookActionPerformed
    private void btnRescheduleActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRescheduleActionPerformed
        try {
            reschedule();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnRescheduleActionPerformed
    private void btnHistoryActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnHistoryActionPerformed
        try {
            viewHistory();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnHistoryActionPerformed
    private void btnPrescriptionActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnPrescriptionActionPerformed
        try {
            viewPrescription();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnPrescriptionActionPerformed
    private void btnResultActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnResultActionPerformed
        try {
            viewRequest();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnResultActionPerformed
    private void btnSaveFeedbackActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSaveFeedbackActionPerformed
        try {
            saveFeedback();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnSaveFeedbackActionPerformed
    private void btnEditFeedbackActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnEditFeedbackActionPerformed
        try {
            editFeedback();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnEditFeedbackActionPerformed
    private void btnSaveProfileActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSaveProfileActionPerformed
        try {
            saveProfile();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnSaveProfileActionPerformed
    private void btnReloadProfileActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnReloadProfileActionPerformed
        try {
            reloadProfile();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnReloadProfileActionPerformed
    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnBook;
    private javax.swing.JButton btnCancel;
    private javax.swing.JButton btnEditFeedback;
    private javax.swing.JButton btnFeedbackVisit;
    private javax.swing.JButton btnHistory;
    private javax.swing.JButton btnLogout;
    private javax.swing.JButton btnPrepare;
    private javax.swing.JButton btnPrescription;
    private javax.swing.JButton btnPrintReceipt;
    private javax.swing.JButton btnRefresh;
    private javax.swing.JButton btnReloadProfile;
    private javax.swing.JButton btnReschedule;
    private javax.swing.JButton btnResult;
    private javax.swing.JButton btnSaveFeedback;
    private javax.swing.JButton btnSaveProfile;
    private javax.swing.JButton btnSearch;
    private javax.swing.JComboBox<String> cmbClinicRating;
    private javax.swing.JComboBox<String> cmbRating;
    private javax.swing.JLabel lblAppointmentHelp;
    private javax.swing.JLabel lblBillHelp;
    private javax.swing.JLabel lblBillNote;
    private javax.swing.JLabel lblClinicRating;
    private javax.swing.JLabel lblComment;
    private javax.swing.JLabel lblConfirm;
    private javax.swing.JLabel lblCurrent;
    private javax.swing.JLabel lblDate;
    private javax.swing.JLabel lblDob;
    private javax.swing.JLabel lblEmail;
    private javax.swing.JLabel lblFeedbackVisit;
    private javax.swing.JLabel lblHistoryDetail;
    private javax.swing.JLabel lblInsurance;
    private javax.swing.JLabel lblName;
    private javax.swing.JLabel lblNew;
    private javax.swing.JLabel lblPasswordHelp;
    private javax.swing.JLabel lblPatient;
    private javax.swing.JLabel lblPatientId;
    private javax.swing.JLabel lblPhone;
    private javax.swing.JLabel lblRating;
    private javax.swing.JLabel lblReminderHelp;
    private javax.swing.JLabel lblReminderNote;
    private javax.swing.JLabel lblReschedule;
    private javax.swing.JLabel lblSelected;
    private javax.swing.JLabel lblSlotHelp;
    private javax.swing.JLabel lblStatus;
    private javax.swing.JLabel lblSummary;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlAppointmentButtons;
    private javax.swing.JPanel pnlAppointments;
    private javax.swing.JPanel pnlBills;
    private javax.swing.JPanel pnlBookButtons;
    private javax.swing.JPanel pnlBooking;
    private javax.swing.JPanel pnlEmail;
    private javax.swing.JPanel pnlFeedback;
    private javax.swing.JPanel pnlHistory;
    private javax.swing.JPanel pnlName;
    private javax.swing.JPanel pnlNotifications;
    private javax.swing.JPanel pnlPassword;
    private javax.swing.JPanel pnlPrescriptions;
    private javax.swing.JPanel pnlProfile;
    private javax.swing.JPanel pnlProfileButtons;
    private javax.swing.JPanel pnlRating;
    private javax.swing.JPanel pnlSearch;
    private javax.swing.JPanel pnlTests;
    private javax.swing.JPanel pnlTop;
    private javax.swing.JScrollPane scrtblAppointments;
    private javax.swing.JScrollPane scrtblBills;
    private javax.swing.JScrollPane scrtblFeedback;
    private javax.swing.JScrollPane scrtblHistory;
    private javax.swing.JScrollPane scrtblNotifications;
    private javax.swing.JScrollPane scrtblPrescriptions;
    private javax.swing.JScrollPane scrtblRequests;
    private javax.swing.JScrollPane scrtblSlots;
    private javax.swing.JScrollPane scrtxtHistory;
    private javax.swing.JScrollPane scrtxtPrescription;
    private javax.swing.JScrollPane scrtxtResult;
    private javax.swing.JScrollPane scrtxtSummary;
    private javax.swing.JTabbedPane tabPatient;
    private javax.swing.JTable tblAppointments;
    private javax.swing.JTable tblBills;
    private javax.swing.JTable tblFeedback;
    private javax.swing.JTable tblHistory;
    private javax.swing.JTable tblNotifications;
    private javax.swing.JTable tblPrescriptions;
    private javax.swing.JTable tblRequests;
    private javax.swing.JTable tblSlots;
    private javax.swing.JTextField txtComment;
    private javax.swing.JPasswordField txtConfirm;
    private javax.swing.JPasswordField txtCurrent;
    private javax.swing.JSpinner spnBookingDate;
    private javax.swing.JTextField txtDob;
    private javax.swing.JTextField txtEmail;
    private javax.swing.JTextArea txtHistory;
    private javax.swing.JTextField txtName;
    private javax.swing.JPasswordField txtNew;
    private javax.swing.JTextField txtPhone;
    private javax.swing.JTextArea txtPrescription;
    private javax.swing.JTextArea txtResult;
    private javax.swing.JTextArea txtSummary;
    private javax.swing.JPanel pnlBookingChoices;
    private javax.swing.JLabel lblDepartment;
    private javax.swing.JComboBox<String> cmbDepartment;
    private javax.swing.JLabel lblBookingDoctor;
    private javax.swing.JComboBox<String> cmbBookingDoctor;



    // End of variables declaration//GEN-END:variables
    private String profileFields() {
        return txtName.getText() + "|" + txtEmail.getText() + "|" + txtPhone.getText() + "|" + txtDob.getText() + "|" + new String(txtCurrent.getPassword()) + "|" + new String(txtNew.getPassword()) + "|" + new String(txtConfirm.getPassword());
    }

    private boolean profileChanged() {
        return !profileFields().equals(savedProfileFields);
    }

    public void showNotifications() {
        try {
            String text = "";
            for (Notification notification : service.getNotifications()) {
                text += notification.getNotificationType() + ": " + notification.getMessage() + "\n";
            }
            if (text.isEmpty()) {
                text = "No new notifications.";
            }
            JOptionPane.showMessageDialog(this, text, "Patient Notifications", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }

    private void btnPrintReceipt() throws IOException {
        String path = service.printReceipt(selectedId(tblBills));
        message("Receipt saved\n" + path, false);
    }

    private void btnPrintReceiptActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnPrintReceiptActionPerformed
        try {
            btnPrintReceipt();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnPrintReceiptActionPerformed

    private void cmbDepartmentActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbDepartmentActionPerformed
        try {
            departmentChanged();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_cmbDepartmentActionPerformed

    private void cmbBookingDoctorActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbBookingDoctorActionPerformed
        try {
            bookingDoctorChanged();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_cmbBookingDoctorActionPerformed
    private void loadDepartments() throws IOException {
        cmbDepartment.removeAllItems();
        for (String[] department : service.getDepartments()) {
            cmbDepartment.addItem(department[0] + " - " + department[1]);
        }
        loadDoctors();
    }

    private void loadDoctors() throws IOException {
        cmbBookingDoctor.removeAllItems();
        model(tblSlots).setRowCount(0);
        if (cmbDepartment.getSelectedIndex() < 0) {
            return;
        }
        String departmentId = ScreenSupport.comboId(cmbDepartment);
        for (String[] doctor : service.getDoctors(departmentId)) {
            cmbBookingDoctor.addItem(doctor[0] + " - " + doctor[2]);
        }
    }

    private void departmentChanged() throws IOException {
        if (service != null) {
            loadDoctors();
        }
    }

    private void bookingDoctorChanged() throws IOException {
        model(tblSlots).setRowCount(0);
    }

    private void selectChoice(JComboBox<String> combo, String id) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (combo.getItemAt(i).startsWith(id + " - ")) {
                combo.setSelectedIndex(i);
                return;
            }
        }
        throw new IllegalArgumentException("This doctor or department is no longer available. Refresh your account.");
    }

    private void spnBookingDateStateChanged(javax.swing.event.ChangeEvent evt) {//GEN-FIRST:event_spnBookingDateStateChanged
        if (service != null) {
            model(tblSlots).setRowCount(0);
            lblStatus.setText("Date changed. Click View Available Slots.");
        }
    }//GEN-LAST:event_spnBookingDateStateChanged

    private void applyStyle() {
        getContentPane().setBackground(AppStyle.BACKGROUND);
        AppStyle.heading(lblTitle);
        AppStyle.panels(new JPanel[] { pnlTop, pnlAppointments, pnlAppointmentButtons, pnlBooking, pnlSearch, pnlBookButtons, pnlBookingChoices, pnlHistory, pnlPrescriptions, pnlTests, pnlBills, pnlFeedback, pnlRating, pnlProfile, pnlName, pnlEmail, pnlPassword, pnlProfileButtons, pnlNotifications });
        AppStyle.buttons(new JButton[] { btnRefresh, btnLogout, btnPrepare, btnCancel, btnFeedbackVisit, btnSearch, btnBook, btnReschedule, btnHistory, btnPrescription, btnResult, btnPrintReceipt, btnSaveFeedback, btnEditFeedback, btnSaveProfile, btnReloadProfile }, AppStyle.LIGHT, AppStyle.TEXT);
        AppStyle.buttons(new JButton[] { btnBook, btnReschedule, btnSaveFeedback, btnSaveProfile }, AppStyle.PRIMARY, java.awt.Color.WHITE);
        AppStyle.buttons(new JButton[] { btnCancel }, AppStyle.ERROR, java.awt.Color.WHITE);
        AppStyle.tabs(tabPatient);
        AppStyle.table(tblAppointments);
        AppStyle.table(tblSlots);
        AppStyle.table(tblHistory);
        AppStyle.table(tblPrescriptions);
        AppStyle.table(tblRequests);
        AppStyle.table(tblBills);
        AppStyle.table(tblFeedback);
        AppStyle.table(tblNotifications);
        AppStyle.section(pnlBookingChoices, "1. Select Department and Doctor");
        AppStyle.section(pnlSearch, "2. Select Date");
        AppStyle.section(scrtblSlots, "3. Available Slots");
        pnlTop.setBackground(AppStyle.BACKGROUND);
        lblStatus.setForeground(AppStyle.MUTED);
        lblPatient.setForeground(AppStyle.MUTED);
    }

}
