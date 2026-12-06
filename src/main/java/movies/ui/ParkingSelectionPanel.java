package movies.ui;

import movies.ui.components.Theme;
import movies.entity.dto.ParkingReservationDTO;
import movies.entity.vo.ParkingSpaceVO;
import movies.entity.vo.ShowtimeVO;
import movies.exception.BookingException;
import movies.service.BookingSystem;
import movies.ui.components.ParkingLotView;
import movies.ui.components.PosterBackdrop;
import movies.ui.components.UiSupport;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JViewport;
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
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.RoundRectangle2D;
import java.net.URL;
import java.nio.file.Path;
import java.math.BigDecimal;
import java.util.List;

/** Drive-in tickets are sold per car; a free parking space is assigned on reservation. */
public class ParkingSelectionPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final int MAX_CARS = 10;
    private static final Color BACKGROUND = Theme.BACKGROUND;
    private final PosterBackdrop backdrop = new PosterBackdrop(BACKGROUND);
    private static final Color SURFACE = Theme.SURFACE;
    private static final Color WHITE = new Color(247, 248, 250);
    private static final Color MUTED = new Color(178, 183, 193);
    private static final Color ACCENT = Theme.ACCENT;

    private final transient BookingSystem bookingSystem;
    private final transient Navigator navigator;
    private final JLabel theater = label("Drive-in", 31, WHITE, Font.BOLD);
    private final JTextArea feature = text("", 21, WHITE, Font.BOLD, 680);
    private final JLabel when = label(" ", 15, MUTED, Font.PLAIN);
    private final JLabel selectedFeature = label("Two movies · one price per car", 16, WHITE, Font.BOLD);
    private final JLabel selectedTime = label(" ", 14, WHITE, Font.PLAIN);
    private final JLabel availability = label("Loading availability…", 14, MUTED, Font.PLAIN);
    private final JLabel quantity = label("1", 20, WHITE, Font.BOLD);
    private final JLabel total = label("$0.00", 28, WHITE, Font.BOLD);
    private final JButton minus = stepButton("−");
    private final JButton plus = stepButton("+");
    private final JButton reserve = new JButton("Continue to checkout  →");
    private final ParkingLotView lot = new ParkingLotView();
    private final PosterPair posters = new PosterPair();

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
        navigation.setOpaque(false);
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
        page.setOpaque(false);
        page.add(hero());
        page.add(Box.createVerticalStrut(20));
        page.add(detailsAndTickets());
        page.add(Box.createVerticalStrut(36));
        page.add(left(label("THE PARKING AREA", 23, WHITE, Font.BOLD)));
        page.add(Box.createVerticalStrut(10));
        page.add(left(label("Spaces face the screen. The highlighted spaces are the ones your cars will get.",
                15, MUTED, Font.PLAIN)));
        page.add(Box.createVerticalStrut(22));
        page.add(left(lot));

        JPanel centered = new JPanel(new GridBagLayout());
        centered.setOpaque(false);
        centered.setBorder(new EmptyBorder(24, 24, 24, 24));
        GridBagConstraints atTop = new GridBagConstraints();
        atTop.anchor = GridBagConstraints.NORTH;
        atTop.weighty = 1;
        centered.add(page, atTop);
        JScrollPane scroll = new JScrollPane(centered,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        // The backdrop stays still while the page scrolls, so the viewport repaints instead of copying pixels.
        scroll.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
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
                g.setPaint(new GradientPaint(0, 0, new Color(42, 44, 50),
                        getWidth(), getHeight(), new Color(26, 31, 39)));
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g.dispose();
                super.paintComponent(graphics);
            }
        };
        hero.setOpaque(false);
        hero.setLayout(new BorderLayout(20, 0));
        hero.setBorder(new EmptyBorder(22, 32, 22, 32));
        hero.setPreferredSize(new Dimension(1030, 204));
        hero.setMinimumSize(new Dimension(1030, 204));
        hero.setMaximumSize(new Dimension(1030, 204));
        hero.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel copy = new JPanel();
        copy.setOpaque(false);
        copy.setLayout(new BoxLayout(copy, BoxLayout.Y_AXIS));
        JLabel eyebrow = label("MOVIE NIGHT UNDER THE STARS", 12, ACCENT, Font.BOLD);
        eyebrow.setAlignmentX(Component.LEFT_ALIGNMENT);
        copy.add(eyebrow);
        copy.add(Box.createVerticalStrut(12));
        theater.setAlignmentX(Component.LEFT_ALIGNMENT);
        copy.add(theater);
        copy.add(Box.createVerticalStrut(10));
        feature.setAlignmentX(Component.LEFT_ALIGNMENT);
        copy.add(feature);
        copy.add(Box.createVerticalStrut(10));
        when.setAlignmentX(Component.LEFT_ALIGNMENT);
        copy.add(when);
        hero.add(copy, BorderLayout.CENTER);
        hero.add(posters, BorderLayout.EAST);
        return hero;
    }

    private JPanel detailsAndTickets() {
        JPanel columns = new JPanel(new BorderLayout(20, 0));
        columns.setOpaque(false);
        columns.setPreferredSize(new Dimension(1030, 398));
        columns.setMinimumSize(new Dimension(1030, 398));
        columns.setMaximumSize(new Dimension(1030, 398));
        columns.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel about = new JPanel();
        about.setBackground(SURFACE);
        about.setLayout(new BoxLayout(about, BoxLayout.Y_AXIS));
        about.setBorder(new EmptyBorder(26, 28, 26, 28));
        about.add(left(label("THE DRIVE-IN EXPERIENCE", 21, WHITE, Font.BOLD)));
        about.add(Box.createVerticalStrut(20));
        about.add(left(label("Two movies. One night out.", 19, WHITE, Font.BOLD)));
        about.add(Box.createVerticalStrut(10));
        about.add(left(text("One ticket covers both movies for one car. "
                + "Passengers are included.",
                15, MUTED, Font.PLAIN, 500)));
        about.add(Box.createVerticalStrut(24));
        about.add(left(label("PARKING", 12, ACCENT, Font.BOLD)));
        about.add(Box.createVerticalStrut(9));
        about.add(left(text("Choose how many cars are coming. An available space "
                + "is assigned to each car when you continue.",
                15, MUTED, Font.PLAIN, 500)));
        about.add(Box.createVerticalGlue());
        JButton change = new JButton("Choose another showtime  →");
        change.setContentAreaFilled(false);
        change.setFocusPainted(false);
        change.setBorder(null);
        change.setForeground(ACCENT);
        change.setFont(change.getFont().deriveFont(Font.BOLD, 14f));
        change.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        change.addActionListener(e -> navigator.showLastShowtimes());
        about.add(left(change));
        columns.add(about, BorderLayout.CENTER);

        JPanel booking = new JPanel();
        booking.setLayout(new BoxLayout(booking, BoxLayout.Y_AXIS));
        booking.setBackground(SURFACE);
        booking.setBorder(new EmptyBorder(23, 24, 23, 24));
        booking.setPreferredSize(new Dimension(438, 398));
        booking.add(left(label("YOUR BOOKING", 21, WHITE, Font.BOLD)));
        booking.add(Box.createVerticalStrut(13));
        JPanel event = new JPanel();
        event.setLayout(new BoxLayout(event, BoxLayout.Y_AXIS));
        event.setBackground(new Color(45, 48, 55));
        event.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(78, 82, 91), 1, true),
                new EmptyBorder(13, 14, 13, 14)));
        event.setAlignmentX(Component.LEFT_ALIGNMENT);
        event.setMinimumSize(new Dimension(390, 76));
        event.setPreferredSize(new Dimension(390, 76));
        event.setMaximumSize(new Dimension(Integer.MAX_VALUE, 76));
        selectedFeature.setAlignmentX(Component.LEFT_ALIGNMENT);
        event.add(selectedFeature);
        event.add(Box.createVerticalStrut(7));
        selectedTime.setAlignmentX(Component.LEFT_ALIGNMENT);
        event.add(selectedTime);
        booking.add(event);
        booking.add(Box.createVerticalStrut(12));
        availability.setAlignmentX(Component.LEFT_ALIGNMENT);
        booking.add(availability);
        booking.add(Box.createVerticalStrut(18));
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
        booking.add(Box.createVerticalStrut(17));
        booking.add(left(label("TOTAL · BOTH MOVIES", 12, MUTED, Font.BOLD)));
        booking.add(Box.createVerticalStrut(6));
        total.setAlignmentX(Component.LEFT_ALIGNMENT);
        booking.add(total);
        booking.add(Box.createVerticalGlue());
        reserve.setForeground(Theme.ON_ACCENT);
        reserve.setBackground(ACCENT);
        reserve.setOpaque(true);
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

    @Override
    protected void paintComponent(Graphics graphics) {
        backdrop.paint(graphics, getWidth(), getHeight());
    }

    public void show(ShowtimeVO showtime) {
        show(showtime, showtime.getPosterFile());
    }

    // posterFile is the poster of the one movie the customer picked, shown behind the page.
    public void show(ShowtimeVO showtime, String posterFile) {
        this.showtime = showtime;
        backdrop.setPosterFile(posterFile);
        repaint();
        theater.setText(showtime.getTheaterName());
        String title = showtime.getMovieTitle()
                + (showtime.isDoubleFeature() ? "  +  " + showtime.getSecondMovieTitle() : "");
        setText(feature, title, 680);
        posters.setPosters(showtime.getPosterFile(), showtime.getSecondPosterFile());
        String time = UiSupport.day(showtime.getStartTime().toLocalDate()) + "  ·  "
                + showtime.getAreaName() + "  ·  " + UiSupport.time(showtime.getStartTime())
                + (showtime.isDoubleFeature() ? " / " + UiSupport.time(showtime.getSecondStartTime()) : "");
        when.setText(time);
        selectedTime.setText(time);
        refresh();
    }

    public void refresh() {
        if (showtime == null) return;
        cars = 1;
        available = 0;
        availability.setText("Loading availability…");
        availability.setForeground(MUTED);
        lot.showLoading();
        updateControls();
        String showId = showtime.getShowId();
        int request = ++mapRequest;
        MovieUiWork.run(this, () -> bookingSystem.getParkingMap(showId), spaces -> {
            if (request != mapRequest) return;
            available = spaces == null ? 0 : (int) spaces.stream().filter(ParkingSpaceVO::isFree).count();
            availability.setText(spaces == null ? "Could not load parking availability."
                    : available == 0 ? "Sold out for this double feature."
                    : available + " car space" + (available == 1 ? "" : "s") + " left");
            availability.setForeground(available == 0 ? WHITE : MUTED);
            lot.setSpaces(spaces, cars);
            updateControls();
        });
    }

    private void changeCars(int delta) {
        cars = Math.max(1, Math.min(Math.min(available, MAX_CARS), cars + delta));
        updateControls();
    }

    private void updateControls() {
        quantity.setText(Integer.toString(cars));
        lot.setCars(cars);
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

    /** Keeps the two films recognizable while the full-page artwork stays subtle. */
    private static final class PosterPair extends JPanel {
        private static final int POSTER_WIDTH = 94;
        private static final int POSTER_HEIGHT = 142;
        private Image first;
        private Image second;

        private PosterPair() {
            setOpaque(false);
            setPreferredSize(new Dimension(204, POSTER_HEIGHT));
        }

        private void setPosters(String firstFile, String secondFile) {
            first = loadPoster(firstFile);
            second = loadPoster(secondFile);
            repaint();
        }

        private static Image loadPoster(String file) {
            if (file == null || file.isBlank() || !file.equals(Path.of(file).getFileName().toString())) {
                return null;
            }
            URL url = PosterPair.class.getResource("/posters/" + file);
            if (url == null) return null;
            ImageIcon icon = new ImageIcon(url);
            return icon.getIconWidth() > 0 ? icon.getImage() : null;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            int y = (getHeight() - POSTER_HEIGHT) / 2;
            paintPoster(g, first, 0, y);
            paintPoster(g, second, 110, y);
            g.dispose();
        }

        private static void paintPoster(Graphics2D g, Image poster, int x, int y) {
            Shape oldClip = g.getClip();
            g.setClip(new RoundRectangle2D.Float(x, y, POSTER_WIDTH, POSTER_HEIGHT, 9, 9));
            g.setColor(new Color(55, 59, 67));
            g.fillRect(x, y, POSTER_WIDTH, POSTER_HEIGHT);
            if (poster != null) {
                int width = poster.getWidth(null);
                int height = poster.getHeight(null);
                double scale = Math.max((double) POSTER_WIDTH / width, (double) POSTER_HEIGHT / height);
                int drawWidth = (int) Math.ceil(width * scale);
                int drawHeight = (int) Math.ceil(height * scale);
                g.drawImage(poster, x + (POSTER_WIDTH - drawWidth) / 2,
                        y + (POSTER_HEIGHT - drawHeight) / 2, drawWidth, drawHeight, null);
            }
            g.setClip(oldClip);
            g.setColor(new Color(255, 255, 255, 55));
            g.drawRoundRect(x, y, POSTER_WIDTH - 1, POSTER_HEIGHT - 1, 9, 9);
        }
    }
}
