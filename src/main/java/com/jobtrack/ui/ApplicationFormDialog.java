package com.jobtrack.ui;

import com.jobtrack.model.Applicant;
import com.jobtrack.model.Application;
import com.jobtrack.model.ApplicationStatus;
import com.jobtrack.model.Job;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class ApplicationFormDialog extends JDialog {

    private static final Map<ApplicationStatus, List<ApplicationStatus>> ALLOWED_TRANSITIONS =
            new EnumMap<>(ApplicationStatus.class);

    static {
        ALLOWED_TRANSITIONS.put(ApplicationStatus.APPLIED, List.of(ApplicationStatus.SHORTLISTED));
        ALLOWED_TRANSITIONS.put(ApplicationStatus.SHORTLISTED, List.of(ApplicationStatus.INTERVIEW));
        ALLOWED_TRANSITIONS.put(ApplicationStatus.INTERVIEW, List.of(ApplicationStatus.OFFERED, ApplicationStatus.REJECTED));
        ALLOWED_TRANSITIONS.put(ApplicationStatus.OFFERED, List.of());
        ALLOWED_TRANSITIONS.put(ApplicationStatus.REJECTED, List.of());
    }

    private final JComboBox<Applicant> applicantCombo = new JComboBox<>();
    private final JComboBox<Job> jobCombo = new JComboBox<>();
    private final JComboBox<ApplicationStatus> statusCombo = new JComboBox<>();

    private final JLabel applicantError = createErrorLabel();
    private final JLabel jobError = createErrorLabel();
    private final JLabel statusError = createErrorLabel();

    private final boolean statusUpdateMode;
    private final Application existingApplication;
    private Application resultApplication;

    public ApplicationFormDialog(Window owner, List<Applicant> applicants, List<Job> openJobs) {
        super(owner, "Add Application", ModalityType.APPLICATION_MODAL);
        this.statusUpdateMode = false;
        this.existingApplication = null;

        populateCreateCombos(applicants, openJobs);
        initDialog(owner);
    }

    public ApplicationFormDialog(
            Window owner,
            Application existingApplication,
            Applicant applicant,
            Job job) {
        super(owner, "Update Application Status", ModalityType.APPLICATION_MODAL);
        this.statusUpdateMode = true;
        this.existingApplication = existingApplication;

        if (applicant != null) {
            applicantCombo.addItem(applicant);
        }
        if (job != null) {
            jobCombo.addItem(job);
        }
        applicantCombo.setEnabled(false);
        jobCombo.setEnabled(false);

        ApplicationStatus currentStatus = existingApplication.getApplicationStatus();
        for (ApplicationStatus next : getAllowedNextStatuses(currentStatus)) {
            statusCombo.addItem(next);
        }

        initDialog(owner);
    }

    public static List<ApplicationStatus> getAllowedNextStatuses(ApplicationStatus current) {
        if (current == null) {
            return List.of();
        }
        return ALLOWED_TRANSITIONS.getOrDefault(current, List.of());
    }

    public static boolean isValidTransition(ApplicationStatus from, ApplicationStatus to) {
        if (from == null || to == null) {
            return false;
        }
        return getAllowedNextStatuses(from).contains(to);
    }

    public Application getResultApplication() {
        return resultApplication;
    }

    private void populateCreateCombos(List<Applicant> applicants, List<Job> openJobs) {
        if (applicants != null) {
            for (Applicant applicant : applicants) {
                applicantCombo.addItem(applicant);
            }
        }
        if (openJobs != null) {
            for (Job job : openJobs) {
                jobCombo.addItem(job);
            }
        }
        statusCombo.addItem(ApplicationStatus.APPLIED);
        statusCombo.setEnabled(false);
    }

    private void initDialog(Window owner) {
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(true);
        configureRenderers();
        initComponents();
        pack();
        setMinimumSize(new Dimension(520, getHeight()));
        setLocationRelativeTo(owner);
    }

    private void configureRenderers() {
        applicantCombo.setFont(UiTheme.FONT_BODY);
        applicantCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Applicant applicant) {
                    setText(applicant.getFullName() + " (" + applicant.getEmail() + ")");
                }
                return this;
            }
        });

        jobCombo.setFont(UiTheme.FONT_BODY);
        jobCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Job job) {
                    setText(job.getCompanyName() + " — " + job.getJobTitle());
                }
                return this;
            }
        });

        statusCombo.setFont(UiTheme.FONT_BODY);
    }

    private void initComponents() {
        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(UiTheme.CONTENT_BG);
        root.setBorder(BorderFactory.createEmptyBorder(20, 22, 18, 22));

        String titleText = statusUpdateMode
                ? "Update Application Status (Current: " + existingApplication.getApplicationStatus() + ")"
                : "Create New Application";
        JLabel heading = new JLabel(titleText);
        heading.setFont(UiTheme.FONT_TITLE);
        heading.setForeground(UiTheme.TEXT_PRIMARY);
        root.add(heading, BorderLayout.NORTH);

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBackground(UiTheme.CARD_BG);
        formPanel.setBorder(UiTheme.createCardBorder());

        int row = 0;
        row = addFieldRow(formPanel, row, "Applicant *", applicantCombo, applicantError);
        row = addFieldRow(formPanel, row, "Open Job *", jobCombo, jobError);
        addFieldRow(formPanel, row, statusUpdateMode ? "Next Status *" : "Initial Status", statusCombo, statusError);

        root.add(formPanel, BorderLayout.CENTER);

        JPanel buttonBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttonBar.setOpaque(false);

        JButton cancelButton = UiTheme.createSecondaryButton("Cancel");
        cancelButton.addActionListener(e -> dispose());

        JButton saveButton = UiTheme.createPrimaryButton(statusUpdateMode ? "Update Status" : "Create Application");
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

    private void onSave() {
        clearErrors();

        if (statusUpdateMode) {
            ApplicationStatus targetStatus = (ApplicationStatus) statusCombo.getSelectedItem();
            if (!isValidTransition(existingApplication.getApplicationStatus(), targetStatus)) {
                statusError.setText("Invalid status transition from " + existingApplication.getApplicationStatus() + ".");
                pack();
                statusCombo.requestFocusInWindow();
                return;
            }

            Application updated = new Application(
                    existingApplication.getId(),
                    existingApplication.getApplicantId(),
                    existingApplication.getJobId(),
                    targetStatus,
                    existingApplication.getAppliedAt(),
                    existingApplication.getUpdatedAt()
            );
            this.resultApplication = updated;
            dispose();
            return;
        }

        Applicant selectedApplicant = (Applicant) applicantCombo.getSelectedItem();
        Job selectedJob = (Job) jobCombo.getSelectedItem();

        JComponent firstInvalid = null;
        if (selectedApplicant == null) {
            applicantError.setText("Please select an applicant.");
            firstInvalid = applicantCombo;
        }
        if (selectedJob == null) {
            jobError.setText("Please select an OPEN job.");
            if (firstInvalid == null) firstInvalid = jobCombo;
        }

        if (firstInvalid != null) {
            pack();
            firstInvalid.requestFocusInWindow();
            return;
        }

        Application created = new Application();
        created.setApplicantId(selectedApplicant.getId());
        created.setJobId(selectedJob.getId());
        created.setApplicationStatus(ApplicationStatus.APPLIED);

        this.resultApplication = created;
        dispose();
    }

    private void clearErrors() {
        applicantError.setText(" ");
        jobError.setText(" ");
        statusError.setText(" ");
    }

    private static JLabel createErrorLabel() {
        JLabel label = new JLabel(" ");
        label.setFont(UiTheme.FONT_SMALL);
        label.setForeground(UiTheme.ERROR_TEXT);
        return label;
    }
}
