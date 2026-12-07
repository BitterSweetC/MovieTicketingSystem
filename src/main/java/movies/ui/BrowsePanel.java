package movies.ui;

import movies.ui.components.Theme;
import movies.entity.dto.MovieSearchDTO;
import movies.entity.enums.SortBy;
import movies.entity.vo.CinemaProgram;
import movies.entity.vo.MovieVO;
import movies.service.BookingSystem;
import movies.ui.components.CalendarPopup;
import movies.ui.components.PosterBackdrop;
import movies.ui.components.UiSupport;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.basic.BasicMenuItemUI;
import javax.swing.plaf.basic.BasicPopupMenuUI;
import javax.swing.plaf.basic.BasicTextFieldUI;
import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The movies playing in every city (or one city) on any night (or one night), and upcoming
 * releases, grouped into poster shelves. Title, genre and release date narrow the search.
 * The customer picks the night and the cinema on the movie's details screen.
 */
public class BrowsePanel extends JPanel {
    private static final Color CANVAS = Theme.BACKGROUND;
    private static final Color SECONDARY = new Color(189, 192, 201);
    private static final Color TOOLBAR = Theme.TOOLBAR;
    private static final Color TOOLBAR_TEXT = new Color(247, 248, 250);
    private static final Color ACCENT = Theme.ACCENT;
    private static final int POSTER_WIDTH = 180;
    private static final int POSTER_HEIGHT = 256;
    private static final int CARD_WIDTH = POSTER_WIDTH + 8;
    private static final int CARD_HEIGHT = POSTER_HEIGHT + 80;
    private static final String ALL_CITIES = "All cities";
    private static final String ANY_NIGHT = "Any night";
    private static final String ANY_TIME = "Any time";
    private final BookingSystem service;
    private final Navigator navigator;
    private final JButton cityButton = menuButton(ALL_CITIES, "City");
    private final JButton nightButton = menuButton(ANY_NIGHT, "Night");
    private final JButton genreButton = menuButton("All genres", "Genre");
    private final JButton releasedButton = menuButton(ANY_TIME, "Released on or after");
    private final JButton sortButton = menuButton("Most popular", "Sort");
    private final JTextField query = new JTextField() {
        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (getText().isEmpty()) {
                graphics.setColor(new Color(150, 154, 164));
                FontMetrics metrics = graphics.getFontMetrics(getFont());
                graphics.drawString("Search by movie title", getInsets().left,
                        (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent());
            }
        }
    };
    private final JPanel shelves = new JPanel();
    // "All cities" followed by every city with a theater; empty until the first load.
    private List<String> cities = List.of();
    private List<String> genres = List.of();
    private String selectedCity; // null: every city
    private List<LocalDate> nights = List.of();
    private LocalDate selectedNight; // null: any night from today on
    private String selectedGenre = "All genres";
    private LocalDate selectedReleased; // released on or after; null: any time
    private String selectedSort = "Most popular";
    private CinemaProgram program;
    // Movies with a sellable show that match the filters, as searchMovies returned them;
    // this includes movies that open later and already sell advance tickets.
    private List<MovieVO> found;
    // The program and the search load at the same time; each answer is used only if it is the latest.
    private int programRequest;
    private int searchRequest;
    private boolean opening;

