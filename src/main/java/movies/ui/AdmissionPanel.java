package movies.ui;

import movies.entity.dto.AdmissionReservationDTO;
import movies.entity.vo.ShowtimeVO;
import movies.service.BookingSystem;
import movies.ui.components.Theme;
import movies.ui.components.UiSupport;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.math.BigDecimal;

/** general admission for an outdoor double feature: capacity is shared by both shows */
public class AdmissionPanel extends JPanel {
    private static final int MAX_PER_BOOKING = 10;

    private final BookingSystem bookingSystem;
    private final Navigator navigator;
    private final JPanel info = new JPanel();
    private final JLabel availability = UiSupport.label(" ", 14, Theme.MUTED, Font.PLAIN);
    private final JLabel quantity = UiSupport.label("1", 18, Theme.TEXT, Font.BOLD);
    private final JLabel total = UiSupport.label("$0.00", 18, Theme.TEXT, Font.BOLD);
    private final JButton minus = UiSupport.button("−", new Color(51, 55, 63));
    private final JButton plus = UiSupport.button("+", new Color(51, 55, 63));
    private final JButton reserve = UiSupport.button("Continue to checkout", Theme.ACCENT);
    private ShowtimeVO showtime;
    private int capacityRequest;
    private int remaining;
    private int count = 1;

    public AdmissionPanel(BookingSystem bookingSystem, Navigator navigator) {
        super(new BorderLayout());
        this.bookingSystem = bookingSystem;
        this.navigator = navigator;
        setBackground(Theme.BACKGROUND);
        add(UiSupport.backBar("Back to showtimes", navigator::showLastShowtimes), BorderLayout.NORTH);

        JPanel order = UiSupport.card();
        order.add(availability);
        order.add(Box.createVerticalStrut(12));
        order.add(UiSupport.row(12, UiSupport.label("People", 14, Theme.TEXT, Font.PLAIN), minus, quantity, plus));
        order.add(Box.createVerticalStrut(12));
        order.add(UiSupport.row(12, UiSupport.label("Total", 14, Theme.MUTED, Font.PLAIN), total));
        order.add(Box.createVerticalStrut(12));
        order.add(reserve);
        minus.addActionListener(e -> changeCount(-1));
        plus.addActionListener(e -> changeCount(1));
        reserve.addActionListener(e -> reserve());

        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setOpaque(false);
        JPanel content = new JPanel(new BorderLayout(20, 0));
        content.setOpaque(false);
        content.setBorder(new EmptyBorder(20, 24, 20, 24));
        content.add(info, BorderLayout.CENTER);
        content.add(order, BorderLayout.EAST);
        add(UiSupport.scroll(content), BorderLayout.CENTER);
        updateControls();
    }

    public void show(ShowtimeVO showtime) {
        this.showtime = showtime;
        info.removeAll();
        info.add(UiSupport.label(showtime.getTheaterName() + "  ·  " + showtime.getAreaName(), 16, Theme.TEXT, Font.BOLD));
        info.add(Box.createVerticalStrut(6));
        info.add(UiSupport.label(UiSupport.day(showtime.getStartTime().toLocalDate()), 14, Theme.MUTED, Font.PLAIN));
        info.add(Box.createVerticalStrut(12));
        info.add(UiSupport.wrapped(UiSupport.time(showtime.getStartTime()) + "   " + showtime.getMovieTitle(), 345, 15, Theme.TEXT, Font.BOLD));
        if (showtime.isDoubleFeature()) {
            info.add(Box.createVerticalStrut(6));
            info.add(UiSupport.wrapped(UiSupport.time(showtime.getSecondStartTime()) + "   " + showtime.getSecondMovieTitle(), 345, 15, Theme.TEXT, Font.BOLD));
        }
        info.add(Box.createVerticalStrut(12));
        info.add(UiSupport.wrapped("One ticket covers both movies. Seating is first come, first served.", 345, 14, Theme.MUTED, Font.PLAIN));
        info.revalidate();
        info.repaint();
        refresh();
    }

    public void refresh() {
        if (showtime == null) return;
        remaining = 0;
        count = 1;
        availability.setText("Loading availability…");
        availability.setForeground(Theme.MUTED);
        updateControls();
        int request = ++capacityRequest;
        String showId = showtime.getShowId();
        MovieUiWork.run(this, () -> bookingSystem.getRemainingCapacity(showId), available -> {
            if (request != capacityRequest) return; // a newer request is on its way
            remaining = available == null ? 0 : Math.max(available, 0);
            availability.setText(available == null ? "Could not load availability." : remaining == 0 ? "Sold out for this double feature." : remaining + " admission" + (remaining == 1 ? "" : "s") + " left");
            availability.setForeground(remaining == 0 ? new Color(239, 143, 134) : Theme.MUTED);
            updateControls();
        });
    }

    private void changeCount(int change) {
        count = Math.max(1, Math.min(Math.min(remaining, MAX_PER_BOOKING), count + change));
        updateControls();
    }

    private void updateControls() {
        quantity.setText(Integer.toString(count));
        minus.setEnabled(count > 1);
        plus.setEnabled(count < Math.min(remaining, MAX_PER_BOOKING));
        total.setText(showtime == null ? "$0.00" : UiSupport.money(new BigDecimal(showtime.getPriceText()).multiply(BigDecimal.valueOf(count))));
        reserve.setEnabled(showtime != null && remaining > 0 && showtime.isSellable());
    }

    private void reserve() {
        AdmissionReservationDTO dto = new AdmissionReservationDTO();
        dto.setCustomerId(navigator.getCurrentCustomerId());
        dto.setShowId(showtime.getShowId());
        dto.setAdmissionCount(count);
        reserve.setEnabled(false);
        MovieUiWork.run(this, () -> bookingSystem.reserveAdmission(dto), booking -> {
            if (booking != null) navigator.showCheckout(booking);
            refresh();
        });
    }
}
