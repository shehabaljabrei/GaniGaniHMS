package com.ganigani.hms.gui;

import javax.swing.*;
import java.io.IOException;
import java.util.List;
import com.ganigani.hms.service.AdminService;
import com.ganigani.hms.integration.AdminOperations;
import com.ganigani.doctor.MedicalRequest;

public class AdminFrame extends JFrame {
    private AdminService service;
    private String currentId;
    private Runnable onLogout;

    public AdminFrame() {
        initComponents();
        applyStyle();
        setSize(1180, 720);
        setMinimumSize(new java.awt.Dimension(1040, 680));
        setLocationRelativeTo(null);
        txtUserId.setEditable(false);
        txtAssetId.setEditable(false);
        ScreenSupport.tables(new JTable[] {
            tblUsers, tblAssignments, tblAssets, tblAllocations, tblRequests, tblRates, tblInsurance, tblLinks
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

    public AdminFrame(String currentId, Runnable onLogout) throws IOException {
        this();
        this.currentId = currentId;
        this.onLogout = onLogout;
        try {
            String[] account = AdminOperations.user(currentId);
            if (!account[1].equals("AdminStaff")) {
                throw new IllegalArgumentException("Admin account required.");
            }
            com.ganigani.hms.model.AdminStaff admin = new com.ganigani.hms.model.AdminStaff(account[0], account[2], account[3], account[4], account[5]);
            lblAccount.setText(admin.getName() + " | Admin | " + currentId);
            service = new AdminService(ScreenSupport.dataDirectory());
            refresh();
        } catch (IOException | RuntimeException ex) {
            dispose();
            throw ex;
        }
    }

    private void message(String text, boolean error) {
        lblStatus.setText(text);
        JOptionPane.showMessageDialog(this, text, "Admin", error ? JOptionPane.ERROR_MESSAGE : JOptionPane.INFORMATION_MESSAGE);
    }

    private boolean confirm(String text) {
        return JOptionPane.showConfirmDialog(this, text, "Confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    private void fill(JTable table, List<String[]> rows) {
        ScreenSupport.model(table).setRowCount(0);
        for (String[] row : rows) {
            ScreenSupport.model(table).addRow(row);
        }
    }

    private void refresh() throws IOException {
        // Load the records before clearing the tables.
        List<String[]> users = service.users();
        List<String[]> assets = service.assets();
        List<String[]> assignments = service.assignments();
        List<String[]> allocations = service.allocations();
        List<String[]> rates = service.rates();
        List<String[]> insurance = service.insurance();
        List<String[]> departments = service.departments();
        java.util.ArrayList<MedicalRequest> requests = service.requests();
        ScreenSupport.model(tblUsers).setRowCount(0);
        ScreenSupport.model(tblLinks).setRowCount(0);
        cmbAssignDoctor.removeAllItems();
        cmbAssignManager.removeAllItems();
        cmbRoomPatient.removeAllItems();
        cmbLinkUser.removeAllItems();
        for (String[] user : users) {
            ScreenSupport.model(tblUsers).addRow(new Object[] {
                user[0], user[1], user[2], user[3], user[5]
            });
            String item = user[0] + " - " + user[2];
            if (user[1].equals("Doctor")) {
                cmbAssignDoctor.addItem(item);
            }
            if (user[1].equals("MedicalManager")) {
                cmbAssignManager.addItem(item);
            }
            if (user[1].equals("Patient")) {
                cmbRoomPatient.addItem(item);
            }
            if (user[1].equals("Doctor") || user[1].equals("Patient")) {
                cmbLinkUser.addItem(item);
                ScreenSupport.model(tblLinks).addRow(new Object[] {
                    user[0], user[1], user[2], user.length == 9 ? user[7] : "-"
                });
            }
        }
        fill(tblAssets, assets);
        fill(tblAssignments, assignments);
        fill(tblAllocations, allocations);
        fill(tblRates, rates);
        fill(tblInsurance, insurance);
        cmbRoomAsset.removeAllItems();
        cmbFacility.removeAllItems();
        for (String[] asset : assets) {
            if (asset[3].equals("Available")) {
                String item = asset[0] + " - " + asset[2];
                if (asset[1].equals("Ward") || asset[1].equals("ConsultationRoom")) {
                    cmbRoomAsset.addItem(item);
                } else {
                    cmbFacility.addItem(item);
                }
            }
        }
        cmbRateDept.removeAllItems();
        cmbLinkDept.removeAllItems();
        for (String[] department : departments) {
            cmbRateDept.addItem(department[0] + " - " + department[1]);
            cmbLinkDept.addItem(department[0] + " - " + department[1]);
        }
        cmbLinkInsurance.removeAllItems();
        cmbLinkInsurance.addItem("SELF");
        for (String[] provider : insurance) {
            cmbLinkInsurance.addItem(provider[0]);
        }
        ScreenSupport.model(tblRequests).setRowCount(0);
        for (MedicalRequest request : requests) {
            ScreenSupport.model(tblRequests).addRow(new Object[] {
                request.getId(), request.getPatientId(), request.getRequestType(), request.getReason(), request.getPriority(), request.getStatus(), request.getFacility()
            });
        }
        lblStatus.setText("Records refreshed. Your unfinished edits are still here.");
    }

    private void newUser() throws IOException {
        txtUserId.setText("");
        txtUserName.setText("");
        txtUserEmail.setText("");
        txtUserPhone.setText("");
        txtUserPassword.setText("");
        cmbRole.setEnabled(true);
    }

    private void loadUser() throws IOException {
        String[] user = AdminOperations.user(ScreenSupport.selectedId(tblUsers));
        txtUserId.setText(user[0]);
        cmbRole.setSelectedItem(user[1]);
        cmbRole.setEnabled(false);
        txtUserName.setText(user[2]);
        txtUserEmail.setText(user[3]);
        txtUserPhone.setText(user[5]);
        txtUserPassword.setText("");
    }

    private void saveUser() throws IOException {
        String id = service.saveUser(txtUserId.getText(), cmbRole.getSelectedItem().toString(), txtUserName.getText(), txtUserEmail.getText(), new String(txtUserPassword.getPassword()), txtUserPhone.getText());
        newUser();
        refresh();
        message("User " + id + " saved.", false);
    }

    private void deleteUser() throws IOException {
        String id = ScreenSupport.selectedId(tblUsers);
        if (confirm("Delete account " + id + "? Linked accounts cannot be deleted.")) {
            service.deleteUser(id, currentId);
            newUser();
            refresh();
        }
    }

    private void assign() throws IOException {
        AdminOperations.assign(ScreenSupport.comboId(cmbAssignDoctor), ScreenSupport.comboId(cmbAssignManager));
        refresh();
        message("Assignment saved.", false);
    }

    private void newAsset() throws IOException {
        txtAssetId.setText("");
        txtAssetName.setText("");
        txtCapacity.setText("1");
    }

    private void loadAsset() throws IOException {
        String id = ScreenSupport.selectedId(tblAssets);
        for (String[] asset : service.assets()) {
            if (asset[0].equals(id)) {
                txtAssetId.setText(id);
                cmbAssetType.setSelectedItem(asset[1]);
                txtAssetName.setText(asset[2]);
                cmbAssetStatus.setSelectedItem(asset[3]);
                txtCapacity.setText(asset[4]);
                return;
            }
        }
        throw new IllegalArgumentException("Asset changed; refresh.");
    }

    private void saveAsset() throws IOException {
        String id = service.saveAsset(txtAssetId.getText(), cmbAssetType.getSelectedItem().toString(), txtAssetName.getText(), cmbAssetStatus.getSelectedItem().toString(), txtCapacity.getText());
        newAsset();
        refresh();
        message("Asset " + id + " saved.", false);
    }

    private void deleteAsset() throws IOException {
        String id = ScreenSupport.selectedId(tblAssets);
        if (confirm("Delete asset " + id + "?")) {
            service.deleteAsset(id);
            newAsset();
            refresh();
        }
    }

    private void allocateRoom() throws IOException {
        service.allocateRoom(ScreenSupport.comboId(cmbRoomPatient), ScreenSupport.comboId(cmbRoomAsset));
        refresh();
        message("Patient allocation saved.", false);
    }

    private void releaseRoom() throws IOException {
        String id = ScreenSupport.selectedId(tblAllocations);
        if (confirm("Release allocation " + id + "?")) {
            service.releaseRoom(id);
            refresh();
        }
    }

    private void allocateTest() throws IOException {
        service.allocateTest(ScreenSupport.selectedId(tblRequests), ScreenSupport.comboId(cmbFacility));
        refresh();
        message("Test facility allocated.", false);
    }

    private void saveRate() throws IOException {
        service.saveRate(ScreenSupport.comboId(cmbRateDept), txtRate.getText());
        refresh();
        message("Rate saved.", false);
    }

    private void saveInsurance() throws IOException {
        service.saveInsurance(txtProvider.getText(), txtCoverage.getText(), cmbAccepted.getSelectedItem().toString());
        refresh();
        message("Insurance settings saved.", false);
    }

    private void saveLink() throws IOException {
        String id = ScreenSupport.comboId(cmbLinkUser);
        String department = cmbLinkDept.getSelectedItem() == null ? "" : ScreenSupport.comboId(cmbLinkDept);
        String insurance = cmbLinkInsurance.getSelectedItem() == null ? "" : cmbLinkInsurance.getSelectedItem().toString();
        AdminOperations.saveLinks(id, department, insurance);
        refresh();
        message("Clinical link saved.", false);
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
        tabAdmin = new javax.swing.JTabbedPane();
        pnlUsers = new javax.swing.JPanel();
        scrtblUsers = new javax.swing.JScrollPane();
        tblUsers = new javax.swing.JTable();
        pnlUserButtons = new javax.swing.JPanel();
        btnNewUser = new javax.swing.JButton();
        btnLoadUser = new javax.swing.JButton();
        btnDeleteUser = new javax.swing.JButton();
        pnlUserType = new javax.swing.JPanel();
        lblUserId = new javax.swing.JLabel();
        txtUserId = new javax.swing.JTextField();
        lblRole = new javax.swing.JLabel();
        cmbRole = new javax.swing.JComboBox<>();
        pnlUserName = new javax.swing.JPanel();
        lblUserName = new javax.swing.JLabel();
        txtUserName = new javax.swing.JTextField();
        lblUserEmail = new javax.swing.JLabel();
        txtUserEmail = new javax.swing.JTextField();
        pnlUserContact = new javax.swing.JPanel();
        lblUserPhone = new javax.swing.JLabel();
        txtUserPhone = new javax.swing.JTextField();
        lblUserPassword = new javax.swing.JLabel();
        txtUserPassword = new javax.swing.JPasswordField();
        btnSaveUser = new javax.swing.JButton();
        pnlAssignments = new javax.swing.JPanel();
        lblAssignHelp = new javax.swing.JLabel();
        pnlAssign = new javax.swing.JPanel();
        lblAssignDoctor = new javax.swing.JLabel();
        cmbAssignDoctor = new javax.swing.JComboBox<>();
        lblAssignManager = new javax.swing.JLabel();
        cmbAssignManager = new javax.swing.JComboBox<>();
        btnAssign = new javax.swing.JButton();
        scrtblAssignments = new javax.swing.JScrollPane();
        tblAssignments = new javax.swing.JTable();
        pnlAssets = new javax.swing.JPanel();
        scrtblAssets = new javax.swing.JScrollPane();
        tblAssets = new javax.swing.JTable();
        pnlAssetActions = new javax.swing.JPanel();
        btnNewAsset = new javax.swing.JButton();
        btnLoadAsset = new javax.swing.JButton();
        btnDeleteAsset = new javax.swing.JButton();
        pnlAssetIdentity = new javax.swing.JPanel();
        lblAssetId = new javax.swing.JLabel();
        txtAssetId = new javax.swing.JTextField();
        lblAssetType = new javax.swing.JLabel();
        cmbAssetType = new javax.swing.JComboBox<>();
        pnlAssetDetails = new javax.swing.JPanel();
        lblAssetName = new javax.swing.JLabel();
        txtAssetName = new javax.swing.JTextField();
        lblAssetStatus = new javax.swing.JLabel();
        cmbAssetStatus = new javax.swing.JComboBox<>();
        lblCapacity = new javax.swing.JLabel();
        txtCapacity = new javax.swing.JTextField();
        btnSaveAsset = new javax.swing.JButton();
        pnlAllocation = new javax.swing.JPanel();
        pnlAllocationFields = new javax.swing.JPanel();
        lblRoomPatient = new javax.swing.JLabel();
        cmbRoomPatient = new javax.swing.JComboBox<>();
        lblRoomAsset = new javax.swing.JLabel();
        cmbRoomAsset = new javax.swing.JComboBox<>();
        btnAllocateRoom = new javax.swing.JButton();
        scrtblAllocations = new javax.swing.JScrollPane();
        tblAllocations = new javax.swing.JTable();
        btnRelease = new javax.swing.JButton();
        pnlTests = new javax.swing.JPanel();
        scrtblRequests = new javax.swing.JScrollPane();
        tblRequests = new javax.swing.JTable();
        pnlTestFacility = new javax.swing.JPanel();
        lblFacility = new javax.swing.JLabel();
        cmbFacility = new javax.swing.JComboBox<>();
        btnAllocateTest = new javax.swing.JButton();
        lblTestHelp = new javax.swing.JLabel();
        pnlRates = new javax.swing.JPanel();
        pnlRateFields = new javax.swing.JPanel();
        lblRateDept = new javax.swing.JLabel();
        cmbRateDept = new javax.swing.JComboBox<>();
        lblRate = new javax.swing.JLabel();
        txtRate = new javax.swing.JTextField();
        btnSaveRate = new javax.swing.JButton();
        scrtblRates = new javax.swing.JScrollPane();
        tblRates = new javax.swing.JTable();
        pnlInsuranceFields = new javax.swing.JPanel();
        lblProvider = new javax.swing.JLabel();
        txtProvider = new javax.swing.JTextField();
        lblCoverage = new javax.swing.JLabel();
        txtCoverage = new javax.swing.JTextField();
        lblAccepted = new javax.swing.JLabel();
        cmbAccepted = new javax.swing.JComboBox<>();
        btnSaveInsurance = new javax.swing.JButton();
        scrtblInsurance = new javax.swing.JScrollPane();
        tblInsurance = new javax.swing.JTable();
        lblBillingNotice = new javax.swing.JLabel();
        pnlLinks = new javax.swing.JPanel();
        lblLinksHelp = new javax.swing.JLabel();
        pnlLinkAccount = new javax.swing.JPanel();
        lblLinkUser = new javax.swing.JLabel();
        cmbLinkUser = new javax.swing.JComboBox<>();
        pnlLinkValues = new javax.swing.JPanel();
        lblLinkDept = new javax.swing.JLabel();
        cmbLinkDept = new javax.swing.JComboBox<>();
        lblLinkInsurance = new javax.swing.JLabel();
        cmbLinkInsurance = new javax.swing.JComboBox<>();
        btnSaveLink = new javax.swing.JButton();
        scrtblLinks = new javax.swing.JScrollPane();
        tblLinks = new javax.swing.JTable();
        lblStatus = new javax.swing.JLabel();
        lblAccount = new javax.swing.JLabel();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Gani Gani Hospital - Admin");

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

        pnlUsers.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));

        tblUsers.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "ID", "Role", "Name", "Email", "Phone"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblUsers.setRowHeight(27);
        scrtblUsers.setViewportView(tblUsers);

        btnNewUser.setText("Add User");
        btnNewUser.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnNewUserActionPerformed(evt);
            }
        });

