package com.jobtrack.ui;

import com.jobtrack.dao.DaoException;
import com.jobtrack.db.DatabaseConfigException;
import com.jobtrack.service.DashboardService;
import com.jobtrack.service.DashboardService.DashboardSummary;
import com.jobtrack.service.DashboardService.RecentApplication;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;

public class DashboardPanel extends JPanel {

    private static final Font FONT_METRIC = new Font("SansSerif", Font.BOLD, 24);
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final DashboardService dashboardService = new DashboardService();

    private final JButton refreshButton = UiTheme.createPrimaryButton("Refresh Dashboard");
    private final JLabel statusLabel = new JLabel(" ");

    private final JLabel totalJobsValue = createMetricValueLabel();
    private final JLabel openJobsValue = createMetricValueLabel();
    private final JLabel closedJobsValue = createMetricValueLabel();
    private final JLabel totalApplicantsValue = createMetricValueLabel();
    private final JLabel totalApplicationsValue = createMetricValueLabel();
    private final JLabel shortlistedValue = createMetricValueLabel();
    private final JLabel interviewsValue = createMetricValueLabel();
    private final JLabel offersValue = createMetricValueLabel();
    private final JLabel rejectedValue = createMetricValueLabel();

    private final StatusBreakdownChart statusChart = new StatusBreakdownChart();
    private final JobsStatusChart jobsChart = new JobsStatusChart();
    private final RecentApplicationsTableModel recentTableModel = new RecentApplicationsTableModel();
    private final JTable recentTable = new JTable(recentTableModel);
    private final JLabel recentEmptyLabel = new JLabel("No recent applications.", SwingConstants.CENTER);

    public DashboardPanel() {
        setLayout(new BorderLayout(0, 16));
        setBackground(UiTheme.CONTENT_BG);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        add(buildHeaderPanel(), BorderLayout.NORTH);
        add(buildBodyScrollPane(), BorderLayout.CENTER);
        loadDashboard();
    }

    private JPanel buildHeaderPanel() {
        JPanel header = new JPanel(new BorderLayout(12, 8));
        header.setOpaque(false);

        JPanel titleGroup = new JPanel(new BorderLayout(0, 4));
        titleGroup.setOpaque(false);

        JLabel titleLabel = new JLabel("Dashboard");
        titleLabel.setFont(UiTheme.FONT_TITLE);
        titleLabel.setForeground(UiTheme.TEXT_PRIMARY);
        titleGroup.add(titleLabel, BorderLayout.NORTH);

        JLabel subtitleLabel = new JLabel("Overview of job postings, applicants, and recruitment progress.");
        subtitleLabel.setFont(UiTheme.FONT_SUBTITLE);
        subtitleLabel.setForeground(UiTheme.TEXT_SECONDARY);
        titleGroup.add(subtitleLabel, BorderLayout.SOUTH);

        JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        rightPanel.setOpaque(false);

        statusLabel.setFont(UiTheme.FONT_SMALL);
        statusLabel.setForeground(UiTheme.TEXT_SECONDARY);

        refreshButton.addActionListener(e -> loadDashboard());
        rightPanel.add(statusLabel);
        rightPanel.add(refreshButton);

        header.add(titleGroup, BorderLayout.WEST);
        header.add(rightPanel, BorderLayout.EAST);
        return header;
    }

    private JScrollPane buildBodyScrollPane() {
        JPanel body = new JPanel(new BorderLayout(0, 16));
        body.setBackground(UiTheme.CONTENT_BG);

        JPanel topSection = new JPanel(new BorderLayout(0, 16));
        topSection.setOpaque(false);
        topSection.add(buildStatsGrid(), BorderLayout.NORTH);
        topSection.add(buildChartsRow(), BorderLayout.CENTER);

        body.add(topSection, BorderLayout.NORTH);
        body.add(buildRecentApplicationsCard(), BorderLayout.CENTER);

        JScrollPane scrollPane = new JScrollPane(body);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getViewport().setBackground(UiTheme.CONTENT_BG);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        return scrollPane;
    }

