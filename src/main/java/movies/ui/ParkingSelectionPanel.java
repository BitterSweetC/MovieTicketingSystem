package movies.ui;

import movies.entity.dto.ParkingReservationDTO;
import movies.entity.vo.ParkingSpaceVO;
import movies.entity.vo.ShowtimeVO;
import movies.exception.BookingException;
import movies.service.BookingSystem;
import movies.ui.components.ParkingLotView;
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
import java.awt.Dimension;
import java.awt.Font;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** drive-in tickets are sold per car; a free parking space is assigned to each car on reservation */
public class ParkingSelectionPanel extends JPanel {
    private static final int MAX_CARS = 10;

    private final BookingSystem bookingSystem;
    private final Navigator navigator;
    private final JPanel info = new JPanel();
    private final JLabel availability = UiSupport.label(" ", 14, Theme.MUTED, Font.PLAIN);
    private final JLabel quantity = UiSupport.label("1", 18, Theme.TEXT, Font.BOLD);
    private final JLabel total = UiSupport.label("$0.00", 30, Theme.TEXT, Font.BOLD);
    private final JButton minus = UiSupport.button("−", new Color(51, 55, 63));
    private final JButton plus = UiSupport.button("+", new Color(51, 55, 63));
    private final JButton reserve = UiSupport.button("Continue to checkout  →", Theme.ACCENT);
    private final ParkingLotView lot = new ParkingLotView();
    private ShowtimeVO showtime;
    private int mapRequest;
    private int available;
    private int cars = 1;

