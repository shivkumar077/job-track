package com.jobtrack.ui;

import com.jobtrack.model.Job;
import com.jobtrack.model.JobStatus;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.KeyboardFocusManager;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.math.BigDecimal;

public class JobFormDialog extends JDialog {

    private static final BigDecimal MAX_SALARY = new BigDecimal("9999999999.99");

    private final JTextField companyField = new JTextField(28);
    private final JTextField titleField = new JTextField(28);
    private final JTextField locationField = new JTextField(28);
    private final JTextField salaryField = new JTextField(28);
    private final JComboBox<JobStatus> statusCombo = new JComboBox<>(JobStatus.values());
    private final JTextArea descriptionArea = new JTextArea(5, 28);

    private final JLabel companyError = createErrorLabel();
    private final JLabel titleError = createErrorLabel();
    private final JLabel locationError = createErrorLabel();
    private final JLabel salaryError = createErrorLabel();
    private final JLabel descriptionError = createErrorLabel();

    private final Job existingJob;
    private Job resultJob;

    public JobFormDialog(Window owner, Job existingJob) {
        super(owner, existingJob == null ? "Add Job" : "Edit Job", ModalityType.APPLICATION_MODAL);
        this.existingJob = existingJob;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(true);
        initComponents();
        populateFields();
        pack();
        setMinimumSize(new Dimension(520, getHeight()));
        setLocationRelativeTo(owner);
    }

    public Job getResultJob() {
        return resultJob;
    }

