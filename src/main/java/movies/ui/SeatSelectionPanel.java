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
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Picks seats on an indoor show's seat map. The map keeps the auditorium's gaps, and each seat's color shows its type. */
public class SeatSelectionPanel extends JPanel {
    private final BookingSystem bookingSystem;
    private final Navigator navigator;
    private final JLabel title = UiSupport.label(" ", 23, Theme.TEXT, Font.BOLD);
    private final JLabel summary = UiSupport.label(" ", 14, Theme.MUTED, Font.PLAIN);
    private final JPanel map = new JPanel();
    private final JLabel selection = UiSupport.label(" ", 14, Theme.TEXT, Font.PLAIN);
    private final JButton reserve = UiSupport.button(" ", Theme.ACCENT);
    private final List<SeatButton> buttons = new ArrayList<>();
    private ShowtimeVO showtime;
    private int mapRequest;

    public SeatSelectionPanel(BookingSystem bookingSystem, Navigator navigator) {
        super(new BorderLayout());
        this.bookingSystem = bookingSystem;
        this.navigator = navigator;
        setBackground(Theme.BACKGROUND);
        add(UiSupport.backBar("Back to showtimes", navigator::showLastShowtimes), BorderLayout.NORTH);

        map.setLayout(new BoxLayout(map, BoxLayout.Y_AXIS));
        map.setOpaque(false);
        map.setAlignmentX(LEFT_ALIGNMENT);
        JPanel page = new JPanel();
        page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));
        page.setBackground(Theme.BACKGROUND);
        page.setBorder(new EmptyBorder(24, 32, 28, 32));
        page.add(title);
        page.add(Box.createVerticalStrut(6));
        page.add(summary);
        page.add(Box.createVerticalStrut(26));
        page.add(map);
        add(UiSupport.scroll(page), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(20, 0));
        bottom.setBackground(Theme.TOOLBAR);
        bottom.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(47, 49, 54)), new EmptyBorder(14, 28, 14, 28)));
        bottom.add(selection, BorderLayout.CENTER);
        bottom.add(reserve, BorderLayout.EAST);
        reserve.addActionListener(e -> reserve());
        add(bottom, BorderLayout.SOUTH);
    }

    public void show(ShowtimeVO showtime) {
        this.showtime = showtime;
        String format = showtime.getFormatLabel() == null || showtime.getFormatLabel().isBlank() ? "" : "  ·  " + showtime.getFormatLabel();
        title.setText(showtime.getMovieTitle() + (showtime.isDoubleFeature() ? "  +  " + showtime.getSecondMovieTitle() : ""));
        summary.setText(showtime.getTheaterName() + "  ·  " + showtime.getAreaName() + "  ·  " + UiSupport.day(showtime.getStartTime().toLocalDate()) + "  ·  " + UiSupport.time(showtime.getStartTime()) + format);
        refresh();
    }

    // Reloads the map, so seats someone else took in the meantime show as taken.
    public void refresh() {
        if (showtime == null) return;
        showMap(null, "Loading seats…");
        String showId = showtime.getShowId();
        int request = ++mapRequest;
        MovieUiWork.run(this, () -> bookingSystem.getSeatMap(showId), seatMap -> {
            if (request == mapRequest) showMap(seatMap, "Could not load the seats. Go back and try again.");
        });
    }

    // Shows the key, the screen and the seats; without a map it shows the message instead.
    private void showMap(SeatMapVO seatMap, String message) {
        map.removeAll();
        buttons.clear();
        if (seatMap == null) {
            map.add(UiSupport.label(message, 14, Theme.MUTED, Font.PLAIN));
        } else {
            JPanel seats = seats(seatMap);
            JLabel screen = UiSupport.label("SCREEN", 11, Theme.MUTED, Font.BOLD);
            screen.setHorizontalAlignment(JLabel.CENTER);
            screen.setVerticalAlignment(JLabel.BOTTOM);
            screen.setBorder(BorderFactory.createMatteBorder(8, 0, 0, 0, new Color(214, 218, 226)));
            UiSupport.fixSize(screen, seats.getPreferredSize().width, 30);
            map.add(legend(seatMap));
            map.add(Box.createVerticalStrut(32));
            map.add(screen);
            map.add(Box.createVerticalStrut(24));
            map.add(seats);
        }
        map.revalidate();
        map.repaint();
        updateSelection();
        if (seatMap != null && seatMap.getFreeSeats() == 0) {
            selection.setText("This show is sold out.");
            reserve.setText("Sold out");
        }
    }

    // Row letters at both ends, an aisle down the middle, and an empty cell where the auditorium has no seat.
    private JPanel seats(SeatMapVO seatMap) {
        Map<String, SeatVO> byPlace = new HashMap<>();
        for (SeatVO seat : seatMap.getSeats()) byPlace.put(seat.getRow() + "-" + seat.getNumber(), seat);
        int aisleAfter = Math.max(1, seatMap.getMaxSeatNumber() / 2);
        JPanel seats = new JPanel(new GridLayout(0, seatMap.getMaxSeatNumber() + 3, 6, 8));
        seats.setOpaque(false);
        for (String row : seatMap.getRows()) {
            seats.add(rowLabel(row));
            for (int number = 1; number <= seatMap.getMaxSeatNumber(); number++) {
                SeatVO seat = byPlace.get(row + "-" + number);
                if (seat == null) {
                    seats.add(new JLabel());
                } else {
                    SeatButton button = new SeatButton(seat);
                    button.addActionListener(e -> updateSelection());
                    buttons.add(button);
                    seats.add(button);
                }
                if (number == aisleAfter) seats.add(new JLabel());
            }
            seats.add(rowLabel(row));
        }
        seats.setMaximumSize(seats.getPreferredSize());
        seats.setAlignmentX(LEFT_ALIGNMENT);
        return seats;
    }

    // The price and comfort of each seat type in this auditorium, then what the marks on a seat mean.
    private static JPanel legend(SeatMapVO seatMap) {
        Map<SeatCategory, String> prices = new EnumMap<>(SeatCategory.class);
        for (SeatVO seat : seatMap.getSeats()) prices.putIfAbsent(seat.getCategory(), seat.getPriceText());
        JPanel legend = new JPanel();
        legend.setLayout(new BoxLayout(legend, BoxLayout.Y_AXIS));
        legend.setOpaque(false);
        legend.setAlignmentX(LEFT_ALIGNMENT);
        legend.add(UiSupport.row(40, prices.entrySet().stream().map(price -> seatType(price.getKey(), price.getValue())).toArray(Component[]::new)));
        legend.add(Box.createVerticalStrut(18));
        Color plain = new Color(80, 85, 95);
        legend.add(UiSupport.row(24, key(SeatButton.SELECTED, "✓", "Selected"), key(SeatButton.TAKEN, "×", "Taken"), key(plain, "W", "Wheelchair space"), key(plain, "C", "Companion seat")));
        return legend;
    }

    private static JPanel seatType(SeatCategory category, String price) {
        JPanel type = new JPanel();
        type.setLayout(new BoxLayout(type, BoxLayout.Y_AXIS));
        type.setOpaque(false);
        type.add(key(SeatButton.categoryColor(category), "", category.getDisplayName() + "  " + UiSupport.money(price)));
        JLabel comfort = UiSupport.label(String.join(" · ", category.getFacilities()), 12, Theme.MUTED, Font.PLAIN);
        // Starts under the name, past the colored square.
        comfort.setBorder(new EmptyBorder(4, 26, 0, 0));
        type.add(comfort);
        return type;
    }

    // A small colored square, like a seat, with its meaning next to it.
    private static Box key(Color color, String mark, String text) {
        JLabel swatch = UiSupport.label(mark, 10, Theme.TEXT, Font.BOLD);
        swatch.setHorizontalAlignment(JLabel.CENTER);
        swatch.setOpaque(true);
        swatch.setBackground(color);
        UiSupport.fixSize(swatch, 18, 18);
        return UiSupport.row(8, swatch, UiSupport.label(text, 13, Theme.TEXT, Font.PLAIN));
    }

    private static JLabel rowLabel(String row) {
        JLabel label = UiSupport.label(row, 12, Theme.MUTED, Font.BOLD);
        label.setHorizontalAlignment(JLabel.CENTER);
        return label;
    }

    private List<SeatVO> selectedSeats() {
        return buttons.stream().filter(SeatButton::isSelected).map(SeatButton::getSeat).toList();
    }

    private void updateSelection() {
        List<SeatVO> picked = selectedSeats();
        BigDecimal total = picked.stream().map(seat -> new BigDecimal(seat.getPriceText())).reduce(BigDecimal.ZERO, BigDecimal::add);
        boolean sellable = showtime != null && showtime.isSellable();
        selection.setText(picked.isEmpty() ? "Choose your seats above." : picked.size() + " seat" + (picked.size() == 1 ? "" : "s") + "  ·  " + String.join(", ", picked.stream().map(SeatVO::getLabel).toList()));
        reserve.setText(picked.isEmpty() ? "Select seats to continue" : sellable ? "Continue to checkout · " + UiSupport.money(total) + "  →" : "Booking unavailable");
        reserve.setEnabled(!picked.isEmpty() && sellable);
    }

    private void reserve() {
        SeatReservationDTO dto = new SeatReservationDTO();
        dto.setCustomerId(navigator.getCurrentCustomerId());
        dto.setShowId(showtime.getShowId());
        dto.setSeatIds(selectedSeats().stream().map(SeatVO::getSeatId).toList());
        reserve.setEnabled(false);
        reserve.setText("Continuing…");
        MovieUiWork.run(this, () -> bookingSystem.reserveSeats(dto), booking -> {
            if (booking != null) navigator.showCheckout(booking);
            // Opened as a dialog, the panel is closed by now and has nothing to reload.
            if (isDisplayable()) refresh();
        });
    }
}
