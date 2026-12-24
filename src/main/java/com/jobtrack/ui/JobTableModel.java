package com.jobtrack.ui;

import com.jobtrack.model.Job;

import javax.swing.table.AbstractTableModel;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;

public class JobTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {
            "ID", "Company", "Job Title", "Location", "Salary", "Status"
    };

    private final List<Job> jobs = new ArrayList<>();
    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance();

    public JobTableModel() {
        currencyFormat.setMinimumFractionDigits(2);
        currencyFormat.setMaximumFractionDigits(2);
    }

    public void setJobs(List<Job> updatedJobs) {
        jobs.clear();
        if (updatedJobs != null) {
            jobs.addAll(updatedJobs);
        }
        fireTableDataChanged();
    }

    public Job getJobAt(int rowIndex) {
        if (rowIndex < 0 || rowIndex >= jobs.size()) {
            return null;
        }
        return jobs.get(rowIndex);
    }

    @Override
    public int getRowCount() {
        return jobs.size();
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
        Job job = jobs.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> job.getId();
            case 1 -> job.getCompanyName();
            case 2 -> job.getJobTitle();
            case 3 -> job.getLocation();
            case 4 -> formatSalary(job.getSalary());
            case 5 -> job.getJobStatus() != null ? job.getJobStatus().name() : "";
            default -> "";
        };
    }

    private String formatSalary(BigDecimal salary) {
        return salary != null ? currencyFormat.format(salary) : "—";
    }
}