    public BrowsePanel(BookingSystem service, Navigator navigator) {
        super(new BorderLayout(0, 14));
        this.service = service;
        this.navigator = navigator;
        setBackground(CANVAS);
        setBorder(new EmptyBorder(0, 0, 12, 0));
        JPanel header = new JPanel(new BorderLayout(0, 16));
        header.setBackground(TOOLBAR);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(46, 48, 54)),
                new EmptyBorder(16, 26, 12, 26)));

        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEADING, 0, 8));
        brand.setOpaque(false);
        JLabel movie = new JLabel("MOVIE");
        movie.setFont(movie.getFont().deriveFont(Font.BOLD, 22f));
        movie.setForeground(ACCENT);
        JLabel ticketing = new JLabel(" TICKETING");
        ticketing.setFont(ticketing.getFont().deriveFont(Font.BOLD, 22f));
        ticketing.setForeground(TOOLBAR_TEXT);
        brand.add(movie);
        brand.add(ticketing);
        brand.setPreferredSize(new Dimension(240, 44));

        query.setUI(new BasicTextFieldUI());
        query.setOpaque(false);
        query.setForeground(TOOLBAR_TEXT);
        query.setCaretColor(TOOLBAR_TEXT);
        query.setFont(query.getFont().deriveFont(Font.PLAIN, 15f));
        query.setBorder(new EmptyBorder(0, 16, 0, 8));
        JPanel searchBox = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(new Color(32, 34, 39));
                g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 46, 46);
                g.setColor(new Color(56, 59, 66));
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 46, 46);
                g.dispose();
            }
        };
        searchBox.setOpaque(false);
        searchBox.setBorder(new EmptyBorder(3, 3, 3, 5));
        searchBox.setPreferredSize(new Dimension(100, 48));
        searchBox.add(query, BorderLayout.CENTER);
        JButton search = searchButton();
        searchBox.add(search, BorderLayout.EAST);

        JPanel topRow = new JPanel(new BorderLayout(18, 0));
        topRow.setOpaque(false);
        topRow.add(brand, BorderLayout.WEST);
        topRow.add(searchBox, BorderLayout.CENTER);
        header.add(topRow, BorderLayout.NORTH);

        JPanel selectors = new JPanel(new FlowLayout(FlowLayout.LEADING, 24, 0));
        selectors.setOpaque(false);
        selectors.add(navOption("CITY", cityButton));
        selectors.add(navOption("NIGHT", nightButton));
        selectors.add(navOption("GENRE", genreButton));
        selectors.add(navOption("RELEASED", releasedButton));
        selectors.add(navOption("SORT", sortButton));
        JButton reset = new JButton("Reset");
        reset.setForeground(new Color(181, 187, 197));
        reset.setFont(reset.getFont().deriveFont(Font.PLAIN, 13f));
        reset.setContentAreaFilled(false);
        reset.setBorder(new EmptyBorder(12, 8, 8, 0));
        reset.setFocusPainted(false);
        reset.setToolTipText("Show every city, any night, all genres and any release date again");
        JPanel navRow = new JPanel(new BorderLayout());
        navRow.setOpaque(false);
        navRow.add(selectors, BorderLayout.WEST);
        navRow.add(reset, BorderLayout.EAST);
        header.add(navRow, BorderLayout.SOUTH);
        add(header, BorderLayout.NORTH);
        shelves.setLayout(new BoxLayout(shelves, BoxLayout.Y_AXIS));
        shelves.setBackground(CANVAS);
        shelves.setBorder(new EmptyBorder(8, 22, 0, 22));
        JScrollPane page = new JScrollPane(shelves, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        darkScrollBar(page.getVerticalScrollBar(), JScrollBar.VERTICAL);
        page.getVerticalScrollBar().setUnitIncrement(30);
        page.setBorder(null);
        page.getViewport().setBackground(CANVAS);
        add(page);
        query.getAccessibleContext().setAccessibleName("Movie title");
        cityButton.addActionListener(e -> showMenu(cityButton, cities,
                selectedCity == null ? ALL_CITIES : selectedCity, Function.identity(), name -> {
                    String city = ALL_CITIES.equals(name) ? null : name;
                    if (!Objects.equals(selectedCity, city)) {
                        selectedCity = city;
                        cityButton.setText(name + "  ▾");
                        loadProgram(false);
                    }
                }));
        nightButton.setToolTipText("Choose the night you want to go");
        nightButton.addActionListener(e -> {
            if (program == null) return;
            Set<LocalDate> showNights = new HashSet<>(nights);
            new CalendarPopup(selectedNight, showNights::contains, Set.of(), ANY_NIGHT, night -> {
                selectNight(night);
                search();
            }).showBelow(nightButton);
        });
        genreButton.addActionListener(e -> showMenu(genreButton, genres, selectedGenre,
                Function.identity(), value -> {
                    selectedGenre = value;
                    genreButton.setText(value + "  ▾");
                    search();
                }));
        releasedButton.setToolTipText("Show movies released on or after a date");
        releasedButton.addActionListener(e -> {
            if (program == null) return;
            new CalendarPopup(selectedReleased, day -> true, releaseDays(), ANY_TIME, day -> {
                selectReleased(day);
                search();
            }).showBelow(releasedButton);
        });
        sortButton.addActionListener(e -> showMenu(sortButton, List.of("Most popular", "Newest"),
                selectedSort, Function.identity(), value -> {
                    selectedSort = value;
                    sortButton.setText(value + "  ▾");
                    search();
                }));
        query.addActionListener(e -> search());
        search.addActionListener(e -> search());
        reset.addActionListener(e -> resetFilters());
    }

    private void resetFilters() {
        if (cities.isEmpty()) {
            refresh();
            return;
        }
        query.setText("");
        selectedGenre = "All genres";
        selectedSort = "Most popular";
        genreButton.setText(selectedGenre + "  ▾");
        sortButton.setText(selectedSort + "  ▾");
        selectReleased(null);
        selectNight(null);
        if (selectedCity != null || program == null) {
            selectedCity = null;
            cityButton.setText(ALL_CITIES + "  ▾");
            loadProgram(false);
        } else {
            search();
        }
    }

    private static JButton menuButton(String text, String accessibleName) {
        JButton button = new JButton(text + "  ▾");
        button.setFont(button.getFont().deriveFont(Font.BOLD, 14f));
        button.setForeground(TOOLBAR_TEXT);
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setBorder(new EmptyBorder(0, 0, 2, 0));
        button.getAccessibleContext().setAccessibleName(accessibleName);
        return button;
    }

    private static JButton searchButton() {
        JButton button = new JButton() {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(ACCENT);
                g.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
                g.setColor(Theme.ON_ACCENT);
                g.setStroke(new BasicStroke(2));
                int x = getWidth() / 2 - 6;
                int y = getHeight() / 2 - 6;
                g.drawOval(x, y, 9, 9);
                g.drawLine(x + 8, y + 8, x + 13, y + 13);
                g.dispose();
            }
        };
        button.setPreferredSize(new Dimension(40, 40));
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.getAccessibleContext().setAccessibleName("Search movies");
        button.setToolTipText("Search movies");
        return button;
    }

    private static JPanel navOption(String caption, JButton button) {
        JPanel option = new JPanel(new BorderLayout(0, 4));
        option.setOpaque(false);
        JLabel label = new JLabel(caption);
        label.setForeground(new Color(153, 161, 174));
        label.setFont(label.getFont().deriveFont(Font.BOLD, 10f));
        option.add(label, BorderLayout.NORTH);
        option.add(button, BorderLayout.SOUTH);
        return option;
    }

    private static <T> void showMenu(JButton button, List<T> options, T selected,
                                     Function<T, String> name, java.util.function.Consumer<T> choose) {
        JPopupMenu menu = new JPopupMenu();
        menu.setUI(new BasicPopupMenuUI());
        menu.setBackground(new Color(35, 37, 43));
        menu.setBorder(BorderFactory.createLineBorder(new Color(68, 71, 80)));
        if (options.isEmpty()) {
            JMenuItem empty = new JMenuItem("No options available");
            empty.setEnabled(false);
            styleMenuItem(empty, false);
            menu.add(empty);
        }
        for (T option : options) {
            JMenuItem item = new JMenuItem(name.apply(option));
            styleMenuItem(item, Objects.equals(selected, option));
            item.addActionListener(e -> choose.accept(option));
            menu.add(item);
        }
        menu.show(button, 0, button.getHeight());
    }

    private static void styleMenuItem(JMenuItem item, boolean selected) {
        item.setUI(new BasicMenuItemUI() {
            @Override
            protected void installDefaults() {
                super.installDefaults();
                selectionBackground = new Color(55, 63, 76);
                selectionForeground = Color.WHITE;
            }
        });
        item.setBackground(new Color(35, 37, 43));
        item.setForeground(selected ? ACCENT : TOOLBAR_TEXT);
        item.setFont(item.getFont().deriveFont(Font.PLAIN, 14f));
        item.setBorder(new EmptyBorder(7, 14, 7, 18));
    }

    // The city and genre lists, loaded together off the Swing thread.
    private static final class Filters {
        private final List<String> cities;
        private final List<String> genres;

        Filters(List<String> cities, List<String> genres) {
            this.cities = cities;
            this.genres = genres;
        }

        List<String> getCities() { return cities; }
        List<String> getGenres() { return genres; }
    }

    public void refresh() {
        opening = false;
        if (!cities.isEmpty()) {
            loadProgram(true);
            return;
        }
        message("Loading cinemas…");
        MovieUiWork.run(this, () -> new Filters(service.getCities(), service.getGenres()), data -> {
            if (data == null || data.getCities().isEmpty()) {
                message(data == null ? "Could not load cinemas." : "No cinemas available.");
                return;
            }
            genres = new ArrayList<>();
            genres.add("All genres");
            genres.addAll(data.getGenres());
            List<String> choices = new ArrayList<>();
            choices.add(ALL_CITIES);
            choices.addAll(data.getCities());
            cities = choices;
            selectedCity = null;
            cityButton.setText(ALL_CITIES + "  ▾");
            loadProgram(false);
        });
    }

    /**
     * Loads the program (the nights with shows, coming soon, release days) and runs the search at
     * the same time; the shelves are drawn once both have arrived. keepShelves leaves the current
     * shelves on screen while they reload, for a return from the details screen.
     */
    private void loadProgram(boolean keepShelves) {
        int request = ++programRequest;
        String city = selectedCity;
        if (!keepShelves) {
            program = null;
            found = null;
            message("Loading movies…");
        }
        MovieUiWork.run(this, () -> service.getCinemaProgram(city), data -> {
            if (request != programRequest) return;
            if (data == null) {
                message("Could not load movies.");
                return;
            }
            program = data;
            nights = data.getTheaters().stream().map(CinemaProgram.Venue::getDates)
                    .flatMap(dates -> dates.values().stream()).flatMap(Collection::stream)
                    .distinct().sorted().toList();
            render();
        });
        search();
    }

    private void selectNight(LocalDate night) {
        selectedNight = night;
        nightButton.setText((night == null ? ANY_NIGHT : nightLabel(night)) + "  ▾");
    }

    private void selectReleased(LocalDate day) {
        selectedReleased = day;
        releasedButton.setText((day == null ? ANY_TIME : UiSupport.DATE.format(day) + " or later") + "  ▾");
    }

    private static String nightLabel(LocalDate night) {
        return night.equals(LocalDate.now()) ? "Tonight" : UiSupport.day(night);
    }

    // Release dates of the movies this screen can show, marked on the RELEASED calendar.
    private Set<LocalDate> releaseDays() {
        Set<LocalDate> days = new HashSet<>();
        program.getTheaters().forEach(venue -> venue.getMovies().forEach(m -> days.add(m.getReleaseDate())));
        program.getUpcoming().forEach(m -> days.add(m.getReleaseDate()));
        return days;
    }

    // Asks the service for the movies with a sellable show that match the filters.
    private void search() {
        int request = ++searchRequest;
        MovieSearchDTO filters = new MovieSearchDTO();
        filters.setCity(selectedCity);
        filters.setViewingDate(selectedNight);
        filters.setTitle(query.getText().strip());
        filters.setGenre("All genres".equals(selectedGenre) ? null : selectedGenre);
        filters.setReleaseDate(selectedReleased);
        filters.setSortBy("Most popular".equals(selectedSort) ? SortBy.POPULARITY : SortBy.RELEASE_DATE);
        MovieUiWork.run(this, () -> service.searchMovies(filters), movies -> {
            if (request != searchRequest) return;
            found = movies == null ? List.of() : movies;
            render();
        });
    }

    private void render() {
        if (program == null || found == null) return;
        shelves.removeAll();
        if (filtering()) {
            showResults();
        } else {
            showShelves();
        }
        shelves.revalidate();
        shelves.repaint();
    }

    // Title, genre and release date are search filters; city and night only say where and when.
    private boolean filtering() {
        return !query.getText().isBlank() || !"All genres".equals(selectedGenre) || selectedReleased != null;
    }

    // Browsing: the most popular movie, then what is playing and what opens later.
    private void showShelves() {
        // With any night, a movie that opens later has only advance showtimes; it is listed under Coming Soon.
        List<MovieVO> playing = selectedNight != null ? found
                : found.stream().filter(m -> !opensLater(m)).toList();
        if (!playing.isEmpty()) {
            shelves.add(hero(playing.stream().max(Comparator.comparingInt(MovieVO::getViewCount)).orElseThrow()));
        }
        String where = selectedCity == null ? "" : " in " + selectedCity;
        String heading = selectedNight == null ? "Now Playing" + where
                : "Playing" + where + "  ·  " + nightLabel(selectedNight);
        String empty = selectedNight == null ? "No showtimes" + where + " yet."
                : "No showtimes" + where + " on " + UiSupport.day(selectedNight) + ".";
        addShelf(heading, null, playing, empty);
        addShelf("Coming Soon to Theaters", null, upcoming(), "No movies have been announced yet.");
    }

    /*
     * Searching: every match in one list. Split into Now Playing and Coming Soon, a search for movies
     * released after today left Now Playing empty and looked as if nothing matched.
     */
    private void showResults() {
        List<MovieVO> results = new ArrayList<>(found);
        if (selectedNight == null) {
            // A movie that opens later without showtimes yet still matches a title, genre or release date.
            Set<String> listed = found.stream().map(MovieVO::getMovieId).collect(Collectors.toSet());
            upcoming().stream().filter(m -> !listed.contains(m.getMovieId())).forEach(results::add);
        }
        results.sort(order());
        String count = results.size() == 1 ? "1 movie" : results.size() + " movies";
        addShelf("Search Results", count + "  ·  " + filterSummary(), results,
                "No movies match. Try another title, genre or release date, or press Reset.");
    }

    // For example "released on or after Dec 7, 2026  ·  every city  ·  any night".
    private String filterSummary() {
        List<String> parts = new ArrayList<>();
        String title = query.getText().strip();
        if (!title.isEmpty()) parts.add("title contains “" + title + "”");
        if (!"All genres".equals(selectedGenre)) parts.add(selectedGenre);
        if (selectedReleased != null) parts.add("released on or after " + UiSupport.DATE.format(selectedReleased));
        parts.add(selectedCity == null ? "every city" : "in " + selectedCity);
        parts.add(selectedNight == null ? "any night" : "showing " + nightLabel(selectedNight));
        return String.join("  ·  ", parts);
    }

    private boolean opensLater(MovieVO movie) {
        return movie.getReleaseDate().isAfter(program.getToday());
    }

    // The SORT choice, as searchMovies applies it.
    private Comparator<MovieVO> order() {
        Comparator<MovieVO> first = "Most popular".equals(selectedSort)
                ? Comparator.comparingInt(MovieVO::getViewCount).reversed()
                : Comparator.comparing(MovieVO::getReleaseDate).reversed();
        return first.thenComparing(MovieVO::getTitle, String.CASE_INSENSITIVE_ORDER);
    }

    // Coming-soon movies may have no shows yet, so searchMovies cannot find them; they are filtered here.
    private List<MovieVO> upcoming() {
        String title = query.getText().strip().toLowerCase(Locale.ROOT);
        return program.getUpcoming().stream()
                .filter(m -> m.getTitle().toLowerCase(Locale.ROOT).contains(title))
                .filter(m -> "All genres".equals(selectedGenre) || m.getGenres().contains(selectedGenre))
                .filter(m -> selectedReleased == null || !m.getReleaseDate().isBefore(selectedReleased))
                .sorted(order()).toList();
    }

    // subheading may be null.
    private void addShelf(String heading, String subheading, List<MovieVO> movies, String empty) {
        JPanel section = new JPanel(new BorderLayout(0, 9));
        section.setOpaque(false);
        section.setBorder(new EmptyBorder(8, 4, 16, 4));
        section.setAlignmentX(LEFT_ALIGNMENT);
        JPanel title = new JPanel();
        title.setOpaque(false);
        title.setLayout(new BoxLayout(title, BoxLayout.Y_AXIS));
        title.add(label(heading, 28));
        if (subheading != null) {
            JLabel filters = label(subheading, 13);
            filters.setForeground(SECONDARY);
            title.add(Box.createVerticalStrut(5));
            title.add(filters);
        }
        section.add(title, BorderLayout.NORTH);
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 0));
        row.setBackground(CANVAS);
        movies.forEach(m -> row.add(card(m)));
        if (row.getComponentCount() == 0) {
            section.add(label(empty, 14));
        } else {
            JScrollPane strip = new JScrollPane(row, JScrollPane.VERTICAL_SCROLLBAR_NEVER,
                    JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
            strip.setBorder(null);
            strip.getViewport().setBackground(CANVAS);
            strip.setBackground(CANVAS);
            darkScrollBar(strip.getHorizontalScrollBar(), JScrollBar.HORIZONTAL);
            strip.getHorizontalScrollBar().setUnitIncrement(20);
            strip.setPreferredSize(new Dimension(1, row.getPreferredSize().height
                    + strip.getHorizontalScrollBar().getPreferredSize().height));
            section.add(strip);
        }
        section.setMaximumSize(new Dimension(Integer.MAX_VALUE, section.getPreferredSize().height));
        shelves.add(section);
    }

    static void darkScrollBar(JScrollBar bar, int orientation) {
        bar.setUI(new BasicScrollBarUI() {
            @Override
            protected void paintTrack(Graphics graphics, JComponent component, Rectangle bounds) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setColor(CANVAS);
                g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
                g.setColor(new Color(44, 46, 52));
                if (orientation == JScrollBar.HORIZONTAL) {
                    g.fillRoundRect(bounds.x + 2, bounds.y + 3, Math.max(0, bounds.width - 4),
                            Math.max(0, bounds.height - 6), 6, 6);
                } else {
                    g.fillRoundRect(bounds.x + 3, bounds.y + 2, Math.max(0, bounds.width - 6),
                            Math.max(0, bounds.height - 4), 6, 6);
                }
                g.dispose();
            }

            @Override
            protected void paintThumb(Graphics graphics, JComponent component, Rectangle bounds) {
                if (bounds.isEmpty()) return;
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(new Color(112, 116, 126));
                g.fillRoundRect(bounds.x + 2, bounds.y + 2, Math.max(0, bounds.width - 4),
                        Math.max(0, bounds.height - 4), 8, 8);
                g.dispose();
            }

            @Override
            protected JButton createDecreaseButton(int direction) {
                return zeroSizeButton();
            }

            @Override
            protected JButton createIncreaseButton(int direction) {
                return zeroSizeButton();
            }

            private JButton zeroSizeButton() {
                JButton button = new JButton();
                button.setPreferredSize(new Dimension(0, 0));
                button.setMinimumSize(new Dimension(0, 0));
                button.setMaximumSize(new Dimension(0, 0));
                return button;
            }
        });
        bar.setPreferredSize(orientation == JScrollBar.HORIZONTAL
                ? new Dimension(0, 12) : new Dimension(12, 0));
        bar.setBackground(CANVAS);
    }

    private JButton card(MovieVO movie) {
        JButton button = new JButton();
        button.setLayout(new BorderLayout(0, 5));
        button.setContentAreaFilled(false);
        button.setPreferredSize(new Dimension(CARD_WIDTH, CARD_HEIGHT));
        button.setToolTipText(movie.getTitle());
        button.getAccessibleContext().setAccessibleName(movie.getTitle());
        JLabel poster = MovieDetailsPanel.poster(movie, POSTER_WIDTH, POSTER_HEIGHT);
        button.add(poster, BorderLayout.NORTH);
        liftOnHover(button, poster);
        // HTML with a fixed width lets a long title wrap onto a second line instead of ending in "…".
        JLabel name = label("<html><body style='width: " + (POSTER_WIDTH - 10) + "px'>"
                + escape(movie.getTitle()) + "</body></html>", 14);
        String detail = opensLater(movie) ? "Opens " + UiSupport.DATE.format(movie.getReleaseDate())
                : movie.getAgeRating() + "  ·  " + movie.getDurationMinutes() + " min";
        JLabel meta = label(detail, 12);
        meta.setForeground(SECONDARY);
        // Stacked from the top, so the rating sits right under a one-line title as well as a two-line one.
        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.add(name);
        info.add(Box.createVerticalStrut(4));
        info.add(meta);
        button.add(info, BorderLayout.CENTER);
        button.addActionListener(e -> openMovie(movie));
        return button;
    }

    // On hover the card rises a few pixels and its poster gets a blue frame.
    private static void liftOnHover(JButton card, JLabel poster) {
        EmptyBorder resting = new EmptyBorder(4, 4, 4, 4);
        EmptyBorder lifted = new EmptyBorder(0, 4, 8, 4);
        card.setBorder(resting);
        card.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                card.setBorder(lifted);
                poster.setBorder(BorderFactory.createLineBorder(ACCENT, 2));
                card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                card.setBorder(resting);
                poster.setBorder(null);
            }
        });
    }

    // Opens the movie on the selected night; its details screen lists every cinema in the city showing it.
    private void openMovie(MovieVO movie) {
        if (opening || program == null) return;
        opening = true;
        String selected = selectedCity;
        CinemaProgram shown = program;
        LocalDate night = selectedNight;
        List<LocalDate> dates = shown.getTheaters().stream()
                .flatMap(venue -> venue.getDates().getOrDefault(movie.getMovieId(), List.of()).stream())
                .distinct().sorted().toList();
        MovieUiWork.run(this, () -> service.viewMovieDetails(movie.getMovieId()), result -> {
            opening = false;
            // A program reload keeps the city, so only a city change in the meantime cancels the visit.
            if (result != null && Objects.equals(selected, selectedCity))
                navigator.showMovieDetails(result, selected, dates, night);
        });
    }

    // The most-viewed movie in the results, large, over its own blurred poster.
    private JPanel hero(MovieVO movie) {
        PosterBackdrop backdrop = new PosterBackdrop(Theme.SURFACE);
        backdrop.setPosterFile(movie.getPosterFile());
        JPanel hero = new JPanel(new BorderLayout(28, 0)) {
            @Override
            protected void paintComponent(Graphics graphics) {
                backdrop.paint(graphics, getWidth(), getHeight());
            }
        };
        hero.setBorder(new EmptyBorder(24, 28, 24, 28));
        hero.setAlignmentX(LEFT_ALIGNMENT);
        hero.add(MovieDetailsPanel.poster(movie, 168, 240), BorderLayout.WEST);

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel eyebrow = label(selectedCity == null ? "MOST POPULAR NOW"
                : "MOST POPULAR IN " + selectedCity.toUpperCase(Locale.ROOT), 12);
        eyebrow.setForeground(ACCENT);
        eyebrow.setFont(eyebrow.getFont().deriveFont(Font.BOLD));
        JLabel title = label(movie.getTitle(), 34);
        String genres = String.join(", ", movie.getGenres());
        JLabel meta = label(movie.getAgeRating() + "  ·  " + movie.getDurationMinutes() + " min  ·  " + genres, 13);
        meta.setForeground(SECONDARY);
        // A fixed-width HTML body makes the JLabel wrap the description instead of cutting it off.
        JLabel about = label("<html><body style='width: 460px'>" + escape(movie.getDescription()) + "</body></html>", 13);
        about.setForeground(SECONDARY);
        JButton tickets = new JButton("Get tickets  →");
        tickets.setFont(tickets.getFont().deriveFont(Font.BOLD, 15f));
        tickets.setForeground(Theme.ON_ACCENT);
        tickets.setBackground(ACCENT);
        tickets.setOpaque(true);
        tickets.setBorderPainted(false);
        tickets.setFocusPainted(false);
        tickets.setBorder(new EmptyBorder(11, 22, 11, 22));
        tickets.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        tickets.addActionListener(e -> openMovie(movie));

        for (JComponent part : List.of(eyebrow, title, meta, about, tickets)) {
            part.setAlignmentX(LEFT_ALIGNMENT);
        }
        text.add(Box.createVerticalGlue());
        text.add(eyebrow);
        text.add(Box.createVerticalStrut(8));
        text.add(title);
        text.add(Box.createVerticalStrut(8));
        text.add(meta);
        text.add(Box.createVerticalStrut(14));
        text.add(about);
        text.add(Box.createVerticalStrut(20));
        text.add(tickets);
        text.add(Box.createVerticalGlue());
        hero.add(text, BorderLayout.CENTER);
        hero.setMaximumSize(new Dimension(Integer.MAX_VALUE, hero.getPreferredSize().height));

        JPanel spaced = new JPanel(new BorderLayout());
        spaced.setOpaque(false);
        spaced.setBorder(new EmptyBorder(12, 4, 10, 4));
        spaced.setAlignmentX(LEFT_ALIGNMENT);
        spaced.add(hero);
        spaced.setMaximumSize(new Dimension(Integer.MAX_VALUE, spaced.getPreferredSize().height));
        return spaced;
    }

    private static String escape(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static JLabel label(String text, int size) {
        JLabel label = new JLabel(text);
        label.setForeground(Color.WHITE);
        label.setFont(label.getFont().deriveFont(size >= 14 ? Font.BOLD : Font.PLAIN, (float) size));
        return label;
    }

    private void message(String text) {
        shelves.removeAll();
        shelves.add(label(text, 14));
        shelves.revalidate();
        shelves.repaint();
    }
}
