package movies.ui;

import movies.ui.components.Theme;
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
import java.awt.GridBagLayout;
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
    private static final Color BACKGROUND = Theme.BACKGROUND;
    private static final Color SURFACE = Theme.SURFACE;
    private static final Color WHITE = new Color(247, 248, 250);
    private static final Color MUTED = new Color(168, 174, 184);
    private static final Color DISABLED_BUTTON = new Color(52, 56, 63);
    private static final Color SOFT_WHITE = new Color(222, 225, 231);
    private static final Color DIM = new Color(118, 124, 134);

    private final transient BookingSystem bookingSystem;
    private final transient Navigator navigator;
    private final JLabel theaterTitle = label("Choose seats", 23, WHITE, Font.BOLD);
    private final JLabel showSummary = label(" ", 13, MUTED, Font.PLAIN);
    private final JPanel movieInfo = new JPanel();
    private final JPanel mapHolder = new JPanel(new BorderLayout());
    private final JPanel tiers = new JPanel();
    private final JLabel selection = label("Choose your seats above.", 14, WHITE, Font.PLAIN);
    private final JButton reserve = new JButton("Select seats to continue");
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

        JPanel right = new JPanel(new BorderLayout());
        right.setBackground(SURFACE);
        right.setBorder(BorderFactory.createLineBorder(new Color(53, 56, 63)));
        mapHolder.setBackground(SURFACE);
        JScrollPane mapScroll = new JScrollPane(mapHolder,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        mapScroll.setBorder(null);
        mapScroll.getViewport().setBackground(SURFACE);
        BrowsePanel.darkScrollBar(mapScroll.getVerticalScrollBar(), JScrollBar.VERTICAL);
        BrowsePanel.darkScrollBar(mapScroll.getHorizontalScrollBar(), JScrollBar.HORIZONTAL);
        mapScroll.getVerticalScrollBar().setUnitIncrement(28);
        mapScroll.getHorizontalScrollBar().setUnitIncrement(40);
        right.add(screen(), BorderLayout.NORTH);
        right.add(mapScroll, BorderLayout.CENTER);
        body.add(right, BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(20, 0));
        bottom.setBackground(BACKGROUND);
        bottom.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(51, 53, 59)),
                new EmptyBorder(14, 26, 14, 26)));
        bottom.add(selection, BorderLayout.CENTER);
        reserve.setBackground(DISABLED_BUTTON);
        reserve.setForeground(WHITE);
        // Without this the macOS look and feel ignores the background and draws only the text.
        reserve.setOpaque(true);
        reserve.setFont(reserve.getFont().deriveFont(Font.BOLD, 14f));
        reserve.setFocusPainted(false);
        reserve.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        reserve.setBorder(new EmptyBorder(12, 18, 12, 18));
        reserve.setEnabled(false);
        reserve.addActionListener(e -> reserve());
        bottom.add(reserve, BorderLayout.EAST);
        add(bottom, BorderLayout.SOUTH);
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
        screen.setBackground(SURFACE);
        screen.setPreferredSize(new Dimension(1, 68));
        return screen;
    }

    private JPanel buildLegend() {
        JPanel legend = new JPanel(new BorderLayout());
        legend.setBackground(SURFACE);
        legend.setBorder(new EmptyBorder(20, 12, 20, 12));
        legend.setPreferredSize(new Dimension(180, 1));
        tiers.setOpaque(false);
        tiers.setLayout(new BoxLayout(tiers, BoxLayout.Y_AXIS));
        JPanel centeredTiers = new JPanel(new GridBagLayout());
        centeredTiers.setOpaque(false);
        centeredTiers.add(tiers);
        legend.add(centeredTiers, BorderLayout.CENTER);

        JPanel statuses = new JPanel();
        statuses.setOpaque(false);
        statuses.setLayout(new BoxLayout(statuses, BoxLayout.Y_AXIS));
        statuses.add(keyItem("✓", SeatButton.selectedColor(), "Selected"));
        statuses.add(Box.createVerticalStrut(4));
        statuses.add(keyItem("×", SeatButton.takenColor(), "Taken"));
        statuses.add(Box.createVerticalStrut(4));
        statuses.add(keyItem("W", new Color(80, 85, 95), "Wheelchair space"));
        statuses.add(Box.createVerticalStrut(4));
        statuses.add(keyItem("C", new Color(80, 85, 95), "Companion seat"));
        statuses.add(Box.createVerticalStrut(12));
        statuses.add(wrappedText("Wheelchair and companion seats use their seat type price.", 11, DIM));
        legend.add(statuses, BorderLayout.SOUTH);
        return legend;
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
        // Opened from the showtimes list there is no MovieVO, but the show still knows its poster.
        String posterFile = movie != null ? movie.getPosterFile() : showtime.getPosterFile();
        if (posterFile != null && !posterFile.isBlank()) {
            JLabel poster = MovieDetailsPanel.poster(posterFile, 175, 245);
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
        reserve.setBackground(DISABLED_BUTTON);
        reserve.setText("Select seats to continue");
        selection.setText("Choose your seats above.");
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
            stage.setBackground(SURFACE);
            stage.setBorder(new EmptyBorder(10, 14, 12, 14));
            JPanel grid = buildGrid(map);
            JPanel legend = buildLegend();
            // Center the seats under the screen itself; the legend occupies the space to its left.
            JPanel seating = new JPanel(null) {
                @Override
                public Dimension getPreferredSize() {
                    Dimension seatSize = grid.getPreferredSize();
                    int sideSpace = legend.getPreferredSize().width + 12;
                    return new Dimension(seatSize.width + sideSpace * 2,
                            Math.max(seatSize.height, legend.getPreferredSize().height));
                }

                @Override
                public void doLayout() {
                    Dimension seatSize = grid.getPreferredSize();
                    int seatWidth = seatSize.width;
                    int seatX = (getWidth() - seatWidth) / 2;
                    grid.setBounds(seatX, Math.max(0, (getHeight() - seatSize.height) / 2),
                            seatWidth, seatSize.height);
                    int legendWidth = legend.getPreferredSize().width;
                    legend.setBounds(seatX - legendWidth - 12, 0, legendWidth, getHeight());
                }
            };
            seating.setOpaque(false);
            seating.add(legend);
            seating.add(grid);
            stage.add(seating, BorderLayout.CENTER);
            JLabel back = label("BACK OF THEATER", 11, MUTED, Font.PLAIN);
            back.setHorizontalAlignment(JLabel.CENTER);
            stage.add(back, BorderLayout.SOUTH);
            mapHolder.add(stage, BorderLayout.CENTER);
            buildTiers(map);
            if (map.getFreeSeats() == 0) {
                selection.setText("This show is sold out.");
                reserve.setText("Sold out");
            }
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
        for (int rowIndex = 0; rowIndex < map.getRows().size(); rowIndex++) {
            String row = map.getRows().get(rowIndex);
            JPanel line = new JPanel();
            line.setLayout(new BoxLayout(line, BoxLayout.X_AXIS));
            line.setOpaque(false);
            line.setAlignmentX(Component.CENTER_ALIGNMENT);
            line.add(rowLabel(row));
            for (int number = 1; number <= map.getMaxSeatNumber(); number++) {
                // No strut between seats: each SeatButton's margin, where a selected seat grows, is the gap.
                if (number > 1 && number == aisleAfter + 1) line.add(Box.createHorizontalStrut(14));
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
            line.setMaximumSize(new Dimension(Integer.MAX_VALUE, SeatButton.SIZE.height));
            grid.add(line);
            if (rowIndex < map.getRows().size() - 1) {
                // With the seats' margins above and below, rows stay 15 px apart as before.
                grid.add(Box.createVerticalStrut(9));
            }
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
            if (!prices.containsKey(category)) continue;
            JPanel tier = new JPanel();
            tier.setOpaque(false);
            tier.setBorder(new EmptyBorder(3, 0, 10, 0));
            tier.setLayout(new BoxLayout(tier, BoxLayout.Y_AXIS));
            JPanel title = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
            title.setOpaque(false);
            title.add(swatch(SeatButton.categoryColor(category), ""));
            title.add(label(category.getDisplayName(), 14, SOFT_WHITE, Font.BOLD));
            title.add(label(UiSupport.money(prices.get(category)), 13, MUTED, Font.PLAIN));
            title.setAlignmentX(Component.LEFT_ALIGNMENT);
            title.setMaximumSize(new Dimension(Integer.MAX_VALUE, title.getPreferredSize().height));
            tier.add(title);
            tier.add(Box.createVerticalStrut(4));
            tier.add(wrappedText(rowSummary(rows.get(category)), 12, MUTED));
            tier.add(Box.createVerticalStrut(3));
            tier.add(wrappedText(String.join(" · ", category.getFacilities()), 12, DIM));
            tier.setMaximumSize(new Dimension(Integer.MAX_VALUE, tier.getPreferredSize().height));
            tiers.add(tier);
        }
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
        return buttons.stream().filter(SeatButton::isSelected).map(SeatButton::getSeat).toList();
    }

    private void updateSelection() {
        List<SeatVO> picked = selectedSeats();
        if (picked.isEmpty()) {
            selection.setText("Choose your seats above.");
            reserve.setText("Select seats to continue");
            reserve.setEnabled(false);
            reserve.setBackground(DISABLED_BUTTON);
            return;
        }
        BigDecimal total = picked.stream().map(s -> new BigDecimal(s.getPriceText()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        selection.setText(picked.size() + " seat" + (picked.size() == 1 ? "" : "s") + "  ·  "
                + String.join(", ", picked.stream().map(SeatVO::getLabel).toList()));
        boolean sellable = showtime != null && showtime.isSellable();
        reserve.setText(sellable ? "Continue to checkout · " + UiSupport.money(total) + "  →"
                : "Booking unavailable");
        reserve.setEnabled(sellable);
        reserve.setBackground(sellable ? Theme.ACCENT : DISABLED_BUTTON);
        reserve.setForeground(sellable ? Theme.ON_ACCENT : WHITE);
    }

    private void reserve() {
        if (!reserve.isEnabled()) return;
        SeatReservationDTO request = new SeatReservationDTO();
        request.setCustomerId(navigator.getCurrentCustomerId());
        request.setShowId(showtime.getShowId());
        request.setSeatIds(selectedSeats().stream().map(SeatVO::getSeatId).toList());
        reserve.setEnabled(false);
        reserve.setBackground(DISABLED_BUTTON);
        reserve.setText("Continuing…");
        MovieUiWork.run(this, () -> bookingSystem.reserveSeats(request), booking -> {
            if (booking != null) navigator.showCheckout(booking);
            if (isDisplayable()) refresh();
        });
    }

    private static JLabel rowLabel(String row) {
        JLabel label = label(row, 12, MUTED, Font.BOLD);
        label.setHorizontalAlignment(JLabel.CENTER);
        label.setPreferredSize(new Dimension(22, SeatButton.SIZE.height));
        label.setMinimumSize(label.getPreferredSize());
        label.setMaximumSize(label.getPreferredSize());
        return label;
    }

    private static JPanel keyItem(String symbol, Color color, String title) {
        JPanel item = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        item.setOpaque(false);
        item.add(swatch(color, symbol));
        item.add(label(title, 13, MUTED, Font.PLAIN));
        item.setAlignmentX(Component.LEFT_ALIGNMENT);
        item.setMaximumSize(new Dimension(Integer.MAX_VALUE, item.getPreferredSize().height));
        return item;
    }

    private static JTextArea wrappedText(String value, int size, Color color) {
        JTextArea text = new JTextArea(value);
        text.setOpaque(false);
        text.setEditable(false);
        text.setFocusable(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setForeground(color);
        text.setFont(text.getFont().deriveFont(Font.PLAIN, (float) size));
        text.setSize(156, 10000);
        Dimension sizeHint = new Dimension(156, text.getPreferredSize().height);
        text.setMinimumSize(sizeHint);
        text.setPreferredSize(sizeHint);
        text.setMaximumSize(sizeHint);
        text.setAlignmentX(Component.LEFT_ALIGNMENT);
        return text;
    }

    // Compact circular markers keep the legend distinct from selectable seats on the map.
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
        label.setForeground(WHITE);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 10f));
        label.setPreferredSize(new Dimension(18, 18));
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
