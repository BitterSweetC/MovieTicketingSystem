package movies.ui;

import movies.ui.components.Theme;
import movies.entity.vo.MovieVO;
import movies.entity.vo.ShowtimeVO;
import movies.entity.vo.TheaterShowtimesVO;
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
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import java.awt.AlphaComposite;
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
import java.awt.Image;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * A film's information and, for the chosen night, every cinema showing it with its showtimes:
 * in one city, or in every city grouped by city.
 */
public class MovieDetailsPanel extends JPanel {
    private static final Color BACKGROUND = Theme.BACKGROUND;
    private static final Color SURFACE = Theme.SURFACE;
    private static final Color WHITE = new Color(248, 249, 251);
    private static final Color MUTED = new Color(178, 183, 193);
    private static final DateTimeFormatter DATE_CHIP = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH);
    // Brighter than Theme.ACCENT, which the picked date and time also use, so the next step stands out.
    // White text on it still has a 4.8:1 contrast ratio.
    private static final Color PRIMARY = new Color(24, 112, 220);

    private final BookingSystem bookingSystem;
    private final Navigator navigator;
    private final JPanel page = new FitWidthPanel(new BorderLayout(0, 28));
    private final JPanel dateRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 9, 0));
    private final JPanel results = new JPanel();
    private final List<JButton> timeButtons = new ArrayList<>();
    private MovieVO movie;
    private String city; // null: every city
    private List<LocalDate> dates = List.of();
    private LocalDate selectedDate;
    private ShowtimeVO selectedShowtime;
    private final JButton continueButton = primaryButton("Select a time above");
    private int showtimeRequest;

    public MovieDetailsPanel(BookingSystem bookingSystem, Navigator navigator) {
        super(new BorderLayout());
        this.bookingSystem = bookingSystem;
        this.navigator = navigator;
        setBackground(BACKGROUND);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(new Color(16, 17, 20));
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(47, 49, 54)),
                new EmptyBorder(14, 28, 14, 28)));
        JButton brand = new JButton("<html><font color='#3177B7'>MOVIE</font> <font color='#FFFFFF'>TICKETING</font></html>");
        brand.setForeground(WHITE);
        brand.setFont(brand.getFont().deriveFont(Font.BOLD, 18f));
        brand.setContentAreaFilled(false);
        brand.setFocusPainted(false);
        brand.setBorder(null);
        brand.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        brand.setToolTipText("Back to movies");
        brand.getAccessibleContext().setAccessibleName("Movie Ticketing - back to movies");
        brand.addActionListener(e -> navigator.showBrowse());
        header.add(brand, BorderLayout.WEST);
        JButton back = new JButton("←  Back to movies");
        back.setForeground(WHITE);
        back.setFont(back.getFont().deriveFont(Font.PLAIN, 14f));
        back.setContentAreaFilled(false);
        back.setFocusPainted(false);
        back.setBorder(new EmptyBorder(8, 8, 8, 0));
        back.addActionListener(e -> navigator.showBrowse());
        header.add(back, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        page.setBackground(BACKGROUND);
        page.setBorder(new EmptyBorder(22, 28, 34, 28));
        JScrollPane scroll = new JScrollPane(page);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(BACKGROUND);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        BrowsePanel.darkScrollBar(scroll.getVerticalScrollBar(), JScrollBar.VERTICAL);
        scroll.getVerticalScrollBar().setUnitIncrement(24);
        add(scroll, BorderLayout.CENTER);
        dateRow.setBackground(BACKGROUND);
        results.setLayout(new BoxLayout(results, BoxLayout.Y_AXIS));
        results.setBackground(BACKGROUND);
        continueButton.setEnabled(false);
        continueButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        continueButton.addActionListener(e -> {
            if (selectedShowtime != null) navigator.showSelectionFromMovieDetails(selectedShowtime);
        });
    }

    // dates: the nights this movie plays; initialDate: the night chosen on the browse screen, or null.
    public void show(MovieVO movie, String city, List<LocalDate> dates, LocalDate initialDate) {
        ++showtimeRequest; // An earlier movie's asynchronous result must not replace this page.
        this.movie = movie;
        this.city = city;
        this.dates = List.copyOf(dates);
        selectedDate = initialDate != null && dates.contains(initialDate) ? initialDate
                : dates.isEmpty() ? null : dates.get(0);
        selectedShowtime = null;
        page.removeAll();
        page.add(hero(movie), BorderLayout.NORTH);
        page.add(showtimesSection(), BorderLayout.CENTER);
        refreshShowtimes();
        revalidate();
        repaint();
    }

    MovieVO currentMovie() {
        return movie;
    }

    public void refreshShowtimes() {
        if (movie == null) return;
        selectedShowtime = null;
        timeButtons.clear();
        continueButton.setText("Select a time above");
        continueButton.setEnabled(false);
        results.removeAll();
        if (selectedDate == null) {
            results.add(emptyMessage("Showtimes " + where() + " have not been announced yet."));
            results.revalidate();
            results.repaint();
            return;
        }
        results.add(emptyMessage("Loading showtimes…"));
        results.revalidate();
        results.repaint();
        String movieId = movie.getMovieId();
        LocalDate date = selectedDate;
        String selectedCity = city;
        int request = ++showtimeRequest;
        MovieUiWork.run(this, () -> bookingSystem.findShows(movieId, selectedCity, date), theaters -> {
            if (request != showtimeRequest) return;
            results.removeAll();
            if (theaters == null) {
                results.add(emptyMessage("Could not load showtimes. Select this date to try again."));
            } else {
                // findShows sorts by city, so with every city each city's cinemas come together under its name.
                String shownCity = null;
                for (TheaterShowtimesVO theater : theaters) {
                    if (selectedCity == null && !theater.getCity().equals(shownCity)) {
                        shownCity = theater.getCity();
                        results.add(cityHeader(shownCity, theaters));
                    } else if (results.getComponentCount() > 0) {
                        results.add(Box.createVerticalStrut(16));
                    }
                    results.add(theaterCard(theater));
                }
                if (theaters.isEmpty()) {
                    results.add(emptyMessage("No remaining showtimes " + where() + " on " + UiSupport.day(date) + "."));
                } else {
                    results.add(Box.createVerticalStrut(18));
                    results.add(continueButton);
                }
            }
            results.revalidate();
            results.repaint();
        });
    }

    private JPanel hero(MovieVO movie) {
        Image backdrop = posterImage(movie);
        JPanel hero = new JPanel(new BorderLayout(30, 0)) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setPaint(new GradientPaint(0, 0, new Color(23, 30, 43), getWidth(), 0, new Color(29, 38, 53)));
                g.fillRect(0, 0, getWidth(), getHeight());
                if (backdrop != null) {
                    int imageWidth = backdrop.getWidth(this);
                    int imageHeight = backdrop.getHeight(this);
                    if (imageWidth > 0 && imageHeight > 0) {
                        int cropHeight = Math.min(imageHeight, Math.max(1, imageWidth * getHeight() / 500));
                        int cropTop = (imageHeight - cropHeight) / 2;
                        g.setComposite(AlphaComposite.SrcOver.derive(0.22f));
                        g.drawImage(backdrop, getWidth() - 800, 0, getWidth() - 400, getHeight(),
                                0, cropTop, imageWidth, cropTop + cropHeight, this);
                        g.setComposite(AlphaComposite.SrcOver);
                        // Below 1200 px the backdrop starts left of a third of the width; starting the fade
                        // at its edge keeps that edge from showing as a light strip behind the title.
                        int fadeStart = Math.min(getWidth() / 3, getWidth() - 800);
                        g.setPaint(new GradientPaint(fadeStart, 0, new Color(28, 29, 34),
                                getWidth(), 0, new Color(28, 29, 34, 40)));
                        g.fillRect(fadeStart, 0, getWidth(), getHeight());
                    }
                }
                g.dispose();
            }
        };
        hero.setOpaque(false);
        hero.setBorder(new EmptyBorder(26, 26, 26, 26));
        hero.add(poster(movie, 210, 310), BorderLayout.WEST);

        JPanel facts = new JPanel();
        facts.setLayout(new BoxLayout(facts, BoxLayout.Y_AXIS));
        facts.setOpaque(false);
        facts.add(wrapped(movie.getTitle(), 31, Font.BOLD, 2));
        facts.add(Box.createVerticalStrut(12));
        facts.add(label(movie.getAgeRating() + "  ·  " + movie.getDurationMinutes() + " min  ·  "
                + movie.getLanguage(), 15, WHITE, Font.PLAIN));
        facts.add(Box.createVerticalStrut(12));
        facts.add(label(String.join("  ·  ", movie.getGenres()), 14, MUTED, Font.PLAIN));
        facts.add(Box.createVerticalStrut(10));
        String release = movie.getReleaseDate().isAfter(LocalDate.now()) ? "Opens " : "Released ";
        facts.add(label(release + UiSupport.DATE.format(movie.getReleaseDate()), 13, MUTED, Font.PLAIN));
        facts.add(Box.createVerticalStrut(26));
        facts.add(label("About the movie", 17, WHITE, Font.BOLD));
        facts.add(Box.createVerticalStrut(9));
        facts.add(wrapped(movie.getDescription(), 15, Font.PLAIN, 4));
        hero.add(facts, BorderLayout.CENTER);
        return hero;
    }

    private JPanel showtimesSection() {
        JPanel section = new JPanel(new BorderLayout(0, 18));
        section.setOpaque(false);
        JPanel heading = new JPanel(new BorderLayout(0, 5));
        heading.setOpaque(false);
        heading.add(label("Showtimes " + where(), 23, WHITE, Font.BOLD), BorderLayout.NORTH);
        heading.add(label("Select a night, a cinema and a showtime.", 13, MUTED, Font.PLAIN), BorderLayout.SOUTH);
        section.add(heading, BorderLayout.NORTH);

        if (!dates.isEmpty()) {
            buildDateButtons();
            JScrollPane dateStrip = new JScrollPane(dateRow, ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER,
                    ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
            dateStrip.setBorder(null);
            dateStrip.setBackground(BACKGROUND);
            dateStrip.getViewport().setBackground(BACKGROUND);
            BrowsePanel.darkScrollBar(dateStrip.getHorizontalScrollBar(), JScrollBar.HORIZONTAL);
            dateStrip.getHorizontalScrollBar().setUnitIncrement(90);
            dateStrip.setPreferredSize(new Dimension(1, 83));
            JPanel listing = new JPanel(new BorderLayout(0, 18));
            listing.setOpaque(false);
            listing.add(dateStrip, BorderLayout.NORTH);
            listing.add(results, BorderLayout.CENTER);
            section.add(listing, BorderLayout.CENTER);
        } else {
            section.add(results, BorderLayout.CENTER);
        }
        return section;
    }

    private void buildDateButtons() {
        dateRow.removeAll();
        for (LocalDate day : dates) {
            String name = day.equals(LocalDate.now()) ? "TODAY" : day.getDayOfWeek().name().substring(0, 3);
            JButton button = pill("<html><center>" + name + "<br>" + DATE_CHIP.format(day) + "</center></html>",
                    day.equals(selectedDate) ? Theme.ACCENT : SURFACE);
            button.setPreferredSize(new Dimension(88, 62));
            button.getAccessibleContext().setAccessibleName(UiSupport.day(day));
            button.addActionListener(e -> {
                selectedDate = day;
                buildDateButtons();
                refreshShowtimes();
            });
            dateRow.add(button);
        }
        dateRow.revalidate();
        dateRow.repaint();
    }

    private String where() {
        return city == null ? "in all cities" : "in " + city;
    }

    // "Boston · 3 cinemas" above a city's cards when every city is listed.
    private static JPanel cityHeader(String name, List<TheaterShowtimesVO> theaters) {
        long count = theaters.stream().filter(t -> t.getCity().equals(name)).count();
        JPanel header = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        header.setOpaque(false);
        header.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.setBorder(new EmptyBorder(14, 2, 10, 0));
        header.add(label(name, 19, WHITE, Font.BOLD));
        header.add(label("   ·   " + count + (count == 1 ? " cinema" : " cinemas"), 14, MUTED, Font.PLAIN));
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, header.getPreferredSize().height));
        return header;
    }

    private JPanel theaterCard(TheaterShowtimesVO theater) {
        JPanel card = surface();
        JLabel name = label(theater.getTheaterName(), 20, WHITE, Font.BOLD);
        name.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(name);
        card.add(Box.createVerticalStrut(5));
        JLabel address = label(theater.getVenueLabel() + "  ·  " + theater.getAddress(), 13, MUTED, Font.PLAIN);
        address.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(address);

        Map<String, List<ShowtimeVO>> byArea = new LinkedHashMap<>();
        theater.getShowtimes().stream().sorted(Comparator.comparing(ShowtimeVO::getStartTime)).forEach(show -> {
            String area = show.getAreaName() + (show.getFormatLabel().isBlank() ? "" : "  ·  " + show.getFormatLabel());
            byArea.computeIfAbsent(area, ignored -> new ArrayList<>()).add(show);
        });
        for (Map.Entry<String, List<ShowtimeVO>> entry : byArea.entrySet()) {
            card.add(Box.createVerticalStrut(18));
            JPanel group = new JPanel(new BorderLayout(0, 12));
            group.setAlignmentX(Component.LEFT_ALIGNMENT);
            group.setOpaque(false);
            group.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(64, 66, 73)));
            JLabel area = label(entry.getKey(), 15, WHITE, Font.BOLD);
            area.setBorder(new EmptyBorder(14, 0, 0, 0));
            group.add(area, BorderLayout.NORTH);
            JPanel times = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
            times.setOpaque(false);
            for (ShowtimeVO show : entry.getValue()) {
                JButton time = pill(UiSupport.time(show.getStartTime()) + "  ·  " + UiSupport.money(show.getPriceText()),
                        new Color(50, 52, 58));
                time.setEnabled(show.isSellable());
                time.setToolTipText(show.getNote() == null || show.getNote().isBlank()
                        ? "Select showtime" : show.getNote());
                time.addActionListener(e -> selectShowtime(show, time));
                timeButtons.add(time);
                times.add(time);
            }
            group.add(times, BorderLayout.CENTER);
            if (entry.getValue().stream().anyMatch(ShowtimeVO::isDoubleFeature)) {
                ShowtimeVO pair = entry.getValue().stream().filter(ShowtimeVO::isDoubleFeature).findFirst().orElseThrow();
                group.add(label("Double feature with " + pair.getSecondMovieTitle() + " · one ticket covers both films",
                        13, MUTED, Font.PLAIN), BorderLayout.SOUTH);
            }
            card.add(group);
        }
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, card.getPreferredSize().height));
        return card;
    }

    private void selectShowtime(ShowtimeVO show, JButton selectedButton) {
        selectedShowtime = show;
        for (JButton button : timeButtons) {
            boolean chosen = button == selectedButton;
            button.setBackground(chosen ? Theme.ACCENT : new Color(50, 52, 58));
            button.setForeground(chosen ? Theme.ON_ACCENT : WHITE);
        }
        String where = show.getTheaterName() == null ? "" : " at " + show.getTheaterName();
        String action = switch (show.getVenueType()) {
            case DRIVE_IN -> "Choose parking" + where + "  →";
            case OUTDOOR -> "Get tickets" + where + "  →";
            case INDOOR -> "Choose seats" + where + "  →";
        };
        continueButton.setText(action);
        continueButton.setEnabled(true);
    }

    private static JPanel surface() {
        JPanel panel = new JPanel() {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(SURFACE);
                g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
                g.dispose();
            }
        };
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(20, 24, 22, 24));
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        return panel;
    }

    private static JPanel emptyMessage(String text) {
        JPanel panel = surface();
        panel.add(label(text, 14, MUTED, Font.PLAIN));
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, panel.getPreferredSize().height));
        return panel;
    }

    private static JButton pill(String text, Color fill) {
        JButton button = new JButton(text) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(isEnabled() ? getBackground() : new Color(57, 58, 62));
                g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 11, 11);
                g.dispose();
                super.paintComponent(graphics);
            }
        };
        button.setBackground(fill);
        button.setForeground(fill.equals(Theme.ACCENT) ? Theme.ON_ACCENT : WHITE);
        button.setFont(button.getFont().deriveFont(Font.BOLD, 14f));
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setBorder(new EmptyBorder(11, 16, 11, 16));
        return button;
    }

    // The page's call to action after a showtime is picked: larger than the pills and a brighter blue.
    private static JButton primaryButton(String text) {
        JButton button = pill(text, PRIMARY);
        button.setForeground(Theme.ON_ACCENT);
        button.setFont(button.getFont().deriveFont(Font.BOLD, 17f));
        button.setBorder(new EmptyBorder(15, 30, 15, 30));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    private static JLabel label(String text, int size, Color color, int style) {
        JLabel label = new JLabel(text);
        label.setForeground(color);
        label.setFont(label.getFont().deriveFont(style, (float) size));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private static JTextArea wrapped(String text, int size, int style, int rows) {
        JTextArea area = new JTextArea(text == null ? "" : text, rows, 44);
        area.setOpaque(false);
        area.setForeground(WHITE);
        area.setFont(area.getFont().deriveFont(style, (float) size));
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setEditable(false);
        area.setFocusable(false);
        area.setBorder(null);
        area.setMaximumSize(new Dimension(Integer.MAX_VALUE, rows * area.getFontMetrics(area.getFont()).getHeight() + 6));
        area.setAlignmentX(Component.LEFT_ALIGNMENT);
        return area;
    }

    private static Image posterImage(MovieVO movie) {
        return posterImage(movie.getPosterFile());
    }

    private static Image posterImage(String file) {
        if (file == null || file.isBlank() || !file.equals(java.nio.file.Path.of(file).getFileName().toString())) {
            return null;
        }
        URL url = MovieDetailsPanel.class.getResource("/posters/" + file);
        return url == null ? null : new javax.swing.ImageIcon(url).getImage();
    }

    static JLabel poster(MovieVO movie, int width, int height) {
        return poster(movie.getPosterFile(), width, height);
    }

    // file: a name in src/main/resources/posters; a blank or unknown name shows a "No poster" box.
    static JLabel poster(String file, int width, int height) {
        JLabel poster = new JLabel("No poster available", JLabel.CENTER);
        poster.setOpaque(true);
        poster.setBackground(new Color(47, 49, 55));
        poster.setForeground(MUTED);
        poster.setPreferredSize(new Dimension(width, height));
        Image image = posterImage(file);
        if (image != null && image.getWidth(null) > 0 && image.getHeight(null) > 0) {
            poster.setIcon(new javax.swing.ImageIcon(fillFrame(image, width, height)));
            poster.setText("");
        }
        return poster;
    }

    // Scales the image to cover the whole frame and trims what overflows, centred. A landscape
    // image would otherwise sit in a thin strip with empty bars above and below.
    private static BufferedImage fillFrame(Image image, int width, int height) {
        double scale = Math.max((double) width / image.getWidth(null), (double) height / image.getHeight(null));
        int drawWidth = Math.max(1, (int) Math.ceil(image.getWidth(null) * scale));
        int drawHeight = Math.max(1, (int) Math.ceil(image.getHeight(null) * scale));
        // ImageIcon waits until the scaled image is fully loaded, so drawImage below draws all of it.
        Image scaled = new javax.swing.ImageIcon(
                image.getScaledInstance(drawWidth, drawHeight, Image.SCALE_SMOOTH)).getImage();
        BufferedImage frame = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = frame.createGraphics();
        g.drawImage(scaled, (width - drawWidth) / 2, (height - drawHeight) / 2, null);
        g.dispose();
        return frame;
    }

    /*
     * The scrolling page, always exactly as wide as the window shows. Sideways scrolling is off, so a
     * page laid out wider than the window had its right side cut off: the title's 44-column text area
     * alone asked for 1320 px. Tracking the width makes the text wrap to the window instead.
     */
    private static final class FitWidthPanel extends JPanel implements Scrollable {
        private static final long serialVersionUID = 1L;

        FitWidthPanel(LayoutManager layout) {
            super(layout);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        // Same steps as before: 24 px per wheel notch or arrow, one screen per page key.
        @Override
        public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
            return 24;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
            return orientation == SwingConstants.VERTICAL ? visible.height : visible.width;
        }
    }
}
