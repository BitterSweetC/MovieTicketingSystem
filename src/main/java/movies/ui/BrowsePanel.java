package movies.ui;

import java.util.Arrays;
import java.util.Collections;
import movies.entity.dto.MovieSearchDTO;
import movies.entity.enums.SortBy;
import movies.entity.vo.CinemaProgram;
import movies.entity.vo.MovieVO;
import movies.service.BookingSystem;
import movies.ui.components.CalendarPopup;
import movies.ui.components.Theme;
import movies.ui.components.UiSupport;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.TreeSet;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

/**
 * the movies playing in every city (or one city) on any night (or one night), and upcoming
 * releases, grouped into poster shelves. Title, genre and release date narrow the search.
 * The customer picks the night and the cinema on the movie's details screen.
 */
public class BrowsePanel extends JPanel {
    private static final int POSTER_WIDTH = 180;
    private static final int POSTER_HEIGHT = 256;
    private static final String ALL_CITIES = "All cities";
    private static final String ANY_NIGHT = "Any night";
    private static final String ALL_GENRES = "All genres";
    private static final String ANY_TIME = "Any time";
    private static final String MOST_POPULAR = "Most popular";
    private static final String NEWEST = "Newest";

    private final BookingSystem service;
    private final Navigator navigator;
    private final JTextField query = new JTextField() {
        // a hint in the empty field
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getText().isEmpty()) {
                g.setColor(new Color(150, 154, 164));
                g.drawString("Search by movie title", getInsets().left, (getHeight() + g.getFontMetrics().getAscent() - g.getFontMetrics().getDescent()) / 2);
            }
        }
    };
    private final JButton cityButton = flatButton(ALL_CITIES + "  ▾", "City");
    private final JButton nightButton = flatButton(ANY_NIGHT + "  ▾", "Night");
    private final JButton genreButton = flatButton(ALL_GENRES + "  ▾", "Genre");
    private final JButton releasedButton = flatButton(ANY_TIME + "  ▾", "Released on or after");
    private final JButton sortButton = flatButton(MOST_POPULAR + "  ▾", "Sort");
    private final JPanel shelves = new JPanel();
    // "All cities" followed by every city with a theater; empty until the first load
    private List<String> cities = Collections.emptyList();
    private List<String> genres = Collections.emptyList();
    private String selectedCity; // null: every city
    private List<LocalDate> nights = Collections.emptyList();
    private LocalDate selectedNight; // null: any night from today on
    private String selectedGenre = ALL_GENRES;
    private LocalDate selectedReleased; // released on or after; null: any time
    private String selectedSort = MOST_POPULAR;
    private CinemaProgram program;
    // movies with a sellable show that match the filters, as searchMovies returned them;
    // this includes movies that open later and already sell advance tickets
    private List<MovieVO> found;
    // the program and the search load at the same time; each answer is used only if it is the latest
    private int programRequest;
    private int searchRequest;
    private boolean opening;

    // the city and genre lists, loaded together off the Swing thread
    private static final class Filters {
        private final List<String> cities;
        private final List<String> genres;

        public Filters(List<String> cities, List<String> genres) {
            this.cities = cities;
            this.genres = genres;
        }

        public List<String> cities() { return cities; }
        public List<String> genres() { return genres; }
    }

    public BrowsePanel(BookingSystem service, Navigator navigator) {
        super(new BorderLayout());
        this.service = service;
        this.navigator = navigator;
        setBackground(Theme.BACKGROUND);

        query.setBackground(new Color(32, 34, 39));
        query.setForeground(Theme.TEXT);
        query.setCaretColor(Theme.TEXT);
        query.setFont(query.getFont().deriveFont(Font.PLAIN, 15f));
        query.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(56, 59, 66)), new EmptyBorder(0, 12, 0, 12)));
        query.getAccessibleContext().setAccessibleName("Movie title");
        JButton search = UiSupport.button("Search", Theme.ACCENT);
        JButton clear = UiSupport.button("Clear", Theme.SURFACE);
        clear.setToolTipText("Clear the movie title search");
        JPanel searchRow = new JPanel(new BorderLayout(18, 0));
        searchRow.setOpaque(false);
        searchRow.add(UiSupport.row(0, UiSupport.label("MOVIE", 22, Theme.ACCENT, Font.BOLD), UiSupport.label(" TICKETING", 22, Theme.TEXT, Font.BOLD)), BorderLayout.WEST);
        searchRow.add(query, BorderLayout.CENTER);
        searchRow.add(UiSupport.row(8, search, clear), BorderLayout.EAST);

        JButton reset = flatButton("Reset", "Reset filters");
        reset.setToolTipText("Show every city, any night, all genres and any release date again");
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEADING, 24, 0));
        filters.setOpaque(false);
        filters.add(option("CITY", cityButton));
        filters.add(option("NIGHT", nightButton));
        filters.add(option("GENRE", genreButton));
        filters.add(option("RELEASED", releasedButton));
        filters.add(option("SORT", sortButton));
        filters.add(option(" ", reset));

        JPanel header = new JPanel(new BorderLayout(0, 16));
        header.setBackground(Theme.TOOLBAR);
        header.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(47, 49, 54)), new EmptyBorder(16, 26, 14, 26)));
        header.add(searchRow, BorderLayout.NORTH);
        header.add(filters, BorderLayout.SOUTH);
        add(header, BorderLayout.NORTH);

        shelves.setLayout(new BoxLayout(shelves, BoxLayout.Y_AXIS));
        shelves.setBackground(Theme.BACKGROUND);
        shelves.setBorder(new EmptyBorder(12, 26, 24, 26));
        add(UiSupport.scroll(shelves), BorderLayout.CENTER);

        cityButton.addActionListener(e -> showMenu(cityButton, cities, selectedCity == null ? ALL_CITIES : selectedCity, name -> {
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
            new CalendarPopup(selectedNight, showNights::contains, Collections.emptySet(), ANY_NIGHT, night -> {
                selectNight(night);
                search();
            }).showBelow(nightButton);
        });
        genreButton.addActionListener(e -> showMenu(genreButton, genres, selectedGenre, genre -> {
            selectedGenre = genre;
            genreButton.setText(genre + "  ▾");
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
        sortButton.addActionListener(e -> showMenu(sortButton, Arrays.asList(MOST_POPULAR, NEWEST), selectedSort, sort -> {
            selectedSort = sort;
            sortButton.setText(sort + "  ▾");
            search();
        }));
        query.addActionListener(e -> search());
        search.addActionListener(e -> search());
        clear.addActionListener(e -> {
            query.setText("");
            search();
            query.requestFocusInWindow();
        });
        reset.addActionListener(e -> resetFilters());
    }

    public void refresh() {
        opening = false;
        if (!cities.isEmpty()) {
            loadProgram(true);
            return;
        }
        message("Loading cinemas…");
        MovieUiWork.run(this, () -> new Filters(service.getCities(), service.getGenres()), data -> {
            if (data == null || data.cities().isEmpty()) {
                message(data == null ? "Could not load cinemas." : "No cinemas available.");
                return;
            }
            genres = new ArrayList<>(Collections.singletonList(ALL_GENRES));
            genres.addAll(data.genres());
            cities = new ArrayList<>(Collections.singletonList(ALL_CITIES));
            cities.addAll(data.cities());
            selectedCity = null;
            cityButton.setText(ALL_CITIES + "  ▾");
            loadProgram(false);
        });
    }

    private void resetFilters() {
        if (cities.isEmpty()) {
            refresh();
            return;
        }
        query.setText("");
        selectedGenre = ALL_GENRES;
        selectedSort = MOST_POPULAR;
        genreButton.setText(ALL_GENRES + "  ▾");
        sortButton.setText(MOST_POPULAR + "  ▾");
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

    /**
     * load the program (the nights with shows, coming soon, release days) and run the search at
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
            Set<LocalDate> showDates = new TreeSet<>();
            for (CinemaProgram.Venue venue : data.getTheaters()) {
                for (List<LocalDate> dates : venue.getDates().values()) {
                    showDates.addAll(dates);
                }
            }
            nights = new ArrayList<>(showDates);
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

    // release dates of the movies this screen can show, marked on the RELEASED calendar
    private Set<LocalDate> releaseDays() {
        Set<LocalDate> days = new HashSet<>();
        for (CinemaProgram.Venue venue : program.getTheaters()) {
            for (MovieVO movie : venue.getMovies()) {
                days.add(movie.getReleaseDate());
            }
        }
        for (MovieVO movie : program.getUpcoming()) {
            days.add(movie.getReleaseDate());
        }
        return days;
    }

    // ask the service for the movies with a sellable show that match the filters
    private void search() {
        int request = ++searchRequest;
        MovieSearchDTO filters = new MovieSearchDTO();
        filters.setCity(selectedCity);
        filters.setViewingDate(selectedNight);
        filters.setTitle(query.getText().trim());
        filters.setGenre(ALL_GENRES.equals(selectedGenre) ? null : selectedGenre);
        filters.setReleaseDate(selectedReleased);
        filters.setSortBy(MOST_POPULAR.equals(selectedSort) ? SortBy.POPULARITY : SortBy.RELEASE_DATE);
        MovieUiWork.run(this, () -> service.searchMovies(filters), movies -> {
            if (request != searchRequest) return;
            found = movies == null ? Collections.emptyList() : movies;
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

    // title, genre and release date are search filters; city and night only say where and when
    private boolean filtering() {
        return !query.getText().trim().isEmpty() || !ALL_GENRES.equals(selectedGenre) || selectedReleased != null;
    }

    // browsing: the most popular movie, then what is playing and what opens later
    private void showShelves() {
        // with any night, a movie that opens later has only advance showtimes; it is listed under Coming Soon
        List<MovieVO> playing = new ArrayList<>();
        MovieVO mostViewed = null;
        for (MovieVO movie : found) {
            if (selectedNight == null && opensLater(movie)) {
                continue;
            }
            playing.add(movie);
            if (mostViewed == null || movie.getViewCount() > mostViewed.getViewCount()) {
                mostViewed = movie;
            }
        }
        if (mostViewed != null) {
            shelves.add(hero(mostViewed));
        }
        String where = selectedCity == null ? "" : " in " + selectedCity;
        String heading = selectedNight == null ? "Now Playing" + where : "Playing" + where + "  ·  " + nightLabel(selectedNight);
        String empty = selectedNight == null ? "No showtimes" + where + " yet." : "No showtimes" + where + " on " + UiSupport.day(selectedNight) + ".";
        addShelf(heading, null, playing, empty);
        addShelf("Coming Soon to Theaters", null, upcoming(), "No movies have been announced yet.");
    }

    /*
     * searching: every match in one list. Split into Now Playing and Coming Soon, a search for movies
     * released after today left Now Playing empty and looked as if nothing matched.
     */
    private void showResults() {
        List<MovieVO> results = new ArrayList<>(found);
        if (selectedNight == null) {
            // a movie that opens later without showtimes yet still matches a title, genre or release date
            Set<String> listed = new HashSet<>();
            for (MovieVO movie : found) {
                listed.add(movie.getMovieId());
            }
            for (MovieVO movie : upcoming()) {
                if (!listed.contains(movie.getMovieId())) {
                    results.add(movie);
                }
            }
        }
        results.sort(order());
        String count = results.size() == 1 ? "1 movie" : results.size() + " movies";
        addShelf("Search Results", count + "  ·  " + filterSummary(), results, "No movies match. Try another title, genre or release date, or press Reset.");
    }

    // for example "released on or after Dec 7, 2026  ·  every city  ·  any night"
    private String filterSummary() {
        List<String> parts = new ArrayList<>();
        String title = query.getText().trim();
        if (!title.isEmpty()) parts.add("title contains “" + title + "”");
        if (!ALL_GENRES.equals(selectedGenre)) parts.add(selectedGenre);
        if (selectedReleased != null) parts.add("released on or after " + UiSupport.DATE.format(selectedReleased));
        parts.add(selectedCity == null ? "every city" : "in " + selectedCity);
        parts.add(selectedNight == null ? "any night" : "showing " + nightLabel(selectedNight));
        return String.join("  ·  ", parts);
    }

    private boolean opensLater(MovieVO movie) {
        return movie.getReleaseDate().isAfter(program.getToday());
    }

    // the SORT choice, as searchMovies applies it
    private Comparator<MovieVO> order() {
        Comparator<MovieVO> first = MOST_POPULAR.equals(selectedSort) ? Comparator.comparingInt(MovieVO::getViewCount).reversed() : Comparator.comparing(MovieVO::getReleaseDate).reversed();
        return first.thenComparing(MovieVO::getTitle, String.CASE_INSENSITIVE_ORDER);
    }

    // coming-soon movies may have no shows yet, so searchMovies cannot find them; they are filtered here
    private List<MovieVO> upcoming() {
        String title = query.getText().trim().toLowerCase(Locale.ROOT);
        List<MovieVO> matches = new ArrayList<>();
        for (MovieVO movie : program.getUpcoming()) {
            if (!movie.getTitle().toLowerCase(Locale.ROOT).contains(title)) {
                continue;
            }
            if (!ALL_GENRES.equals(selectedGenre) && !movie.getGenres().contains(selectedGenre)) {
                continue;
            }
            if (selectedReleased != null && movie.getReleaseDate().isBefore(selectedReleased)) {
                continue;
            }
            matches.add(movie);
        }
        matches.sort(order());
        return matches;
    }

    // a heading over a row of movie cards that scrolls sideways; subheading may be null
    private void addShelf(String heading, String subheading, List<MovieVO> movies, String empty) {
        shelves.add(Box.createVerticalStrut(20));
        shelves.add(UiSupport.label(heading, 28, Theme.TEXT, Font.BOLD));
        if (subheading != null) {
            shelves.add(Box.createVerticalStrut(5));
            shelves.add(UiSupport.label(subheading, 13, Theme.MUTED, Font.PLAIN));
        }
        shelves.add(Box.createVerticalStrut(10));
        if (movies.isEmpty()) {
            shelves.add(UiSupport.label(empty, 14, Theme.MUTED, Font.PLAIN));
            return;
        }
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 0));
        row.setBackground(Theme.BACKGROUND);
        for (MovieVO movie : movies) {
            row.add(card(movie));
        }
        shelves.add(UiSupport.strip(row));
    }

    // the poster with the title and rating under it; a click opens the movie
    private JButton card(MovieVO movie) {
        JButton card = new JButton();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setContentAreaFilled(false);
        card.setFocusPainted(false);
        card.setBorder(new EmptyBorder(4, 4, 4, 4));
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        card.setToolTipText(movie.getTitle());
        card.getAccessibleContext().setAccessibleName(movie.getTitle());
        String detail = opensLater(movie) ? "Opens " + UiSupport.DATE.format(movie.getReleaseDate()) : movie.getAgeRating() + "  ·  " + movie.getDurationMinutes() + " min";
        card.add(UiSupport.poster(movie.getPosterFile(), POSTER_WIDTH, POSTER_HEIGHT));
        card.add(Box.createVerticalStrut(6));
        // a long title wraps onto a second line instead of ending in "…"
        card.add(UiSupport.wrapped(movie.getTitle(), 136, 14, Theme.TEXT, Font.BOLD));
        card.add(Box.createVerticalStrut(4));
        card.add(UiSupport.label(detail, 12, Theme.MUTED, Font.PLAIN));
        // every card has the same size, so the posters line up whether a title takes one line or two
        UiSupport.fixSize(card, POSTER_WIDTH + 8, POSTER_HEIGHT + 80);
        card.addActionListener(e -> openMovie(movie));
        return card;
    }

    // open the movie on the selected night; its details screen lists every cinema in the city showing it
    private void openMovie(MovieVO movie) {
        if (opening || program == null) return;
        opening = true;
        String selected = selectedCity;
        CinemaProgram shown = program;
        LocalDate night = selectedNight;
        Set<LocalDate> showDates = new TreeSet<>();
        for (CinemaProgram.Venue venue : shown.getTheaters()) {
            List<LocalDate> movieDates = venue.getDates().get(movie.getMovieId());
            if (movieDates != null) {
                showDates.addAll(movieDates);
            }
        }
        List<LocalDate> dates = new ArrayList<>(showDates);
        MovieUiWork.run(this, () -> service.viewMovieDetails(movie.getMovieId()), result -> {
            opening = false;
            // a program reload keeps the city, so only a city change in the meantime cancels the visit
            if (result != null && Objects.equals(selected, selectedCity))
                navigator.showMovieDetails(result, selected, dates, night);
        });
    }

    // the most-viewed movie in the results, large, with a button to its showtimes
    private JPanel hero(MovieVO movie) {
        JButton tickets = UiSupport.button("Get tickets  →", Theme.ACCENT);
        tickets.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        tickets.addActionListener(e -> openMovie(movie));
        JPanel text = new JPanel();
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.setOpaque(false);
        text.add(Box.createVerticalGlue());
        text.add(UiSupport.label(selectedCity == null ? "MOST POPULAR NOW" : "MOST POPULAR IN " + selectedCity.toUpperCase(Locale.ROOT), 12, Theme.ACCENT, Font.BOLD));
        text.add(Box.createVerticalStrut(8));
        text.add(UiSupport.wrapped(movie.getTitle(), 460, 34, Theme.TEXT, Font.BOLD));
        text.add(Box.createVerticalStrut(8));
        text.add(UiSupport.label(movie.getAgeRating() + "  ·  " + movie.getDurationMinutes() + " min  ·  " + String.join(", ", movie.getGenres()), 13, Theme.MUTED, Font.PLAIN));
        text.add(Box.createVerticalStrut(14));
        text.add(UiSupport.wrapped(movie.getDescription(), 460, 13, Theme.MUTED, Font.PLAIN));
        text.add(Box.createVerticalStrut(20));
        text.add(tickets);
        text.add(Box.createVerticalGlue());

        JPanel hero = new JPanel(new BorderLayout(28, 0));
        hero.setBackground(Theme.SURFACE);
        hero.setBorder(new EmptyBorder(24, 28, 24, 28));
        hero.setAlignmentX(LEFT_ALIGNMENT);
        hero.add(UiSupport.poster(movie.getPosterFile(), 168, 240), BorderLayout.WEST);
        hero.add(text, BorderLayout.CENTER);
        return hero;
    }

    // a list of choices under the button, with the current one marked
    private static void showMenu(JButton button, List<String> options, String selected, Consumer<String> choose) {
        if (options.isEmpty()) return; // the lists are still loading
        JPopupMenu menu = new JPopupMenu();
        for (String option : options) {
            JRadioButtonMenuItem item = new JRadioButtonMenuItem(option, option.equals(selected));
            item.addActionListener(e -> choose.accept(option));
            menu.add(item);
        }
        menu.show(button, 0, button.getHeight());
    }

    // a filter's caption over its button
    private static JPanel option(String caption, JButton button) {
        JPanel option = new JPanel(new BorderLayout(0, 4));
        option.setOpaque(false);
        option.add(UiSupport.label(caption, 10, new Color(153, 161, 174), Font.BOLD), BorderLayout.NORTH);
        option.add(button, BorderLayout.SOUTH);
        return option;
    }

    // a button that shows only its text
    private static JButton flatButton(String text, String accessibleName) {
        JButton button = new JButton(text);
        button.setForeground(Theme.TEXT);
        button.setFont(button.getFont().deriveFont(Font.BOLD, 14f));
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setBorder(new EmptyBorder(0, 0, 2, 0));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.getAccessibleContext().setAccessibleName(accessibleName);
        return button;
    }

    private void message(String text) {
        shelves.removeAll();
        shelves.add(UiSupport.label(text, 14, Theme.MUTED, Font.PLAIN));
        shelves.revalidate();
        shelves.repaint();
    }
}
