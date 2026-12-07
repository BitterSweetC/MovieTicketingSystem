package movies.ui.components;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicPopupMenuUI;
import java.awt.BasicStroke;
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
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * A month calendar in a popup, styled like the browse screen's dropdown menus. Days the caller
 * does not allow are dimmed, marked days get a dot, and a link at the bottom clears the choice.
 */
public class CalendarPopup extends JPopupMenu {

    private static final long serialVersionUID = 1L;
    private static final Color BACKGROUND = new Color(35, 37, 43);
    private static final Color BORDER = new Color(68, 71, 80);
    private static final Color TEXT = new Color(247, 248, 250);
    private static final Color MUTED = new Color(153, 161, 174);
    private static final Color DIMMED = new Color(86, 90, 100);
    private static final Color HOVER = new Color(55, 63, 76);
    private static final int CELL_WIDTH = 38;
    private static final int CELL_HEIGHT = 34;
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter FULL_DATE = DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy", Locale.ENGLISH);

    private final transient LocalDate selected;
    private final transient LocalDate today = LocalDate.now();
    private final transient Predicate<LocalDate> selectable;
    private final transient Set<LocalDate> marked;
    private final transient Consumer<LocalDate> choose;
    private final JLabel monthLabel = new JLabel("", SwingConstants.CENTER);
    private final JPanel grid = new JPanel(new GridLayout(0, 7, 2, 2));
    private transient YearMonth month;

    /**
     * selected: the current choice, or null. selectable: which days can be picked. marked: days that
     * get a dot. clearLabel: the link that picks "no date". choose receives the day, or null for clearLabel.
     */
    public CalendarPopup(LocalDate selected, Predicate<LocalDate> selectable, Set<LocalDate> marked,
                         String clearLabel, Consumer<LocalDate> choose) {
        this.selected = selected;
        this.selectable = selectable;
        this.marked = marked;
        this.choose = choose;
        this.month = YearMonth.from(selected == null ? today : selected);
        setUI(new BasicPopupMenuUI());
        setBackground(BACKGROUND);
        setBorder(BorderFactory.createLineBorder(BORDER));

        JPanel content = new JPanel(new BorderLayout(0, 8));
        content.setBackground(BACKGROUND);
        content.setBorder(new EmptyBorder(12, 12, 10, 12));
        content.add(header(), BorderLayout.NORTH);

        JPanel days = new JPanel(new BorderLayout(0, 4));
        days.setOpaque(false);
        days.add(weekdays(), BorderLayout.NORTH);
        grid.setOpaque(false);
        days.add(grid, BorderLayout.CENTER);
        content.add(days, BorderLayout.CENTER);
        content.add(footer(clearLabel), BorderLayout.SOUTH);
        add(content);
        showMonth();
    }

    public void showBelow(JComponent anchor) {
        show(anchor, 0, anchor.getHeight());
    }

    private JPanel header() {
        monthLabel.setForeground(TEXT);
        monthLabel.setFont(monthLabel.getFont().deriveFont(Font.BOLD, 14f));
        JPanel back = new JPanel(new FlowLayout(FlowLayout.LEADING, 0, 0));
        back.setOpaque(false);
        back.add(navButton("«", "Previous year", () -> month = month.minusYears(1)));
        back.add(navButton("‹", "Previous month", () -> month = month.minusMonths(1)));
        JPanel forward = new JPanel(new FlowLayout(FlowLayout.TRAILING, 0, 0));
        forward.setOpaque(false);
        forward.add(navButton("›", "Next month", () -> month = month.plusMonths(1)));
        forward.add(navButton("»", "Next year", () -> month = month.plusYears(1)));
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(back, BorderLayout.WEST);
        header.add(monthLabel, BorderLayout.CENTER);
        header.add(forward, BorderLayout.EAST);
        return header;
    }

    private JButton navButton(String text, String name, Runnable step) {
        JButton button = new JButton(text);
        button.setForeground(TEXT);
        button.setFont(button.getFont().deriveFont(Font.BOLD, 16f));
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setBorder(new EmptyBorder(2, 7, 2, 7));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setToolTipText(name);
        button.getAccessibleContext().setAccessibleName(name);
        button.addActionListener(e -> {
            step.run();
            showMonth();
        });
        return button;
    }