    public ParkingSelectionPanel(BookingSystem bookingSystem, Navigator navigator) {
        super(new BorderLayout());
        this.bookingSystem = bookingSystem;
        this.navigator = navigator;
        setBackground(Theme.BACKGROUND);
        add(UiSupport.backBar("Back to showtimes", navigator::showLastShowtimes), BorderLayout.NORTH);

        JPanel order = UiSupport.card();
        order.add(UiSupport.label("Car tickets", 23, Theme.TEXT, Font.BOLD));
        order.add(Box.createVerticalStrut(8));
        order.add(availability);
        order.add(Box.createVerticalStrut(30));
        order.add(UiSupport.label("NUMBER OF CARS", 12, Theme.MUTED, Font.BOLD));
        order.add(Box.createVerticalStrut(10));
        order.add(UiSupport.row(14, minus, quantity, plus));
        order.add(Box.createVerticalStrut(30));
        order.add(UiSupport.label("TOTAL FOR BOTH MOVIES", 12, Theme.MUTED, Font.BOLD));
        order.add(Box.createVerticalStrut(8));
        order.add(total);
        order.add(Box.createVerticalStrut(30));
        reserve.setMaximumSize(new Dimension(Integer.MAX_VALUE, reserve.getPreferredSize().height));
        order.add(reserve);
        order.setPreferredSize(new Dimension(360, order.getPreferredSize().height));
        minus.addActionListener(e -> changeCars(-1));
        plus.addActionListener(e -> changeCars(1));
        reserve.addActionListener(e -> reserve());

        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setOpaque(false);
        JPanel columns = new JPanel(new BorderLayout(40, 0));
        columns.setOpaque(false);
        columns.setAlignmentX(LEFT_ALIGNMENT);
        columns.add(info, BorderLayout.CENTER);
        columns.add(order, BorderLayout.EAST);

        JPanel page = new JPanel();
        page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));
        page.setBackground(Theme.BACKGROUND);
        page.setBorder(new EmptyBorder(36, 48, 36, 48));
        page.add(columns);
        page.add(Box.createVerticalStrut(44));
        page.add(UiSupport.label("THE PARKING AREA", 23, Theme.TEXT, Font.BOLD));
        page.add(Box.createVerticalStrut(8));
        page.add(UiSupport.label("Spaces face the screen. The highlighted spaces are the ones your cars will get.", 15, Theme.MUTED, Font.PLAIN));
        page.add(Box.createVerticalStrut(24));
        page.add(lot);
        add(UiSupport.scroll(page), BorderLayout.CENTER);
        updateControls();
    }

    public void show(ShowtimeVO showtime) {
        this.showtime = showtime;
        JLabel first = UiSupport.poster(showtime.getPosterFile(), 110, 162);
        String titles = showtime.getMovieTitle() + (showtime.isDoubleFeature() ? "  +  " + showtime.getSecondMovieTitle() : "");
        String times = UiSupport.time(showtime.getStartTime()) + (showtime.isDoubleFeature() ? " / " + UiSupport.time(showtime.getSecondStartTime()) : "");
        info.removeAll();
        info.add(showtime.isDoubleFeature() ? UiSupport.row(12, first, UiSupport.poster(showtime.getSecondPosterFile(), 110, 162)) : first);
        info.add(Box.createVerticalStrut(24));
        info.add(UiSupport.label(showtime.getTheaterName(), 16, Theme.ACCENT, Font.BOLD));
        info.add(Box.createVerticalStrut(12));
        info.add(UiSupport.wrapped(titles, 400, 30, Theme.TEXT, Font.BOLD));
        info.add(Box.createVerticalStrut(10));
        info.add(UiSupport.label(UiSupport.day(showtime.getStartTime().toLocalDate()) + "  ·  " + showtime.getAreaName() + "  ·  " + times, 15, Theme.MUTED, Font.PLAIN));
        info.add(Box.createVerticalStrut(28));
        info.add(UiSupport.label("One ticket covers both movies for one car. Passengers are included.", 15, Theme.TEXT, Font.PLAIN));
        info.add(Box.createVerticalStrut(6));
        info.add(UiSupport.label("A free space is assigned to each car when you continue.", 13, Theme.MUTED, Font.PLAIN));
        info.revalidate();
        info.repaint();
        refresh();
    }

    public void refresh() {
        if (showtime == null) return;
        cars = 1;
        available = 0;
        availability.setText("Loading availability…");
        availability.setForeground(Theme.MUTED);
        lot.showLoading();
        updateControls();
        String showId = showtime.getShowId();
        int request = ++mapRequest;
        MovieUiWork.run(this, () -> bookingSystem.getParkingMap(showId), spaces -> {
            if (request != mapRequest) return; // a newer request is on its way
            available = 0;
            if (spaces != null) {
                for (ParkingSpaceVO space : spaces) {
                    if (space.isFree()) {
                        available++;
                    }
                }
                if (available == 0) {
                    availability.setText("Sold out for this double feature.");
                } else {
                    availability.setText(available + (available == 1 ? " car space left" : " car spaces left"));
                }
            } else {
                availability.setText("Could not load parking availability.");
            }
            availability.setForeground(available == 0 ? new Color(239, 143, 134) : Theme.MUTED);
            lot.setSpaces(spaces, cars);
            updateControls();
        });
    }

    private void changeCars(int delta) {
        cars = Math.max(1, Math.min(Math.min(available, MAX_CARS), cars + delta));
        lot.setCars(cars);
        updateControls();
    }

    private void updateControls() {
        quantity.setText(Integer.toString(cars));
        minus.setEnabled(cars > 1);
        plus.setEnabled(cars < Math.min(available, MAX_CARS));
        total.setText(showtime == null ? "$0.00" : UiSupport.money(new BigDecimal(showtime.getPriceText()).multiply(BigDecimal.valueOf(cars))));
        reserve.setEnabled(showtime != null && available > 0 && showtime.isSellable());
    }

    private void reserve() {
        reserve.setEnabled(false);
        String showId = showtime.getShowId();
        int requestedCars = cars;
        String customerId = navigator.getCurrentCustomerId();
        MovieUiWork.run(this, () -> {
            // refresh at the moment of booking; the booking service must also recheck in its transaction
            List<String> freeIds = new ArrayList<>();
            for (ParkingSpaceVO space : bookingSystem.getParkingMap(showId)) {
                if (freeIds.size() == requestedCars) {
                    break;
                }
                if (space.isFree()) {
                    freeIds.add(space.getSpaceId());
                }
            }
            if (freeIds.size() < requestedCars) {
                throw new BookingException("Not enough parking spaces remain. Please choose fewer cars.");
            }
            ParkingReservationDTO dto = new ParkingReservationDTO();
            dto.setCustomerId(customerId);
            dto.setShowId(showId);
            dto.setSpaceIds(freeIds);
            return bookingSystem.reserveParkingSpaces(dto);
        }, booking -> {
            if (booking != null) navigator.showCheckout(booking);
            refresh();
        });
    }
}
