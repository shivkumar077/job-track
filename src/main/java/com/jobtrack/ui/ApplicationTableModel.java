package com.jobtrack.ui;

import com.jobtrack.model.Applicant;
import com.jobtrack.model.Application;
import com.jobtrack.model.Job;

import javax.swing.table.AbstractTableModel;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ApplicationTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {
            "ID", "Applicant", "Company", "Job Title", "Status", "Applied Date"
    };

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final List<Application> applications = new ArrayList<>();
    private final Map<Long, Applicant> applicantsById = new HashMap<>();
    private final Map<Long, Job> jobsById = new HashMap<>();

    public void setData(List<Application> updatedApplications, List<Applicant> applicants, List<Job> jobs) {
        applications.clear();
        if (updatedApplications != null) {
            applications.addAll(updatedApplications);
        }

        applicantsById.clear();
        if (applicants != null) {
            for (Applicant applicant : applicants) {
                if (applicant.getId() != null) {
                    applicantsById.put(applicant.getId(), applicant);
                }
            }
        }

        jobsById.clear();
        if (jobs != null) {
            for (Job job : jobs) {
                if (job.getId() != null) {
                    jobsById.put(job.getId(), job);
                }
            }
        }

        fireTableDataChanged();
    }

    public Application getApplicationAt(int rowIndex) {
        if (rowIndex < 0 || rowIndex >= applications.size()) {
            return null;
        }
        return applications.get(rowIndex);
    }

    public Applicant getApplicantFor(Application application) {
        return application != null ? applicantsById.get(application.getApplicantId()) : null;
    }

    public Job getJobFor(Application application) {
        return application != null ? jobsById.get(application.getJobId()) : null;
    }

    @Override
    public int getRowCount() {
        return applications.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    @Override
    public Class<?> getColumnClass(int columnIndex) {
        if (columnIndex == 0) {
            return Long.class;
        }
        return String.class;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Application application = applications.get(rowIndex);
        Applicant applicant = applicantsById.get(application.getApplicantId());
        Job job = jobsById.get(application.getJobId());

        return switch (columnIndex) {
            case 0 -> application.getId();
            case 1 -> applicant != null ? applicant.getFullName() : "Applicant #" + application.getApplicantId();
            case 2 -> job != null ? job.getCompanyName() : "—";
            case 3 -> job != null ? job.getJobTitle() : "Job #" + application.getJobId();
            case 4 -> application.getApplicationStatus() != null ? application.getApplicationStatus().name() : "";
            case 5 -> formatDate(application.getAppliedAt());
            default -> "";
        };
    }

    private String formatDate(LocalDateTime dateTime) {
        return dateTime != null ? DATE_FORMATTER.format(dateTime) : "—";
    }
}
