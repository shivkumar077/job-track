package com.jobtrack.ui;

import com.jobtrack.dao.DaoException;
import com.jobtrack.db.DatabaseConfigException;
import com.jobtrack.model.Applicant;
import com.jobtrack.service.ApplicantService;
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

public class ApplicantsPanel extends JPanel {

    private static final String CARD_TABLE = "TABLE";
    private static final String CARD_EMPTY = "EMPTY";

    private final ApplicantService applicantService = new ApplicantService();
    private final ApplicantTableModel tableModel = new ApplicantTableModel();
    private final TableRowSorter<ApplicantTableModel> rowSorter = new TableRowSorter<>(tableModel);
    private final JTable applicantsTable = new JTable(tableModel);

    private final JTextField searchField = new JTextField(24);
    private final JButton addButton = UiTheme.createPrimaryButton("Add Applicant");
    private final JButton editButton = UiTheme.createSecondaryButton("Edit Applicant");
    private final JButton deleteButton = UiTheme.createDangerButton("Delete Applicant");
    private final JButton refreshButton = UiTheme.createSecondaryButton("Refresh");

    private final JLabel statusLabel = new JLabel(" ");
    private final JLabel emptyStateLabel = new JLabel("No applicants found.", SwingConstants.CENTER);
    private final CardLayout contentCards = new CardLayout();
    private final JPanel contentContainer = new JPanel(contentCards);

    private boolean busy = false;

    public ApplicantsPanel() {
        setLayout(new BorderLayout(0, 14));
        setBackground(UiTheme.CONTENT_BG);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        add(buildHeaderPanel(), BorderLayout.NORTH);
        add(buildTableCard(), BorderLayout.CENTER);
        loadApplicants();
    }

