package com.jobtrack.ui;

import com.jobtrack.dao.ApplicantDao;
import com.jobtrack.dao.ApplicationDao;
import com.jobtrack.dao.DaoException;
import com.jobtrack.dao.JobDao;
import com.jobtrack.db.DatabaseConfigException;
import com.jobtrack.model.Applicant;
import com.jobtrack.model.Application;
import com.jobtrack.model.ApplicationStatus;
import com.jobtrack.model.Job;
import com.jobtrack.model.JobStatus;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.regex.Pattern;

public class ApplicationsPanel extends JPanel {

    private static final String CARD_TABLE = "TABLE";
    private static final String CARD_EMPTY = "EMPTY";
    private static final DateTimeFormatter DETAIL_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final ApplicationDao applicationDao = new ApplicationDao();
    private final ApplicantDao applicantDao = new ApplicantDao();
    private final JobDao jobDao = new JobDao();

    private final ApplicationTableModel tableModel = new ApplicationTableModel();
    private final TableRowSorter<ApplicationTableModel> rowSorter = new TableRowSorter<>(tableModel);
    private final JTable applicationsTable = new JTable(tableModel);

    private final JTextField searchField = new JTextField(24);
    private final JButton addButton = UiTheme.createPrimaryButton("Add Application");
    private final JButton viewButton = UiTheme.createSecondaryButton("View");
    private final JButton updateStatusButton = UiTheme.createSecondaryButton("Update Status");
    private final JButton deleteButton = UiTheme.createDangerButton("Delete");
    private final JButton refreshButton = UiTheme.createSecondaryButton("Refresh");

    private final JLabel statusLabel = new JLabel(" ");
    private final JLabel emptyStateLabel = new JLabel("No applications found.", SwingConstants.CENTER);
    private final CardLayout contentCards = new CardLayout();
    private final JPanel contentContainer = new JPanel(contentCards);

    private List<Applicant> cachedApplicants = List.of();
    private List<Job> cachedJobs = List.of();
    private boolean busy = false;

    private record LoadedData(List<Application> applications, List<Applicant> applicants, List<Job> jobs) {
    }

    public ApplicationsPanel() {
        setLayout(new BorderLayout(0, 14));
        setBackground(UiTheme.CONTENT_BG);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        add(buildHeaderPanel(), BorderLayout.NORTH);
        add(buildTableCard(), BorderLayout.CENTER);
        loadApplications();
    }

