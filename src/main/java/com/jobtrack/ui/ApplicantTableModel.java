package com.jobtrack.ui;

import com.jobtrack.model.Applicant;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

public class ApplicantTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {
            "ID", "Full Name", "Email", "Phone", "College"
    };

    private final List<Applicant> applicants = new ArrayList<>();

    public void setApplicants(List<Applicant> updatedApplicants) {
        applicants.clear();
        if (updatedApplicants != null) {
            applicants.addAll(updatedApplicants);
        }
        fireTableDataChanged();
    }

    public Applicant getApplicantAt(int rowIndex) {
        if (rowIndex < 0 || rowIndex >= applicants.size()) {
            return null;
        }
        return applicants.get(rowIndex);
    }

    @Override
    public int getRowCount() {
        return applicants.size();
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
        Applicant applicant = applicants.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> applicant.getId();
            case 1 -> applicant.getFullName();
            case 2 -> applicant.getEmail();
            case 3 -> applicant.getPhone();
            case 4 -> applicant.getCollegeName();
            default -> "";
        };
    }
}
