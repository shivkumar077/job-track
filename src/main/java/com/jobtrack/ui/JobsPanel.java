package com.jobtrack.ui;

import com.jobtrack.dao.DaoException;
import com.jobtrack.db.DatabaseConfigException;
import com.jobtrack.model.Job;
import com.jobtrack.service.JobService;
import com.jobtrack.service.ServiceException;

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
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.regex.Pattern;

public class JobsPanel extends JPanel {

    private static final String CARD_TABLE = "TABLE";
    private static final String CARD_EMPTY = "EMPTY";

    private final JobService jobService = new JobService();
    private final JobTableModel tableModel = new JobTableModel();
    private final TableRowSorter<JobTableModel> rowSorter = new TableRowSorter<>(tableModel);
    private final JTable jobsTable = new JTable(tableModel);

    private final JTextField searchField = new JTextField(24);
    private final JButton addButton = UiTheme.createPrimaryButton("Add Job");
    private final JButton editButton = UiTheme.createSecondaryButton("Edit Job");
    private final JButton deleteButton = UiTheme.createDangerButton("Delete Job");
    private final JButton refreshButton = UiTheme.createSecondaryButton("Refresh");

    private final JLabel statusLabel = new JLabel(" ");
    private final JLabel emptyStateLabel = new JLabel("No jobs found.", SwingConstants.CENTER);
    private final CardLayout contentCards = new CardLayout();
    private final JPanel contentContainer = new JPanel(contentCards);

    private boolean busy = false;

    public JobsPanel() {
        setLayout(new BorderLayout(0, 14));
        setBackground(UiTheme.CONTENT_BG);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        add(buildHeaderPanel(), BorderLayout.NORTH);
        add(buildTableCard(), BorderLayout.CENTER);
        loadJobs();
    }

