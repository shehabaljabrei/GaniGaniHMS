package com.ganigani.hms.gui;

import com.ganigani.hms.model.User;
import com.ganigani.hms.model.AdminStaff;
import com.ganigani.hms.model.MedicalManager;
import com.ganigani.doctor.Doctor;
import com.ganigani.patient.Patient;
import javax.swing.*;
import java.io.IOException;
import com.ganigani.patient.PatientFrame;
import com.ganigani.patient.PatientService;
import com.ganigani.patient.PatientStore;
import com.ganigani.patient.PatientRegistrationFrame;

public class LoginFrame extends JFrame {
    public LoginFrame() {
        initComponents();
        applyStyle();
        setSize(620, 360);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        getRootPane().setDefaultButton(btnLogin);
    }

    private void login() throws IOException {
        String email = txtEmail.getText().trim();
        String password = new String(txtPassword.getPassword());
        User account = null;
        for (String[] row : ScreenSupport.store().read("ganigani_users.txt", 6)) {
            User user = User.fromRow(row);
            if (user.login(email, password)) {
                account = user;
                break;
            }
        }
        if (account == null) {
            throw new IllegalArgumentException("Invalid email or password.");
        }
        Runnable onLogout = new Runnable() {
            @Override
            public void run() {
                txtPassword.setText("");
                setVisible(true);
                toFront();
            }
        };
        JFrame dashboard;
        if (account instanceof AdminStaff) {
            dashboard = new AdminFrame(account.getUserId(), onLogout);
        } else if (account instanceof MedicalManager) {
            dashboard = new ManagerFrame(account.getUserId(), onLogout);
        } else if (account instanceof Doctor) {
            dashboard = new DoctorFrame(account.getUserId(), onLogout);
        } else if (account instanceof Patient) {
            dashboard = new PatientFrame(new PatientService(new PatientStore(ScreenSupport.dataDirectory()), account.getUserId()), onLogout);
        } else {
            throw new IllegalArgumentException("Unknown account role.");
        }
        message("Welcome, " + account.getName() + " (" + account.getDashboardTitle() + ")", false);
        txtPassword.setText("");
        dashboard.setVisible(true);
        setVisible(false);
        if (dashboard instanceof PatientFrame) {
            ((PatientFrame) dashboard).showNotifications();
        }
    }

    private void register() throws IOException {
        PatientRegistrationFrame frame = new PatientRegistrationFrame(new PatientStore(ScreenSupport.dataDirectory()));
        frame.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosed(java.awt.event.WindowEvent event) {
                LoginFrame.this.setEnabled(true);
                LoginFrame.this.toFront();
            }
        });
        setEnabled(false);
        frame.setVisible(true);
    }

    private void message(String text, boolean error) {
        JOptionPane.showMessageDialog(this, text, "Gani Gani HMS", error ? JOptionPane.ERROR_MESSAGE : JOptionPane.INFORMATION_MESSAGE);
    }
    @SuppressWarnings("unchecked") // <editor-fold defaultstate="collapsed" desc="Generated Code">
    private void initComponents() {//GEN-BEGIN:initComponents


        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Gani Gani Hospital - Login");
        lblTitle = new javax.swing.JLabel();
        lblEmail = new javax.swing.JLabel();
        txtEmail = new javax.swing.JTextField();
        lblPassword = new javax.swing.JLabel();
        txtPassword = new javax.swing.JPasswordField();
        pnlButtons = new javax.swing.JPanel();
        btnLogin = new javax.swing.JButton();
        btnRegister = new javax.swing.JButton();
        lblHelp = new javax.swing.JLabel();
        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(layout.createSequentialGroup().addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 12, javax.swing.GroupLayout.PREFERRED_SIZE).addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(lblTitle, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblEmail, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtEmail, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(lblPassword, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtPassword, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(pnlButtons, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE).addComponent(lblHelp, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 12, javax.swing.GroupLayout.PREFERRED_SIZE));
        layout.setVerticalGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addGroup(layout.createSequentialGroup().addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 12, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblTitle, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblEmail, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtEmail, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblPassword, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(txtPassword, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(pnlButtons, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(lblHelp, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(javax.swing.GroupLayout.PREFERRED_SIZE, 8, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(0, 4, Short.MAX_VALUE)));
        lblTitle.setText("Gani Gani Hospital");
        lblEmail.setText("Email");
        lblPassword.setText("Password");
        javax.swing.GroupLayout pnlButtonsLayout = new javax.swing.GroupLayout(pnlButtons);
        pnlButtons.setLayout(pnlButtonsLayout);
        pnlButtonsLayout.setHorizontalGroup(pnlButtonsLayout.createSequentialGroup().addComponent(btnLogin, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(8).addComponent(btnRegister, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addGap(8));
        pnlButtonsLayout.setVerticalGroup(pnlButtonsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING).addComponent(btnLogin, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE).addComponent(btnRegister, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE));
        btnLogin.setText("Login");
        btnLogin.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnLoginActionPerformed(evt);
            }
        });
        btnRegister.setText("Create Patient Account");
        btnRegister.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRegisterActionPerformed(evt);
            }
        });
        lblHelp.setText("Hospital Management System — sign in to continue.");
        pack();
    }//GEN-END:initComponents
    // </editor-fold>
    private void btnLoginActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnLoginActionPerformed
        try {
            login();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnLoginActionPerformed
    private void btnRegisterActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRegisterActionPerformed
        try {
            register();
        } catch (java.io.IOException | RuntimeException ex) {
            message(com.ganigani.hms.gui.ScreenSupport.errorMessage(ex), true);
        }
    }//GEN-LAST:event_btnRegisterActionPerformed
    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnLogin;
    private javax.swing.JButton btnRegister;
    private javax.swing.JLabel lblEmail;
    private javax.swing.JLabel lblHelp;
    private javax.swing.JLabel lblPassword;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlButtons;
    private javax.swing.JTextField txtEmail;
    private javax.swing.JPasswordField txtPassword;


    // End of variables declaration//GEN-END:variables

    private void applyStyle() {
        getContentPane().setBackground(AppStyle.BACKGROUND);
        AppStyle.heading(lblTitle);
        AppStyle.panels(new JPanel[] { pnlButtons });
        AppStyle.buttons(new JButton[] { btnLogin, btnRegister }, AppStyle.LIGHT, AppStyle.TEXT);
        AppStyle.buttons(new JButton[] { btnLogin }, AppStyle.PRIMARY, java.awt.Color.WHITE);
    }

}
