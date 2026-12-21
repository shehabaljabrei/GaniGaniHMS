package com.ganigani.hms.gui;

import javax.swing.*;
import java.io.IOException;
import java.time.*;
import java.util.ArrayList;
import com.ganigani.hms.model.*;
import com.ganigani.hms.service.ManagerService;
import com.ganigani.hms.service.ReportGenerator;
import com.ganigani.hms.integration.AdminOperations;
import com.ganigani.hms.integration.SharedClinicalData;

public class ManagerFrame extends JFrame {
    private ManagerService service;
    private ReportGenerator reports;
    private MedicalManager manager;
    private ShiftRoster originalShift;
    private boolean editingDepartment;
    private Runnable onLogout;

    public ManagerFrame() {
        initComponents();
        applyStyle();
        ScreenSupport.configureDate(spnFromDate, LocalDate.now().withDayOfMonth(1));
        ScreenSupport.configureDate(spnToDate, LocalDate.now());
        setSize(1180, 720);
        setMinimumSize(new java.awt.Dimension(1040, 680));
        setLocationRelativeTo(null);
        txtCheckupId.setEditable(false);
        ScreenSupport.tables(new JTable[] {
            tblDepartments, tblShifts, tblVisits, tblBills, tblCheckups
        });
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
    }

    public ManagerFrame(String userId, Runnable onLogout) throws IOException {
        this();
        this.onLogout = onLogout;
        try {
            String[] user = AdminOperations.user(userId);
            if (!user[1].equals("MedicalManager")) {
                throw new IllegalArgumentException("Medical Manager account required.");
            }
            manager = new MedicalManager(user[0], user[2], user[3], user[4], user[5]);
            service = new ManagerService(ScreenSupport.store(), new SharedClinicalData(ScreenSupport.dataDirectory()));
            reports = new ReportGenerator(ScreenSupport.store());

            txtName.setText(user[2]);
            txtEmail.setText(user[3]);
            txtPhone.setText(user[5]);
            lblManagerId.setText("Manager ID: " + user[0]);
            lblAccount.setText(user[2] + " | Medical Manager | " + user[0]);
            newShift();
            refresh();
        } catch (IOException | RuntimeException ex) {
            dispose();
            throw ex;
        }
    }

    private void message(String text, boolean error) {
        lblStatus.setText(text);
        JOptionPane.showMessageDialog(this, text, "Medical Manager", error ? JOptionPane.ERROR_MESSAGE : JOptionPane.INFORMATION_MESSAGE);
    }