    private static JPanel weekdays() {
        JPanel row = new JPanel(new GridLayout(1, 7, 2, 0));
        row.setOpaque(false);
        DayOfWeek day = DayOfWeek.SUNDAY;
        for (int i = 0; i < 7; i++) {
            JLabel label = new JLabel(day.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).substring(0, 2),
                    SwingConstants.CENTER);
            label.setForeground(MUTED);
            label.setFont(label.getFont().deriveFont(Font.BOLD, 11f));
            row.add(label);
            day = day.plus(1);
        }
        return row;
    }

    private JPanel footer(String clearLabel) {
        JButton clear = new JButton(clearLabel);
        clear.setForeground(new Color(120, 172, 222));
        clear.setFont(clear.getFont().deriveFont(Font.BOLD, 13f));
        clear.setContentAreaFilled(false);
        clear.setBorderPainted(false);
        clear.setFocusPainted(false);
        clear.setBorder(new EmptyBorder(4, 2, 2, 2));
        clear.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        clear.addActionListener(e -> pick(null));
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER));
        footer.add(clear, BorderLayout.WEST);
        if (!marked.isEmpty()) {
            JLabel legend = new JLabel("•  release day");
            legend.setForeground(MUTED);
            legend.setFont(legend.getFont().deriveFont(Font.PLAIN, 12f));
            legend.setBorder(new EmptyBorder(4, 0, 2, 2));
            footer.add(legend, BorderLayout.EAST);
        }
        return footer;
    }

    // Six rows always, so the popup keeps its size from month to month.
    private void showMonth() {
        monthLabel.setText(MONTH.format(month));
        grid.removeAll();
        int leading = month.atDay(1).getDayOfWeek().getValue() % 7;
        for (int i = 0; i < leading; i++) {
            grid.add(blank());
        }
        for (int day = 1; day <= month.lengthOfMonth(); day++) {
            grid.add(dayButton(month.atDay(day)));
        }
        while (grid.getComponentCount() < 42) {
            grid.add(blank());
        }
        grid.revalidate();
        grid.repaint();
    }

    private static JLabel blank() {
        JLabel blank = new JLabel();
        blank.setPreferredSize(new Dimension(CELL_WIDTH, CELL_HEIGHT));
        return blank;
    }

    private JButton dayButton(LocalDate day) {
        boolean isSelected = day.equals(selected);
        boolean isMarked = marked.contains(day);
        JButton button = new JButton() {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                int size = Math.min(getWidth(), getHeight()) - 2;
                int x = (getWidth() - size) / 2;
                int y = (getHeight() - size) / 2;
                if (isSelected) {
                    g.setColor(Theme.ACCENT);
                    g.fillOval(x, y, size, size);
                } else if (isEnabled() && getModel().isRollover()) {
                    g.setColor(HOVER);
                    g.fillOval(x, y, size, size);
                }
                if (day.equals(today) && !isSelected) {
                    g.setColor(Theme.ACCENT);
                    g.setStroke(new BasicStroke(1.5f));
                    g.drawOval(x + 1, y + 1, size - 2, size - 2);
                }
                String number = String.valueOf(day.getDayOfMonth());
                g.setFont(getFont());
                FontMetrics metrics = g.getFontMetrics();
                g.setColor(isSelected ? Theme.ON_ACCENT : isEnabled() ? TEXT : DIMMED);
                int baseline = (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent() - (isMarked ? 2 : 0);
                g.drawString(number, (getWidth() - metrics.stringWidth(number)) / 2, baseline);
                if (isMarked) {
                    g.setColor(isSelected ? Theme.ON_ACCENT : new Color(120, 172, 222));
                    g.fillOval(getWidth() / 2 - 2, baseline + 4, 4, 4);
                }
                g.dispose();
            }
        };
        button.setPreferredSize(new Dimension(CELL_WIDTH, CELL_HEIGHT));
        button.setFont(button.getFont().deriveFont(isSelected ? Font.BOLD : Font.PLAIN, 13f));
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setRolloverEnabled(true);
        button.setEnabled(selectable.test(day));
        if (button.isEnabled()) {
            button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }
        String name = FULL_DATE.format(day) + (isMarked ? ", has a release" : "");
        button.getAccessibleContext().setAccessibleName(name);
        button.setToolTipText(name);
        button.addActionListener(e -> pick(day));
        return button;
    }

    private void pick(LocalDate day) {
        setVisible(false);
        choose.accept(day);
    }
}
