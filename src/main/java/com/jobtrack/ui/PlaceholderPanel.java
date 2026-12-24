package com.jobtrack.ui;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

public class PlaceholderPanel extends JPanel {

    public PlaceholderPanel(String title, String message) {
        setLayout(new BorderLayout());
        setBackground(UiTheme.CONTENT_BG);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        JLabel headerLabel = new JLabel(title);
        headerLabel.setFont(UiTheme.FONT_TITLE);
        headerLabel.setForeground(UiTheme.TEXT_PRIMARY);
        headerLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 16, 0));
        add(headerLabel, BorderLayout.NORTH);

        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(UiTheme.CARD_BG);
        card.setBorder(UiTheme.createCardBorder());

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.insets = new Insets(8, 8, 4, 8);

        JLabel titleLabel = new JLabel(title + " Module", SwingConstants.CENTER);
        titleLabel.setFont(UiTheme.FONT_SECTION);
        titleLabel.setForeground(UiTheme.TEXT_PRIMARY);
        card.add(titleLabel, gbc);

        gbc.gridy = 1;
        gbc.insets = new Insets(4, 8, 8, 8);
        JLabel messageLabel = new JLabel(message, SwingConstants.CENTER);
        messageLabel.setFont(UiTheme.FONT_SUBTITLE);
        messageLabel.setForeground(UiTheme.TEXT_SECONDARY);
        card.add(messageLabel, gbc);

        add(card, BorderLayout.CENTER);
    }
}