    private void initComponents() {
        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(UiTheme.CONTENT_BG);
        root.setBorder(BorderFactory.createEmptyBorder(20, 22, 18, 22));

        JLabel heading = new JLabel(existingJob == null ? "Create New Job Posting" : "Edit Job Posting");
        heading.setFont(UiTheme.FONT_TITLE);
        heading.setForeground(UiTheme.TEXT_PRIMARY);
        root.add(heading, BorderLayout.NORTH);

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBackground(UiTheme.CARD_BG);
        formPanel.setBorder(UiTheme.createCardBorder());

        configureInputs();

        int row = 0;
        row = addFieldRow(formPanel, row, "Company Name *", companyField, companyError);
        row = addFieldRow(formPanel, row, "Job Title *", titleField, titleError);
        row = addFieldRow(formPanel, row, "Location *", locationField, locationError);
        row = addFieldRow(formPanel, row, "Salary (optional)", salaryField, salaryError);
        row = addComboRow(formPanel, row, "Job Status *", statusCombo);

        JScrollPane descScroll = new JScrollPane(descriptionArea);
        descScroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER_COLOR, 1));
        addFieldRow(formPanel, row, "Job Description *", descScroll, descriptionError);

        root.add(formPanel, BorderLayout.CENTER);

        JPanel buttonBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttonBar.setOpaque(false);

        JButton cancelButton = UiTheme.createSecondaryButton("Cancel");
        cancelButton.addActionListener(e -> dispose());

        JButton saveButton = UiTheme.createPrimaryButton(existingJob == null ? "Create Job" : "Save Changes");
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

    private void configureInputs() {
        for (JTextField field : new JTextField[]{companyField, titleField, locationField, salaryField}) {
            field.setFont(UiTheme.FONT_BODY);
            UiTheme.applyInputBorder(field);
        }
        statusCombo.setFont(UiTheme.FONT_BODY);
        descriptionArea.setFont(UiTheme.FONT_BODY);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        descriptionArea.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        descriptionArea.setFocusTraversalKeys(KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS, null);
        descriptionArea.setFocusTraversalKeys(KeyboardFocusManager.BACKWARD_TRAVERSAL_KEYS, null);
    }

    private int addFieldRow(JPanel panel, int row, String labelText, JComponent input, JLabel errorLabel) {
        GridBagConstraints labelGbc = new GridBagConstraints();
        labelGbc.gridx = 0;
        labelGbc.gridy = row;
        labelGbc.anchor = GridBagConstraints.NORTHWEST;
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

    private int addComboRow(JPanel panel, int row, String labelText, JComboBox<JobStatus> combo) {
        GridBagConstraints labelGbc = new GridBagConstraints();
        labelGbc.gridx = 0;
        labelGbc.gridy = row;
        labelGbc.anchor = GridBagConstraints.WEST;
        labelGbc.insets = new Insets(6, 0, 10, 12);

        JLabel label = new JLabel(labelText);
        label.setFont(UiTheme.FONT_BODY_BOLD);
        label.setForeground(UiTheme.TEXT_PRIMARY);
        panel.add(label, labelGbc);

        GridBagConstraints inputGbc = new GridBagConstraints();
        inputGbc.gridx = 1;
        inputGbc.gridy = row;
        inputGbc.weightx = 1.0;
        inputGbc.fill = GridBagConstraints.HORIZONTAL;
        inputGbc.insets = new Insets(4, 0, 10, 0);
        panel.add(combo, inputGbc);

        return row + 1;
    }

    private void populateFields() {
        if (existingJob == null) {
            statusCombo.setSelectedItem(JobStatus.OPEN);
            return;
        }
        companyField.setText(existingJob.getCompanyName());
        titleField.setText(existingJob.getJobTitle());
        locationField.setText(existingJob.getLocation());
        salaryField.setText(existingJob.getSalary() != null ? existingJob.getSalary().toPlainString() : "");
        statusCombo.setSelectedItem(existingJob.getJobStatus() != null ? existingJob.getJobStatus() : JobStatus.OPEN);
        descriptionArea.setText(existingJob.getJobDescription());
    }

    private void onSave() {
        clearErrors();

        String company = companyField.getText().trim();
        String title = titleField.getText().trim();
        String location = locationField.getText().trim();
        String salaryText = salaryField.getText().trim();
        String description = descriptionArea.getText().trim();

        JComponent firstInvalid = null;

        if (company.isEmpty()) {
            companyError.setText("Company name is required.");
            firstInvalid = companyField;
        } else if (company.length() > 150) {
            companyError.setText("Company name must be 150 characters or fewer.");
            firstInvalid = companyField;
        }

        if (title.isEmpty()) {
            titleError.setText("Job title is required.");
            if (firstInvalid == null) firstInvalid = titleField;
        } else if (title.length() > 150) {
            titleError.setText("Job title must be 150 characters or fewer.");
            if (firstInvalid == null) firstInvalid = titleField;
        }

        if (location.isEmpty()) {
            locationError.setText("Location is required.");
            if (firstInvalid == null) firstInvalid = locationField;
        } else if (location.length() > 150) {
            locationError.setText("Location must be 150 characters or fewer.");
            if (firstInvalid == null) firstInvalid = locationField;
        }

        BigDecimal salary = null;
        if (!salaryText.isEmpty()) {
            try {
                salary = new BigDecimal(salaryText);
                if (salary.compareTo(BigDecimal.ZERO) < 0) {
                    salaryError.setText("Salary cannot be negative.");
                    if (firstInvalid == null) firstInvalid = salaryField;
                } else if (salary.scale() > 2 || salary.compareTo(MAX_SALARY) > 0) {
                    salaryError.setText("Enter a valid salary up to 9,999,999,999.99 (max 2 decimals).");
                    if (firstInvalid == null) firstInvalid = salaryField;
                }
            } catch (NumberFormatException ex) {
                salaryError.setText("Salary must be a valid number (e.g., 75000 or 75000.50).");
                if (firstInvalid == null) firstInvalid = salaryField;
            }
        }

        if (description.isEmpty()) {
            descriptionError.setText("Job description is required.");
            if (firstInvalid == null) firstInvalid = descriptionArea;
        }

        if (firstInvalid != null) {
            pack();
            firstInvalid.requestFocusInWindow();
            return;
        }

        Job job = existingJob != null ? copyJob(existingJob) : new Job();
        job.setCompanyName(company);
        job.setJobTitle(title);
        job.setLocation(location);
        job.setSalary(salary);
        job.setJobStatus((JobStatus) statusCombo.getSelectedItem());
        job.setJobDescription(description);

        this.resultJob = job;
        dispose();
    }

    private Job copyJob(Job source) {
        return new Job(
                source.getId(),
                source.getCompanyName(),
                source.getJobTitle(),
                source.getJobDescription(),
                source.getLocation(),
                source.getSalary(),
                source.getJobStatus(),
                source.getCreatedAt(),
                source.getUpdatedAt()
        );
    }

    private void clearErrors() {
        companyError.setText(" ");
        titleError.setText(" ");
        locationError.setText(" ");
        salaryError.setText(" ");
        descriptionError.setText(" ");
    }

    private static JLabel createErrorLabel() {
        JLabel label = new JLabel(" ");
        label.setFont(UiTheme.FONT_SMALL);
        label.setForeground(UiTheme.ERROR_TEXT);
        return label;
    }
}
