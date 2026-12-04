package movies.ui;

import movies.entity.dto.ParkingReservationDTO;
import movies.entity.vo.ParkingSpaceVO;
import movies.entity.vo.ShowtimeVO;
import movies.exception.BookingException;
import movies.service.BookingSystem;
import movies.ui.components.UiSupport;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.ScrollPaneConstants;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;
import java.math.BigDecimal;
import java.util.List;

/** Drive-in tickets are sold per car; a free parking space is assigned on reservation. */
public class ParkingSelectionPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final int MAX_CARS = 10;
    private static final Color BACKGROUND = new Color(17, 18, 21);
    private static final Color SURFACE = new Color(33, 35, 40);
    private static final Color WHITE = new Color(247, 248, 250);
    private static final Color MUTED = new Color(178, 183, 193);
    private static final Color CORAL = new Color(247, 112, 129);

    private final transient BookingSystem bookingSystem;
    private final transient Navigator navigator;
    private final JLabel theater = label("Drive-in", 31, WHITE, Font.BOLD);
    private final JTextArea feature = text("", 23, WHITE, Font.BOLD, 880);
    private final JLabel when = label(" ", 15, MUTED, Font.PLAIN);
    private final JTextArea selectedFeature = text("", 16, WHITE, Font.BOLD, 340);
    private final JLabel selectedTime = label(" ", 14, WHITE, Font.PLAIN);
    private final JLabel availability = label("Loading availability…", 14, MUTED, Font.PLAIN);
    private final JLabel quantity = label("1", 20, WHITE, Font.BOLD);
    private final JLabel total = label("$0.00", 28, WHITE, Font.BOLD);
    private final JButton minus = stepButton("−");
    private final JButton plus = stepButton("+");
    private final JButton reserve = new JButton("Continue to checkout  →");

    private transient ShowtimeVO showtime;
    private int mapRequest;
    private int available;
    private int cars = 1;

    public ParkingSelectionPanel(BookingSystem bookingSystem, Navigator navigator) {
        super(new BorderLayout());
        this.bookingSystem = bookingSystem;
        this.navigator = navigator;
        setBackground(BACKGROUND);

        JPanel navigation = new JPanel(new BorderLayout());
        navigation.setBackground(BACKGROUND);
        navigation.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(50, 52, 58)),
                new EmptyBorder(18, 30, 18, 30)));
        JButton back = new JButton("←  Back to showtimes");
        back.setContentAreaFilled(false);
        back.setFocusPainted(false);
        back.setForeground(WHITE);
        back.setFont(back.getFont().deriveFont(Font.BOLD, 14f));
        back.setBorder(null);
        back.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        back.addActionListener(e -> navigator.showLastShowtimes());
        navigation.add(back, BorderLayout.WEST);
        navigation.add(label("DRIVE-IN · PER CAR", 12, MUTED, Font.BOLD), BorderLayout.EAST);
        add(navigation, BorderLayout.NORTH);

        JPanel page = new JPanel();
        page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));
        page.setBackground(BACKGROUND);
        page.setPreferredSize(new Dimension(1030, 755));
        page.setMinimumSize(new Dimension(1030, 755));
        page.add(hero());
        page.add(Box.createVerticalStrut(26));
        page.add(detailsAndTickets());

        JPanel centered = new JPanel(new GridBagLayout());
        centered.setBackground(BACKGROUND);
        centered.setBorder(new EmptyBorder(24, 24, 24, 24));
        GridBagConstraints atTop = new GridBagConstraints();
        atTop.anchor = GridBagConstraints.NORTH;
        atTop.weighty = 1;
        centered.add(page, atTop);
        JScrollPane scroll = new JScrollPane(centered,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(BACKGROUND);
        BrowsePanel.darkScrollBar(scroll.getVerticalScrollBar(), JScrollBar.VERTICAL);
        BrowsePanel.darkScrollBar(scroll.getHorizontalScrollBar(), JScrollBar.HORIZONTAL);
        scroll.getVerticalScrollBar().setUnitIncrement(26);
        add(scroll, BorderLayout.CENTER);

        minus.addActionListener(e -> changeCars(-1));
        plus.addActionListener(e -> changeCars(1));
        reserve.addActionListener(e -> reserve());
        updateControls();
    }

    private JPanel hero() {
        JPanel hero = new JPanel() {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setPaint(new GradientPaint(0, 0, new Color(48, 37, 43),
                        getWidth(), getHeight(), new Color(26, 31, 39)));
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g.dispose();
                super.paintComponent(graphics);
            }
        };
        hero.setOpaque(false);
        hero.setLayout(new BoxLayout(hero, BoxLayout.Y_AXIS));
        hero.setBorder(new EmptyBorder(30, 36, 30, 36));
        hero.setPreferredSize(new Dimension(1030, 266));
        hero.setMinimumSize(new Dimension(1030, 266));
        hero.setMaximumSize(new Dimension(1030, 266));
        hero.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel eyebrow = label("MOVIE NIGHT UNDER THE STARS", 12, CORAL, Font.BOLD);
        eyebrow.setAlignmentX(Component.LEFT_ALIGNMENT);
        hero.add(eyebrow);
        hero.add(Box.createVerticalStrut(14));
        theater.setAlignmentX(Component.LEFT_ALIGNMENT);
        hero.add(theater);
        hero.add(Box.createVerticalStrut(15));
        feature.setAlignmentX(Component.LEFT_ALIGNMENT);
        hero.add(feature);
        hero.add(Box.createVerticalStrut(13));
        when.setAlignmentX(Component.LEFT_ALIGNMENT);
        hero.add(when);
        return hero;
    }

    private JPanel detailsAndTickets() {
        JPanel columns = new JPanel(new BorderLayout(35, 0));
        columns.setOpaque(false);
        columns.setPreferredSize(new Dimension(1030, 462));
        columns.setMinimumSize(new Dimension(1030, 462));
        columns.setMaximumSize(new Dimension(1030, 462));
        columns.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel about = new JPanel();
        about.setOpaque(false);
        about.setLayout(new BoxLayout(about, BoxLayout.Y_AXIS));
        about.setBorder(new EmptyBorder(16, 12, 0, 0));
        about.add(left(label("ABOUT THE EXPERIENCE", 23, WHITE, Font.BOLD)));
        about.add(Box.createVerticalStrut(21));
        about.add(left(label("A double feature from your car", 20, WHITE, Font.BOLD)));
        about.add(Box.createVerticalStrut(14));
        about.add(left(text("One car ticket covers both movies on this screen. "
                + "Choose how many cars are coming; passengers are not counted separately.",
                15, MUTED, Font.PLAIN, 500)));
        about.add(Box.createVerticalStrut(29));
        about.add(left(label("HOW PARKING WORKS", 13, CORAL, Font.BOLD)));
        about.add(Box.createVerticalStrut(12));
        about.add(left(text("Available parking spaces are counted across both movies. "
                + "A space is assigned automatically for each car when you continue.",
                15, MUTED, Font.PLAIN, 500)));
        about.add(Box.createVerticalStrut(28));
        about.add(left(label("Showtime already selected", 14, WHITE, Font.BOLD)));
        about.add(Box.createVerticalStrut(8));
        JButton change = new JButton("Choose another showtime  →");
        change.setContentAreaFilled(false);
        change.setFocusPainted(false);
        change.setBorder(null);
        change.setForeground(CORAL);
        change.setFont(change.getFont().deriveFont(Font.BOLD, 14f));
        change.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        change.addActionListener(e -> navigator.showLastShowtimes());
        about.add(left(change));
        columns.add(about, BorderLayout.CENTER);

        JPanel booking = new JPanel();
        booking.setLayout(new BoxLayout(booking, BoxLayout.Y_AXIS));
        booking.setBackground(SURFACE);
        booking.setBorder(new EmptyBorder(24, 24, 24, 24));
        booking.setPreferredSize(new Dimension(438, 462));
        booking.add(left(label("CHECK AVAILABILITY", 21, WHITE, Font.BOLD)));
        booking.add(Box.createVerticalStrut(18));
        JPanel event = new JPanel();
        event.setLayout(new BoxLayout(event, BoxLayout.Y_AXIS));
        event.setBackground(new Color(67, 47, 54));
        event.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(133, 75, 87), 1, true),
                new EmptyBorder(13, 14, 13, 14)));
        event.setAlignmentX(Component.LEFT_ALIGNMENT);
        event.setMinimumSize(new Dimension(390, 102));
        event.setPreferredSize(new Dimension(390, 102));
        event.setMaximumSize(new Dimension(Integer.MAX_VALUE, 102));
        selectedFeature.setAlignmentX(Component.LEFT_ALIGNMENT);
        selectedFeature.setMinimumSize(new Dimension(340, 44));
        selectedFeature.setPreferredSize(new Dimension(340, 44));
        selectedFeature.setMaximumSize(new Dimension(340, 44));
        event.add(selectedFeature);
        event.add(Box.createVerticalStrut(7));
        selectedTime.setAlignmentX(Component.LEFT_ALIGNMENT);
        event.add(selectedTime);
        booking.add(event);
        booking.add(Box.createVerticalStrut(15));
        availability.setAlignmentX(Component.LEFT_ALIGNMENT);
        booking.add(availability);
        booking.add(Box.createVerticalStrut(23));
        booking.add(left(label("CAR TICKETS", 12, MUTED, Font.BOLD)));
        booking.add(Box.createVerticalStrut(8));
        JPanel count = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        count.setOpaque(false);
        count.setAlignmentX(Component.LEFT_ALIGNMENT);
        quantity.setPreferredSize(new Dimension(35, 36));
        quantity.setHorizontalAlignment(JLabel.CENTER);
        count.add(minus);
        count.add(quantity);
        count.add(plus);
        booking.add(count);
        booking.add(Box.createVerticalStrut(22));
        booking.add(left(label("TOTAL · BOTH MOVIES", 12, MUTED, Font.BOLD)));
        booking.add(Box.createVerticalStrut(6));
        total.setAlignmentX(Component.LEFT_ALIGNMENT);
        booking.add(total);
        booking.add(Box.createVerticalGlue());
        reserve.setForeground(WHITE);
        reserve.setBackground(CORAL);
        reserve.setFont(reserve.getFont().deriveFont(Font.BOLD, 15f));
        reserve.setFocusPainted(false);
        reserve.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        reserve.setBorder(new EmptyBorder(13, 18, 13, 18));
        reserve.setAlignmentX(Component.LEFT_ALIGNMENT);
        reserve.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        booking.add(reserve);
        columns.add(booking, BorderLayout.EAST);
        return columns;
    }

    public void show(ShowtimeVO showtime) {
        this.showtime = showtime;
        theater.setText(showtime.getTheaterName());
        String title = showtime.getMovieTitle()
                + (showtime.isDoubleFeature() ? "  +  " + showtime.getSecondMovieTitle() : "");
        setText(feature, title, 880);
        setText(selectedFeature, title, 340);
        selectedFeature.setMinimumSize(new Dimension(340, 44));
        selectedFeature.setPreferredSize(new Dimension(340, 44));
        selectedFeature.setMaximumSize(new Dimension(340, 44));
        String time = UiSupport.day(showtime.getStartTime().toLocalDate()) + "  ·  "
                + showtime.getAreaName() + "  ·  " + UiSupport.time(showtime.getStartTime())
                + (showtime.isDoubleFeature() ? " / " + UiSupport.time(showtime.getSecondStartTime()) : "");
        when.setText(time);
        selectedTime.setText(UiSupport.day(showtime.getStartTime().toLocalDate()) + "  ·  "
                + UiSupport.time(showtime.getStartTime()));
        refresh();
    }

    public void refresh() {
        if (showtime == null) return;
        cars = 1;
        available = 0;
        availability.setText("Loading availability…");
        availability.setForeground(MUTED);
        updateControls();
        String showId = showtime.getShowId();
        int request = ++mapRequest;
        MovieUiWork.run(this, () -> bookingSystem.getParkingMap(showId), spaces -> {
            if (request != mapRequest) return;
            available = spaces == null ? 0 : (int) spaces.stream().filter(ParkingSpaceVO::isFree).count();
            availability.setText(spaces == null ? "Could not load parking availability."
                    : available == 0 ? "Sold out for this double feature."
                    : available + " car space" + (available == 1 ? "" : "s") + " left");
            availability.setForeground(available == 0 ? new Color(239, 143, 134) : MUTED);
            updateControls();
        });
    }

    private void changeCars(int delta) {
        cars = Math.max(1, Math.min(Math.min(available, MAX_CARS), cars + delta));
        updateControls();
    }

    private void updateControls() {
        quantity.setText(Integer.toString(cars));
        minus.setEnabled(available > 0 && cars > 1);
        plus.setEnabled(available > 0 && cars < Math.min(available, MAX_CARS));
        total.setText(showtime == null ? "$0.00" : UiSupport.money(
                new BigDecimal(showtime.getPriceText()).multiply(BigDecimal.valueOf(cars))));
        reserve.setEnabled(showtime != null && available > 0 && showtime.isSellable());
    }

    private void reserve() {
        if (!reserve.isEnabled()) return;
        reserve.setEnabled(false);
        String showId = showtime.getShowId();
        int requestedCars = cars;
        String customerId = navigator.getCurrentCustomerId();
        MovieUiWork.run(this, () -> {
            // Refresh at the moment of booking; the booking service must also recheck in its transaction.
            List<String> freeIds = bookingSystem.getParkingMap(showId).stream()
                    .filter(ParkingSpaceVO::isFree).limit(requestedCars)
                    .map(ParkingSpaceVO::getSpaceId).toList();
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

    private static JLabel label(String value, int size, Color color, int style) {
        JLabel result = new JLabel(value);
        result.setFont(result.getFont().deriveFont(style, (float) size));
        result.setForeground(color);
        return result;
    }

    private static <T extends javax.swing.JComponent> T left(T component) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        return component;
    }

    private static JTextArea text(String value, int size, Color color, int style, int width) {
        JTextArea result = new JTextArea();
        result.setOpaque(false);
        result.setEditable(false);
        result.setFocusable(false);
        result.setLineWrap(true);
        result.setWrapStyleWord(true);
        result.setForeground(color);
        result.setFont(result.getFont().deriveFont(style, (float) size));
        setText(result, value, width);
        return result;
    }

    private static void setText(JTextArea area, String value, int width) {
        area.setText(value);
        area.setSize(width, 10000);
        Dimension bounds = new Dimension(width, Math.max(area.getPreferredSize().height, 20));
        area.setMinimumSize(bounds);
        area.setPreferredSize(bounds);
        area.setMaximumSize(bounds);
    }

    private static JButton stepButton(String value) {
        JButton result = new JButton(value);
        result.setFont(result.getFont().deriveFont(Font.BOLD, 19f));
        result.setForeground(WHITE);
        result.setBackground(new Color(54, 56, 63));
        result.setFocusPainted(false);
        result.setBorder(BorderFactory.createLineBorder(new Color(81, 84, 92), 1, true));
        result.setPreferredSize(new Dimension(38, 38));
        result.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return result;
    }
}