        btnLoadUser.setText("Edit User");
        btnLoadUser.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnLoadUserActionPerformed(evt);
            }
        });

        btnDeleteUser.setText("Delete User");
        btnDeleteUser.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnDeleteUserActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlUserButtonsLayout = new javax.swing.GroupLayout(pnlUserButtons);
        pnlUserButtons.setLayout(pnlUserButtonsLayout);
        pnlUserButtonsLayout.setHorizontalGroup(
            pnlUserButtonsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlUserButtonsLayout.createSequentialGroup()
                .addComponent(btnNewUser)
                .addGap(8, 8, 8)
                .addComponent(btnLoadUser)
                .addGap(8, 8, 8)
                .addComponent(btnDeleteUser)
                .addGap(8, 8, 8))
        );
        pnlUserButtonsLayout.setVerticalGroup(
            pnlUserButtonsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(btnNewUser)
            .addComponent(btnLoadUser)
            .addComponent(btnDeleteUser)
        );

        lblUserId.setText("ID (assigned on save)");

        lblRole.setText("Role");

        cmbRole.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "AdminStaff", "MedicalManager", "Doctor", "Patient" }));

        javax.swing.GroupLayout pnlUserTypeLayout = new javax.swing.GroupLayout(pnlUserType);
        pnlUserType.setLayout(pnlUserTypeLayout);
        pnlUserTypeLayout.setHorizontalGroup(
            pnlUserTypeLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlUserTypeLayout.createSequentialGroup()
                .addComponent(lblUserId)
                .addGap(8, 8, 8)
                .addComponent(txtUserId, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(8, 8, 8)
                .addComponent(lblRole)
                .addGap(8, 8, 8)
                .addComponent(cmbRole, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(8, 8, 8))
        );
        pnlUserTypeLayout.setVerticalGroup(
            pnlUserTypeLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(lblUserId)
            .addComponent(txtUserId, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addComponent(lblRole)
            .addComponent(cmbRole, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
        );

        lblUserName.setText("Name");

        txtUserName.setBorder(new javax.swing.border.SoftBevelBorder(javax.swing.border.BevelBorder.RAISED, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray));
        txtUserName.setDisabledTextColor(java.awt.Color.lightGray);
        txtUserName.setMargin(new java.awt.Insets(1, 5, 1, 5));

        lblUserEmail.setText("Email");

        txtUserEmail.setBorder(new javax.swing.border.SoftBevelBorder(javax.swing.border.BevelBorder.RAISED, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray));
        txtUserEmail.setMargin(new java.awt.Insets(1, 5, 1, 5));

        javax.swing.GroupLayout pnlUserNameLayout = new javax.swing.GroupLayout(pnlUserName);
        pnlUserName.setLayout(pnlUserNameLayout);
        pnlUserNameLayout.setHorizontalGroup(
            pnlUserNameLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlUserNameLayout.createSequentialGroup()
                .addComponent(lblUserName)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(txtUserName, javax.swing.GroupLayout.PREFERRED_SIZE, 185, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(8, 8, 8)
                .addComponent(lblUserEmail)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(txtUserEmail, javax.swing.GroupLayout.PREFERRED_SIZE, 185, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(8, 8, 8))
        );
        pnlUserNameLayout.setVerticalGroup(
            pnlUserNameLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlUserNameLayout.createSequentialGroup()
                .addGroup(pnlUserNameLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblUserName)
                    .addComponent(lblUserEmail)
                    .addComponent(txtUserEmail, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(4, 6, Short.MAX_VALUE))
            .addComponent(txtUserName)
        );

        lblUserPhone.setText("Phone");

        txtUserPhone.setBorder(new javax.swing.border.SoftBevelBorder(javax.swing.border.BevelBorder.RAISED, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray));

        lblUserPassword.setText("Password (blank keeps existing)");

        txtUserPassword.setBorder(new javax.swing.border.SoftBevelBorder(javax.swing.border.BevelBorder.RAISED, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray));

        javax.swing.GroupLayout pnlUserContactLayout = new javax.swing.GroupLayout(pnlUserContact);
        pnlUserContact.setLayout(pnlUserContactLayout);
        pnlUserContactLayout.setHorizontalGroup(
            pnlUserContactLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlUserContactLayout.createSequentialGroup()
                .addComponent(lblUserPhone)
                .addGap(8, 8, 8)
                .addComponent(txtUserPhone, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(8, 8, 8)
                .addComponent(lblUserPassword)
                .addGap(8, 8, 8)
                .addComponent(txtUserPassword, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(8, 8, 8))
        );
        pnlUserContactLayout.setVerticalGroup(
            pnlUserContactLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(lblUserPhone)
            .addComponent(txtUserPhone, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addComponent(lblUserPassword)
            .addComponent(txtUserPassword, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
        );

        btnSaveUser.setText("Save User");
        btnSaveUser.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSaveUserActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlUsersLayout = new javax.swing.GroupLayout(pnlUsers);
        pnlUsers.setLayout(pnlUsersLayout);
        pnlUsersLayout.setHorizontalGroup(
            pnlUsersLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(scrtblUsers, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(pnlUserButtons, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(pnlUserType, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(pnlUserName, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(pnlUserContact, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(btnSaveUser)
        );
        pnlUsersLayout.setVerticalGroup(
            pnlUsersLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlUsersLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(scrtblUsers, 0, 201, Short.MAX_VALUE)
                .addGap(8, 8, 8)
                .addComponent(pnlUserButtons, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(8, 8, 8)
                .addComponent(pnlUserType, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(8, 8, 8)
                .addComponent(pnlUserName, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(8, 8, 8)
                .addComponent(pnlUserContact, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(8, 8, 8)
                .addComponent(btnSaveUser)
                .addGap(8, 99, Short.MAX_VALUE))
        );

        tabAdmin.addTab("User Accounts", pnlUsers);

        pnlAssignments.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));

        lblAssignHelp.setText("Assign a doctor to a Medical Manager.");

        lblAssignDoctor.setText("Doctor");

        lblAssignManager.setText("Manager");

        javax.swing.GroupLayout pnlAssignLayout = new javax.swing.GroupLayout(pnlAssign);
        pnlAssign.setLayout(pnlAssignLayout);
        pnlAssignLayout.setHorizontalGroup(
            pnlAssignLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlAssignLayout.createSequentialGroup()
                .addComponent(lblAssignDoctor)
                .addGap(8, 8, 8)
                .addComponent(cmbAssignDoctor, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(8, 8, 8)
                .addComponent(lblAssignManager)
                .addGap(8, 8, 8)
                .addComponent(cmbAssignManager, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(8, 8, 8))
        );
        pnlAssignLayout.setVerticalGroup(
            pnlAssignLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(lblAssignDoctor)
            .addComponent(cmbAssignDoctor, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addComponent(lblAssignManager)
            .addComponent(cmbAssignManager, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
        );

        btnAssign.setText("Save Assignment");
        btnAssign.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnAssignActionPerformed(evt);
            }
        });

        tblAssignments.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Doctor ID", "Manager ID"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblAssignments.setRowHeight(27);
        scrtblAssignments.setViewportView(tblAssignments);

        javax.swing.GroupLayout pnlAssignmentsLayout = new javax.swing.GroupLayout(pnlAssignments);
        pnlAssignments.setLayout(pnlAssignmentsLayout);
        pnlAssignmentsLayout.setHorizontalGroup(
            pnlAssignmentsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(lblAssignHelp)
            .addComponent(pnlAssign, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(btnAssign)
            .addComponent(scrtblAssignments, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );
        pnlAssignmentsLayout.setVerticalGroup(
            pnlAssignmentsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlAssignmentsLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(lblAssignHelp)
                .addGap(8, 8, 8)
                .addComponent(pnlAssign, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(8, 8, 8)
                .addComponent(btnAssign)
                .addGap(8, 8, 8)
                .addComponent(scrtblAssignments, 0, 281, Short.MAX_VALUE)
                .addGap(8, 92, Short.MAX_VALUE))
        );

        tabAdmin.addTab("Doctor Assignments", pnlAssignments);

        pnlAssets.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));

        tblAssets.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "ID", "Type", "Name", "Status", "Capacity"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblAssets.setRowHeight(27);
        scrtblAssets.setViewportView(tblAssets);

        btnNewAsset.setText("New Asset");
        btnNewAsset.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnNewAssetActionPerformed(evt);
            }
        });

        btnLoadAsset.setText("Edit Asset");
        btnLoadAsset.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnLoadAssetActionPerformed(evt);
            }
        });

        btnDeleteAsset.setText("Delete Asset");
        btnDeleteAsset.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnDeleteAssetActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlAssetActionsLayout = new javax.swing.GroupLayout(pnlAssetActions);
        pnlAssetActions.setLayout(pnlAssetActionsLayout);
        pnlAssetActionsLayout.setHorizontalGroup(
            pnlAssetActionsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlAssetActionsLayout.createSequentialGroup()
                .addComponent(btnNewAsset)
                .addGap(8, 8, 8)
                .addComponent(btnLoadAsset)
                .addGap(8, 8, 8)
                .addComponent(btnDeleteAsset)
                .addGap(8, 8, 8))
        );
        pnlAssetActionsLayout.setVerticalGroup(
            pnlAssetActionsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(btnNewAsset)
            .addComponent(btnLoadAsset)
            .addComponent(btnDeleteAsset)
        );

        lblAssetId.setText("Asset ID");

        txtAssetId.setBorder(new javax.swing.border.SoftBevelBorder(javax.swing.border.BevelBorder.RAISED, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray));

        lblAssetType.setText("Type");

        cmbAssetType.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "ConsultationRoom", "Ward", "Lab", "XrayRoom" }));

        javax.swing.GroupLayout pnlAssetIdentityLayout = new javax.swing.GroupLayout(pnlAssetIdentity);
        pnlAssetIdentity.setLayout(pnlAssetIdentityLayout);
        pnlAssetIdentityLayout.setHorizontalGroup(
            pnlAssetIdentityLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlAssetIdentityLayout.createSequentialGroup()
                .addComponent(lblAssetId)
                .addGap(8, 8, 8)
                .addComponent(txtAssetId, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(8, 8, 8)
                .addComponent(lblAssetType)
                .addGap(8, 8, 8)
                .addComponent(cmbAssetType, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(8, 8, 8))
        );
        pnlAssetIdentityLayout.setVerticalGroup(
            pnlAssetIdentityLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(lblAssetId)
            .addComponent(txtAssetId, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addComponent(lblAssetType)
            .addComponent(cmbAssetType, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
        );

        lblAssetName.setText("Name");

        txtAssetName.setBorder(new javax.swing.border.SoftBevelBorder(javax.swing.border.BevelBorder.RAISED, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray));

        lblAssetStatus.setText("Status");

        cmbAssetStatus.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Available", "Occupied", "Maintenance" }));

        lblCapacity.setText("Capacity");

        txtCapacity.setBorder(new javax.swing.border.SoftBevelBorder(javax.swing.border.BevelBorder.RAISED, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray));

        javax.swing.GroupLayout pnlAssetDetailsLayout = new javax.swing.GroupLayout(pnlAssetDetails);
        pnlAssetDetails.setLayout(pnlAssetDetailsLayout);
        pnlAssetDetailsLayout.setHorizontalGroup(
            pnlAssetDetailsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlAssetDetailsLayout.createSequentialGroup()
                .addComponent(lblAssetName)
                .addGap(8, 8, 8)
                .addComponent(txtAssetName, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(8, 8, 8)
                .addComponent(lblAssetStatus)
                .addGap(8, 8, 8)
                .addComponent(cmbAssetStatus, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(8, 8, 8)
                .addComponent(lblCapacity)
                .addGap(8, 8, 8)
                .addComponent(txtCapacity, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(8, 8, 8))
        );
        pnlAssetDetailsLayout.setVerticalGroup(
            pnlAssetDetailsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(lblAssetName)
            .addComponent(txtAssetName, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addComponent(lblAssetStatus)
            .addComponent(cmbAssetStatus, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addComponent(lblCapacity)
            .addComponent(txtCapacity, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
        );

        btnSaveAsset.setText("Save Asset");
        btnSaveAsset.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSaveAssetActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlAssetsLayout = new javax.swing.GroupLayout(pnlAssets);
        pnlAssets.setLayout(pnlAssetsLayout);
        pnlAssetsLayout.setHorizontalGroup(
            pnlAssetsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(scrtblAssets, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(pnlAssetActions, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(pnlAssetIdentity, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(pnlAssetDetails, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(btnSaveAsset)
        );
        pnlAssetsLayout.setVerticalGroup(
            pnlAssetsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlAssetsLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(scrtblAssets, 0, 196, Short.MAX_VALUE)
                .addGap(8, 8, 8)
                .addComponent(pnlAssetActions, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(8, 8, 8)
                .addComponent(pnlAssetIdentity, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(8, 8, 8)
                .addComponent(pnlAssetDetails, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(8, 8, 8)
                .addComponent(btnSaveAsset)
                .addGap(8, 140, Short.MAX_VALUE))
        );

        tabAdmin.addTab("Assets", pnlAssets);

        pnlAllocation.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));

        lblRoomPatient.setText("Patient");

        lblRoomAsset.setText("Room / Ward");

        javax.swing.GroupLayout pnlAllocationFieldsLayout = new javax.swing.GroupLayout(pnlAllocationFields);
        pnlAllocationFields.setLayout(pnlAllocationFieldsLayout);
        pnlAllocationFieldsLayout.setHorizontalGroup(
            pnlAllocationFieldsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlAllocationFieldsLayout.createSequentialGroup()
                .addComponent(lblRoomPatient)
                .addGap(8, 8, 8)
                .addComponent(cmbRoomPatient, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(8, 8, 8)
                .addComponent(lblRoomAsset)
                .addGap(8, 8, 8)
                .addComponent(cmbRoomAsset, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(8, 8, 8))
        );
        pnlAllocationFieldsLayout.setVerticalGroup(
            pnlAllocationFieldsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(lblRoomPatient)
            .addComponent(cmbRoomPatient, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addComponent(lblRoomAsset)
            .addComponent(cmbRoomAsset, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
        );

        btnAllocateRoom.setText("Allocate to Patient");
        btnAllocateRoom.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnAllocateRoomActionPerformed(evt);
            }
        });

        tblAllocations.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "ID", "Patient", "Asset", "Status", "Created at"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblAllocations.setRowHeight(27);
        scrtblAllocations.setViewportView(tblAllocations);

        btnRelease.setText("Release Allocation");
        btnRelease.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnReleaseActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlAllocationLayout = new javax.swing.GroupLayout(pnlAllocation);
        pnlAllocation.setLayout(pnlAllocationLayout);
        pnlAllocationLayout.setHorizontalGroup(
            pnlAllocationLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(pnlAllocationFields, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(btnAllocateRoom)
            .addComponent(scrtblAllocations, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(btnRelease)
        );
        pnlAllocationLayout.setVerticalGroup(
            pnlAllocationLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlAllocationLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(pnlAllocationFields, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(8, 8, 8)
                .addComponent(btnAllocateRoom)
                .addGap(8, 8, 8)
                .addComponent(scrtblAllocations, 0, 286, Short.MAX_VALUE)
                .addGap(8, 8, 8)
                .addComponent(btnRelease)
                .addGap(8, 80, Short.MAX_VALUE))
        );

        tabAdmin.addTab("Room / Ward Allocation", pnlAllocation);

        pnlTests.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));

        tblRequests.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Request ID", "Patient ID", "Type", "Details", "Priority", "Status", "Facility"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblRequests.setRowHeight(27);
        scrtblRequests.setViewportView(tblRequests);

        lblFacility.setText("Available facility");

        javax.swing.GroupLayout pnlTestFacilityLayout = new javax.swing.GroupLayout(pnlTestFacility);
        pnlTestFacility.setLayout(pnlTestFacilityLayout);
        pnlTestFacilityLayout.setHorizontalGroup(
            pnlTestFacilityLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlTestFacilityLayout.createSequentialGroup()
                .addComponent(lblFacility)
                .addGap(8, 8, 8)
                .addComponent(cmbFacility, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(8, 8, 8))
        );
        pnlTestFacilityLayout.setVerticalGroup(
            pnlTestFacilityLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(lblFacility)
            .addComponent(cmbFacility, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
        );

        btnAllocateTest.setText("Allocate Request");
        btnAllocateTest.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnAllocateTestActionPerformed(evt);
            }
        });

        lblTestHelp.setText("Choose a lab for Lab Test, or an X-ray room for X-Ray and Imaging. The facility must have space.");

        javax.swing.GroupLayout pnlTestsLayout = new javax.swing.GroupLayout(pnlTests);
        pnlTests.setLayout(pnlTestsLayout);
        pnlTestsLayout.setHorizontalGroup(
            pnlTestsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(scrtblRequests, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(pnlTestFacility, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(btnAllocateTest)
            .addComponent(lblTestHelp)
        );
        pnlTestsLayout.setVerticalGroup(
            pnlTestsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlTestsLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(scrtblRequests, 0, 288, Short.MAX_VALUE)
                .addGap(8, 8, 8)
                .addComponent(pnlTestFacility, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(8, 8, 8)
                .addComponent(btnAllocateTest)
                .addGap(8, 8, 8)
                .addComponent(lblTestHelp)
                .addGap(8, 85, Short.MAX_VALUE))
        );

        tabAdmin.addTab("Test Allocation", pnlTests);

        pnlRates.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));

        lblRateDept.setText("Department");

        lblRate.setText("Base rate (MYR)");

        btnSaveRate.setText("Save Rate");
        btnSaveRate.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSaveRateActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlRateFieldsLayout = new javax.swing.GroupLayout(pnlRateFields);
        pnlRateFields.setLayout(pnlRateFieldsLayout);
        pnlRateFieldsLayout.setHorizontalGroup(
            pnlRateFieldsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlRateFieldsLayout.createSequentialGroup()
                .addComponent(lblRateDept)
                .addGap(8, 8, 8)
                .addComponent(cmbRateDept, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(8, 8, 8)
                .addComponent(lblRate)
                .addGap(8, 8, 8)
                .addComponent(txtRate, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(8, 8, 8)
                .addComponent(btnSaveRate)
                .addGap(8, 8, 8))
        );
        pnlRateFieldsLayout.setVerticalGroup(
            pnlRateFieldsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(lblRateDept)
            .addComponent(cmbRateDept, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addComponent(lblRate)
            .addComponent(txtRate, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addComponent(btnSaveRate)
        );

        tblRates.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Department", "Rate", "Currency"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblRates.setRowHeight(27);
        scrtblRates.setViewportView(tblRates);

        lblProvider.setText("Provider name");

        txtProvider.setBorder(new javax.swing.border.SoftBevelBorder(javax.swing.border.BevelBorder.RAISED, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray));

        lblCoverage.setText("Coverage %");

        txtCoverage.setBorder(new javax.swing.border.SoftBevelBorder(javax.swing.border.BevelBorder.RAISED, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray, java.awt.Color.lightGray));

        lblAccepted.setText("Accepted");

        cmbAccepted.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "true", "false" }));

        javax.swing.GroupLayout pnlInsuranceFieldsLayout = new javax.swing.GroupLayout(pnlInsuranceFields);
        pnlInsuranceFields.setLayout(pnlInsuranceFieldsLayout);
        pnlInsuranceFieldsLayout.setHorizontalGroup(
            pnlInsuranceFieldsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlInsuranceFieldsLayout.createSequentialGroup()
                .addComponent(lblProvider)
                .addGap(8, 8, 8)
                .addComponent(txtProvider, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(8, 8, 8)
                .addComponent(lblCoverage)
                .addGap(8, 8, 8)
                .addComponent(txtCoverage, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(8, 8, 8)
                .addComponent(lblAccepted)
                .addGap(8, 8, 8)
                .addComponent(cmbAccepted, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(8, 8, 8))
        );
        pnlInsuranceFieldsLayout.setVerticalGroup(
            pnlInsuranceFieldsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(lblProvider)
            .addComponent(txtProvider, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addComponent(lblCoverage)
            .addComponent(txtCoverage, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addComponent(lblAccepted)
            .addComponent(cmbAccepted, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
        );

        btnSaveInsurance.setText("Save Insurance");
        btnSaveInsurance.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSaveInsuranceActionPerformed(evt);
            }
        });

        tblInsurance.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Provider", "Coverage %", "Accepted"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblInsurance.setRowHeight(27);
        scrtblInsurance.setViewportView(tblInsurance);

        lblBillingNotice.setText("Bill = base rate + check-up fee + grade fee, less insurance.");

        javax.swing.GroupLayout pnlRatesLayout = new javax.swing.GroupLayout(pnlRates);
        pnlRates.setLayout(pnlRatesLayout);
        pnlRatesLayout.setHorizontalGroup(
            pnlRatesLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(pnlRateFields, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(scrtblRates, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(pnlInsuranceFields, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(btnSaveInsurance)
            .addComponent(scrtblInsurance, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(lblBillingNotice)
        );
        pnlRatesLayout.setVerticalGroup(
            pnlRatesLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlRatesLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(pnlRateFields, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(8, 8, 8)
                .addComponent(scrtblRates, 0, 126, Short.MAX_VALUE)
                .addGap(8, 8, 8)
                .addComponent(pnlInsuranceFields, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(8, 8, 8)
                .addComponent(btnSaveInsurance)
                .addGap(8, 8, 8)
                .addComponent(scrtblInsurance, 0, 126, Short.MAX_VALUE)
                .addGap(8, 8, 8)
                .addComponent(lblBillingNotice)
                .addGap(8, 82, Short.MAX_VALUE))
        );

        tabAdmin.addTab("Rates / Insurance", pnlRates);

        pnlLinks.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));

        lblLinksHelp.setText("Choose an account, then set the doctor's department or the patient's insurance.");

        lblLinkUser.setText("Account");

        javax.swing.GroupLayout pnlLinkAccountLayout = new javax.swing.GroupLayout(pnlLinkAccount);
        pnlLinkAccount.setLayout(pnlLinkAccountLayout);
        pnlLinkAccountLayout.setHorizontalGroup(
            pnlLinkAccountLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlLinkAccountLayout.createSequentialGroup()
                .addComponent(lblLinkUser)
                .addGap(8, 8, 8)
                .addComponent(cmbLinkUser, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(8, 8, 8))
        );
        pnlLinkAccountLayout.setVerticalGroup(
            pnlLinkAccountLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(lblLinkUser)
            .addComponent(cmbLinkUser, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
        );

        lblLinkDept.setText("Doctor department");

        lblLinkInsurance.setText("Patient insurance");

        javax.swing.GroupLayout pnlLinkValuesLayout = new javax.swing.GroupLayout(pnlLinkValues);
        pnlLinkValues.setLayout(pnlLinkValuesLayout);
        pnlLinkValuesLayout.setHorizontalGroup(
            pnlLinkValuesLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlLinkValuesLayout.createSequentialGroup()
                .addComponent(lblLinkDept)
                .addGap(8, 8, 8)
                .addComponent(cmbLinkDept, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(8, 8, 8)
                .addComponent(lblLinkInsurance)
                .addGap(8, 8, 8)
                .addComponent(cmbLinkInsurance, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(8, 8, 8))
        );
        pnlLinkValuesLayout.setVerticalGroup(
            pnlLinkValuesLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(lblLinkDept)
            .addComponent(cmbLinkDept, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
            .addComponent(lblLinkInsurance)
            .addComponent(cmbLinkInsurance, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
        );

        btnSaveLink.setText("Save Link");
        btnSaveLink.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSaveLinkActionPerformed(evt);
            }
        });

        tblLinks.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "ID", "Role", "Name", "Department / Insurance"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblLinks.setRowHeight(27);
        scrtblLinks.setViewportView(tblLinks);

        javax.swing.GroupLayout pnlLinksLayout = new javax.swing.GroupLayout(pnlLinks);
        pnlLinks.setLayout(pnlLinksLayout);
        pnlLinksLayout.setHorizontalGroup(
            pnlLinksLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(lblLinksHelp)
            .addComponent(pnlLinkAccount, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(pnlLinkValues, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(btnSaveLink)
            .addComponent(scrtblLinks, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );
        pnlLinksLayout.setVerticalGroup(
            pnlLinksLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlLinksLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(lblLinksHelp)
                .addGap(8, 8, 8)
                .addComponent(pnlLinkAccount, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(8, 8, 8)
                .addComponent(pnlLinkValues, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(8, 8, 8)
                .addComponent(btnSaveLink)
                .addGap(8, 8, 8)
                .addComponent(scrtblLinks, 0, 281, Short.MAX_VALUE)
                .addGap(8, 62, Short.MAX_VALUE))
        );

        tabAdmin.addTab("Clinical Links", pnlLinks);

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
                .addComponent(tabAdmin, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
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
                .addComponent(tabAdmin, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(8, 8, 8)
                .addComponent(lblStatus)
                .addGap(8, 11, Short.MAX_VALUE))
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
    private void btnNewUserActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnNewUserActionPerformed
        try {
            newUser();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnNewUserActionPerformed
    private void btnLoadUserActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnLoadUserActionPerformed
        try {
            loadUser();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnLoadUserActionPerformed
    private void btnDeleteUserActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnDeleteUserActionPerformed
        try {
            deleteUser();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnDeleteUserActionPerformed
    private void btnSaveUserActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSaveUserActionPerformed
        try {
            saveUser();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnSaveUserActionPerformed
    private void btnAssignActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAssignActionPerformed
        try {
            assign();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnAssignActionPerformed
    private void btnNewAssetActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnNewAssetActionPerformed
        try {
            newAsset();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnNewAssetActionPerformed
    private void btnLoadAssetActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnLoadAssetActionPerformed
        try {
            loadAsset();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnLoadAssetActionPerformed
    private void btnDeleteAssetActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnDeleteAssetActionPerformed
        try {
            deleteAsset();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnDeleteAssetActionPerformed
    private void btnSaveAssetActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSaveAssetActionPerformed
        try {
            saveAsset();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnSaveAssetActionPerformed
    private void btnAllocateRoomActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAllocateRoomActionPerformed
        try {
            allocateRoom();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnAllocateRoomActionPerformed
    private void btnReleaseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnReleaseActionPerformed
        try {
            releaseRoom();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnReleaseActionPerformed
    private void btnAllocateTestActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAllocateTestActionPerformed
        try {
            allocateTest();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnAllocateTestActionPerformed
    private void btnSaveRateActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSaveRateActionPerformed
        try {
            saveRate();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnSaveRateActionPerformed
    private void btnSaveInsuranceActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSaveInsuranceActionPerformed
        try {
            saveInsurance();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnSaveInsuranceActionPerformed
    private void btnSaveLinkActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSaveLinkActionPerformed
        try {
            saveLink();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnSaveLinkActionPerformed
    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnAllocateRoom;
    private javax.swing.JButton btnAllocateTest;
    private javax.swing.JButton btnAssign;
    private javax.swing.JButton btnDeleteAsset;
    private javax.swing.JButton btnDeleteUser;
    private javax.swing.JButton btnLoadAsset;
    private javax.swing.JButton btnLoadUser;
    private javax.swing.JButton btnLogout;
    private javax.swing.JButton btnNewAsset;
    private javax.swing.JButton btnNewUser;
    private javax.swing.JButton btnRefresh;
    private javax.swing.JButton btnRelease;
    private javax.swing.JButton btnSaveAsset;
    private javax.swing.JButton btnSaveInsurance;
    private javax.swing.JButton btnSaveLink;
    private javax.swing.JButton btnSaveRate;
    private javax.swing.JButton btnSaveUser;
    private javax.swing.JComboBox<String> cmbAccepted;
    private javax.swing.JComboBox<String> cmbAssetStatus;
    private javax.swing.JComboBox<String> cmbAssetType;
    private javax.swing.JComboBox<String> cmbAssignDoctor;
    private javax.swing.JComboBox<String> cmbAssignManager;
    private javax.swing.JComboBox<String> cmbFacility;
    private javax.swing.JComboBox<String> cmbLinkDept;
    private javax.swing.JComboBox<String> cmbLinkInsurance;
    private javax.swing.JComboBox<String> cmbLinkUser;
    private javax.swing.JComboBox<String> cmbRateDept;
    private javax.swing.JComboBox<String> cmbRole;
    private javax.swing.JComboBox<String> cmbRoomAsset;
    private javax.swing.JComboBox<String> cmbRoomPatient;
    private javax.swing.JLabel lblAccepted;
    private javax.swing.JLabel lblAccount;
    private javax.swing.JLabel lblAssetId;
    private javax.swing.JLabel lblAssetName;
    private javax.swing.JLabel lblAssetStatus;
    private javax.swing.JLabel lblAssetType;
    private javax.swing.JLabel lblAssignDoctor;
    private javax.swing.JLabel lblAssignHelp;
    private javax.swing.JLabel lblAssignManager;
    private javax.swing.JLabel lblBillingNotice;
    private javax.swing.JLabel lblCapacity;
    private javax.swing.JLabel lblCoverage;
    private javax.swing.JLabel lblFacility;
    private javax.swing.JLabel lblLinkDept;
    private javax.swing.JLabel lblLinkInsurance;
    private javax.swing.JLabel lblLinkUser;
    private javax.swing.JLabel lblLinksHelp;
    private javax.swing.JLabel lblProvider;
    private javax.swing.JLabel lblRate;
    private javax.swing.JLabel lblRateDept;
    private javax.swing.JLabel lblRole;
    private javax.swing.JLabel lblRoomAsset;
    private javax.swing.JLabel lblRoomPatient;
    private javax.swing.JLabel lblStatus;
    private javax.swing.JLabel lblTestHelp;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblUserEmail;
    private javax.swing.JLabel lblUserId;
    private javax.swing.JLabel lblUserName;
    private javax.swing.JLabel lblUserPassword;
    private javax.swing.JLabel lblUserPhone;
    private javax.swing.JPanel pnlAllocation;
    private javax.swing.JPanel pnlAllocationFields;
    private javax.swing.JPanel pnlAssetActions;
    private javax.swing.JPanel pnlAssetDetails;
    private javax.swing.JPanel pnlAssetIdentity;
    private javax.swing.JPanel pnlAssets;
    private javax.swing.JPanel pnlAssign;
    private javax.swing.JPanel pnlAssignments;
    private javax.swing.JPanel pnlInsuranceFields;
    private javax.swing.JPanel pnlLinkAccount;
    private javax.swing.JPanel pnlLinkValues;
    private javax.swing.JPanel pnlLinks;
    private javax.swing.JPanel pnlRateFields;
    private javax.swing.JPanel pnlRates;
    private javax.swing.JPanel pnlTestFacility;
    private javax.swing.JPanel pnlTests;
    private javax.swing.JPanel pnlTop;
    private javax.swing.JPanel pnlUserButtons;
    private javax.swing.JPanel pnlUserContact;
    private javax.swing.JPanel pnlUserName;
    private javax.swing.JPanel pnlUserType;
    private javax.swing.JPanel pnlUsers;
    private javax.swing.JScrollPane scrtblAllocations;
    private javax.swing.JScrollPane scrtblAssets;
    private javax.swing.JScrollPane scrtblAssignments;
    private javax.swing.JScrollPane scrtblInsurance;
    private javax.swing.JScrollPane scrtblLinks;
    private javax.swing.JScrollPane scrtblRates;
    private javax.swing.JScrollPane scrtblRequests;
    private javax.swing.JScrollPane scrtblUsers;
    private javax.swing.JTabbedPane tabAdmin;
    private javax.swing.JTable tblAllocations;
    private javax.swing.JTable tblAssets;
    private javax.swing.JTable tblAssignments;
    private javax.swing.JTable tblInsurance;
    private javax.swing.JTable tblLinks;
    private javax.swing.JTable tblRates;
    private javax.swing.JTable tblRequests;
    private javax.swing.JTable tblUsers;
    private javax.swing.JTextField txtAssetId;
    private javax.swing.JTextField txtAssetName;
    private javax.swing.JTextField txtCapacity;
    private javax.swing.JTextField txtCoverage;
    private javax.swing.JTextField txtProvider;
    private javax.swing.JTextField txtRate;
    private javax.swing.JTextField txtUserEmail;
    private javax.swing.JTextField txtUserId;
    private javax.swing.JTextField txtUserName;
    private javax.swing.JPasswordField txtUserPassword;
    private javax.swing.JTextField txtUserPhone;
    // End of variables declaration//GEN-END:variables

    private void applyStyle() {
        getContentPane().setBackground(AppStyle.BACKGROUND);
        AppStyle.heading(lblTitle);
        AppStyle.panels(new JPanel[] { pnlTop, pnlUsers, pnlUserButtons, pnlUserType, pnlUserName, pnlUserContact, pnlAssignments, pnlAssign, pnlAssets, pnlAssetActions, pnlAssetIdentity, pnlAssetDetails, pnlAllocation, pnlAllocationFields, pnlTests, pnlTestFacility, pnlRates, pnlRateFields, pnlInsuranceFields, pnlLinks, pnlLinkAccount, pnlLinkValues });
        AppStyle.buttons(new JButton[] { btnRefresh, btnLogout, btnNewUser, btnLoadUser, btnDeleteUser, btnSaveUser, btnAssign, btnNewAsset, btnLoadAsset, btnDeleteAsset, btnSaveAsset, btnAllocateRoom, btnRelease, btnAllocateTest, btnSaveRate, btnSaveInsurance, btnSaveLink }, AppStyle.LIGHT, AppStyle.TEXT);
        AppStyle.buttons(new JButton[] { btnSaveUser, btnAssign, btnSaveAsset, btnAllocateRoom, btnAllocateTest, btnSaveRate, btnSaveInsurance, btnSaveLink }, AppStyle.PRIMARY, java.awt.Color.WHITE);
        AppStyle.buttons(new JButton[] { btnDeleteUser, btnDeleteAsset }, AppStyle.ERROR, java.awt.Color.WHITE);
        AppStyle.tabs(tabAdmin);
        AppStyle.table(tblUsers);
        AppStyle.table(tblAssignments);
        AppStyle.table(tblAssets);
        AppStyle.table(tblAllocations);
        AppStyle.table(tblRequests);
        AppStyle.table(tblRates);
        AppStyle.table(tblInsurance);
        AppStyle.table(tblLinks);
        pnlTop.setBackground(AppStyle.BACKGROUND);
        lblStatus.setForeground(AppStyle.MUTED);
        lblAccount.setForeground(AppStyle.MUTED);
    }

}