    private JPanel buildHeaderPanel() {
        JPanel header = new JPanel(new BorderLayout(12, 12));
        header.setOpaque(false);

        JPanel titleGroup = new JPanel(new BorderLayout(0, 4));
        titleGroup.setOpaque(false);

        JLabel titleLabel = new JLabel("Jobs");
        titleLabel.setFont(UiTheme.FONT_TITLE);
        titleLabel.setForeground(UiTheme.TEXT_PRIMARY);
        titleGroup.add(titleLabel, BorderLayout.NORTH);

        JLabel subtitleLabel = new JLabel("Create, update, and manage open or closed job postings.");
        subtitleLabel.setFont(UiTheme.FONT_SUBTITLE);
        subtitleLabel.setForeground(UiTheme.TEXT_SECONDARY);
        titleGroup.add(subtitleLabel, BorderLayout.SOUTH);

        JPanel actionsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actionsPanel.setOpaque(false);
        actionsPanel.add(addButton);
        actionsPanel.add(editButton);
        actionsPanel.add(deleteButton);
        actionsPanel.add(refreshButton);

        addButton.addActionListener(e -> onAddJob());
        editButton.addActionListener(e -> onEditJob());
        deleteButton.addActionListener(e -> onDeleteJob());
        refreshButton.addActionListener(e -> loadJobs());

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
        searchField.setToolTipText("Filter by company, job title, location, or status");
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

        jobsTable.setFont(UiTheme.FONT_BODY);
        jobsTable.setRowHeight(30);
        jobsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        jobsTable.setSelectionBackground(UiTheme.TABLE_SELECTION_BG);
        jobsTable.setSelectionForeground(UiTheme.TEXT_PRIMARY);
        jobsTable.setGridColor(UiTheme.BORDER_COLOR);
        jobsTable.setShowVerticalLines(false);
        jobsTable.setFillsViewportHeight(true);
        jobsTable.setRowSorter(rowSorter);

        jobsTable.getTableHeader().setFont(UiTheme.FONT_BODY_BOLD);
        jobsTable.getTableHeader().setBackground(UiTheme.TABLE_HEADER_BG);
        jobsTable.getTableHeader().setForeground(UiTheme.TEXT_PRIMARY);
        jobsTable.getTableHeader().setReorderingAllowed(false);

        jobsTable.getColumnModel().getColumn(0).setPreferredWidth(60);
        jobsTable.getColumnModel().getColumn(0).setMaxWidth(90);
        jobsTable.getColumnModel().getColumn(1).setPreferredWidth(180);
        jobsTable.getColumnModel().getColumn(2).setPreferredWidth(220);
        jobsTable.getColumnModel().getColumn(3).setPreferredWidth(150);
        jobsTable.getColumnModel().getColumn(4).setPreferredWidth(120);
        jobsTable.getColumnModel().getColumn(5).setPreferredWidth(90);

        jobsTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateActionStates();
            }
        });
        jobsTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && !busy && getSelectedJob() != null) {
                    onEditJob();
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(jobsTable);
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

    public void loadJobs() {
        setBusy(true, "Loading jobs...");
        new SwingWorker<List<Job>, Void>() {
            @Override
            protected List<Job> doInBackground() {
                return jobService.getAllJobs();
            }

            @Override
            protected void done() {
                try {
                    List<Job> jobs = get();
                    tableModel.setJobs(jobs);
                    updateEmptyOrTableView(null);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    showLoadError("Loading jobs was interrupted.");
                } catch (ExecutionException ex) {
                    showLoadError(formatDatabaseError(ex.getCause()));
                } finally {
                    setBusy(false, null);
                }
            }
        }.execute();
    }

    private void onAddJob() {
        JobFormDialog dialog = new JobFormDialog(SwingUtilities.getWindowAncestor(this), null);
        dialog.setVisible(true);

        Job newJob = dialog.getResultJob();
        if (newJob == null) {
            return;
        }

        setBusy(true, "Saving job...");
        new SwingWorker<Job, Void>() {
            @Override
            protected Job doInBackground() {
                return jobService.createJob(newJob);
            }

            @Override
            protected void done() {
                try {
                    get();
                    setBusy(false, "Job created.");
                    loadJobs();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    setBusy(false, null);
                } catch (ExecutionException ex) {
                    setBusy(false, null);
                    showErrorDialog("Unable to Create Job", formatDatabaseError(ex.getCause()));
                }
            }
        }.execute();
    }

    private void onEditJob() {
        Job selected = getSelectedJob();
        if (selected == null) {
            return;
        }

        JobFormDialog dialog = new JobFormDialog(SwingUtilities.getWindowAncestor(this), selected);
        dialog.setVisible(true);

        Job updatedJob = dialog.getResultJob();
        if (updatedJob == null) {
            return;
        }

        setBusy(true, "Updating job...");
        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() {
                return jobService.updateJob(updatedJob);
            }

            @Override
            protected void done() {
                try {
                    boolean updated = get();
                    setBusy(false, updated ? "Job updated." : "Job was not found.");
                    loadJobs();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    setBusy(false, null);
                } catch (ExecutionException ex) {
                    setBusy(false, null);
                    showErrorDialog("Unable to Update Job", formatDatabaseError(ex.getCause()));
                }
            }
        }.execute();
    }

    private void onDeleteJob() {
        Job selected = getSelectedJob();
        if (selected == null) {
            return;
        }

        int choice = JOptionPane.showConfirmDialog(
                this,
                "Delete job \"" + selected.getJobTitle() + "\" at " + selected.getCompanyName() + "?",
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }

        setBusy(true, "Deleting job...");
        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() {
                return jobService.deleteJob(selected.getId());
            }

            @Override
            protected void done() {
                try {
                    boolean deleted = get();
                    setBusy(false, deleted ? "Job deleted." : "Job was not found.");
                    loadJobs();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    setBusy(false, null);
                } catch (ExecutionException ex) {
                    setBusy(false, null);
                    showErrorDialog("Unable to Delete Job", formatDatabaseError(ex.getCause()));
                }
            }
        }.execute();
    }

    private void applyFilter() {
        String query = searchField.getText().trim();
        if (query.isEmpty()) {
            rowSorter.setRowFilter(null);
        } else {
            rowSorter.setRowFilter(RowFilter.regexFilter("(?i)" + Pattern.quote(query), 1, 2, 3, 5));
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
        int visible = jobsTable.getRowCount();
        if (total == 0) {
            emptyStateLabel.setText("No jobs found. Click \"Add Job\" to create your first job posting.");
            contentCards.show(contentContainer, CARD_EMPTY);
            statusLabel.setText("0 jobs");
        } else if (visible == 0) {
            emptyStateLabel.setText("No jobs match your search filter.");
            contentCards.show(contentContainer, CARD_EMPTY);
            statusLabel.setText("0 of " + total + " jobs");
        } else {
            contentCards.show(contentContainer, CARD_TABLE);
            statusLabel.setText(visible == total ? total + " job(s)" : visible + " of " + total + " jobs");
        }
    }

    private void showLoadError(String message) {
        tableModel.setJobs(List.of());
        updateEmptyOrTableView(message);
    }

    private Job getSelectedJob() {
        int viewRow = jobsTable.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        int modelRow = jobsTable.convertRowIndexToModel(viewRow);
        return tableModel.getJobAt(modelRow);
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
        boolean hasSelection = getSelectedJob() != null;
        addButton.setEnabled(!busy);
        refreshButton.setEnabled(!busy);
        searchField.setEnabled(!busy);
        editButton.setEnabled(!busy && hasSelection);
        deleteButton.setEnabled(!busy && hasSelection);
    }

    private void showErrorDialog(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.ERROR_MESSAGE);
    }

    private String formatDatabaseError(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            if (current instanceof ServiceException) {
                return current.getMessage();
            }
            if (current instanceof DatabaseConfigException) {
                return "Database configuration is missing or invalid. Configure config/db.properties and click Refresh.";
            }
            if (current instanceof SQLIntegrityConstraintViolationException) {
                return "This job cannot be deleted because it has existing applications.";
            }
            if (current instanceof SQLException sqlEx) {
                if ("23000".equals(sqlEx.getSQLState())) {
                    return "This job cannot be deleted because it is referenced by existing applications.";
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
