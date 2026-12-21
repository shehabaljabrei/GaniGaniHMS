package com.ganigani.hms;

import com.ganigani.hms.gui.AppStyle;
import com.ganigani.hms.gui.LoginFrame;
import javax.swing.SwingUtilities;

public class GaniGaniHMS {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                AppStyle.apply();
                new LoginFrame().setVisible(true);
            }
        });
    }
}
