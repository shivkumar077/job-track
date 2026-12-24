package com.jobtrack.ui;

import com.jobtrack.model.Applicant;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.regex.Pattern;

public class ApplicantFormDialog extends JDialog {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE_PATTERN =
            Pattern.compile("^\\+?[0-9\\s()-]{7,25}$");

    private final JTextField fullNameField = new JTextField(28);
    private final JTextField emailField = new JTextField(28);
    private final JTextField phoneField = new JTextField(28);
    private final JTextField collegeField = new JTextField(28);

    private final JLabel fullNameError = createErrorLabel();
    private final JLabel emailError = createErrorLabel();
    private final JLabel phoneError = createErrorLabel();
    private final JLabel collegeError = createErrorLabel();

    private final Applicant existingApplicant;
    private Applicant resultApplicant;

    public ApplicantFormDialog(Window owner, Applicant existingApplicant) {
        super(owner, existingApplicant == null ? "Add Applicant" : "Edit Applicant", ModalityType.APPLICATION_MODAL);
        this.existingApplicant = existingApplicant;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(true);
        initComponents();
        populateFields();
        pack();
        setMinimumSize(new Dimension(520, getHeight()));
        setLocationRelativeTo(owner);
    }

    public Applicant getResultApplicant() {
        return resultApplicant;
    }

