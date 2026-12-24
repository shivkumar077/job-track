package com.jobtrack.ui;

import com.jobtrack.dao.DaoException;
import com.jobtrack.db.DatabaseConfigException;
import com.jobtrack.service.ServiceException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.Timer;
import javax.swing.border.Border;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.table.TableModel;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Insets;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.Locale;

public final class UiTheme {

    public static final Color SIDEBAR_BG = new Color(30, 41, 59);
    public static final Color SIDEBAR_ACTIVE = new Color(51, 65, 85);
    public static final Color SIDEBAR_TEXT = new Color(226, 232, 240);
    public static final Color SIDEBAR_MUTED = new Color(148, 163, 184);

    public static final Color CONTENT_BG = new Color(248, 250, 252);
    public static final Color CARD_BG = Color.WHITE;
    public static final Color BORDER_COLOR = new Color(226, 232, 240);

    public static final Color PRIMARY = new Color(37, 99, 235);
    public static final Color PRIMARY_TEXT = Color.WHITE;
    public static final Color DANGER = new Color(220, 38, 38);
    public static final Color TEXT_PRIMARY = new Color(15, 23, 42);
    public static final Color TEXT_SECONDARY = new Color(71, 85, 105);
    public static final Color ERROR_TEXT = new Color(220, 38, 38);
    public static final Color TABLE_HEADER_BG = new Color(241, 245, 249);
    public static final Color TABLE_SELECTION_BG = new Color(219, 234, 254);

    public static final Font FONT_BRAND = new Font("SansSerif", Font.BOLD, 18);
    public static final Font FONT_TITLE = new Font("SansSerif", Font.BOLD, 20);
    public static final Font FONT_SUBTITLE = new Font("SansSerif", Font.PLAIN, 13);
    public static final Font FONT_SECTION = new Font("SansSerif", Font.BOLD, 14);
    public static final Font FONT_BODY = new Font("SansSerif", Font.PLAIN, 13);
    public static final Font FONT_BODY_BOLD = new Font("SansSerif", Font.BOLD, 13);
    public static final Font FONT_SMALL = new Font("SansSerif", Font.PLAIN, 12);

    private UiTheme() {
    }

    public static Border createCardBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR, 1),
                BorderFactory.createEmptyBorder(16, 16, 16, 16)
        );
    }

    public static JButton createPrimaryButton(String text) {
        JButton button = new JButton(text);
        styleButton(button, PRIMARY, PRIMARY_TEXT, PRIMARY);
        return button;
    }

    public static JButton createSecondaryButton(String text) {
        JButton button = new JButton(text);
        styleButton(button, Color.WHITE, TEXT_PRIMARY, BORDER_COLOR);
        return button;
    }

    public static JButton createDangerButton(String text) {
        JButton button = new JButton(text);
        styleButton(button, DANGER, Color.WHITE, DANGER);
        return button;
    }

    public static void applyInputBorder(JComponent component) {
        component.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR, 1),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)
        ));
    }

    public static void installDebouncedFilter(JTextField field, int delayMs, Runnable action) {
        Timer timer = new Timer(delayMs, e -> action.run());
        timer.setRepeats(false);
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                timer.restart();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                timer.restart();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                timer.restart();
            }
        });
    }

    public static <M extends TableModel> RowFilter<M, Integer> createCaseInsensitiveFilter(
            String query, int... columns) {
        String normalized = query.trim().toLowerCase(Locale.ROOT);
        return new RowFilter<>() {
            @Override
            public boolean include(Entry<? extends M, ? extends Integer> entry) {
                for (int col : columns) {
                    Object value = entry.getValue(col);
                    if (value != null && value.toString().toLowerCase(Locale.ROOT).contains(normalized)) {
                        return true;
                    }
                }
                return false;
            }
        };
    }

    public static String formatErrorMessage(Throwable throwable, String fallbackMessage) {
        Throwable current = throwable;
        while (current != null) {
            if (current instanceof ServiceException) {
                return current.getMessage();
            }
            if (current instanceof DatabaseConfigException) {
                return "Database configuration is missing or invalid. Configure config/db.properties and click Refresh.";
            }
            if (current instanceof SQLIntegrityConstraintViolationException) {
                return "Operation violates a database constraint (duplicate or referenced record).";
            }
            if (current instanceof SQLException sqlEx) {
                if ("23000".equals(sqlEx.getSQLState())) {
                    return "Operation violates a database constraint (duplicate or referenced record).";
                }
                return "Unable to connect to the MySQL database. Verify your connection settings and try again.";
            }
            if (current instanceof DaoException && current.getCause() == null) {
                return current.getMessage();
            }
            current = current.getCause();
        }
        return fallbackMessage;
    }

    private static void styleButton(JButton button, Color bg, Color fg, Color borderColor) {
        button.setUI(new BasicButtonUI());
        button.setFont(FONT_BODY_BOLD);
        button.setBackground(bg);
        button.setForeground(fg);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setFocusPainted(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setMargin(new Insets(6, 14, 6, 14));
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(borderColor, 1),
                BorderFactory.createEmptyBorder(6, 12, 6, 12)
        ));
    }
}