    private JPanel buildHeaderPanel() {
        JPanel header = new JPanel(new BorderLayout(12, 12));
        header.setOpaque(false);

        JPanel titleGroup = new JPanel(new BorderLayout(0, 4));
        titleGroup.setOpaque(false);

        JLabel titleLabel = new JLabel("Applicants");
        titleLabel.setFont(UiTheme.FONT_TITLE);
        titleLabel.setForeground(UiTheme.TEXT_PRIMARY);
        titleGroup.add(titleLabel, BorderLayout.NORTH);

        JLabel subtitleLabel = new JLabel("Register, update, and manage candidate profiles.");
        subtitleLabel.setFont(UiTheme.FONT_SUBTITLE);
        subtitleLabel.setForeground(UiTheme.TEXT_SECONDARY);
        titleGroup.add(subtitleLabel, BorderLayout.SOUTH);

        JPanel actionsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actionsPanel.setOpaque(false);
        actionsPanel.add(addButton);
        actionsPanel.add(editButton);
        actionsPanel.add(deleteButton);
        actionsPanel.add(refreshButton);

        addButton.addActionListener(e -> onAddApplicant());
        editButton.addActionListener(e -> onEditApplicant());
        deleteButton.addActionListener(e -> onDeleteApplicant());
        refreshButton.addActionListener(e -> loadApplicants());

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
        searchField.setToolTipText("Filter by name, email, phone, or college");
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

        applicantsTable.setFont(UiTheme.FONT_BODY);
        applicantsTable.setRowHeight(30);
        applicantsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        applicantsTable.setSelectionBackground(UiTheme.TABLE_SELECTION_BG);
        applicantsTable.setSelectionForeground(UiTheme.TEXT_PRIMARY);
        applicantsTable.setGridColor(UiTheme.BORDER_COLOR);
        applicantsTable.setShowVerticalLines(false);
        applicantsTable.setFillsViewportHeight(true);
        applicantsTable.setRowSorter(rowSorter);

        applicantsTable.getTableHeader().setFont(UiTheme.FONT_BODY_BOLD);
        applicantsTable.getTableHeader().setBackground(UiTheme.TABLE_HEADER_BG);
        applicantsTable.getTableHeader().setForeground(UiTheme.TEXT_PRIMARY);
        applicantsTable.getTableHeader().setReorderingAllowed(false);

        applicantsTable.getColumnModel().getColumn(0).setPreferredWidth(60);
        applicantsTable.getColumnModel().getColumn(0).setMaxWidth(90);
        applicantsTable.getColumnModel().getColumn(1).setPreferredWidth(180);
        applicantsTable.getColumnModel().getColumn(2).setPreferredWidth(220);
        applicantsTable.getColumnModel().getColumn(3).setPreferredWidth(130);
        applicantsTable.getColumnModel().getColumn(4).setPreferredWidth(200);

        applicantsTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateActionStates();
            }
        });
        applicantsTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && !busy && getSelectedApplicant() != null) {
                    onEditApplicant();
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(applicantsTable);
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

    public void loadApplicants() {
        setBusy(true, "Loading applicants...");
        new SwingWorker<List<Applicant>, Void>() {
            @Override
            protected List<Applicant> doInBackground() {
                return applicantService.getAllApplicants();
            }

            @Override
            protected void done() {
                try {
                    List<Applicant> applicants = get();
                    tableModel.setApplicants(applicants);
                    updateEmptyOrTableView(null);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    showLoadError("Loading applicants was interrupted.");
                } catch (ExecutionException ex) {
                    showLoadError(formatDatabaseError(ex.getCause(), false));
                } finally {
                    setBusy(false, null);
                }
            }
        }.execute();
    }

    private void onAddApplicant() {
        ApplicantFormDialog dialog = new ApplicantFormDialog(SwingUtilities.getWindowAncestor(this), null);
        dialog.setVisible(true);

        Applicant newApplicant = dialog.getResultApplicant();
        if (newApplicant == null) {
            return;
        }

        setBusy(true, "Saving applicant...");
        new SwingWorker<Applicant, Void>() {
            @Override
            protected Applicant doInBackground() {
                return applicantService.createApplicant(newApplicant);
            }

            @Override
            protected void done() {
                try {
                    get();
                    setBusy(false, "Applicant created.");
                    loadApplicants();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    setBusy(false, null);
                } catch (ExecutionException ex) {
                    setBusy(false, null);
                    showErrorDialog("Unable to Create Applicant", formatDatabaseError(ex.getCause(), false));
                }
            }
        }.execute();
    }

    private void onEditApplicant() {
        Applicant selected = getSelectedApplicant();
        if (selected == null) {
            return;
        }

        ApplicantFormDialog dialog = new ApplicantFormDialog(SwingUtilities.getWindowAncestor(this), selected);
        dialog.setVisible(true);

        Applicant updatedApplicant = dialog.getResultApplicant();
        if (updatedApplicant == null) {
            return;
        }

        setBusy(true, "Updating applicant...");
        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() {
                return applicantService.updateApplicant(updatedApplicant);
            }

            @Override
            protected void done() {
                try {
                    boolean updated = get();
                    setBusy(false, updated ? "Applicant updated." : "Applicant was not found.");
                    loadApplicants();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    setBusy(false, null);
                } catch (ExecutionException ex) {
                    setBusy(false, null);
                    showErrorDialog("Unable to Update Applicant", formatDatabaseError(ex.getCause(), false));
                }
            }
        }.execute();
    }

    private void onDeleteApplicant() {
        Applicant selected = getSelectedApplicant();
        if (selected == null) {
            return;
        }

        int choice = JOptionPane.showConfirmDialog(
                this,
                "Delete applicant \"" + selected.getFullName() + "\" (" + selected.getEmail() + ")?",
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }

        setBusy(true, "Deleting applicant...");
        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() {
                return applicantService.deleteApplicant(selected.getId());
            }

            @Override
            protected void done() {
                try {
                    boolean deleted = get();
                    setBusy(false, deleted ? "Applicant deleted." : "Applicant was not found.");
                    loadApplicants();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    setBusy(false, null);
                } catch (ExecutionException ex) {
                    setBusy(false, null);
                    showErrorDialog("Unable to Delete Applicant", formatDatabaseError(ex.getCause(), true));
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
        int visible = applicantsTable.getRowCount();
        if (total == 0) {
            emptyStateLabel.setText("No applicants found. Click \"Add Applicant\" to register your first candidate.");
            contentCards.show(contentContainer, CARD_EMPTY);
            statusLabel.setText("0 applicants");
        } else if (visible == 0) {
            emptyStateLabel.setText("No applicants match your search filter.");
            contentCards.show(contentContainer, CARD_EMPTY);
            statusLabel.setText("0 of " + total + " applicants");
        } else {
            contentCards.show(contentContainer, CARD_TABLE);
            statusLabel.setText(visible == total ? total + " applicant(s)" : visible + " of " + total + " applicants");
        }
    }

    private void showLoadError(String message) {
        tableModel.setApplicants(List.of());
        updateEmptyOrTableView(message);
    }

    private Applicant getSelectedApplicant() {
        int viewRow = applicantsTable.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        int modelRow = applicantsTable.convertRowIndexToModel(viewRow);
        return tableModel.getApplicantAt(modelRow);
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
        boolean hasSelection = getSelectedApplicant() != null;
        addButton.setEnabled(!busy);
        refreshButton.setEnabled(!busy);
        searchField.setEnabled(!busy);
        editButton.setEnabled(!busy && hasSelection);
        deleteButton.setEnabled(!busy && hasSelection);
    }

    private void showErrorDialog(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.ERROR_MESSAGE);
    }

    private String formatDatabaseError(Throwable throwable, boolean isDelete) {
        Throwable current = throwable;
        while (current != null) {
            if (current instanceof ServiceException) {
                return current.getMessage();
            }
            if (current instanceof DatabaseConfigException) {
                return "Database configuration is missing or invalid. Configure config/db.properties and click Refresh.";
            }
            if (current instanceof SQLIntegrityConstraintViolationException) {
                if (isDelete) {
                    return "This applicant cannot be deleted because they have existing applications.";
                }
                return "An applicant with this email address is already registered.";
            }
            if (current instanceof SQLException sqlEx) {
                if ("23000".equals(sqlEx.getSQLState())) {
                    if (isDelete) {
                        return "This applicant cannot be deleted because they are referenced by existing applications.";
                    }
                    return "An applicant with this email address is already registered.";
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
