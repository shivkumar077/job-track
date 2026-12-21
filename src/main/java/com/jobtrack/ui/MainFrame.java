package com.jobtrack.ui;

import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.SwingConstants;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;

/**
 * Main application window shell for JOB TRACK.
 */
public class MainFrame extends JFrame {

    public MainFrame() {
        super("JOB TRACK");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setSize(900, 600);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        JLabel placeholderLabel = new JLabel("JOB TRACK — Application Initialized", SwingConstants.CENTER);
        add(placeholderLabel, BorderLayout.CENTER);
    }
}