    private boolean confirm(String text) {
        return JOptionPane.showConfirmDialog(this, text, "Confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    private void refresh() throws IOException {
        java.util.List<Department> departments = service.departments();
        java.util.List<ShiftRoster> shifts = service.shifts();
        java.util.List<String[]> appointments = service.appointments();
        java.util.List<String[]> bills = service.bills();
        java.util.List<String[]> users = service.users();
        ScreenSupport.model(tblDepartments).setRowCount(0);
        for (Department department : departments) {
            ScreenSupport.model(tblDepartments).addRow(new Object[] {
                department.getDeptId(), department.getDeptName(), department.getSpecialty(), department.getDoctorIds().size()
            });
        }
        ScreenSupport.model(tblShifts).setRowCount(0);
        for (ShiftRoster shift : shifts) {
            ScreenSupport.model(tblShifts).addRow(new Object[] {
                shift.getDoctorId(), shift.getDayOfWeek(), shift.getStartTime(), shift.getEndTime()
            });
        }
        ScreenSupport.model(tblVisits).setRowCount(0);
        for (String[] row : appointments) {
            ScreenSupport.model(tblVisits).addRow(row);
        }
        ScreenSupport.model(tblBills).setRowCount(0);
        for (String[] row : bills) {
            ScreenSupport.model(tblBills).addRow(row);
        }
        Object selectedDoctor = cmbShiftDoctor.getSelectedItem();
        cmbShiftDoctor.removeAllItems();
        for (String[] user : users) {
            if (user[1].equals("Doctor")) {
                cmbShiftDoctor.addItem(user[0] + " - " + user[2]);
            }
        }
        if (selectedDoctor != null) {
            cmbShiftDoctor.setSelectedItem(selectedDoctor);
        }
        ScreenSupport.model(tblCheckups).setRowCount(0);
        for (CheckupType type : service.checkupTypes()) {
            ScreenSupport.model(tblCheckups).addRow(new Object[] {
                type.getTypeId(), type.getName(), String.format(java.util.Locale.US, "%.2f", type.getFee())
            });
        }
        lblStatus.setText("Records refreshed. Your form entries are still here.");
    }

    private void newDepartment() throws IOException {
        editingDepartment = false;
        txtDeptId.setEditable(true);
        txtDeptId.setText("");
        txtDeptName.setText("");
        txtSpecialty.setText("");
    }

    private void loadDepartment() throws IOException {
        String id = ScreenSupport.selectedId(tblDepartments);
        for (Department department : service.departments()) {
            if (department.getDeptId().equals(id)) {
                editingDepartment = true;
                txtDeptId.setText(id);
                txtDeptId.setEditable(false);
                txtDeptName.setText(department.getDeptName());
                txtSpecialty.setText(department.getSpecialty());
                return;
            }
        }
        throw new IllegalArgumentException("Department details changed. Please refresh.");
    }

    private void saveDepartment() throws IOException {
        String id = txtDeptId.getText().trim();
        if (!editingDepartment) {
            for (Department department : service.departments()) {
                if (department.getDeptId().equals(id)) {
                    throw new IllegalArgumentException("That ID exists. Load its row to edit it.");
                }
            }
        }
        service.saveDepartment(new Department(id, txtDeptName.getText(), txtSpecialty.getText(), new ArrayList<String>()));
        newDepartment();
        refresh();
        message("Department saved.", false);
    }

    private void deleteDepartment() throws IOException {
        String id = ScreenSupport.selectedId(tblDepartments);
        if (confirm("Delete department " + id + "?")) {
            service.deleteDepartment(id);
            newDepartment();
            refresh();
        }
    }

    private void newShift() throws IOException {
        originalShift = null;
        txtStart.setText("09:00");
        txtEnd.setText("17:00");
        lblShiftMode.setText("Adding a new shift.");
    }

    private ShiftRoster selectedShift() {
        int row = tblShifts.getSelectedRow();
        if (row < 0) {
            throw new IllegalArgumentException("Select a shift first.");
        }
        return new ShiftRoster(tblShifts.getValueAt(row, 0).toString(), DayOfWeek.valueOf(tblShifts.getValueAt(row, 1).toString()), LocalTime.parse(tblShifts.getValueAt(row, 2).toString()), LocalTime.parse(tblShifts.getValueAt(row, 3).toString()));
    }

    private void loadShift() throws IOException {
        originalShift = selectedShift();
        for (int i = 0; i < cmbShiftDoctor.getItemCount(); i++) {
            if (cmbShiftDoctor.getItemAt(i).startsWith(originalShift.getDoctorId() + " - ")) {
                cmbShiftDoctor.setSelectedIndex(i);
            }
        }
        cmbDay.setSelectedItem(originalShift.getDayOfWeek().toString());
        txtStart.setText(originalShift.getStartTime().toString());
        txtEnd.setText(originalShift.getEndTime().toString());
        lblShiftMode.setText("Editing " + originalShift.toLine());
    }

    private LocalTime time(String value) {
        try {
            return LocalTime.parse(value.trim());
        } catch (java.time.format.DateTimeParseException ex) {
            throw new IllegalArgumentException("Use a valid time in HH:mm format.");
        }
    }

    private void saveShift() throws IOException {
        ShiftRoster next = new ShiftRoster(ScreenSupport.comboId(cmbShiftDoctor), DayOfWeek.valueOf(cmbDay.getSelectedItem().toString()), time(txtStart.getText()), time(txtEnd.getText()));
        service.saveShift(originalShift, next);
        newShift();
        refresh();
        message("Shift saved.", false);
    }

    private void deleteShift() throws IOException {
        ShiftRoster selected = selectedShift();
        if (confirm("Delete this shift?")) {
            service.deleteShift(selected);
            newShift();
            refresh();
        }
    }

    private void report() throws IOException {
        LocalDate start = ScreenSupport.readDate(spnFromDate, "Start date");
        LocalDate end = ScreenSupport.readDate(spnToDate, "End date");
        if (start.equals(end)) {
            txtReport.setText(reports.generateReport(start).toString());
        } else {
            txtReport.setText(reports.generateReport(start, end).toString());
        }
        txtReport.setCaretPosition(0);
    }

    private void createBill() throws IOException {
        Billing bill = service.createBill(txtBillAppointment.getText().trim());
        refresh();
        message("Bill " + bill.getBillingId() + " created.", false);
    }

    private void saveProfile() throws IOException {
        service.updateProfile(manager, txtName.getText(), txtEmail.getText(), txtPhone.getText());
        lblAccount.setText(manager.getName() + " | Medical Manager | " + manager.getUserId());
        message("Profile saved.", false);
    }

    private void logout() throws IOException {
        if (!confirm("Log out? Save any unfinished form before leaving.")) {
            return;
        }
        dispose();
        if (onLogout != null) {
            onLogout.run();
        }
    }
    @SuppressWarnings("unchecked") // <editor-fold defaultstate="collapsed" desc="Generated Code">
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        pnlTop = new javax.swing.JPanel();
        lblTitle = new javax.swing.JLabel();
        btnRefresh = new javax.swing.JButton();
        btnLogout = new javax.swing.JButton();
        tabManager = new javax.swing.JTabbedPane();
        pnlDepartments = new javax.swing.JPanel();
        scrtblDepartments = new javax.swing.JScrollPane();
        tblDepartments = new javax.swing.JTable();
        pnlDeptActions = new javax.swing.JPanel();
        btnNewDepartment = new javax.swing.JButton();
        btnLoadDepartment = new javax.swing.JButton();
        btnDeleteDepartment = new javax.swing.JButton();
        pnlDeptFields = new javax.swing.JPanel();
        lblDeptId = new javax.swing.JLabel();
        txtDeptId = new javax.swing.JTextField();
        lblDeptName = new javax.swing.JLabel();
        txtDeptName = new javax.swing.JTextField();
        pnlSpecialty = new javax.swing.JPanel();
        lbltxtSpecialty = new javax.swing.JLabel();
        txtSpecialty = new javax.swing.JTextField();
        btnSaveDepartment = new javax.swing.JButton();
        pnlShifts = new javax.swing.JPanel();
        scrtblShifts = new javax.swing.JScrollPane();
        tblShifts = new javax.swing.JTable();
        pnlShiftActions = new javax.swing.JPanel();
        btnNewShift = new javax.swing.JButton();
        btnLoadShift = new javax.swing.JButton();
        btnDeleteShift = new javax.swing.JButton();
        pnlShiftDoctor = new javax.swing.JPanel();
        lblShiftDoctor = new javax.swing.JLabel();
        cmbShiftDoctor = new javax.swing.JComboBox<>();
        lblDay = new javax.swing.JLabel();
        cmbDay = new javax.swing.JComboBox<>();
        pnlShiftTime = new javax.swing.JPanel();
        lblStart = new javax.swing.JLabel();
        txtStart = new javax.swing.JTextField();
        lblEnd = new javax.swing.JLabel();
        txtEnd = new javax.swing.JTextField();
        btnSaveShift = new javax.swing.JButton();
        lblShiftMode = new javax.swing.JLabel();
        pnlVisits = new javax.swing.JPanel();
        scrtblVisits = new javax.swing.JScrollPane();
        tblVisits = new javax.swing.JTable();
        pnlBilling = new javax.swing.JPanel();
        lblBillHelp = new javax.swing.JLabel();
        scrtblBills = new javax.swing.JScrollPane();
        tblBills = new javax.swing.JTable();
        pnlBillAppointment = new javax.swing.JPanel();
        lbltxtBillAppointment = new javax.swing.JLabel();
        txtBillAppointment = new javax.swing.JTextField();
        btnBill = new javax.swing.JButton();
        pnlReports = new javax.swing.JPanel();
        pnlReportDates = new javax.swing.JPanel();
        lblFrom = new javax.swing.JLabel();
        spnFromDate = new javax.swing.JSpinner();
        lblTo = new javax.swing.JLabel();
        spnToDate = new javax.swing.JSpinner();
        btnReport = new javax.swing.JButton();
        scrtxtReport = new javax.swing.JScrollPane();
        txtReport = new javax.swing.JTextArea();
        pnlProfile = new javax.swing.JPanel();
        lblManagerId = new javax.swing.JLabel();
        pnlProfileName = new javax.swing.JPanel();
        lbltxtName = new javax.swing.JLabel();
        txtName = new javax.swing.JTextField();
        pnlProfileEmail = new javax.swing.JPanel();
        lbltxtEmail = new javax.swing.JLabel();
        txtEmail = new javax.swing.JTextField();
        pnlProfilePhone = new javax.swing.JPanel();
        lbltxtPhone = new javax.swing.JLabel();
        txtPhone = new javax.swing.JTextField();
        btnSaveProfile = new javax.swing.JButton();
        pnlCheckups = new javax.swing.JPanel();
        scrtblCheckups = new javax.swing.JScrollPane();
        tblCheckups = new javax.swing.JTable();
        pnlCheckupActions = new javax.swing.JPanel();
        btnAddCheckup = new javax.swing.JButton();
        btnUpdateCheckup = new javax.swing.JButton();
        btnDeleteCheckup = new javax.swing.JButton();
        pnlCheckupFields = new javax.swing.JPanel();
        lblCheckupId = new javax.swing.JLabel();
        txtCheckupId = new javax.swing.JTextField();
        lblCheckupName = new javax.swing.JLabel();
        txtCheckupName = new javax.swing.JTextField();
        pnlCheckupFee = new javax.swing.JPanel();
        lblCheckupFee = new javax.swing.JLabel();
        txtCheckupFee = new javax.swing.JTextField();
        btnLoadCheckup = new javax.swing.JButton();
        lblStatus = new javax.swing.JLabel();
        lblAccount = new javax.swing.JLabel();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Gani Gani Hospital - Medical Manager");

        lblTitle.setText("Gani Gani Hospital Management System");

        btnRefresh.setText("Refresh");
        btnRefresh.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRefreshActionPerformed(evt);
            }
        });

        btnLogout.setText("Logout");
        btnLogout.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnLogoutActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlTopLayout = new javax.swing.GroupLayout(pnlTop);
        pnlTop.setLayout(pnlTopLayout);
        pnlTopLayout.setHorizontalGroup(
            pnlTopLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlTopLayout.createSequentialGroup()
                .addComponent(lblTitle)
                .addGap(8, 8, 8)
                .addComponent(btnRefresh)
                .addGap(8, 8, 8)
                .addComponent(btnLogout)
                .addGap(8, 8, 8))
        );
        pnlTopLayout.setVerticalGroup(
            pnlTopLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(lblTitle)
            .addComponent(btnRefresh)
            .addComponent(btnLogout)
        );

        pnlDepartments.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));

        tblDepartments.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "ID", "Name", "Specialty", "Doctors"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblDepartments.setRowHeight(27);
        scrtblDepartments.setViewportView(tblDepartments);

        btnNewDepartment.setText("New Department");
        btnNewDepartment.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnNewDepartmentActionPerformed(evt);
            }
        });

        btnLoadDepartment.setText("Edit Department");
        btnLoadDepartment.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnLoadDepartmentActionPerformed(evt);
            }
        });

        btnDeleteDepartment.setText("Delete Department");
        btnDeleteDepartment.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnDeleteDepartmentActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlDeptActionsLayout = new javax.swing.GroupLayout(pnlDeptActions);
        pnlDeptActions.setLayout(pnlDeptActionsLayout);
        pnlDeptActionsLayout.setHorizontalGroup(
            pnlDeptActionsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlDeptActionsLayout.createSequentialGroup()
                .addComponent(btnNewDepartment)
                .addGap(8, 8, 8)
                .addComponent(btnLoadDepartment)
                .addGap(8, 8, 8)
                .addComponent(btnDeleteDepartment)
                .addGap(8, 8, 8))
        );
        pnlDeptActionsLayout.setVerticalGroup(
            pnlDeptActionsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(btnNewDepartment)
            .addComponent(btnLoadDepartment)
            .addComponent(btnDeleteDepartment)
        );

        lblDeptId.setText("Department ID");

        txtDeptId.setBorder(new javax.swing.border.SoftBevelBorder(javax.swing.border.BevelBorder.RAISED, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray));

        lblDeptName.setText("Name");

        txtDeptName.setBorder(new javax.swing.border.SoftBevelBorder(javax.swing.border.BevelBorder.RAISED, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray));

        javax.swing.GroupLayout pnlDeptFieldsLayout = new javax.swing.GroupLayout(pnlDeptFields);
        pnlDeptFields.setLayout(pnlDeptFieldsLayout);
        pnlDeptFieldsLayout.setHorizontalGroup(
            pnlDeptFieldsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlDeptFieldsLayout.createSequentialGroup()
                .addComponent(lblDeptId)
                .addGap(8, 8, 8)
                .addComponent(txtDeptId, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(8, 8, 8)
                .addComponent(lblDeptName)
                .addGap(8, 8, 8)
                .addComponent(txtDeptName, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(8, 8, 8))
        );
        pnlDeptFieldsLayout.setVerticalGroup(
            pnlDeptFieldsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(lblDeptId)
            .addComponent(txtDeptId, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addComponent(lblDeptName)
            .addComponent(txtDeptName, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
        );

        lbltxtSpecialty.setText("Specialty");

        txtSpecialty.setBorder(new javax.swing.border.SoftBevelBorder(javax.swing.border.BevelBorder.RAISED, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray));

        javax.swing.GroupLayout pnlSpecialtyLayout = new javax.swing.GroupLayout(pnlSpecialty);
        pnlSpecialty.setLayout(pnlSpecialtyLayout);
        pnlSpecialtyLayout.setHorizontalGroup(
            pnlSpecialtyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlSpecialtyLayout.createSequentialGroup()
                .addComponent(lbltxtSpecialty)
                .addGap(8, 8, 8)
                .addComponent(txtSpecialty, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(8, 8, 8))
        );
        pnlSpecialtyLayout.setVerticalGroup(
            pnlSpecialtyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(lbltxtSpecialty)
            .addComponent(txtSpecialty, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
        );

        btnSaveDepartment.setText("Save Department");
        btnSaveDepartment.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSaveDepartmentActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlDepartmentsLayout = new javax.swing.GroupLayout(pnlDepartments);
        pnlDepartments.setLayout(pnlDepartmentsLayout);
        pnlDepartmentsLayout.setHorizontalGroup(
            pnlDepartmentsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(scrtblDepartments, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(pnlDeptActions, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(pnlDeptFields, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(pnlSpecialty, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(btnSaveDepartment)
        );
        pnlDepartmentsLayout.setVerticalGroup(
            pnlDepartmentsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlDepartmentsLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(scrtblDepartments, 0, 209, Short.MAX_VALUE)
                .addGap(8, 8, 8)
                .addComponent(pnlDeptActions, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(8, 8, 8)
                .addComponent(pnlDeptFields, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(8, 8, 8)
                .addComponent(pnlSpecialty, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(8, 8, 8)
                .addComponent(btnSaveDepartment)
                .addGap(8, 102, Short.MAX_VALUE))
        );

        tabManager.addTab("Departments", pnlDepartments);

        pnlShifts.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));

        tblShifts.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Doctor ID", "Day", "Start", "End"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblShifts.setRowHeight(27);
        scrtblShifts.setViewportView(tblShifts);

        btnNewShift.setText("New Shift");
        btnNewShift.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnNewShiftActionPerformed(evt);
            }
        });

        btnLoadShift.setText("Edit Shift");
        btnLoadShift.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnLoadShiftActionPerformed(evt);
            }
        });

        btnDeleteShift.setText("Delete Shift");
        btnDeleteShift.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnDeleteShiftActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlShiftActionsLayout = new javax.swing.GroupLayout(pnlShiftActions);
        pnlShiftActions.setLayout(pnlShiftActionsLayout);
        pnlShiftActionsLayout.setHorizontalGroup(
            pnlShiftActionsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlShiftActionsLayout.createSequentialGroup()
                .addComponent(btnNewShift)
                .addGap(8, 8, 8)
                .addComponent(btnLoadShift)
                .addGap(8, 8, 8)
                .addComponent(btnDeleteShift)
                .addGap(8, 8, 8))
        );
        pnlShiftActionsLayout.setVerticalGroup(
            pnlShiftActionsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(btnNewShift)
            .addComponent(btnLoadShift)
            .addComponent(btnDeleteShift)
        );

        lblShiftDoctor.setText("Doctor");

        lblDay.setText("Day");

        cmbDay.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY" }));

        javax.swing.GroupLayout pnlShiftDoctorLayout = new javax.swing.GroupLayout(pnlShiftDoctor);
        pnlShiftDoctor.setLayout(pnlShiftDoctorLayout);
        pnlShiftDoctorLayout.setHorizontalGroup(
            pnlShiftDoctorLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlShiftDoctorLayout.createSequentialGroup()
                .addComponent(lblShiftDoctor)
                .addGap(8, 8, 8)
                .addComponent(cmbShiftDoctor, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(8, 8, 8)
                .addComponent(lblDay)
                .addGap(8, 8, 8)
                .addComponent(cmbDay, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(8, 8, 8))
        );
        pnlShiftDoctorLayout.setVerticalGroup(
            pnlShiftDoctorLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(lblShiftDoctor)
            .addComponent(cmbShiftDoctor, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addComponent(lblDay)
            .addComponent(cmbDay, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
        );

        lblStart.setText("Start (HH:mm)");

        txtStart.setBorder(new javax.swing.border.SoftBevelBorder(javax.swing.border.BevelBorder.RAISED, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray));

        lblEnd.setText("End (HH:mm)");

        txtEnd.setBorder(new javax.swing.border.SoftBevelBorder(javax.swing.border.BevelBorder.RAISED, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray));

        btnSaveShift.setText("Save Shift");
        btnSaveShift.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSaveShiftActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlShiftTimeLayout = new javax.swing.GroupLayout(pnlShiftTime);
        pnlShiftTime.setLayout(pnlShiftTimeLayout);
        pnlShiftTimeLayout.setHorizontalGroup(
            pnlShiftTimeLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlShiftTimeLayout.createSequentialGroup()
                .addComponent(lblStart)
                .addGap(8, 8, 8)
                .addComponent(txtStart, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(8, 8, 8)
                .addComponent(lblEnd)
                .addGap(8, 8, 8)
                .addComponent(txtEnd, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(8, 8, 8)
                .addComponent(btnSaveShift)
                .addGap(8, 8, 8))
        );
        pnlShiftTimeLayout.setVerticalGroup(
            pnlShiftTimeLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(lblStart)
            .addComponent(txtStart, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addComponent(lblEnd)
            .addComponent(txtEnd, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addComponent(btnSaveShift)
        );

        lblShiftMode.setText("Adding a new shift.");

        javax.swing.GroupLayout pnlShiftsLayout = new javax.swing.GroupLayout(pnlShifts);
        pnlShifts.setLayout(pnlShiftsLayout);
        pnlShiftsLayout.setHorizontalGroup(
            pnlShiftsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(scrtblShifts, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(pnlShiftActions, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(pnlShiftDoctor, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(pnlShiftTime, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(lblShiftMode)
        );
        pnlShiftsLayout.setVerticalGroup(
            pnlShiftsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlShiftsLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(scrtblShifts, 0, 233, Short.MAX_VALUE)
                .addGap(8, 8, 8)
                .addComponent(pnlShiftActions, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(8, 8, 8)
                .addComponent(pnlShiftDoctor, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(8, 8, 8)
                .addComponent(pnlShiftTime, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(8, 8, 8)
                .addComponent(lblShiftMode)
                .addGap(8, 84, Short.MAX_VALUE))
        );

        tabManager.addTab("Doctor Shifts", pnlShifts);

        pnlVisits.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));

        tblVisits.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "ID", "Patient", "Doctor", "Date / time", "Status"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblVisits.setRowHeight(27);
        scrtblVisits.setViewportView(tblVisits);

        javax.swing.GroupLayout pnlVisitsLayout = new javax.swing.GroupLayout(pnlVisits);
        pnlVisits.setLayout(pnlVisitsLayout);
        pnlVisitsLayout.setHorizontalGroup(
            pnlVisitsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(scrtblVisits, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );
        pnlVisitsLayout.setVerticalGroup(
            pnlVisitsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlVisitsLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(scrtblVisits, 0, 382, Short.MAX_VALUE)
                .addGap(8, 51, Short.MAX_VALUE))
        );

        tabManager.addTab("Appointments", pnlVisits);

        pnlBilling.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));

        lblBillHelp.setText("Bills are created when a visit is completed. Use this button if a completed visit has no bill.");

        tblBills.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "ID", "Appointment", "Patient", "Base", "Check-up", "Grade fee", "Discount", "Final", "Grade"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblBills.setRowHeight(27);
        scrtblBills.setViewportView(tblBills);

        lbltxtBillAppointment.setText("Completed appointment ID");

        txtBillAppointment.setBorder(new javax.swing.border.SoftBevelBorder(javax.swing.border.BevelBorder.RAISED, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray));

        javax.swing.GroupLayout pnlBillAppointmentLayout = new javax.swing.GroupLayout(pnlBillAppointment);
        pnlBillAppointment.setLayout(pnlBillAppointmentLayout);
        pnlBillAppointmentLayout.setHorizontalGroup(
            pnlBillAppointmentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlBillAppointmentLayout.createSequentialGroup()
                .addComponent(lbltxtBillAppointment)
                .addGap(8, 8, 8)
                .addComponent(txtBillAppointment, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(8, 8, 8))
        );
        pnlBillAppointmentLayout.setVerticalGroup(
            pnlBillAppointmentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(lbltxtBillAppointment)
            .addComponent(txtBillAppointment, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
        );

        btnBill.setText("Create Missing Bill");
        btnBill.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnBillActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlBillingLayout = new javax.swing.GroupLayout(pnlBilling);
        pnlBilling.setLayout(pnlBillingLayout);
        pnlBillingLayout.setHorizontalGroup(
            pnlBillingLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(lblBillHelp)
            .addComponent(scrtblBills, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(pnlBillAppointment, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(btnBill)
        );
        pnlBillingLayout.setVerticalGroup(
            pnlBillingLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlBillingLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(lblBillHelp)
                .addGap(8, 8, 8)
                .addComponent(scrtblBills, 0, 279, Short.MAX_VALUE)
                .addGap(8, 8, 8)
                .addComponent(pnlBillAppointment, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(8, 8, 8)
                .addComponent(btnBill)
                .addGap(8, 69, Short.MAX_VALUE))
        );

        tabManager.addTab("Billing", pnlBilling);

        pnlReports.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));

        lblFrom.setText("From Date:");

        spnFromDate.setModel(new javax.swing.SpinnerDateModel());
        spnFromDate.setEditor(new javax.swing.JSpinner.DateEditor(spnFromDate, "dd/MM/yyyy"));

        lblTo.setText("To Date:");

        spnToDate.setModel(new javax.swing.SpinnerDateModel());
        spnToDate.setEditor(new javax.swing.JSpinner.DateEditor(spnToDate, "dd/MM/yyyy"));

        btnReport.setText("Generate Report");
        btnReport.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnReportActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlReportDatesLayout = new javax.swing.GroupLayout(pnlReportDates);
        pnlReportDates.setLayout(pnlReportDatesLayout);
        pnlReportDatesLayout.setHorizontalGroup(
            pnlReportDatesLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlReportDatesLayout.createSequentialGroup()
                .addComponent(lblFrom)
                .addGap(8, 8, 8)
                .addComponent(spnFromDate, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(8, 8, 8)
                .addComponent(lblTo)
                .addGap(8, 8, 8)
                .addComponent(spnToDate, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(8, 8, 8)
                .addComponent(btnReport)
                .addGap(8, 8, 8))
        );
        pnlReportDatesLayout.setVerticalGroup(
            pnlReportDatesLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(lblFrom)
            .addComponent(spnFromDate, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addComponent(lblTo)
            .addComponent(spnToDate, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addComponent(btnReport)
        );

        txtReport.setEditable(false);
        txtReport.setLineWrap(true);
        txtReport.setWrapStyleWord(true);
        scrtxtReport.setViewportView(txtReport);

        javax.swing.GroupLayout pnlReportsLayout = new javax.swing.GroupLayout(pnlReports);
        pnlReports.setLayout(pnlReportsLayout);
        pnlReportsLayout.setHorizontalGroup(
            pnlReportsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(pnlReportDates, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(scrtxtReport, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );
        pnlReportsLayout.setVerticalGroup(
            pnlReportsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlReportsLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(pnlReportDates, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(8, 8, 8)
                .addComponent(scrtxtReport, 0, 367, Short.MAX_VALUE)
                .addGap(8, 35, Short.MAX_VALUE))
        );

        tabManager.addTab("Reports", pnlReports);

        pnlProfile.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));

        lblManagerId.setText("Manager ID");

        lbltxtName.setText("Name");

        txtName.setBorder(new javax.swing.border.SoftBevelBorder(javax.swing.border.BevelBorder.RAISED, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray));

        javax.swing.GroupLayout pnlProfileNameLayout = new javax.swing.GroupLayout(pnlProfileName);
        pnlProfileName.setLayout(pnlProfileNameLayout);
        pnlProfileNameLayout.setHorizontalGroup(
            pnlProfileNameLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlProfileNameLayout.createSequentialGroup()
                .addComponent(lbltxtName)
                .addGap(8, 8, 8)
                .addComponent(txtName, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(8, 8, 8))
        );
        pnlProfileNameLayout.setVerticalGroup(
            pnlProfileNameLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlProfileNameLayout.createSequentialGroup()
                .addComponent(lbltxtName)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
            .addComponent(txtName)
        );

        lbltxtEmail.setText("Email");

        txtEmail.setBorder(new javax.swing.border.SoftBevelBorder(javax.swing.border.BevelBorder.RAISED, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray));

        javax.swing.GroupLayout pnlProfileEmailLayout = new javax.swing.GroupLayout(pnlProfileEmail);
        pnlProfileEmail.setLayout(pnlProfileEmailLayout);
        pnlProfileEmailLayout.setHorizontalGroup(
            pnlProfileEmailLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlProfileEmailLayout.createSequentialGroup()
                .addComponent(lbltxtEmail)
                .addGap(8, 8, 8)
                .addComponent(txtEmail, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(8, 8, 8))
        );
        pnlProfileEmailLayout.setVerticalGroup(
            pnlProfileEmailLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(lbltxtEmail)
            .addComponent(txtEmail, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
        );

        lbltxtPhone.setText("Phone");

        txtPhone.setBorder(new javax.swing.border.SoftBevelBorder(javax.swing.border.BevelBorder.RAISED, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray));

        javax.swing.GroupLayout pnlProfilePhoneLayout = new javax.swing.GroupLayout(pnlProfilePhone);
        pnlProfilePhone.setLayout(pnlProfilePhoneLayout);
        pnlProfilePhoneLayout.setHorizontalGroup(
            pnlProfilePhoneLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlProfilePhoneLayout.createSequentialGroup()
                .addComponent(lbltxtPhone)
                .addGap(8, 8, 8)
                .addComponent(txtPhone, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(8, 8, 8))
        );
        pnlProfilePhoneLayout.setVerticalGroup(
            pnlProfilePhoneLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(lbltxtPhone)
            .addComponent(txtPhone, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
        );

        btnSaveProfile.setText("Update Profile");
        btnSaveProfile.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSaveProfileActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlProfileLayout = new javax.swing.GroupLayout(pnlProfile);
        pnlProfile.setLayout(pnlProfileLayout);
        pnlProfileLayout.setHorizontalGroup(
            pnlProfileLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(lblManagerId)
            .addComponent(pnlProfileName, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(pnlProfileEmail, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(pnlProfilePhone, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(btnSaveProfile)
        );
        pnlProfileLayout.setVerticalGroup(
            pnlProfileLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlProfileLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(lblManagerId)
                .addGap(8, 8, 8)
                .addComponent(pnlProfileName, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(8, 8, 8)
                .addComponent(pnlProfileEmail, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(8, 8, 8)
                .addComponent(pnlProfilePhone, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(8, 8, 8)
                .addComponent(btnSaveProfile)
                .addGap(8, 296, Short.MAX_VALUE))
        );

        tabManager.addTab("My Profile", pnlProfile);

        pnlCheckups.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));

        tblCheckups.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Type ID", "Name", "Fee (MYR)"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblCheckups.setRowHeight(27);
        scrtblCheckups.setViewportView(tblCheckups);

        btnAddCheckup.setText("Add");
        btnAddCheckup.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnAddCheckupActionPerformed(evt);
            }
        });

        btnUpdateCheckup.setText("Update Selected");
        btnUpdateCheckup.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnUpdateCheckupActionPerformed(evt);
            }
        });

        btnDeleteCheckup.setText("Delete Selected");
        btnDeleteCheckup.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnDeleteCheckupActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlCheckupActionsLayout = new javax.swing.GroupLayout(pnlCheckupActions);
        pnlCheckupActions.setLayout(pnlCheckupActionsLayout);
        pnlCheckupActionsLayout.setHorizontalGroup(
            pnlCheckupActionsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlCheckupActionsLayout.createSequentialGroup()
                .addComponent(btnAddCheckup)
                .addGap(8, 8, 8)
                .addComponent(btnUpdateCheckup)
                .addGap(8, 8, 8)
                .addComponent(btnDeleteCheckup)
                .addGap(8, 8, 8))
        );
        pnlCheckupActionsLayout.setVerticalGroup(
            pnlCheckupActionsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(btnAddCheckup)
            .addComponent(btnUpdateCheckup)
            .addComponent(btnDeleteCheckup)
        );

        lblCheckupId.setText("Type ID");

        txtCheckupId.setBorder(new javax.swing.border.SoftBevelBorder(javax.swing.border.BevelBorder.RAISED, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray));

        lblCheckupName.setText("Name");

        txtCheckupName.setBorder(new javax.swing.border.SoftBevelBorder(javax.swing.border.BevelBorder.RAISED, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray));

        javax.swing.GroupLayout pnlCheckupFieldsLayout = new javax.swing.GroupLayout(pnlCheckupFields);
        pnlCheckupFields.setLayout(pnlCheckupFieldsLayout);
        pnlCheckupFieldsLayout.setHorizontalGroup(
            pnlCheckupFieldsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlCheckupFieldsLayout.createSequentialGroup()
                .addComponent(lblCheckupId)
                .addGap(8, 8, 8)
                .addComponent(txtCheckupId, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(8, 8, 8)
                .addComponent(lblCheckupName)
                .addGap(8, 8, 8)
                .addComponent(txtCheckupName, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(8, 8, 8))
        );
        pnlCheckupFieldsLayout.setVerticalGroup(
            pnlCheckupFieldsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(lblCheckupId)
            .addComponent(txtCheckupId, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addComponent(lblCheckupName)
            .addComponent(txtCheckupName, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
        );

        lblCheckupFee.setText("Fee (MYR)");

        txtCheckupFee.setBorder(new javax.swing.border.SoftBevelBorder(javax.swing.border.BevelBorder.RAISED, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray));

        javax.swing.GroupLayout pnlCheckupFeeLayout = new javax.swing.GroupLayout(pnlCheckupFee);
        pnlCheckupFee.setLayout(pnlCheckupFeeLayout);
        pnlCheckupFeeLayout.setHorizontalGroup(
            pnlCheckupFeeLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlCheckupFeeLayout.createSequentialGroup()
                .addComponent(lblCheckupFee)
                .addGap(8, 8, 8)
                .addComponent(txtCheckupFee, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(8, 8, 8))
        );
        pnlCheckupFeeLayout.setVerticalGroup(
            pnlCheckupFeeLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(lblCheckupFee)
            .addComponent(txtCheckupFee, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
        );

        btnLoadCheckup.setText("Load Selected");
        btnLoadCheckup.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnLoadCheckupActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlCheckupsLayout = new javax.swing.GroupLayout(pnlCheckups);
        pnlCheckups.setLayout(pnlCheckupsLayout);
        pnlCheckupsLayout.setHorizontalGroup(
            pnlCheckupsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(scrtblCheckups, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(pnlCheckupActions, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(pnlCheckupFields, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(pnlCheckupFee, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(btnLoadCheckup)
        );
        pnlCheckupsLayout.setVerticalGroup(
            pnlCheckupsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlCheckupsLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(scrtblCheckups, 0, 209, Short.MAX_VALUE)
                .addGap(8, 8, 8)
                .addComponent(pnlCheckupActions, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(8, 8, 8)
                .addComponent(pnlCheckupFields, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(8, 8, 8)
                .addComponent(pnlCheckupFee, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(8, 8, 8)
                .addComponent(btnLoadCheckup)
                .addGap(8, 102, Short.MAX_VALUE))
        );

        tabManager.addTab("Check-up Types", pnlCheckups);

        lblStatus.setText("Ready");

        lblAccount.setText("Signed in");

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(12, 12, 12)
            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addComponent(pnlTop, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(lblAccount, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(tabManager, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(lblStatus))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(pnlTop, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(8, 8, 8)
                .addComponent(lblAccount)
                .addGap(8, 8, 8)
                .addComponent(tabManager, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(8, 8, 8)
                .addComponent(lblStatus)
                .addGap(8, 12, Short.MAX_VALUE))
        );
    }// </editor-fold>//GEN-END:initComponents
    // </editor-fold>
    private void btnRefreshActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRefreshActionPerformed
        try {
            refresh();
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
    private void btnNewDepartmentActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnNewDepartmentActionPerformed
        try {
            newDepartment();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnNewDepartmentActionPerformed
    private void btnLoadDepartmentActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnLoadDepartmentActionPerformed
        try {
            loadDepartment();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnLoadDepartmentActionPerformed
    private void btnDeleteDepartmentActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnDeleteDepartmentActionPerformed
        try {
            deleteDepartment();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnDeleteDepartmentActionPerformed
    private void btnSaveDepartmentActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSaveDepartmentActionPerformed
        try {
            saveDepartment();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnSaveDepartmentActionPerformed
    private void btnNewShiftActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnNewShiftActionPerformed
        try {
            newShift();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnNewShiftActionPerformed
    private void btnLoadShiftActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnLoadShiftActionPerformed
        try {
            loadShift();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnLoadShiftActionPerformed
    private void btnDeleteShiftActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnDeleteShiftActionPerformed
        try {
            deleteShift();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnDeleteShiftActionPerformed
    private void btnSaveShiftActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSaveShiftActionPerformed
        try {
            saveShift();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnSaveShiftActionPerformed
    private void btnBillActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnBillActionPerformed
        try {
            createBill();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnBillActionPerformed
    private void btnReportActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnReportActionPerformed
        try {
            report();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnReportActionPerformed
    private void btnSaveProfileActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSaveProfileActionPerformed
        try {
            saveProfile();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnSaveProfileActionPerformed
    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnAddCheckup;
    private javax.swing.JButton btnBill;
    private javax.swing.JButton btnDeleteCheckup;
    private javax.swing.JButton btnDeleteDepartment;
    private javax.swing.JButton btnDeleteShift;
    private javax.swing.JButton btnLoadCheckup;
    private javax.swing.JButton btnLoadDepartment;
    private javax.swing.JButton btnLoadShift;
    private javax.swing.JButton btnLogout;
    private javax.swing.JButton btnNewDepartment;
    private javax.swing.JButton btnNewShift;
    private javax.swing.JButton btnRefresh;
    private javax.swing.JButton btnReport;
    private javax.swing.JButton btnSaveDepartment;
    private javax.swing.JButton btnSaveProfile;
    private javax.swing.JButton btnSaveShift;
    private javax.swing.JButton btnUpdateCheckup;
    private javax.swing.JComboBox<String> cmbDay;
    private javax.swing.JComboBox<String> cmbShiftDoctor;
    private javax.swing.JLabel lblAccount;
    private javax.swing.JLabel lblBillHelp;
    private javax.swing.JLabel lblCheckupFee;
    private javax.swing.JLabel lblCheckupId;
    private javax.swing.JLabel lblCheckupName;
    private javax.swing.JLabel lblDay;
    private javax.swing.JLabel lblDeptId;
    private javax.swing.JLabel lblDeptName;
    private javax.swing.JLabel lblEnd;
    private javax.swing.JLabel lblFrom;
    private javax.swing.JLabel lblManagerId;
    private javax.swing.JLabel lblShiftDoctor;
    private javax.swing.JLabel lblShiftMode;
    private javax.swing.JLabel lblStart;
    private javax.swing.JLabel lblStatus;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblTo;
    private javax.swing.JLabel lbltxtBillAppointment;
    private javax.swing.JLabel lbltxtEmail;
    private javax.swing.JLabel lbltxtName;
    private javax.swing.JLabel lbltxtPhone;
    private javax.swing.JLabel lbltxtSpecialty;
    private javax.swing.JPanel pnlBillAppointment;
    private javax.swing.JPanel pnlBilling;
    private javax.swing.JPanel pnlCheckupActions;
    private javax.swing.JPanel pnlCheckupFee;
    private javax.swing.JPanel pnlCheckupFields;
    private javax.swing.JPanel pnlCheckups;
    private javax.swing.JPanel pnlDepartments;
    private javax.swing.JPanel pnlDeptActions;
    private javax.swing.JPanel pnlDeptFields;
    private javax.swing.JPanel pnlProfile;
    private javax.swing.JPanel pnlProfileEmail;
    private javax.swing.JPanel pnlProfileName;
    private javax.swing.JPanel pnlProfilePhone;
    private javax.swing.JPanel pnlReportDates;
    private javax.swing.JPanel pnlReports;
    private javax.swing.JPanel pnlShiftActions;
    private javax.swing.JPanel pnlShiftDoctor;
    private javax.swing.JPanel pnlShiftTime;
    private javax.swing.JPanel pnlShifts;
    private javax.swing.JPanel pnlSpecialty;
    private javax.swing.JPanel pnlTop;
    private javax.swing.JPanel pnlVisits;
    private javax.swing.JScrollPane scrtblBills;
    private javax.swing.JScrollPane scrtblCheckups;
    private javax.swing.JScrollPane scrtblDepartments;
    private javax.swing.JScrollPane scrtblShifts;
    private javax.swing.JScrollPane scrtblVisits;
    private javax.swing.JScrollPane scrtxtReport;
    private javax.swing.JSpinner spnFromDate;
    private javax.swing.JSpinner spnToDate;
    private javax.swing.JTabbedPane tabManager;
    private javax.swing.JTable tblBills;
    private javax.swing.JTable tblCheckups;
    private javax.swing.JTable tblDepartments;
    private javax.swing.JTable tblShifts;
    private javax.swing.JTable tblVisits;
    private javax.swing.JTextField txtBillAppointment;
    private javax.swing.JTextField txtCheckupFee;
    private javax.swing.JTextField txtCheckupId;
    private javax.swing.JTextField txtCheckupName;
    private javax.swing.JTextField txtDeptId;
    private javax.swing.JTextField txtDeptName;
    private javax.swing.JTextField txtEmail;
    private javax.swing.JTextField txtEnd;
    private javax.swing.JTextField txtName;
    private javax.swing.JTextField txtPhone;
    private javax.swing.JTextArea txtReport;
    private javax.swing.JTextField txtSpecialty;
    private javax.swing.JTextField txtStart;
    // End of variables declaration//GEN-END:variables
    private void btnAddCheckupActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAddCheckupActionPerformed
        try {
            btnAddCheckup();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnAddCheckupActionPerformed
    private void btnUpdateCheckupActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnUpdateCheckupActionPerformed
        try {
            btnUpdateCheckup();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnUpdateCheckupActionPerformed
    private void btnDeleteCheckupActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnDeleteCheckupActionPerformed
        try {
            btnDeleteCheckup();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnDeleteCheckupActionPerformed
    private void btnLoadCheckupActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnLoadCheckupActionPerformed
        try {
            btnLoadCheckup();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnLoadCheckupActionPerformed
    private void btnAddCheckup() throws IOException {
        service.saveCheckupType("", txtCheckupName.getText(), txtCheckupFee.getText());
        txtCheckupId.setText("");
        refresh();
        message("Check-up type added.", false);
    }

    private void btnUpdateCheckup() throws IOException {
        service.saveCheckupType(ScreenSupport.selectedId(tblCheckups), txtCheckupName.getText(), txtCheckupFee.getText());
        refresh();
        message("Check-up type updated.", false);
    }

    private void btnDeleteCheckup() throws IOException {
        String id = ScreenSupport.selectedId(tblCheckups);
        if (confirm("Delete check-up type " + id + "?")) {
            service.deleteCheckupType(id);
            refresh();
        }
    }

    private void btnLoadCheckup() throws IOException {
        String id = ScreenSupport.selectedId(tblCheckups);
        for (CheckupType type : service.checkupTypes()) {
            if (type.getTypeId().equals(id)) {
                txtCheckupId.setText(id);
                txtCheckupName.setText(type.getName());
                txtCheckupFee.setText(String.format(java.util.Locale.US, "%.2f", type.getFee()));
            }
        }
    }

    private void applyStyle() {
        getContentPane().setBackground(AppStyle.BACKGROUND);
        AppStyle.heading(lblTitle);
        AppStyle.panels(new JPanel[] { pnlTop, pnlDepartments, pnlDeptActions, pnlDeptFields, pnlSpecialty, pnlShifts, pnlShiftActions, pnlShiftDoctor, pnlShiftTime, pnlVisits, pnlBilling, pnlBillAppointment, pnlReports, pnlReportDates, pnlProfile, pnlProfileName, pnlProfileEmail, pnlProfilePhone, pnlCheckups, pnlCheckupActions, pnlCheckupFields, pnlCheckupFee });
        AppStyle.buttons(new JButton[] { btnRefresh, btnLogout, btnNewDepartment, btnLoadDepartment, btnDeleteDepartment, btnSaveDepartment, btnNewShift, btnLoadShift, btnDeleteShift, btnSaveShift, btnBill, btnReport, btnSaveProfile, btnAddCheckup, btnUpdateCheckup, btnDeleteCheckup, btnLoadCheckup }, AppStyle.LIGHT, AppStyle.TEXT);
        AppStyle.buttons(new JButton[] { btnSaveDepartment, btnSaveShift, btnBill, btnReport, btnSaveProfile, btnAddCheckup, btnUpdateCheckup }, AppStyle.PRIMARY, java.awt.Color.WHITE);
        AppStyle.buttons(new JButton[] { btnDeleteDepartment, btnDeleteShift, btnDeleteCheckup }, AppStyle.ERROR, java.awt.Color.WHITE);
        AppStyle.tabs(tabManager);
        AppStyle.table(tblDepartments);
        AppStyle.table(tblShifts);
        AppStyle.table(tblVisits);
        AppStyle.table(tblBills);
        AppStyle.table(tblCheckups);
        AppStyle.section(pnlReportDates, "Report Period");
        AppStyle.section(scrtxtReport, "Summary");
        pnlTop.setBackground(AppStyle.BACKGROUND);
        lblStatus.setForeground(AppStyle.MUTED);
        lblAccount.setForeground(AppStyle.MUTED);
    }

}
