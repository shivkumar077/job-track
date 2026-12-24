package com.jobtrack.ui;

import com.jobtrack.model.Job;
import com.jobtrack.model.JobStatus;
import org.junit.jupiter.api.Test;

import javax.swing.JTable;
import javax.swing.table.TableRowSorter;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TableSearchPerformanceTest {

    @Test
    void filtersSixThousandRowsCaseInsensitivelyAndRestoresAllOnClear() {
        int totalRows = 6000;
        List<Job> jobs = new ArrayList<>(totalRows);
        for (int i = 0; i < totalRows; i++) {
            String company = (i % 100 == 0) ? "TargetCorp" : "Company" + i;
            jobs.add(new Job(
                    (long) (i + 1),
                    company,
                    "Software Engineer " + i,
                    "Description",
                    i % 2 == 0 ? "Bengaluru" : "Remote",
                    new BigDecimal("80000.00"),
                    i % 3 == 0 ? JobStatus.CLOSED : JobStatus.OPEN,
                    null,
                    null
            ));
        }

        JobTableModel model = new JobTableModel();
        model.setJobs(jobs);
        TableRowSorter<JobTableModel> sorter = new TableRowSorter<>(model);
        JTable table = new JTable(model);
        table.setRowSorter(sorter);

        long startNanos = System.nanoTime();
        sorter.setRowFilter(UiTheme.createCaseInsensitiveFilter("targetcorp", 1, 2, 3, 5));
        int filteredCount = table.getRowCount();
        long filterElapsedMs = (System.nanoTime() - startNanos) / 1_000_000L;

        assertEquals(60, filteredCount);

        long clearStartNanos = System.nanoTime();
        sorter.setRowFilter(null);
        int restoredCount = table.getRowCount();
        long clearElapsedMs = (System.nanoTime() - clearStartNanos) / 1_000_000L;

        assertEquals(totalRows, restoredCount);
        assertTrue(filterElapsedMs < 1000, "Filtering 6,000 rows took too long: " + filterElapsedMs + " ms");

        System.out.println("Search benchmark (6,000 rows): filter=" + filterElapsedMs + " ms, clear=" + clearElapsedMs + " ms");
    }
}