    private JPanel buildStatsGrid() {
        JPanel grid = new JPanel(new GridLayout(3, 3, 12, 12));
        grid.setOpaque(false);

        grid.add(createStatCard("Total Jobs", totalJobsValue, UiTheme.TEXT_PRIMARY));
        grid.add(createStatCard("Open Jobs", openJobsValue, new Color(22, 163, 74)));
        grid.add(createStatCard("Closed Jobs", closedJobsValue, UiTheme.TEXT_SECONDARY));
        grid.add(createStatCard("Total Applicants", totalApplicantsValue, UiTheme.PRIMARY));
        grid.add(createStatCard("Total Applications", totalApplicationsValue, UiTheme.TEXT_PRIMARY));
        grid.add(createStatCard("Shortlisted Applications", shortlistedValue, new Color(14, 116, 144)));
        grid.add(createStatCard("Interviews", interviewsValue, new Color(217, 119, 6)));
        grid.add(createStatCard("Offers", offersValue, new Color(22, 163, 74)));
        grid.add(createStatCard("Rejected Applications", rejectedValue, UiTheme.DANGER));

        return grid;
    }

    private JPanel createStatCard(String title, JLabel valueLabel, Color accentColor) {
        JPanel card = new JPanel(new BorderLayout(0, 6));
        card.setBackground(UiTheme.CARD_BG);
        card.setBorder(UiTheme.createCardBorder());

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(UiTheme.FONT_SMALL);
        titleLabel.setForeground(UiTheme.TEXT_SECONDARY);

        valueLabel.setForeground(accentColor);

        card.add(titleLabel, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildChartsRow() {
        JPanel row = new JPanel(new GridLayout(1, 2, 14, 0));
        row.setOpaque(false);

        JPanel statusCard = new JPanel(new BorderLayout(0, 10));
        statusCard.setBackground(UiTheme.CARD_BG);
        statusCard.setBorder(UiTheme.createCardBorder());
        JLabel statusTitle = new JLabel("Application Status Breakdown");
        statusTitle.setFont(UiTheme.FONT_SECTION);
        statusTitle.setForeground(UiTheme.TEXT_PRIMARY);
        statusCard.add(statusTitle, BorderLayout.NORTH);
        statusChart.setPreferredSize(new Dimension(320, 190));
        statusCard.add(statusChart, BorderLayout.CENTER);

        JPanel jobsCard = new JPanel(new BorderLayout(0, 10));
        jobsCard.setBackground(UiTheme.CARD_BG);
        jobsCard.setBorder(UiTheme.createCardBorder());
        JLabel jobsTitle = new JLabel("Jobs: OPEN vs CLOSED");
        jobsTitle.setFont(UiTheme.FONT_SECTION);
        jobsTitle.setForeground(UiTheme.TEXT_PRIMARY);
        jobsCard.add(jobsTitle, BorderLayout.NORTH);
        jobsChart.setPreferredSize(new Dimension(320, 190));
        jobsCard.add(jobsChart, BorderLayout.CENTER);

        row.add(statusCard);
        row.add(jobsCard);
        return row;
    }

    private JPanel buildRecentApplicationsCard() {
        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setBackground(UiTheme.CARD_BG);
        card.setBorder(UiTheme.createCardBorder());

        JLabel title = new JLabel("Recent Applications (Latest 5)");
        title.setFont(UiTheme.FONT_SECTION);
        title.setForeground(UiTheme.TEXT_PRIMARY);
        card.add(title, BorderLayout.NORTH);

        recentTable.setFont(UiTheme.FONT_BODY);
        recentTable.setRowHeight(28);
        recentTable.setGridColor(UiTheme.BORDER_COLOR);
        recentTable.setShowVerticalLines(false);
        recentTable.setFillsViewportHeight(true);
        recentTable.setRowSelectionAllowed(false);

        recentTable.getTableHeader().setFont(UiTheme.FONT_BODY_BOLD);
        recentTable.getTableHeader().setBackground(UiTheme.TABLE_HEADER_BG);
        recentTable.getTableHeader().setForeground(UiTheme.TEXT_PRIMARY);
        recentTable.getTableHeader().setReorderingAllowed(false);

        recentTable.getColumnModel().getColumn(0).setPreferredWidth(55);
        recentTable.getColumnModel().getColumn(0).setMaxWidth(80);
        recentTable.getColumnModel().getColumn(1).setPreferredWidth(160);
        recentTable.getColumnModel().getColumn(2).setPreferredWidth(150);
        recentTable.getColumnModel().getColumn(3).setPreferredWidth(180);
        recentTable.getColumnModel().getColumn(4).setPreferredWidth(110);
        recentTable.getColumnModel().getColumn(5).setPreferredWidth(135);

        JScrollPane tableScroll = new JScrollPane(recentTable);
        tableScroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER_COLOR, 1));
        tableScroll.setPreferredSize(new Dimension(600, 180));
        tableScroll.getViewport().setBackground(UiTheme.CARD_BG);

        recentEmptyLabel.setFont(UiTheme.FONT_SUBTITLE);
        recentEmptyLabel.setForeground(UiTheme.TEXT_SECONDARY);
        recentEmptyLabel.setBorder(BorderFactory.createEmptyBorder(16, 8, 16, 8));

        JPanel centerHolder = new JPanel(new BorderLayout());
        centerHolder.setOpaque(false);
        centerHolder.add(tableScroll, BorderLayout.CENTER);
        centerHolder.add(recentEmptyLabel, BorderLayout.SOUTH);

        card.add(centerHolder, BorderLayout.CENTER);
        return card;
    }

