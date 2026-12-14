package movies.ui;

import movies.entity.dto.SeatReservationDTO;
import movies.entity.enums.SeatCategory;
import movies.entity.vo.SeatMapVO;
import movies.entity.vo.SeatVO;
import movies.entity.vo.ShowtimeVO;
import movies.service.BookingSystem;
import movies.ui.components.SeatButton;
import movies.ui.components.Theme;
import movies.ui.components.UiSupport;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.border.EmptyBorder;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;
import java.awt.geom.QuadCurve2D;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** select real seats from an indoor show's auditorium map, preserving its gaps and seat types */
public class SeatSelectionPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final Color MUTED = new Color(168, 174, 184);
    private static final Color DIM = new Color(118, 124, 134);
    private static final Color SOFT_WHITE = new Color(222, 225, 231);
    private static final Color DISABLED_BUTTON = new Color(52, 56, 63);
    private static final int LEGEND_WIDTH = 180;

    private final transient BookingSystem bookingSystem;
    private final transient Navigator navigator;
    private final JLabel theaterTitle = label("Choose seats", 23, Theme.TEXT, Font.BOLD);
    private final JLabel showSummary = label(" ", 13, MUTED, Font.PLAIN);
    private final JPanel movieInfo = new JPanel();
    private final JPanel mapHolder = new JPanel(new BorderLayout());
    private final JLabel selection = label("", 14, Theme.TEXT, Font.PLAIN);
    private final JButton reserve = new JButton();
    private final List<SeatButton> buttons = new ArrayList<>();

    private transient ShowtimeVO showtime;
    // count seat map requests, so an answer that comes back after a newer request is ignored
    private int mapRequest;

    public SeatSelectionPanel(BookingSystem bookingSystem, Navigator navigator) {
        super(new BorderLayout());
        this.bookingSystem = bookingSystem;
        this.navigator = navigator;
        setBackground(Theme.BACKGROUND);

        // header: the theater and show on the left, a close button on the right
        JPanel header = new JPanel(new BorderLayout(18, 0));
        header.setBackground(Theme.BACKGROUND);
        header.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(51, 53, 59)), new EmptyBorder(16, 26, 16, 24)));
        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        heading.add(theaterTitle);
        heading.add(Box.createVerticalStrut(5));
        heading.add(showSummary);
        header.add(heading, BorderLayout.CENTER);
        JButton close = new JButton("×");
        close.setForeground(Theme.TEXT);
        close.setFont(close.getFont().deriveFont(Font.PLAIN, 28f));
        close.setContentAreaFilled(false);
        close.setFocusPainted(false);
        close.setBorder(BorderFactory.createLineBorder(new Color(82, 86, 95), 1, true));
        close.setPreferredSize(new Dimension(42, 42));
        close.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        close.setToolTipText("Close seat selection");
        close.getAccessibleContext().setAccessibleName("Close seat selection");
        close.addActionListener(e -> navigator.showLastShowtimes());
        header.add(close, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // body: the movie on the left, the screen and the seat map on the right
        JPanel body = new JPanel(new BorderLayout(22, 0));
        body.setBackground(Theme.BACKGROUND);
        body.setBorder(new EmptyBorder(22, 26, 16, 26));
        movieInfo.setLayout(new BoxLayout(movieInfo, BoxLayout.Y_AXIS));
        movieInfo.setBackground(Theme.SURFACE);
        movieInfo.setBorder(new EmptyBorder(18, 18, 18, 18));
        movieInfo.setPreferredSize(new Dimension(215, 340));
        body.add(movieInfo, BorderLayout.WEST);
        mapHolder.setBackground(Theme.SURFACE);
        JScrollPane mapScroll = new JScrollPane(mapHolder);
        mapScroll.setBorder(null);
        mapScroll.getViewport().setBackground(Theme.SURFACE);
        UiSupport.darkScrollBar(mapScroll.getVerticalScrollBar());
        UiSupport.darkScrollBar(mapScroll.getHorizontalScrollBar());
        mapScroll.getVerticalScrollBar().setUnitIncrement(28);
        mapScroll.getHorizontalScrollBar().setUnitIncrement(40);
        JPanel right = new JPanel(new BorderLayout());
        right.setBackground(Theme.SURFACE);
        right.setBorder(BorderFactory.createLineBorder(new Color(53, 56, 63)));
        right.add(screen(), BorderLayout.NORTH);
        right.add(mapScroll, BorderLayout.CENTER);
        body.add(right, BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);

        // bottom bar: the picked seats on the left, the button to checkout on the right
        JPanel bottom = new JPanel(new BorderLayout(20, 0));
        bottom.setBackground(Theme.BACKGROUND);
        bottom.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(51, 53, 59)), new EmptyBorder(14, 26, 14, 26)));
        bottom.add(selection, BorderLayout.CENTER);
        reserve.setForeground(Theme.TEXT);
        // without this the macOS look and feel ignores the background and draws only the text
        reserve.setOpaque(true);
        reserve.setFont(reserve.getFont().deriveFont(Font.BOLD, 14f));
        reserve.setFocusPainted(false);
        reserve.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        reserve.setBorder(new EmptyBorder(12, 18, 12, 18));
        reserve.addActionListener(e -> reserve());
        bottom.add(reserve, BorderLayout.EAST);
        add(bottom, BorderLayout.SOUTH);
        // no seat is picked yet: this sets the starting text and disables the button
        updateSelection();
    }

    private JPanel screen() {
        JPanel screen = new JPanel() {
            @Override
            protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(new Color(139, 145, 156));
                g.setFont(getFont().deriveFont(Font.BOLD, 11f));
                String text = "SCREEN";
                g.drawString(text, (getWidth() - g.getFontMetrics().stringWidth(text)) / 2, 17);
                g.setColor(new Color(102, 108, 119));
                g.setStroke(new BasicStroke(8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new QuadCurve2D.Double(30, 38, getWidth() / 2.0, 9, getWidth() - 30, 38));
                g.setFont(getFont().deriveFont(Font.PLAIN, 11f));
                g.setColor(MUTED);
                text = "FRONT OF THEATER";
                g.drawString(text, (getWidth() - g.getFontMetrics().stringWidth(text)) / 2, 59);
                g.dispose();
            }
        };
        screen.setBackground(Theme.SURFACE);
        screen.setPreferredSize(new Dimension(1, 68));
        return screen;
    }

    // fill the header and the movie column for a show, then load its seats
    public void show(ShowtimeVO showtime) {
        this.showtime = showtime;
        String day = UiSupport.day(showtime.getStartTime().toLocalDate());
        String time = UiSupport.time(showtime.getStartTime());
        String summary = showtime.getAreaName() + "  ·  " + day + "  ·  " + time;
        if (showtime.getFormatLabel() != null && !showtime.getFormatLabel().trim().isEmpty()) summary += "  ·  " + showtime.getFormatLabel();
        theaterTitle.setText(showtime.getTheaterName());
        showSummary.setText(summary);

        movieInfo.removeAll();
        if (showtime.getPosterFile() != null && !showtime.getPosterFile().trim().isEmpty()) {
            movieInfo.add(UiSupport.poster(showtime.getPosterFile(), 175, 245));
            movieInfo.add(Box.createVerticalStrut(16));
        }
        movieInfo.add(wrappedText(showtime.getMovieTitle(), 175, 21, Theme.TEXT, Font.BOLD));
        movieInfo.add(Box.createVerticalStrut(8));
        movieInfo.add(label(time + "  ·  " + day, 13, MUTED, Font.PLAIN));
        if (showtime.isDoubleFeature()) {
            movieInfo.add(Box.createVerticalStrut(12));
            movieInfo.add(label("Double feature with " + showtime.getSecondMovieTitle(), 12, MUTED, Font.PLAIN));
        }
        refresh();
    }

    // reload availability so seats reserved in another window are reflected here
    public void refresh() {
        if (showtime == null) return;
        buttons.clear();
        updateSelection();
        mapHolder.removeAll();
        mapHolder.add(message("Loading seats…"), BorderLayout.CENTER);
        revalidate();
        repaint();
        String showId = showtime.getShowId();
        int request = ++mapRequest;
        MovieUiWork.run(this, () -> bookingSystem.getSeatMap(showId), map -> {
            if (request == mapRequest) showMap(map);
        });
    }

    private void showMap(SeatMapVO map) {
        mapHolder.removeAll();
        if (map == null) {
            mapHolder.add(message("Could not load seats. Close and try again."), BorderLayout.CENTER);
            selection.setText("Seat availability could not be loaded.");
        } else {
            JPanel stage = new JPanel(new BorderLayout(0, 8));
            stage.setBackground(Theme.SURFACE);
            stage.setBorder(new EmptyBorder(10, 14, 12, 14));
            stage.add(seating(buildGrid(map), buildLegend(map)), BorderLayout.CENTER);
            JLabel back = label("BACK OF THEATER", 11, MUTED, Font.PLAIN);
            back.setHorizontalAlignment(JLabel.CENTER);
            stage.add(back, BorderLayout.SOUTH);
            mapHolder.add(stage, BorderLayout.CENTER);
            if (map.getFreeSeats() == 0) {
                selection.setText("This show is sold out.");
                reserve.setText("Sold out");
            }
        }
        mapHolder.revalidate();
        mapHolder.repaint();
    }

    // center the seats under the screen itself and put the legend just to their left
    private static JPanel seating(JPanel grid, JPanel legend) {
        JPanel seating = new JPanel(null) {
            @Override
            public Dimension getPreferredSize() {
                // room for the legend on both sides, so the seats stay in the middle
                Dimension seats = grid.getPreferredSize();
                return new Dimension(seats.width + 2 * (LEGEND_WIDTH + 12), seats.height);
            }

            @Override
            public void doLayout() {
                Dimension seats = grid.getPreferredSize();
                int seatX = (getWidth() - seats.width) / 2;
                grid.setBounds(seatX, Math.max(0, (getHeight() - seats.height) / 2), seats.width, seats.height);
                legend.setBounds(seatX - 12 - LEGEND_WIDTH, 0, LEGEND_WIDTH, getHeight());
            }
        };
        seating.setOpaque(false);
        seating.add(legend);
        seating.add(grid);
        return seating;
    }

    // one line per row, with the row name at both ends. A missing seat number stays blank: the aisle is a gap, not fake seats
    private JPanel buildGrid(SeatMapVO map) {
        Map<String, SeatVO> seatsByPlace = new HashMap<>();
        for (SeatVO seat : map.getSeats()) {
            seatsByPlace.put(seat.getRow() + "-" + seat.getNumber(), seat);
        }
        int aisleAfter = map.getMaxSeatNumber() / 2;
        JPanel grid = new JPanel();
        grid.setLayout(new BoxLayout(grid, BoxLayout.Y_AXIS));
        grid.setOpaque(false);
        for (String row : map.getRows()) {
            // with the seats' margins above and below, rows stay 15 px apart
            if (grid.getComponentCount() > 0) grid.add(Box.createVerticalStrut(9));
            JPanel line = new JPanel();
            line.setLayout(new BoxLayout(line, BoxLayout.X_AXIS));
            line.setOpaque(false);
            line.setAlignmentX(Component.CENTER_ALIGNMENT);
            line.add(rowLabel(row));
            for (int number = 1; number <= map.getMaxSeatNumber(); number++) {
                // no strut between seats: each SeatButton's margin, where a selected seat grows, is the gap
                if (number > 1 && number == aisleAfter + 1) line.add(Box.createHorizontalStrut(14));
                SeatVO seat = seatsByPlace.get(row + "-" + number);
                if (seat == null) {
                    line.add(Box.createRigidArea(SeatButton.SIZE));
                } else {
                    SeatButton button = new SeatButton(seat);
                    button.addActionListener(e -> updateSelection());
                    buttons.add(button);
                    line.add(button);
                }
            }
            line.add(rowLabel(row));
            line.setMaximumSize(new Dimension(Integer.MAX_VALUE, SeatButton.SIZE.height));
            grid.add(line);
        }
        return grid;
    }

    // the seat types of this room in the middle, and what the symbols mean at the bottom
    private static JPanel buildLegend(SeatMapVO map) {
        JPanel centeredTiers = new JPanel(new GridBagLayout());
        centeredTiers.setOpaque(false);
        centeredTiers.add(buildTiers(map));
        JPanel statuses = new JPanel();
        statuses.setOpaque(false);
        statuses.setLayout(new BoxLayout(statuses, BoxLayout.Y_AXIS));
        statuses.add(keyItem(SeatButton.SELECTED, "✓", label("Selected", 13, MUTED, Font.PLAIN)));
        statuses.add(Box.createVerticalStrut(4));
        statuses.add(keyItem(SeatButton.TAKEN, "×", label("Taken", 13, MUTED, Font.PLAIN)));
        statuses.add(Box.createVerticalStrut(4));
        statuses.add(keyItem(new Color(80, 85, 95), "W", label("Wheelchair space", 13, MUTED, Font.PLAIN)));
        statuses.add(Box.createVerticalStrut(4));
        statuses.add(keyItem(new Color(80, 85, 95), "C", label("Companion seat", 13, MUTED, Font.PLAIN)));
        statuses.add(Box.createVerticalStrut(12));
        statuses.add(wrappedText("Wheelchair and companion seats use their seat type price.", 156, 11, DIM, Font.PLAIN));
        JPanel legend = new JPanel(new BorderLayout());
        legend.setBackground(Theme.SURFACE);
        legend.setBorder(new EmptyBorder(20, 12, 20, 12));
        legend.add(centeredTiers, BorderLayout.CENTER);
        legend.add(statuses, BorderLayout.SOUTH);
        return legend;
    }

    // one entry per seat type in this room: its color, name, price, rows and facilities
    private static JPanel buildTiers(SeatMapVO map) {
        JPanel tiers = new JPanel();
        tiers.setOpaque(false);
        tiers.setLayout(new BoxLayout(tiers, BoxLayout.Y_AXIS));
        for (SeatCategory category : SeatCategory.values()) {
            // the seats come sorted row by row, so the rows are collected front to back
            String price = null;
            List<String> rows = new ArrayList<>();
            for (SeatVO seat : map.getSeats()) {
                if (seat.getCategory() != category) continue;
                if (price == null) price = seat.getPriceText();
                if (!rows.contains(seat.getRow())) rows.add(seat.getRow());
            }
            // this room has no seats of this type
            if (rows.isEmpty()) continue;
            JPanel tier = new JPanel();
            tier.setOpaque(false);
            tier.setBorder(new EmptyBorder(3, 0, 10, 0));
            tier.setLayout(new BoxLayout(tier, BoxLayout.Y_AXIS));
            tier.add(keyItem(SeatButton.categoryColor(category), "", label(category.getDisplayName(), 14, SOFT_WHITE, Font.BOLD), label(UiSupport.money(price), 13, MUTED, Font.PLAIN)));
            tier.add(Box.createVerticalStrut(4));
            tier.add(wrappedText(rowSummary(rows), 156, 12, MUTED, Font.PLAIN));
            tier.add(Box.createVerticalStrut(3));
            tier.add(wrappedText(String.join(" · ", category.getFacilities()), 156, 12, DIM, Font.PLAIN));
            tier.setMaximumSize(new Dimension(Integer.MAX_VALUE, tier.getPreferredSize().height));
            tiers.add(tier);
        }
        return tiers;
    }

    private static String rowSummary(List<String> rows) {
        if (rows.size() > 2 && rows.get(0).length() == 1) {
            char first = rows.get(0).charAt(0);
            boolean consecutive = true;
            for (int i = 1; i < rows.size(); i++) {
                if (rows.get(i).length() != 1 || rows.get(i).charAt(0) != first + i) {
                    consecutive = false;
                    break;
                }
            }
            if (consecutive) return "Rows " + first + "–" + rows.get(rows.size() - 1);
        }
        return "Rows " + String.join(", ", rows);
    }

    private List<SeatVO> selectedSeats() {
        List<SeatVO> seats = new ArrayList<>();
        for (SeatButton button : buttons) {
            if (button.isSelected()) {
                seats.add(button.getSeat());
            }
        }
        return seats;
    }

    // show the picked seats and their total. The button only works for a show that is still on sale
    private void updateSelection() {
        List<SeatVO> picked = selectedSeats();
        if (picked.isEmpty()) {
            selection.setText("Choose your seats above.");
            setReserveButton("Select seats to continue", false);
            return;
        }
        BigDecimal total = BigDecimal.ZERO;
        List<String> labels = new ArrayList<>();
        for (SeatVO seat : picked) {
            total = total.add(new BigDecimal(seat.getPriceText()));
            labels.add(seat.getLabel());
        }
        selection.setText(picked.size() + " seat" + (picked.size() == 1 ? "" : "s") + "  ·  " + String.join(", ", labels));
        if (showtime != null && showtime.isSellable()) {
            setReserveButton("Continue to checkout · " + UiSupport.money(total) + "  →", true);
        } else {
            setReserveButton("Booking unavailable", false);
        }
    }

    // the button is blue only while it can be clicked
    private void setReserveButton(String text, boolean enabled) {
        reserve.setText(text);
        reserve.setEnabled(enabled);
        reserve.setBackground(enabled ? Theme.ACCENT : DISABLED_BUTTON);
    }

    private void reserve() {
        SeatReservationDTO request = new SeatReservationDTO();
        request.setCustomerId(navigator.getCurrentCustomerId());
        request.setShowId(showtime.getShowId());
        List<String> seatIds = new ArrayList<>();
        for (SeatVO seat : selectedSeats()) {
            seatIds.add(seat.getSeatId());
        }
        request.setSeatIds(seatIds);
        setReserveButton("Continuing…", false);
        MovieUiWork.run(this, () -> bookingSystem.reserveSeats(request), booking -> {
            if (booking != null) navigator.showCheckout(booking);
            if (isDisplayable()) refresh();
        });
    }

    private static JLabel rowLabel(String row) {
        JLabel label = label(row, 12, MUTED, Font.BOLD);
        label.setHorizontalAlignment(JLabel.CENTER);
        UiSupport.fixSize(label, 22, SeatButton.SIZE.height);
        return label;
    }

    // a colored circle and its labels on one line, used for both seat types and seat symbols
    private static JPanel keyItem(Color color, String symbol, JLabel... labels) {
        JPanel item = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        item.setOpaque(false);
        item.add(swatch(color, symbol));
        for (JLabel label : labels) item.add(label);
        item.setAlignmentX(Component.LEFT_ALIGNMENT);
        item.setMaximumSize(new Dimension(Integer.MAX_VALUE, item.getPreferredSize().height));
        return item;
    }

    // text that wraps at the given width. Its height is fixed to the wrapped lines, because BoxLayout
    // would otherwise stretch a short text and leave an empty gap below it
    private static JTextArea wrappedText(String value, int width, int size, Color color, int style) {
        JTextArea text = new JTextArea(value);
        text.setOpaque(false);
        text.setEditable(false);
        text.setFocusable(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setForeground(color);
        text.setFont(text.getFont().deriveFont(style, (float) size));
        // giving it the width first lets it work out how many lines it needs
        text.setSize(width, 10000);
        UiSupport.fixSize(text, width, text.getPreferredSize().height);
        text.setAlignmentX(Component.LEFT_ALIGNMENT);
        return text;
    }

    // compact circular markers keep the legend distinct from selectable seats on the map
    private static JLabel swatch(Color color, String symbol) {
        JLabel label = new JLabel(symbol, JLabel.CENTER) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(color);
                g.fillOval(1, 1, getWidth() - 2, getHeight() - 2);
                g.dispose();
                super.paintComponent(graphics);
            }
        };
        label.setForeground(Theme.TEXT);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 10f));
        label.setPreferredSize(new Dimension(18, 18));
        return label;
    }

    private static JLabel message(String text) {
        JLabel label = label(text, 14, MUTED, Font.PLAIN);
        label.setHorizontalAlignment(JLabel.CENTER);
        return label;
    }

    // left aligned, so it lines up in the BoxLayout columns of this screen
    private static JLabel label(String text, int size, Color color, int style) {
        JLabel label = UiSupport.label(text, size, color, style);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }
}
