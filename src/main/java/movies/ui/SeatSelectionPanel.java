package movies.ui;

import movies.entity.dto.SeatReservationDTO;
import movies.entity.enums.SeatCategory;
import movies.entity.vo.MovieVO;
import movies.entity.vo.SeatMapVO;
import movies.entity.vo.SeatVO;
import movies.entity.vo.ShowtimeVO;
import movies.service.BookingSystem;
import movies.ui.components.SeatButton;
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
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.geom.QuadCurve2D;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Selects real seats from an indoor show's auditorium map, preserving its gaps and seat types. */
public class SeatSelectionPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final Color BACKGROUND = new Color(18, 19, 22);
    private static final Color SURFACE = new Color(29, 31, 36);
    private static final Color WHITE = new Color(247, 248, 250);
    private static final Color MUTED = new Color(168, 174, 184);
    private static final Color BLUE = new Color(58, 139, 216);
    private static final Color SOFT_WHITE = new Color(222, 225, 231);
    private static final Color DIM = new Color(118, 124, 134);

    private final transient BookingSystem bookingSystem;
    private final transient Navigator navigator;
    private final JLabel theaterTitle = label("Choose seats", 23, WHITE, Font.BOLD);
    private final JLabel showSummary = label(" ", 13, MUTED, Font.PLAIN);
    private final JPanel movieInfo = new JPanel();
    private final JPanel mapHolder = new JPanel(new BorderLayout());
    private final JPanel tiers = new JPanel(new GridLayout(1, 0, 10, 0));
    private final JLabel selection = label("Pick one or more seats.", 14, WHITE, Font.PLAIN);
    private final JButton reserve = new JButton("Continue to checkout  →");
    private final List<SeatButton> buttons = new ArrayList<>();

    private transient ShowtimeVO showtime;
    private int mapRequest;

    public SeatSelectionPanel(BookingSystem bookingSystem, Navigator navigator) {
        super(new BorderLayout());
        this.bookingSystem = bookingSystem;
        this.navigator = navigator;
        setBackground(BACKGROUND);

        JPanel header = new JPanel(new BorderLayout(18, 0));
        header.setBackground(BACKGROUND);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(51, 53, 59)),
                new EmptyBorder(16, 26, 16, 24)));
        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        heading.add(theaterTitle);
        heading.add(Box.createVerticalStrut(5));
        heading.add(showSummary);
        header.add(heading, BorderLayout.CENTER);
        JButton close = new JButton("×");
        close.setForeground(WHITE);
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

        JPanel body = new JPanel(new BorderLayout(22, 0));
        body.setBackground(BACKGROUND);
        body.setBorder(new EmptyBorder(22, 26, 16, 26));
        movieInfo.setLayout(new BoxLayout(movieInfo, BoxLayout.Y_AXIS));
        movieInfo.setBackground(SURFACE);
        movieInfo.setBorder(new EmptyBorder(18, 18, 18, 18));
        movieInfo.setPreferredSize(new Dimension(215, 340));
        body.add(movieInfo, BorderLayout.WEST);

        JPanel right = new JPanel(new BorderLayout(0, 13));
        right.setOpaque(false);
        mapHolder.setBackground(SURFACE);
        JScrollPane mapScroll = new JScrollPane(mapHolder,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        mapScroll.setBorder(BorderFactory.createLineBorder(new Color(53, 56, 63)));
        mapScroll.getViewport().setBackground(SURFACE);
        BrowsePanel.darkScrollBar(mapScroll.getVerticalScrollBar(), JScrollBar.VERTICAL);
        BrowsePanel.darkScrollBar(mapScroll.getHorizontalScrollBar(), JScrollBar.HORIZONTAL);
        mapScroll.getVerticalScrollBar().setUnitIncrement(28);
        mapScroll.getHorizontalScrollBar().setUnitIncrement(40);
        right.add(mapScroll, BorderLayout.CENTER);

        JPanel key = new JPanel(new BorderLayout(0, 9));
        key.setOpaque(false);
        JLabel keyHeading = label("Seat types and prices", 13, MUTED, Font.PLAIN);
        keyHeading.setHorizontalAlignment(JLabel.CENTER);
        key.add(keyHeading, BorderLayout.NORTH);
        tiers.setOpaque(false);
        key.add(tiers, BorderLayout.CENTER);
        JPanel statuses = new JPanel(new FlowLayout(FlowLayout.CENTER, 18, 0));
        statuses.setOpaque(false);
        statuses.add(keyItem("✓", SeatButton.selectedColor(), "Selected"));
        statuses.add(keyItem("×", SeatButton.takenColor(), "Taken"));
        statuses.add(keyItem("W", new Color(80, 85, 95), "Wheelchair space"));
        statuses.add(keyItem("C", new Color(80, 85, 95), "Companion seat"));
        JLabel accessNote = label("Wheelchair and companion seats cost the same as their seat type.",
                11, DIM, Font.PLAIN);
        accessNote.setHorizontalAlignment(JLabel.CENTER);
        JPanel keyFooter = new JPanel(new BorderLayout(0, 6));
        keyFooter.setOpaque(false);
        keyFooter.add(statuses, BorderLayout.CENTER);
        keyFooter.add(accessNote, BorderLayout.SOUTH);
        key.add(keyFooter, BorderLayout.SOUTH);
        right.add(key, BorderLayout.SOUTH);
        body.add(right, BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(20, 0));
        bottom.setBackground(BACKGROUND);
        bottom.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(51, 53, 59)),
                new EmptyBorder(14, 26, 14, 26)));
        bottom.add(selection, BorderLayout.CENTER);
        reserve.setBackground(BLUE);
        reserve.setForeground(WHITE);
        reserve.setFont(reserve.getFont().deriveFont(Font.BOLD, 14f));
        reserve.setFocusPainted(false);
        reserve.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        reserve.setBorder(new EmptyBorder(12, 18, 12, 18));
        reserve.setEnabled(false);
        reserve.addActionListener(e -> reserve());
        bottom.add(reserve, BorderLayout.EAST);
        add(bottom, BorderLayout.SOUTH);
    }

    public void show(ShowtimeVO showtime) {
        show(showtime, null);
    }

    public void show(ShowtimeVO showtime, MovieVO movie) {
        this.showtime = showtime;
        theaterTitle.setText(showtime.getTheaterName());
        showSummary.setText(showtime.getAreaName() + "  ·  " + UiSupport.day(showtime.getStartTime().toLocalDate())
                + "  ·  " + UiSupport.time(showtime.getStartTime())
                + (showtime.getFormatLabel() == null || showtime.getFormatLabel().isBlank()
                    ? "" : "  ·  " + showtime.getFormatLabel()));
        movieInfo.removeAll();
        if (movie != null) {
            JLabel poster = MovieDetailsPanel.poster(movie, 175, 245);
            poster.setAlignmentX(Component.LEFT_ALIGNMENT);
            poster.setMaximumSize(new Dimension(175, 245));
            movieInfo.add(poster);
            movieInfo.add(Box.createVerticalStrut(16));
        }
        JTextArea title = new JTextArea(showtime.getMovieTitle());
        title.setOpaque(false);
        title.setEditable(false);
        title.setFocusable(false);
        title.setLineWrap(true);
        title.setWrapStyleWord(true);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 21f));
        title.setForeground(WHITE);
        // BoxLayout otherwise stretches a short title to the old 92 px maximum,
        // leaving a large empty gap before the showtime.
        title.setSize(175, 10000);
        Dimension titleSize = new Dimension(175, title.getPreferredSize().height);
        title.setMinimumSize(titleSize);
        title.setPreferredSize(titleSize);
        title.setMaximumSize(titleSize);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        movieInfo.add(title);
        movieInfo.add(Box.createVerticalStrut(8));
        movieInfo.add(label(UiSupport.time(showtime.getStartTime()) + "  ·  "
                + UiSupport.day(showtime.getStartTime().toLocalDate()), 13, MUTED, Font.PLAIN));
        if (showtime.isDoubleFeature()) {
            movieInfo.add(Box.createVerticalStrut(12));
            movieInfo.add(label("Double feature with " + showtime.getSecondMovieTitle(), 12, MUTED, Font.PLAIN));
        }
        refresh();
    }

    // Reload availability so seats reserved in another window are reflected here.
    public void refresh() {
        if (showtime == null) return;
        mapHolder.removeAll();
        tiers.removeAll();
        buttons.clear();
        reserve.setEnabled(false);
        selection.setText("Pick one or more seats.");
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
        } else {
            JPanel stage = new JPanel(new BorderLayout(0, 6));
            stage.setBackground(SURFACE);
            stage.setBorder(new EmptyBorder(6, 24, 8, 24));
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
            screen.setOpaque(false);
            screen.setPreferredSize(new Dimension(1, 64));
            stage.add(screen, BorderLayout.NORTH);
            stage.add(buildGrid(map), BorderLayout.CENTER);
            JLabel back = label("BACK OF THEATER", 11, MUTED, Font.PLAIN);
            back.setHorizontalAlignment(JLabel.CENTER);
            stage.add(back, BorderLayout.SOUTH);
            mapHolder.add(stage, BorderLayout.CENTER);
            buildTiers(map);
            if (map.getFreeSeats() == 0) selection.setText("This show is sold out.");
        }
        mapHolder.revalidate();
        mapHolder.repaint();
        tiers.revalidate();
        tiers.repaint();
    }

    // Missing positions remain blank; the visual aisle does not create fake seats.
    private JPanel buildGrid(SeatMapVO map) {
        Map<String, Map<Integer, SeatVO>> positions = new HashMap<>();
        for (SeatVO seat : map.getSeats()) {
            positions.computeIfAbsent(seat.getRow(), ignored -> new HashMap<>()).put(seat.getNumber(), seat);
        }
        JPanel grid = new JPanel();
        grid.setLayout(new BoxLayout(grid, BoxLayout.Y_AXIS));
        grid.setOpaque(false);
        int aisleAfter = map.getMaxSeatNumber() / 2;
        for (String row : map.getRows()) {
            JPanel line = new JPanel();
            line.setLayout(new BoxLayout(line, BoxLayout.X_AXIS));
            line.setOpaque(false);
            line.setAlignmentX(Component.CENTER_ALIGNMENT);
            line.add(rowLabel(row));
            for (int number = 1; number <= map.getMaxSeatNumber(); number++) {
                if (number > 1) line.add(Box.createHorizontalStrut(number == aisleAfter + 1 ? 19 : 5));
                SeatVO seat = positions.getOrDefault(row, Map.of()).get(number);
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
            grid.add(line);
            grid.add(Box.createVerticalStrut(3));
        }
        return grid;
    }

    private void buildTiers(SeatMapVO map) {
        Map<SeatCategory, List<String>> rows = new EnumMap<>(SeatCategory.class);
        Map<SeatCategory, String> prices = new EnumMap<>(SeatCategory.class);
        for (String row : map.getRows()) {
            for (SeatVO seat : map.getSeats()) {
                if (row.equals(seat.getRow())) {
                    prices.putIfAbsent(seat.getCategory(), seat.getPriceText());
                    List<String> categoryRows = rows.computeIfAbsent(seat.getCategory(), ignored -> new ArrayList<>());
                    if (!categoryRows.contains(row)) categoryRows.add(row);
                }
            }
        }
        for (SeatCategory category : SeatCategory.values()) {
            boolean offered = prices.containsKey(category);
            // A thin line between seat types instead of a box around each one.
            JPanel tier = new JPanel();
            tier.setOpaque(false);
            EmptyBorder padding = new EmptyBorder(4, 8, 4, 8);
            tier.setBorder(tiers.getComponentCount() == 0 ? padding : BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 1, 0, 0, new Color(48, 51, 57)), padding));
            tier.setLayout(new BoxLayout(tier, BoxLayout.Y_AXIS));
            JPanel title = new JPanel(new FlowLayout(FlowLayout.CENTER, 7, 0));
            title.setOpaque(false);
            title.add(swatch(offered ? SeatButton.categoryColor(category) : new Color(70, 74, 81), ""));
            title.add(label(category.getDisplayName(), 14, offered ? SOFT_WHITE : DIM, Font.BOLD));
            title.add(label(offered ? UiSupport.money(prices.get(category)) : "Not offered",
                    14, offered ? MUTED : DIM, Font.PLAIN));
            title.setAlignmentX(Component.CENTER_ALIGNMENT);
            title.setMaximumSize(new Dimension(Integer.MAX_VALUE, title.getPreferredSize().height));
            tier.add(title);
            tier.add(Box.createVerticalStrut(5));
            JLabel rowText = label(offered ? "Rows " + String.join(", ", rows.get(category))
                    : "Not in this auditorium", 12, offered ? MUTED : DIM, Font.PLAIN);
            rowText.setAlignmentX(Component.CENTER_ALIGNMENT);
            tier.add(rowText);
            tier.add(Box.createVerticalStrut(4));
            List<String> features = category.getFacilities();
            int firstLineCount = Math.min(2, features.size());
            JLabel facilities = label(String.join(" · ", features.subList(0, firstLineCount)),
                    12, DIM, Font.PLAIN);
            facilities.setAlignmentX(Component.CENTER_ALIGNMENT);
            tier.add(facilities);
            if (features.size() > firstLineCount) {
                JLabel extra = label(String.join(" · ", features.subList(firstLineCount, features.size())),
                        12, DIM, Font.PLAIN);
                extra.setAlignmentX(Component.CENTER_ALIGNMENT);
                tier.add(extra);
            }
            tiers.add(tier);
        }
    }

    private List<SeatVO> selectedSeats() {
        return buttons.stream().filter(SeatButton::isSelected).map(SeatButton::getSeat).toList();
    }

    private void updateSelection() {
        List<SeatVO> picked = selectedSeats();
        if (picked.isEmpty()) {
            selection.setText("Pick one or more seats.");
            reserve.setEnabled(false);
            return;
        }
        BigDecimal total = picked.stream().map(s -> new BigDecimal(s.getPriceText()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        selection.setText(picked.size() + " seat" + (picked.size() == 1 ? "" : "s") + "  ·  "
                + String.join(", ", picked.stream().map(SeatVO::getLabel).toList())
                + "     Total " + UiSupport.money(total));
        reserve.setEnabled(showtime != null && showtime.isSellable());
    }

    private void reserve() {
        if (!reserve.isEnabled()) return;
        SeatReservationDTO request = new SeatReservationDTO();
        request.setCustomerId(navigator.getCurrentCustomerId());
        request.setShowId(showtime.getShowId());
        request.setSeatIds(selectedSeats().stream().map(SeatVO::getSeatId).toList());
        reserve.setEnabled(false);
        MovieUiWork.run(this, () -> bookingSystem.reserveSeats(request), booking -> {
            if (booking != null) navigator.showCheckout(booking);
            if (isDisplayable()) refresh();
        });
    }

    private static JLabel rowLabel(String row) {
        JLabel label = label(row, 12, MUTED, Font.BOLD);
        label.setHorizontalAlignment(JLabel.CENTER);
        label.setPreferredSize(new Dimension(27, SeatButton.SIZE.height));
        label.setMinimumSize(label.getPreferredSize());
        label.setMaximumSize(label.getPreferredSize());
        return label;
    }

    private static JPanel keyItem(String symbol, Color color, String title) {
        JPanel item = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        item.setOpaque(false);
        item.add(swatch(color, symbol));
        item.add(label(title, 12, MUTED, Font.PLAIN));
        return item;
    }

    // A small rounded square in a seat colour, the same shape as the seats on the map.
    private static JLabel swatch(Color color, String symbol) {
        JLabel label = new JLabel(symbol, JLabel.CENTER) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(color);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 6, 6);
                g.dispose();
                super.paintComponent(graphics);
            }
        };
        label.setForeground(WHITE);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 10f));
        label.setPreferredSize(new Dimension(16, 16));
        return label;
    }

    private static JLabel message(String text) {
        JLabel label = label(text, 14, MUTED, Font.PLAIN);
        label.setHorizontalAlignment(JLabel.CENTER);
        return label;
    }

    private static JLabel label(String text, int size, Color color, int style) {
        JLabel label = new JLabel(text);
        label.setForeground(color);
        label.setFont(label.getFont().deriveFont(style, (float) size));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }
}
