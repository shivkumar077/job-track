package com.jobtrack.ui;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.WindowConstants;
import javax.swing.plaf.basic.BasicButtonUI;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Insets;
import java.util.LinkedHashMap;
import java.util.Map;

public class MainFrame extends JFrame {

    private static final String CARD_DASHBOARD = "DASHBOARD";
    private static final String CARD_JOBS = "JOBS";
    private static final String CARD_APPLICANTS = "APPLICANTS";
    private static final String CARD_APPLICATIONS = "APPLICATIONS";

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentPanel = new JPanel(cardLayout);
    private final Map<String, JButton> navButtons = new LinkedHashMap<>();

    public MainFrame() {
        super("JOB TRACK");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setSize(1100, 700);
        setMinimumSize(new Dimension(860, 560));
        setLocationRelativeTo(null);

        initLayout();
        selectSection(CARD_JOBS);
    }

    private void initLayout() {
        setLayout(new BorderLayout());
        add(buildSidebar(), BorderLayout.WEST);

        contentPanel.add(new PlaceholderPanel("Dashboard", "Summary metrics and hiring overview will be added in a future task."), CARD_DASHBOARD);
        contentPanel.add(new JobsPanel(), CARD_JOBS);
        contentPanel.add(new PlaceholderPanel("Applicants", "Applicant management will be added in a future task."), CARD_APPLICANTS);
        contentPanel.add(new PlaceholderPanel("Applications", "Application status workflows will be added in a future task."), CARD_APPLICATIONS);

        add(contentPanel, BorderLayout.CENTER);
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(UiTheme.SIDEBAR_BG);
        sidebar.setPreferredSize(new Dimension(220, 0));
        sidebar.setBorder(BorderFactory.createEmptyBorder(20, 14, 20, 14));

        JPanel brandPanel = new JPanel(new BorderLayout(0, 4));
        brandPanel.setOpaque(false);
        brandPanel.setBorder(BorderFactory.createEmptyBorder(0, 8, 20, 8));

        JLabel brandLabel = new JLabel("JOB TRACK");
        brandLabel.setFont(UiTheme.FONT_BRAND);
        brandLabel.setForeground(UiTheme.SIDEBAR_TEXT);

        JLabel taglineLabel = new JLabel("Recruitment Manager");
        taglineLabel.setFont(UiTheme.FONT_SMALL);
        taglineLabel.setForeground(UiTheme.SIDEBAR_MUTED);

        brandPanel.add(brandLabel, BorderLayout.NORTH);
        brandPanel.add(taglineLabel, BorderLayout.SOUTH);
        sidebar.add(brandPanel, BorderLayout.NORTH);

        JPanel navPanel = new JPanel();
        navPanel.setLayout(new BoxLayout(navPanel, BoxLayout.Y_AXIS));
        navPanel.setOpaque(false);

        addNavButton(navPanel, "Dashboard", CARD_DASHBOARD);
        addNavButton(navPanel, "Jobs", CARD_JOBS);
        addNavButton(navPanel, "Applicants", CARD_APPLICANTS);
        addNavButton(navPanel, "Applications", CARD_APPLICATIONS);

        sidebar.add(navPanel, BorderLayout.CENTER);

        JLabel footerLabel = new JLabel("v0.1.0");
        footerLabel.setFont(UiTheme.FONT_SMALL);
        footerLabel.setForeground(UiTheme.SIDEBAR_MUTED);
        footerLabel.setBorder(BorderFactory.createEmptyBorder(12, 8, 0, 8));
        sidebar.add(footerLabel, BorderLayout.SOUTH);

        return sidebar;
    }

    private void addNavButton(JPanel navPanel, String label, String cardKey) {
        JButton button = new JButton(label);
        button.setUI(new BasicButtonUI());
        button.setFont(UiTheme.FONT_BODY_BOLD);
        button.setForeground(UiTheme.SIDEBAR_TEXT);
        button.setBackground(UiTheme.SIDEBAR_BG);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        button.setPreferredSize(new Dimension(192, 40));
        button.setMargin(new Insets(8, 12, 8, 12));
        button.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        button.setFocusPainted(true);
        button.setContentAreaFilled(true);
        button.setOpaque(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addActionListener(e -> selectSection(cardKey));

        navButtons.put(cardKey, button);
        navPanel.add(button);
        navPanel.add(Box.createVerticalStrut(6));
    }

    private void selectSection(String cardKey) {
        cardLayout.show(contentPanel, cardKey);
        for (Map.Entry<String, JButton> entry : navButtons.entrySet()) {
            boolean active = entry.getKey().equals(cardKey);
            entry.getValue().setBackground(active ? UiTheme.SIDEBAR_ACTIVE : UiTheme.SIDEBAR_BG);
        }
    }
}