    public void loadDashboard() {
        setBusy(true, "Loading dashboard...");
        new SwingWorker<DashboardSummary, Void>() {
            @Override
            protected DashboardSummary doInBackground() {
                return dashboardService.getDashboardSummary();
            }

            @Override
            protected void done() {
                try {
                    DashboardSummary summary = get();
                    applySummary(summary);
                    setBusy(false, "Dashboard updated");
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    setBusy(false, "Dashboard refresh interrupted");
                } catch (ExecutionException ex) {
                    applyUnavailableState(formatDatabaseError(ex.getCause()));
                    setBusy(false, "Database unavailable");
                }
            }
        }.execute();
    }

    private void applySummary(DashboardSummary summary) {
        totalJobsValue.setText(String.valueOf(summary.totalJobs()));
        openJobsValue.setText(String.valueOf(summary.openJobs()));
        closedJobsValue.setText(String.valueOf(summary.closedJobs()));
        totalApplicantsValue.setText(String.valueOf(summary.totalApplicants()));
        totalApplicationsValue.setText(String.valueOf(summary.totalApplications()));
        shortlistedValue.setText(String.valueOf(summary.shortlistedApplications()));
        interviewsValue.setText(String.valueOf(summary.interviewApplications()));
        offersValue.setText(String.valueOf(summary.offeredApplications()));
        rejectedValue.setText(String.valueOf(summary.rejectedApplications()));

        statusChart.setCounts(
                summary.appliedApplications(),
                summary.shortlistedApplications(),
                summary.interviewApplications(),
                summary.offeredApplications(),
                summary.rejectedApplications()
        );
        jobsChart.setCounts(summary.openJobs(), summary.closedJobs());

        recentTableModel.setRows(summary.recentApplications());
        if (summary.recentApplications().isEmpty()) {
            recentEmptyLabel.setText("No applications recorded yet.");
            recentEmptyLabel.setVisible(true);
        } else {
            recentEmptyLabel.setVisible(false);
        }
    }

