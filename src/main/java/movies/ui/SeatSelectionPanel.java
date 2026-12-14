package movies.ui;

import movies.entity.dto.SeatReservationDTO;
import movies.entity.enums.AccessibilityType;
import movies.entity.enums.SeatCategory;
import movies.entity.vo.SeatMapVO;
import movies.entity.vo.SeatVO;
import movies.entity.vo.ShowtimeVO;
import movies.service.BookingSystem;
import movies.ui.components.Theme;
import movies.ui.components.UiSupport;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JToggleButton;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicToggleButtonUI;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** select real seats from an indoor show's auditorium map, preserving its gaps and seat types */
public class SeatSelectionPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final Dimension SEAT_SIZE = new Dimension(32, 28);
    private static final Color SELECTED = new Color(240, 245, 250);
    private static final Color TAKEN = new Color(129, 138, 151);

    private final transient BookingSystem bookingSystem;
    private final transient Navigator navigator;
    private final JLabel title = UiSupport.label("Choose seats", 18, Theme.TEXT, Font.BOLD);
    private final JLabel showSummary = UiSupport.label(" ", 14, Theme.MUTED, Font.PLAIN);
    private final JPanel mapHolder = new JPanel(new BorderLayout());
    private final JLabel selection = UiSupport.label("", 14, Theme.TEXT, Font.PLAIN);
    private final JButton reserve = UiSupport.button("Checkout", Theme.ACCENT);
    private final Map<JToggleButton, SeatVO> buttons = new LinkedHashMap<>();

    private transient ShowtimeVO showtime;
    // count seat map requests, so an answer that comes back after a newer request is ignored
    private int mapRequest;

    public SeatSelectionPanel(BookingSystem bookingSystem, Navigator navigator) {
        super(new BorderLayout());
        this.bookingSystem = bookingSystem;
        this.navigator = navigator;
        setBackground(Theme.BACKGROUND);

        setBorder(new EmptyBorder(16, 20, 16, 20));
        JPanel heading = new JPanel(new BorderLayout(0, 6));
        heading.setOpaque(false);
        heading.add(title, BorderLayout.NORTH);
        heading.add(showSummary, BorderLayout.SOUTH);
        JButton back = new JButton("Back to showtimes");
        back.addActionListener(e -> navigator.showLastShowtimes());
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(0, 0, 14, 0));
        header.add(heading, BorderLayout.CENTER);
        header.add(back, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        mapHolder.setBackground(Theme.SURFACE);
        JScrollPane scroll = new JScrollPane(mapHolder);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(28);
        add(scroll, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(12, 0));
        bottom.setOpaque(false);
        bottom.setBorder(new EmptyBorder(14, 0, 0, 0));
        bottom.add(selection, BorderLayout.CENTER);
        reserve.addActionListener(e -> reserve());
        bottom.add(reserve, BorderLayout.EAST);
        add(bottom, BorderLayout.SOUTH);
        updateSelection();
    }

    public void show(ShowtimeVO showtime) {
        this.showtime = showtime;
        String movie = showtime.getMovieTitle();
        if (showtime.isDoubleFeature()) movie += " + " + showtime.getSecondMovieTitle();
        title.setText(movie);
        title.setToolTipText(movie);
        String summary = showtime.getTheaterName() + "  ·  " + showtime.getAreaName()
                + "  ·  " + UiSupport.day(showtime.getStartTime().toLocalDate())
                + "  ·  " + UiSupport.time(showtime.getStartTime());
        String format = showtime.getFormatLabel();
        if (format != null && !format.trim().isEmpty()) summary += "  ·  " + format;
        showSummary.setText(summary);
        showSummary.setToolTipText(summary);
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
            JPanel stage = new JPanel(new BorderLayout(0, 14));
            stage.setOpaque(false);
            stage.setBorder(new EmptyBorder(8, 16, 16, 16));
            stage.add(buildLegend(map), BorderLayout.NORTH);
            JPanel center = new JPanel(new GridBagLayout());
            center.setOpaque(false);
            center.add(buildGrid(map));
            stage.add(center, BorderLayout.CENTER);
            stage.add(message("White = selected     × = taken     W = wheelchair     C = companion"), BorderLayout.SOUTH);
            mapHolder.add(stage, BorderLayout.CENTER);
            if (map.getFreeSeats() == 0) {
                selection.setText("This show is sold out.");
                reserve.setText("Sold out");
            }
        }
        mapHolder.revalidate();
        mapHolder.repaint();
    }

    private static Color categoryColor(SeatCategory category) {
        switch (category) {
            case BASIC: return new Color(42, 96, 151);
            case ENHANCED: return new Color(30, 113, 106);
            case LUXURY: return new Color(112, 78, 144);
            default: throw new IllegalArgumentException("Unknown seat category");
        }
    }

    private JPanel buildLegend(SeatMapVO map) {
        JPanel legend = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 4));
        legend.setOpaque(false);
        for (SeatCategory category : SeatCategory.values()) {
            for (SeatVO seat : map.getSeats()) {
                if (seat.getCategory() != category) continue;
                String price = UiSupport.money(seat.getPriceText());
                JLabel tier = UiSupport.label(category.getDisplayName() + "   " + price, 14, Theme.TEXT, Font.BOLD);
                tier.setBackground(categoryColor(category));
                tier.setOpaque(true);
                tier.setBorder(new EmptyBorder(5, 12, 5, 12));
                tier.setToolTipText(String.join(", ", category.getFacilities()));
                legend.add(tier);
                break;
            }
        }
        return legend;
    }

    private JToggleButton seatButton(SeatVO seat) {
        String number = Integer.toString(seat.getNumber());
        switch (seat.getAccessibilityType()) {
            case WHEELCHAIR: number = "W"; break;
            case COMPANION: number = "C"; break;
            default: break;
        }
        JToggleButton button = new JToggleButton(seat.isFree() ? number : "×");
        button.setUI(new BasicToggleButtonUI());
        button.setContentAreaFilled(false);
        button.setOpaque(true);
        button.setBorder(new EmptyBorder(2, 2, 2, 2));
        UiSupport.fixSize(button, SEAT_SIZE.width, SEAT_SIZE.height);
        Color color = categoryColor(seat.getCategory());
        button.setBackground(seat.isFree() ? color : TAKEN);
        button.setForeground(Theme.TEXT);
        button.setEnabled(seat.isFree());
        String description = seat.getLabel() + " · " + seat.getCategory().getDisplayName()
                + " · " + UiSupport.money(seat.getPriceText()) + " · " + String.join(", ", seat.getCategory().getFacilities());
        if (seat.getAccessibilityType() != AccessibilityType.NONE) {
            description += " · " + seat.getAccessibilityType().getDisplayName();
        }
        if (!seat.isFree()) description += " · Taken";
        button.setToolTipText(description);
        button.getAccessibleContext().setAccessibleName(description);
        button.addActionListener(e -> {
            button.setBackground(button.isSelected() ? SELECTED : color);
            button.setForeground(button.isSelected() ? Theme.BACKGROUND : Theme.TEXT);
            updateSelection();
        });
        buttons.put(button, seat);
        return button;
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
        JLabel screen = message("SCREEN");
        screen.setAlignmentX(Component.CENTER_ALIGNMENT);
        screen.setBorder(BorderFactory.createMatteBorder(0, 0, 3, 0, Theme.MUTED));
        screen.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        grid.add(screen);
        grid.add(Box.createVerticalStrut(14));
        for (String row : map.getRows()) {
            grid.add(Box.createVerticalStrut(6));
            JPanel line = new JPanel();
            line.setLayout(new BoxLayout(line, BoxLayout.X_AXIS));
            line.setOpaque(false);
            line.setAlignmentX(Component.CENTER_ALIGNMENT);
            line.add(rowLabel(row));
            for (int number = 1; number <= map.getMaxSeatNumber(); number++) {
                if (number > 1) line.add(Box.createHorizontalStrut(number == aisleAfter + 1 ? 16 : 5));
                SeatVO seat = seatsByPlace.get(row + "-" + number);
                if (seat == null) {
                    line.add(Box.createRigidArea(SEAT_SIZE));
                } else {
                    line.add(seatButton(seat));
                }
            }
            line.add(rowLabel(row));
            line.setMaximumSize(new Dimension(Integer.MAX_VALUE, SEAT_SIZE.height));
            grid.add(line);
        }
        return grid;
    }

    private List<SeatVO> selectedSeats() {
        List<SeatVO> seats = new ArrayList<>();
        for (Map.Entry<JToggleButton, SeatVO> entry : buttons.entrySet()) {
            if (entry.getKey().isSelected()) {
                seats.add(entry.getValue());
            }
        }
        return seats;
    }

    // show the picked seats and their total. The button only works for a show that is still on sale
    private void updateSelection() {
        List<SeatVO> picked = selectedSeats();
        selection.setToolTipText(null);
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
        selection.setToolTipText(selection.getText());
        if (showtime != null && showtime.isSellable()) {
            setReserveButton("Checkout  ·  " + UiSupport.money(total), true);
        } else {
            setReserveButton("Booking unavailable", false);
        }
    }

    // the button is blue only while it can be clicked
    private void setReserveButton(String text, boolean enabled) {
        reserve.setText(text);
        reserve.setEnabled(enabled);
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
        JLabel label = UiSupport.label(row, 12, Theme.MUTED, Font.BOLD);
        label.setHorizontalAlignment(JLabel.CENTER);
        UiSupport.fixSize(label, 22, SEAT_SIZE.height);
        return label;
    }

    private static JLabel message(String text) {
        JLabel label = UiSupport.label(text, 14, Theme.MUTED, Font.PLAIN);
        label.setHorizontalAlignment(JLabel.CENTER);
        return label;
    }
}