    private void initComponents() {
        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(UiTheme.CONTENT_BG);
        root.setBorder(BorderFactory.createEmptyBorder(20, 22, 18, 22));

        JLabel heading = new JLabel(existingApplicant == null ? "Add New Applicant" : "Edit Applicant");
        heading.setFont(UiTheme.FONT_TITLE);
        heading.setForeground(UiTheme.TEXT_PRIMARY);
        root.add(heading, BorderLayout.NORTH);

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBackground(UiTheme.CARD_BG);
        formPanel.setBorder(UiTheme.createCardBorder());

        for (JTextField field : new JTextField[]{fullNameField, emailField, phoneField, collegeField}) {
            field.setFont(UiTheme.FONT_BODY);
            UiTheme.applyInputBorder(field);
        }

        int row = 0;
        row = addFieldRow(formPanel, row, "Full Name *", fullNameField, fullNameError);
        row = addFieldRow(formPanel, row, "Email *", emailField, emailError);
        row = addFieldRow(formPanel, row, "Phone *", phoneField, phoneError);
        addFieldRow(formPanel, row, "College Name *", collegeField, collegeError);

        root.add(formPanel, BorderLayout.CENTER);

        JPanel buttonBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttonBar.setOpaque(false);

        JButton cancelButton = UiTheme.createSecondaryButton("Cancel");
        cancelButton.addActionListener(e -> dispose());

        JButton saveButton = UiTheme.createPrimaryButton(existingApplicant == null ? "Create Applicant" : "Save Changes");
        saveButton.addActionListener(e -> onSave());

        buttonBar.add(cancelButton);
        buttonBar.add(saveButton);
        root.add(buttonBar, BorderLayout.SOUTH);

        setContentPane(root);
        getRootPane().setDefaultButton(saveButton);
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "cancelDialog");
        getRootPane().getActionMap().put("cancelDialog", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                dispose();
            }
        });
    }

    private int addFieldRow(JPanel panel, int row, String labelText, JComponent input, JLabel errorLabel) {
        GridBagConstraints labelGbc = new GridBagConstraints();
        labelGbc.gridx = 0;
        labelGbc.gridy = row;
        labelGbc.anchor = GridBagConstraints.WEST;
        labelGbc.insets = new Insets(6, 0, 2, 12);

        JLabel label = new JLabel(labelText);
        label.setFont(UiTheme.FONT_BODY_BOLD);
        label.setForeground(UiTheme.TEXT_PRIMARY);
        panel.add(label, labelGbc);

        GridBagConstraints inputGbc = new GridBagConstraints();
        inputGbc.gridx = 1;
        inputGbc.gridy = row;
        inputGbc.weightx = 1.0;
        inputGbc.fill = GridBagConstraints.HORIZONTAL;
        inputGbc.insets = new Insets(4, 0, 2, 0);
        panel.add(input, inputGbc);

        GridBagConstraints errGbc = new GridBagConstraints();
        errGbc.gridx = 1;
        errGbc.gridy = row + 1;
        errGbc.anchor = GridBagConstraints.WEST;
        errGbc.insets = new Insets(0, 0, 6, 0);
        panel.add(errorLabel, errGbc);

        return row + 2;
    }

    private void populateFields() {
        if (existingApplicant == null) {
            return;
        }
        fullNameField.setText(existingApplicant.getFullName());
        emailField.setText(existingApplicant.getEmail());
        phoneField.setText(existingApplicant.getPhone());
        collegeField.setText(existingApplicant.getCollegeName());
    }

    private void onSave() {
        clearErrors();

        String fullName = fullNameField.getText().trim();
        String email = emailField.getText().trim();
        String phone = phoneField.getText().trim();
        String college = collegeField.getText().trim();

        JComponent firstInvalid = null;

        if (fullName.isEmpty()) {
            fullNameError.setText("Full name is required.");
            firstInvalid = fullNameField;
        } else if (fullName.length() > 150) {
            fullNameError.setText("Full name must be 150 characters or fewer.");
            firstInvalid = fullNameField;
        }

        if (email.isEmpty()) {
            emailError.setText("Email is required.");
            if (firstInvalid == null) firstInvalid = emailField;
        } else if (email.length() > 255) {
            emailError.setText("Email must be 255 characters or fewer.");
            if (firstInvalid == null) firstInvalid = emailField;
        } else if (!EMAIL_PATTERN.matcher(email).matches()) {
            emailError.setText("Enter a valid email address (e.g., name@example.com).");
            if (firstInvalid == null) firstInvalid = emailField;
        }

        if (phone.isEmpty()) {
            phoneError.setText("Phone number is required.");
            if (firstInvalid == null) firstInvalid = phoneField;
        } else if (phone.length() > 30 || !isValidPhone(phone)) {
            phoneError.setText("Enter a valid phone number (7-20 digits, optional +, spaces, or hyphens).");
            if (firstInvalid == null) firstInvalid = phoneField;
        }

        if (college.isEmpty()) {
            collegeError.setText("College name is required.");
            if (firstInvalid == null) firstInvalid = collegeField;
        } else if (college.length() > 200) {
            collegeError.setText("College name must be 200 characters or fewer.");
            if (firstInvalid == null) firstInvalid = collegeField;
        }

        if (firstInvalid != null) {
            pack();
            firstInvalid.requestFocusInWindow();
            return;
        }

        Applicant applicant = existingApplicant != null ? copyApplicant(existingApplicant) : new Applicant();
        applicant.setFullName(fullName);
        applicant.setEmail(email);
        applicant.setPhone(phone);
        applicant.setCollegeName(college);

        this.resultApplicant = applicant;
        dispose();
    }

    private boolean isValidPhone(String phone) {
        if (!PHONE_PATTERN.matcher(phone).matches()) {
            return false;
        }
        long digitCount = phone.chars().filter(Character::isDigit).count();
        return digitCount >= 7 && digitCount <= 20;
    }

    private Applicant copyApplicant(Applicant source) {
        return new Applicant(
                source.getId(),
                source.getFullName(),
                source.getEmail(),
                source.getPhone(),
                source.getCollegeName(),
                source.getCreatedAt(),
                source.getUpdatedAt()
        );
    }

    private void clearErrors() {
        fullNameError.setText(" ");
        emailError.setText(" ");
        phoneError.setText(" ");
        collegeError.setText(" ");
    }

    private static JLabel createErrorLabel() {
        JLabel label = new JLabel(" ");
        label.setFont(UiTheme.FONT_SMALL);
        label.setForeground(UiTheme.ERROR_TEXT);
        return label;
    }
}