    private void applyUnavailableState(String message) {
        for (JLabel label : new JLabel[]{
                totalJobsValue, openJobsValue, closedJobsValue,
                totalApplicantsValue, totalApplicationsValue, shortlistedValue,
                interviewsValue, offersValue, rejectedValue
        }) {
            label.setText("—");
        }
        statusChart.setCounts(0, 0, 0, 0, 0);
        jobsChart.setCounts(0, 0);
        recentTableModel.setRows(List.of());
        recentEmptyLabel.setText(message);
        recentEmptyLabel.setVisible(true);
    }

    private void setBusy(boolean busy, String message) {
        refreshButton.setEnabled(!busy);
        setCursor(Cursor.getPredefinedCursor(busy ? Cursor.WAIT_CURSOR : Cursor.DEFAULT_CURSOR));
        if (message != null) {
            statusLabel.setText(message);
        }
    }

    private static JLabel createMetricValueLabel() {
        JLabel label = new JLabel("0");
        label.setFont(FONT_METRIC);
        label.setForeground(UiTheme.TEXT_PRIMARY);
        return label;
    }

    private String formatDatabaseError(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            if (current instanceof DatabaseConfigException) {
                return "Database configuration is missing or invalid. Configure config/db.properties and click Refresh Dashboard.";
            }
            if (current instanceof DaoException) {
                return "Unable to load dashboard statistics. Verify your MySQL connection and try again.";
            }
            current = current.getCause();
        }
        return "Unable to load dashboard statistics.";
    }

    private static class RecentApplicationsTableModel extends AbstractTableModel {

        private static final String[] COLUMNS = {"ID", "Applicant", "Company", "Job Title", "Status", "Applied Date"};
        private final List<RecentApplication> rows = new ArrayList<>();

        void setRows(List<RecentApplication> updatedRows) {
            rows.clear();
            if (updatedRows != null) {
                rows.addAll(updatedRows);
            }
            fireTableDataChanged();
        }

        @Override
        public int getRowCount() {
            return rows.size();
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
        public Object getValueAt(int rowIndex, int columnIndex) {
            RecentApplication row = rows.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> row.id();
                case 1 -> row.applicantName();
                case 2 -> row.companyName();
                case 3 -> row.jobTitle();
                case 4 -> row.status() != null ? row.status().name() : "";
                case 5 -> row.appliedAt() != null ? DATE_FORMATTER.format(row.appliedAt()) : "—";
                default -> "";
            };
        }
    }

    private static class StatusBreakdownChart extends JPanel {

        private final int[] counts = new int[5];
        private final String[] labels = {"APPLIED", "SHORTLISTED", "INTERVIEW", "OFFERED", "REJECTED"};
        private final Color[] colors = {
                new Color(59, 130, 246),
                new Color(14, 116, 144),
                new Color(217, 119, 6),
                new Color(22, 163, 74),
                new Color(220, 38, 38)
        };

        StatusBreakdownChart() {
            setBackground(UiTheme.CARD_BG);
        }

        void setCounts(int applied, int shortlisted, int interview, int offered, int rejected) {
            counts[0] = applied;
            counts[1] = shortlisted;
            counts[2] = interview;
            counts[3] = offered;
            counts[4] = rejected;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int total = 0;
            int max = 0;
            for (int c : counts) {
                total += c;
                if (c > max) {
                    max = c;
                }
            }

            if (total == 0) {
                drawEmptyMessage(g2, "No application data available.");
                g2.dispose();
                return;
            }

            int labelWidth = 100;
            int valueWidth = 68;
            int barAreaWidth = Math.max(40, getWidth() - labelWidth - valueWidth - 16);
            int rowHeight = Math.max(24, (getHeight() - 16) / counts.length);

            g2.setFont(UiTheme.FONT_SMALL);
            for (int i = 0; i < counts.length; i++) {
                int y = 8 + i * rowHeight;
                g2.setColor(UiTheme.TEXT_PRIMARY);
                g2.drawString(labels[i], 4, y + 15);

                int barX = labelWidth;
                int barY = y + 4;
                int barHeight = 14;
                g2.setColor(UiTheme.TABLE_HEADER_BG);
                g2.fillRoundRect(barX, barY, barAreaWidth, barHeight, 6, 6);

                int filledWidth = max > 0 ? (int) Math.round((counts[i] * 1.0 / max) * barAreaWidth) : 0;
                if (counts[i] > 0 && filledWidth < 6) {
                    filledWidth = 6;
                }
                g2.setColor(colors[i]);
                g2.fillRoundRect(barX, barY, filledWidth, barHeight, 6, 6);

                int pct = (int) Math.round((counts[i] * 100.0) / total);
                g2.setColor(UiTheme.TEXT_SECONDARY);
                g2.drawString(counts[i] + " (" + pct + "%)", barX + barAreaWidth + 8, y + 15);
            }
            g2.dispose();
        }
    }

    private static class JobsStatusChart extends JPanel {

        private int openCount;
        private int closedCount;

        JobsStatusChart() {
            setBackground(UiTheme.CARD_BG);
        }

        void setCounts(int openCount, int closedCount) {
            this.openCount = openCount;
            this.closedCount = closedCount;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int total = openCount + closedCount;
            if (total == 0) {
                drawEmptyMessage(g2, "No job posting data available.");
                g2.dispose();
                return;
            }

            int diameter = Math.min(130, Math.min(getWidth() / 2 - 20, getHeight() - 24));
            diameter = Math.max(70, diameter);
            int pieX = 16;
            int pieY = (getHeight() - diameter) / 2;

            int openAngle = (int) Math.round((openCount * 360.0) / total);
            int closedAngle = 360 - openAngle;

            Color openColor = new Color(22, 163, 74);
            Color closedColor = new Color(148, 163, 184);

            g2.setColor(openColor);
            g2.fillArc(pieX, pieY, diameter, diameter, 90, -openAngle);

            g2.setColor(closedColor);
            g2.fillArc(pieX, pieY, diameter, diameter, 90 - openAngle, -closedAngle);

            int innerDiameter = diameter / 2;
            int innerOffset = (diameter - innerDiameter) / 2;
            g2.setColor(UiTheme.CARD_BG);
            g2.fillOval(pieX + innerOffset, pieY + innerOffset, innerDiameter, innerDiameter);

            int legendX = pieX + diameter + 28;
            int legendY = getHeight() / 2 - 18;
            int openPct = (int) Math.round((openCount * 100.0) / total);
            int closedPct = 100 - openPct;

            g2.setFont(UiTheme.FONT_BODY);
            drawLegendItem(g2, legendX, legendY, openColor, "OPEN: " + openCount + " (" + openPct + "%)");
            drawLegendItem(g2, legendX, legendY + 28, closedColor, "CLOSED: " + closedCount + " (" + closedPct + "%)");

            g2.dispose();
        }

        private void drawLegendItem(Graphics2D g2, int x, int y, Color color, String text) {
            g2.setColor(color);
            g2.fillRoundRect(x, y, 12, 12, 4, 4);
            g2.setColor(UiTheme.TEXT_PRIMARY);
            g2.drawString(text, x + 20, y + 11);
        }
    }

    private static void drawEmptyMessage(Graphics2D g2, String message) {
        g2.setFont(UiTheme.FONT_SUBTITLE);
        g2.setColor(UiTheme.TEXT_SECONDARY);
        FontMetrics fm = g2.getFontMetrics();
        int x = Math.max(8, (g2.getClipBounds() != null ? g2.getClipBounds().width - fm.stringWidth(message) : 40) / 2);
        int y = (g2.getClipBounds() != null ? g2.getClipBounds().height : 160) / 2;
        g2.drawString(message, x, y);
    }
}
