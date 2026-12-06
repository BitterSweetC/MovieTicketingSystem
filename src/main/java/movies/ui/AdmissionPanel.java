package movies.ui;

import movies.ui.components.Theme;
import movies.entity.dto.AdmissionReservationDTO;
import movies.entity.vo.ShowtimeVO;
import movies.service.BookingSystem;
import movies.ui.components.PosterBackdrop;
import movies.ui.components.UiSupport;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;

/** General admission for an outdoor double feature: capacity is shared by both shows. */
public class AdmissionPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int MAX_PER_BOOKING = 10;
    private static final Color BACKGROUND = Theme.BACKGROUND;
    // Fainter than the drive-in: this screen is mostly empty, so a strong poster reads as noise.
    private final PosterBackdrop backdrop = new PosterBackdrop(BACKGROUND, 0.10f);
    private static final Color SURFACE = Theme.SURFACE;
    private static final Color WHITE = new Color(247, 248, 250);
    private static final Color MUTED = new Color(171, 176, 186);
    private static final Color ACCENT = Theme.ACCENT;

    private final transient BookingSystem bookingSystem;
    private final transient Navigator navigator;
    private final JLabel theater = label("Outdoor cinema", 16, ACCENT, Font.BOLD);
    private final JTextArea movie = new JTextArea();
    private final JLabel schedule = label(" ", 15, MUTED, Font.PLAIN);
    private final JLabel availability = label("Loading availability…", 14, MUTED, Font.PLAIN);
    private final JLabel total = label("$0.00", 30, WHITE, Font.BOLD);
    private final JLabel quantity = label("1", 18, WHITE, Font.BOLD);
    private final JButton minus = stepButton("−");
    private final JButton plus = stepButton("+");
    private final JButton reserve = new JButton("Continue to checkout  →");

    private transient ShowtimeVO showtime;
    private int capacityRequest;
    private int remaining;
    private int count = 1;

    public AdmissionPanel(BookingSystem bookingSystem, Navigator navigator) {
        super(new BorderLayout());
        this.bookingSystem = bookingSystem;
        this.navigator = navigator;
        setBackground(BACKGROUND);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(49, 51, 57)),
                new EmptyBorder(19, 32, 19, 32)));
        JButton back = new JButton("←  Back to showtimes");
        back.setForeground(WHITE);
        back.setFont(back.getFont().deriveFont(Font.BOLD, 14f));
        back.setContentAreaFilled(false);
        back.setFocusPainted(false);
        back.setBorder(null);
        back.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        back.addActionListener(e -> navigator.showLastShowtimes());
        top.add(back, BorderLayout.WEST);
        top.add(label("OUTDOOR · GENERAL ADMISSION", 13, MUTED, Font.BOLD), BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        JPanel center = new JPanel(new GridBagLayout());
        center.setOpaque(false);
        center.setBorder(new EmptyBorder(30, 24, 30, 24));
        JPanel content = new JPanel(new BorderLayout(42, 0));
        content.setOpaque(false);
        content.setPreferredSize(new Dimension(970, 420));

        JPanel feature = new JPanel();
        feature.setOpaque(false);
        feature.setLayout(new BoxLayout(feature, BoxLayout.Y_AXIS));
        feature.setPreferredSize(new Dimension(540, 420));
        theater.setAlignmentX(LEFT_ALIGNMENT);
        feature.add(theater);
        feature.add(Box.createVerticalStrut(20));
        movie.setOpaque(false);
        movie.setEditable(false);
        movie.setFocusable(false);
        movie.setForeground(WHITE);
        movie.setFont(movie.getFont().deriveFont(Font.BOLD, 32f));
        movie.setLineWrap(true);
        movie.setWrapStyleWord(true);
        movie.setBorder(null);
        movie.setAlignmentX(LEFT_ALIGNMENT);
        movie.setPreferredSize(new Dimension(520, 115));
        movie.setMaximumSize(new Dimension(520, 115));
        feature.add(movie);
        feature.add(Box.createVerticalStrut(14));
        schedule.setAlignmentX(LEFT_ALIGNMENT);
        feature.add(schedule);
        feature.add(Box.createVerticalStrut(32));
        JLabel admission = label("ONE TICKET · TWO MOVIES", 13, ACCENT, Font.BOLD);
        admission.setAlignmentX(LEFT_ALIGNMENT);
        feature.add(admission);
        feature.add(Box.createVerticalStrut(9));
        JLabel explanation = label("General admission · Seats are not assigned", 15, WHITE, Font.PLAIN);
        explanation.setAlignmentX(LEFT_ALIGNMENT);
        feature.add(explanation);
        feature.add(Box.createVerticalStrut(7));
        JLabel arrival = label("Choose the number of guests. Seating is first come, first served.",
                13, MUTED, Font.PLAIN);
        arrival.setAlignmentX(LEFT_ALIGNMENT);
        feature.add(arrival);
        content.add(feature, BorderLayout.CENTER);

        JPanel order = new JPanel();
        order.setLayout(new BoxLayout(order, BoxLayout.Y_AXIS));
        order.setBackground(SURFACE);
        order.setBorder(new EmptyBorder(26, 25, 26, 25));
        order.setPreferredSize(new Dimension(365, 420));
        JLabel heading = label("Tickets", 23, WHITE, Font.BOLD);
        heading.setAlignmentX(LEFT_ALIGNMENT);
        order.add(heading);
        order.add(Box.createVerticalStrut(8));
        availability.setAlignmentX(LEFT_ALIGNMENT);
        order.add(availability);
        order.add(Box.createVerticalStrut(35));
        JLabel guests = label("NUMBER OF PEOPLE", 12, MUTED, Font.BOLD);
        guests.setAlignmentX(LEFT_ALIGNMENT);
        order.add(guests);
        order.add(Box.createVerticalStrut(12));
        JPanel stepper = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        stepper.setOpaque(false);
        quantity.setHorizontalAlignment(JLabel.CENTER);
        quantity.setPreferredSize(new Dimension(36, 36));
        minus.addActionListener(e -> changeCount(-1));
        plus.addActionListener(e -> changeCount(1));
        stepper.add(minus);
        stepper.add(quantity);
        stepper.add(plus);
        stepper.setAlignmentX(LEFT_ALIGNMENT);
        order.add(stepper);
        order.add(Box.createVerticalStrut(30));
        JLabel totalHeading = label("TOTAL FOR BOTH MOVIES", 12, MUTED, Font.BOLD);
        totalHeading.setAlignmentX(LEFT_ALIGNMENT);
        order.add(totalHeading);
        order.add(Box.createVerticalStrut(8));
        total.setAlignmentX(LEFT_ALIGNMENT);
        order.add(total);
        order.add(Box.createVerticalGlue());
        reserve.setForeground(WHITE);
        reserve.setBackground(ACCENT);
        reserve.setOpaque(true);
        reserve.setFont(reserve.getFont().deriveFont(Font.BOLD, 15f));
        reserve.setFocusPainted(false);
        reserve.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        reserve.setBorder(new EmptyBorder(13, 18, 13, 18));
        reserve.setAlignmentX(LEFT_ALIGNMENT);
        reserve.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        reserve.addActionListener(e -> reserve());
        order.add(reserve);
        content.add(order, BorderLayout.EAST);
        // Pinned near the top instead of centred, so a tall window does not leave a gap above the title.
        GridBagConstraints place = new GridBagConstraints();
        place.anchor = GridBagConstraints.PAGE_START;
        place.weightx = 1;
        place.weighty = 1;
        place.insets = new Insets(36, 0, 0, 0);
        center.add(content, place);
        add(center, BorderLayout.CENTER);
        updateControls();
    }

    public void show(ShowtimeVO showtime) {
        show(showtime, showtime.getPosterFile());
    }

    // posterFile is the poster of the one movie the customer picked, shown behind the page.
    public void show(ShowtimeVO showtime, String posterFile) {
        this.showtime = showtime;
        backdrop.setPosterFile(posterFile);
        repaint();
        theater.setText(showtime.getTheaterName() + "  ·  " + showtime.getAreaName());
        movie.setText(showtime.getMovieTitle()
                + (showtime.isDoubleFeature() ? "\n+  " + showtime.getSecondMovieTitle() : ""));
        schedule.setText(UiSupport.day(showtime.getStartTime().toLocalDate()) + "  ·  "
                + UiSupport.time(showtime.getStartTime())
                + (showtime.isDoubleFeature() ? " / " + UiSupport.time(showtime.getSecondStartTime()) : ""));
        refresh();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        backdrop.paint(graphics, getWidth(), getHeight());
    }

    public void refresh() {
        if (showtime == null) return;
        remaining = 0;
        count = 1;
        availability.setText("Loading availability…");
        availability.setForeground(MUTED);
        updateControls();
        int request = ++capacityRequest;
        String showId = showtime.getShowId();
        MovieUiWork.run(this, () -> bookingSystem.getRemainingCapacity(showId), available -> {
            if (request != capacityRequest) return;
            remaining = available == null ? 0 : Math.max(available, 0);
            availability.setText(available == null ? "Could not load availability."
                    : remaining == 0 ? "Sold out for this double feature."
                    : remaining + " admission" + (remaining == 1 ? "" : "s") + " left");
            availability.setForeground(remaining == 0 ? new Color(239, 143, 134) : MUTED);
            updateControls();
        });
    }

    private void changeCount(int change) {
        count = Math.max(1, Math.min(Math.min(remaining, MAX_PER_BOOKING), count + change));
        updateControls();
    }

    private void updateControls() {
        quantity.setText(Integer.toString(count));
        minus.setEnabled(remaining > 0 && count > 1);
        plus.setEnabled(remaining > 0 && count < Math.min(remaining, MAX_PER_BOOKING));
        total.setText(showtime == null ? "$0.00" : UiSupport.money(
                new BigDecimal(showtime.getPriceText()).multiply(BigDecimal.valueOf(count))));
        boolean canReserve = showtime != null && remaining > 0 && showtime.isSellable();
        reserve.setEnabled(canReserve);
        reserve.setBackground(canReserve ? ACCENT : new Color(53, 57, 63));
        reserve.setForeground(canReserve ? WHITE : MUTED);
    }

    private void reserve() {
        if (!reserve.isEnabled()) return;
        AdmissionReservationDTO dto = new AdmissionReservationDTO();
        dto.setCustomerId(navigator.getCurrentCustomerId());
        dto.setShowId(showtime.getShowId());
        dto.setAdmissionCount(count);
        reserve.setEnabled(false);
        reserve.setBackground(new Color(53, 57, 63));
        MovieUiWork.run(this, () -> bookingSystem.reserveAdmission(dto), booking -> {
            if (booking != null) navigator.showCheckout(booking);
            refresh();
        });
    }

    private static JLabel label(String value, int size, Color color, int style) {
        JLabel label = new JLabel(value);
        label.setFont(label.getFont().deriveFont(style, (float) size));
        label.setForeground(color);
        return label;
    }

    private static JButton stepButton(String text) {
        JButton button = new JButton(text);
        button.setFont(button.getFont().deriveFont(Font.BOLD, 19f));
        button.setForeground(WHITE);
        button.setBackground(new Color(51, 55, 63));
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createLineBorder(new Color(75, 80, 89), 1, true));
        button.setPreferredSize(new Dimension(38, 38));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }
}