    private JPanel buildHeaderPanel() {
        JPanel header = new JPanel(new BorderLayout(12, 12));
        header.setOpaque(false);

        JPanel titleGroup = new JPanel(new BorderLayout(0, 4));
        titleGroup.setOpaque(false);

        JLabel titleLabel = new JLabel("Applications");
        titleLabel.setFont(UiTheme.FONT_TITLE);
        titleLabel.setForeground(UiTheme.TEXT_PRIMARY);
        titleGroup.add(titleLabel, BorderLayout.NORTH);

        JLabel subtitleLabel = new JLabel("Track candidate applications and progress through hiring stages.");
        subtitleLabel.setFont(UiTheme.FONT_SUBTITLE);
        subtitleLabel.setForeground(UiTheme.TEXT_SECONDARY);
        titleGroup.add(subtitleLabel, BorderLayout.SOUTH);

        JPanel actionsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actionsPanel.setOpaque(false);
        actionsPanel.add(addButton);
        actionsPanel.add(viewButton);
        actionsPanel.add(updateStatusButton);
        actionsPanel.add(deleteButton);
        actionsPanel.add(refreshButton);

        addButton.addActionListener(e -> onAddApplication());
        viewButton.addActionListener(e -> onViewApplication());
        updateStatusButton.addActionListener(e -> onUpdateStatus());
        deleteButton.addActionListener(e -> onDeleteApplication());
        refreshButton.addActionListener(e -> loadApplications());

        JPanel topRow = new JPanel(new BorderLayout(12, 0));
        topRow.setOpaque(false);
        topRow.add(titleGroup, BorderLayout.WEST);
        topRow.add(actionsPanel, BorderLayout.EAST);

        JPanel filterRow = new JPanel(new BorderLayout(12, 0));
        filterRow.setOpaque(false);

        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchPanel.setOpaque(false);

        JLabel searchLabel = new JLabel("Search:");
        searchLabel.setFont(UiTheme.FONT_BODY_BOLD);
        searchLabel.setForeground(UiTheme.TEXT_PRIMARY);
        searchLabel.setLabelFor(searchField);

        searchField.setFont(UiTheme.FONT_BODY);
        searchField.setToolTipText("Filter by applicant, company, job title, or status");
        UiTheme.applyInputBorder(searchField);
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applyFilter();
            }
        });

        searchPanel.add(searchLabel);
        searchPanel.add(searchField);

        statusLabel.setFont(UiTheme.FONT_SMALL);
        statusLabel.setForeground(UiTheme.TEXT_SECONDARY);

        filterRow.add(searchPanel, BorderLayout.WEST);
        filterRow.add(statusLabel, BorderLayout.EAST);

        header.add(topRow, BorderLayout.NORTH);
        header.add(filterRow, BorderLayout.SOUTH);
        return header;
    }

    private JPanel buildTableCard() {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(UiTheme.CARD_BG);
        card.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER_COLOR, 1));

        applicationsTable.setFont(UiTheme.FONT_BODY);
        applicationsTable.setRowHeight(30);
        applicationsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        applicationsTable.setSelectionBackground(UiTheme.TABLE_SELECTION_BG);
        applicationsTable.setSelectionForeground(UiTheme.TEXT_PRIMARY);
        applicationsTable.setGridColor(UiTheme.BORDER_COLOR);
        applicationsTable.setShowVerticalLines(false);
        applicationsTable.setFillsViewportHeight(true);
        applicationsTable.setRowSorter(rowSorter);

        applicationsTable.getTableHeader().setFont(UiTheme.FONT_BODY_BOLD);
        applicationsTable.getTableHeader().setBackground(UiTheme.TABLE_HEADER_BG);
        applicationsTable.getTableHeader().setForeground(UiTheme.TEXT_PRIMARY);
        applicationsTable.getTableHeader().setReorderingAllowed(false);

        applicationsTable.getColumnModel().getColumn(0).setPreferredWidth(60);
        applicationsTable.getColumnModel().getColumn(0).setMaxWidth(90);
        applicationsTable.getColumnModel().getColumn(1).setPreferredWidth(180);
        applicationsTable.getColumnModel().getColumn(2).setPreferredWidth(160);
        applicationsTable.getColumnModel().getColumn(3).setPreferredWidth(200);
        applicationsTable.getColumnModel().getColumn(4).setPreferredWidth(110);
        applicationsTable.getColumnModel().getColumn(5).setPreferredWidth(140);

        applicationsTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateActionStates();
            }
        });
        applicationsTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && !busy && getSelectedApplication() != null) {
                    onViewApplication();
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(applicationsTable);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getViewport().setBackground(UiTheme.CARD_BG);

        JPanel emptyPanel = new JPanel(new BorderLayout());
        emptyPanel.setBackground(UiTheme.CARD_BG);
        emptyPanel.setBorder(BorderFactory.createEmptyBorder(32, 24, 32, 24));
        emptyStateLabel.setFont(UiTheme.FONT_SUBTITLE);
        emptyStateLabel.setForeground(UiTheme.TEXT_SECONDARY);
        emptyPanel.add(emptyStateLabel, BorderLayout.CENTER);

        contentContainer.add(scrollPane, CARD_TABLE);
        contentContainer.add(emptyPanel, CARD_EMPTY);
        card.add(contentContainer, BorderLayout.CENTER);

        updateActionStates();
        return card;
    }

    public void loadApplications() {
        setBusy(true, "Loading applications...");
        new SwingWorker<LoadedData, Void>() {
            @Override
            protected LoadedData doInBackground() {
                List<Application> applications = applicationDao.getAllApplications();
                List<Applicant> applicants = applicantDao.getAllApplicants();
                List<Job> jobs = jobDao.getAllJobs();
                return new LoadedData(applications, applicants, jobs);
            }

            @Override
            protected void done() {
                try {
                    LoadedData data = get();
                    cachedApplicants = data.applicants();
                    cachedJobs = data.jobs();
                    tableModel.setData(data.applications(), cachedApplicants, cachedJobs);
                    updateEmptyOrTableView(null);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    showLoadError("Loading applications was interrupted.");
                } catch (ExecutionException ex) {
                    showLoadError(formatDatabaseError(ex.getCause()));
                } finally {
                    setBusy(false, null);
                }
            }
        }.execute();
    }

    private void onAddApplication() {
        setBusy(true, "Loading applicants and open jobs...");
        new SwingWorker<LoadedData, Void>() {
            @Override
            protected LoadedData doInBackground() {
                List<Applicant> applicants = applicantDao.getAllApplicants();
                List<Job> jobs = jobDao.getAllJobs();
                return new LoadedData(List.of(), applicants, jobs);
            }

            @Override
            protected void done() {
                setBusy(false, null);
                try {
                    LoadedData data = get();
                    cachedApplicants = data.applicants();
                    cachedJobs = data.jobs();

                    List<Job> openJobs = new ArrayList<>();
                    for (Job job : cachedJobs) {
                        if (job.getJobStatus() == JobStatus.OPEN) {
                            openJobs.add(job);
                        }
                    }

                    if (cachedApplicants.isEmpty()) {
                        showErrorDialog("No Applicants Available", "Please register at least one applicant before creating an application.");
                        return;
                    }
                    if (openJobs.isEmpty()) {
                        showErrorDialog("No Open Jobs Available", "Applications can only be submitted for OPEN jobs. Create or reopen a job first.");
                        return;
                    }

                    ApplicationFormDialog dialog = new ApplicationFormDialog(
                            SwingUtilities.getWindowAncestor(ApplicationsPanel.this),
                            cachedApplicants,
                            openJobs
                    );
                    dialog.setVisible(true);

                    Application created = dialog.getResultApplication();
                    if (created == null) {
                        return;
                    }

                    saveNewApplication(created);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    showErrorDialog("Unable to Load Form Data", formatDatabaseError(ex.getCause()));
                }
            }
        }.execute();
    }

    private void saveNewApplication(Application application) {
        setBusy(true, "Creating application...");
        new SwingWorker<Application, Void>() {
            @Override
            protected Application doInBackground() {
                return applicationDao.createApplication(application);
            }

            @Override
            protected void done() {
                try {
                    get();
                    setBusy(false, "Application created.");
                    loadApplications();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    setBusy(false, null);
                } catch (ExecutionException ex) {
                    setBusy(false, null);
                    showErrorDialog("Unable to Create Application", formatDatabaseError(ex.getCause()));
                }
            }
        }.execute();
    }

    private void onViewApplication() {
        Application selected = getSelectedApplication();
        if (selected == null) {
            return;
        }

        Applicant applicant = tableModel.getApplicantFor(selected);
        Job job = tableModel.getJobFor(selected);

        String applicantText = applicant != null
                ? applicant.getFullName() + " (" + applicant.getEmail() + ")"
                : "Applicant #" + selected.getApplicantId();
        String jobText = job != null
                ? job.getCompanyName() + " — " + job.getJobTitle() + " [" + job.getLocation() + "]"
                : "Job #" + selected.getJobId();
        String appliedText = selected.getAppliedAt() != null ? DETAIL_DATE_FORMAT.format(selected.getAppliedAt()) : "—";
        String updatedText = selected.getUpdatedAt() != null ? DETAIL_DATE_FORMAT.format(selected.getUpdatedAt()) : "—";

        String details = String.format(
                "Application ID: %d%nApplicant: %s%nJob: %s%nStatus: %s%nApplied: %s%nLast Updated: %s",
                selected.getId(),
                applicantText,
                jobText,
                selected.getApplicationStatus(),
                appliedText,
                updatedText
        );

        JOptionPane.showMessageDialog(this, details, "Application Details", JOptionPane.INFORMATION_MESSAGE);
    }

    private void onUpdateStatus() {
        Application selected = getSelectedApplication();
        if (selected == null) {
            return;
        }

        List<ApplicationStatus> nextStatuses = ApplicationFormDialog.getAllowedNextStatuses(selected.getApplicationStatus());
        if (nextStatuses.isEmpty()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Applications with status " + selected.getApplicationStatus() + " cannot be transitioned further.",
                    "Status Final",
                    JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }

        ApplicationFormDialog dialog = new ApplicationFormDialog(
                SwingUtilities.getWindowAncestor(this),
                selected,
                tableModel.getApplicantFor(selected),
                tableModel.getJobFor(selected)
        );
        dialog.setVisible(true);

        Application updated = dialog.getResultApplication();
        if (updated == null) {
            return;
        }

        setBusy(true, "Updating application status...");
        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() {
                return applicationDao.updateApplication(updated);
            }

            @Override
            protected void done() {
                try {
                    boolean success = get();
                    setBusy(false, success ? "Application status updated." : "Application was not found.");
                    loadApplications();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    setBusy(false, null);
                } catch (ExecutionException ex) {
                    setBusy(false, null);
                    showErrorDialog("Unable to Update Status", formatDatabaseError(ex.getCause()));
                }
            }
        }.execute();
    }

    private void onDeleteApplication() {
        Application selected = getSelectedApplication();
        if (selected == null) {
            return;
        }

        int choice = JOptionPane.showConfirmDialog(
                this,
                "Delete application #" + selected.getId() + "?",
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }

        setBusy(true, "Deleting application...");
        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() {
                return applicationDao.deleteApplication(selected.getId());
            }

            @Override
            protected void done() {
                try {
                    boolean deleted = get();
                    setBusy(false, deleted ? "Application deleted." : "Application was not found.");
                    loadApplications();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    setBusy(false, null);
                } catch (ExecutionException ex) {
                    setBusy(false, null);
                    showErrorDialog("Unable to Delete Application", formatDatabaseError(ex.getCause()));
                }
            }
        }.execute();
    }

    private void applyFilter() {
        String query = searchField.getText().trim();
        if (query.isEmpty()) {
            rowSorter.setRowFilter(null);
        } else {
            rowSorter.setRowFilter(RowFilter.regexFilter("(?i)" + Pattern.quote(query), 1, 2, 3, 4));
        }
        updateEmptyOrTableView(null);
    }

    private void updateEmptyOrTableView(String errorMessage) {
        if (errorMessage != null) {
            emptyStateLabel.setText(errorMessage);
            contentCards.show(contentContainer, CARD_EMPTY);
            statusLabel.setText("Database unavailable");
            return;
        }

        int total = tableModel.getRowCount();
        int visible = applicationsTable.getRowCount();
        if (total == 0) {
            emptyStateLabel.setText("No applications found. Click \"Add Application\" to submit a new application.");
            contentCards.show(contentContainer, CARD_EMPTY);
            statusLabel.setText("0 applications");
        } else if (visible == 0) {
            emptyStateLabel.setText("No applications match your search filter.");
            contentCards.show(contentContainer, CARD_EMPTY);
            statusLabel.setText("0 of " + total + " applications");
        } else {
            contentCards.show(contentContainer, CARD_TABLE);
            statusLabel.setText(visible == total ? total + " application(s)" : visible + " of " + total + " applications");
        }
    }

    private void showLoadError(String message) {
        tableModel.setData(List.of(), List.of(), List.of());
        updateEmptyOrTableView(message);
    }

    private Application getSelectedApplication() {
        int viewRow = applicationsTable.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        int modelRow = applicationsTable.convertRowIndexToModel(viewRow);
        return tableModel.getApplicationAt(modelRow);
    }

    private void setBusy(boolean busy, String message) {
        this.busy = busy;
        setCursor(Cursor.getPredefinedCursor(busy ? Cursor.WAIT_CURSOR : Cursor.DEFAULT_CURSOR));
        if (message != null) {
            statusLabel.setText(message);
        }
        updateActionStates();
    }

    private void updateActionStates() {
        boolean hasSelection = getSelectedApplication() != null;
        addButton.setEnabled(!busy);
        refreshButton.setEnabled(!busy);
        searchField.setEnabled(!busy);
        viewButton.setEnabled(!busy && hasSelection);
        updateStatusButton.setEnabled(!busy && hasSelection);
        deleteButton.setEnabled(!busy && hasSelection);
    }

    private void showErrorDialog(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.ERROR_MESSAGE);
    }

    private String formatDatabaseError(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            if (current instanceof DatabaseConfigException) {
                return "Database configuration is missing or invalid. Configure config/db.properties and click Refresh.";
            }
            if (current instanceof SQLIntegrityConstraintViolationException) {
                return "This applicant has already applied for the selected job.";
            }
            if (current instanceof SQLException sqlEx) {
                if ("23000".equals(sqlEx.getSQLState())) {
                    return "This applicant has already applied for the selected job.";
                }
                return "Database operation failed. Verify your MySQL connection and try again.";
            }
            if (current instanceof DaoException && current.getCause() == null) {
                return current.getMessage();
            }
            current = current.getCause();
        }
        return "An unexpected error occurred while communicating with the database.";
    }
}
