package movies.ui;

import movies.entity.dto.MovieSearchDTO;
import movies.entity.enums.SortBy;
import movies.entity.vo.CinemaProgram;
import movies.entity.vo.MovieVO;
import movies.service.BookingSystem;
import movies.ui.components.CalendarPopup;
import movies.ui.components.Theme;
import movies.ui.components.UiSupport;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/**
 * the movies playing in every city (or one city) on any night (or one night), and upcoming
 * releases, grouped into poster shelves. Title, genre and release date narrow the search.
 * The customer picks the night and the cinema on the movie's details screen.
 */
public class BrowsePanel extends JPanel {
    private static final int POSTER_WIDTH = 150;
    private static final int POSTER_HEIGHT = 214;
    private static final String ALL_CITIES = "All cities";
    private static final String ANY_NIGHT = "Any night";
    private static final String ALL_GENRES = "All genres";
    private static final String ANY_TIME = "Any time";
    private static final String MOST_POPULAR = "Most popular";
    private static final String NEWEST = "Newest";

    private final BookingSystem service;
    private final Navigator navigator;
    private final JTextField query = new JTextField();
    private final JComboBox<String> cityBox = new JComboBox<>();
    private final JButton nightButton = new JButton(ANY_NIGHT + "  ▾");
    private final JComboBox<String> genreBox = new JComboBox<>();
    private final JButton releaseButton = new JButton(ANY_TIME + "  ▾");
    private final JComboBox<String> sortBox = new JComboBox<>(new String[]{MOST_POPULAR, NEWEST});
    private boolean updating;
    private int columns = 5;
    private final List<JPanel> grids = new ArrayList<>();
    private final JPanel shelves = new JPanel();
    private String selectedCity; // null: every city
    private final Set<LocalDate> nights = new HashSet<>();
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

        query.getAccessibleContext().setAccessibleName("Movie title");
        JButton search = UiSupport.button("Search", Theme.ACCENT);
        JButton clear = UiSupport.button("Clear", Theme.SURFACE);
        JButton reset = new JButton("Reset");
        JPanel searchRow = new JPanel(new BorderLayout(12, 0));
        searchRow.setOpaque(false);
        searchRow.add(UiSupport.label("Movie title", 15, Theme.TEXT, Font.BOLD), BorderLayout.WEST);
        searchRow.add(query, BorderLayout.CENTER);
        JPanel searchButtons = new JPanel(new GridLayout(1, 2, 8, 0));
        searchButtons.setOpaque(false);
        searchButtons.add(search);
        searchButtons.add(clear);
        searchRow.add(searchButtons, BorderLayout.EAST);

        cityBox.addItem(ALL_CITIES);
        genreBox.addItem(ALL_GENRES);
        nightButton.setHorizontalAlignment(JButton.LEFT);
        releaseButton.setHorizontalAlignment(JButton.LEFT);
        nightButton.setEnabled(false);
        releaseButton.setEnabled(false);
        nightButton.setToolTipText("Choose a night with available showtimes");
        releaseButton.setToolTipText("Show movies released on or after this date");
        JPanel filters = new JPanel(new GridLayout(1, 6, 10, 0));
        filters.setOpaque(false);
        filters.add(option("City", cityBox));
        filters.add(option("Night", nightButton));
        filters.add(option("Genre", genreBox));
        filters.add(option("Released from", releaseButton));
        filters.add(option("Sort by", sortBox));
        filters.add(option(" ", reset));

        JPanel header = new JPanel(new BorderLayout(0, 12));
        header.setBackground(Theme.TOOLBAR);
        header.setBorder(new EmptyBorder(14, 20, 14, 20));
        header.add(searchRow, BorderLayout.NORTH);
        header.add(filters, BorderLayout.SOUTH);
        add(header, BorderLayout.NORTH);

        shelves.setLayout(new BoxLayout(shelves, BoxLayout.Y_AXIS));
        shelves.setBackground(Theme.BACKGROUND);
        shelves.setBorder(new EmptyBorder(0, 20, 20, 20));
        JScrollPane scroll = UiSupport.scroll(shelves);
        scroll.getViewport().addComponentListener(new ComponentAdapter() {
            public void componentResized(ComponentEvent event) {
                int count = Math.max(1, (event.getComponent().getWidth() - 40) / (POSTER_WIDTH + 20));
                if (columns == count) return;
                columns = count;
                for (JPanel grid : grids) {
                    grid.setLayout(new GridLayout(0, columns, 12, 16));
                }
                shelves.revalidate();
            }
        });
        add(scroll, BorderLayout.CENTER);

        cityBox.addActionListener(e -> {
            if (updating) return;
            String city = (String) cityBox.getSelectedItem();
            selectedCity = ALL_CITIES.equals(city) ? null : city;
            loadProgram(false);
        });
        nightButton.addActionListener(e -> nightCalendar().showBelow(nightButton));
        genreBox.addActionListener(e -> {
            if (updating) return;
            selectedGenre = (String) genreBox.getSelectedItem();
            search();
        });
        releaseButton.addActionListener(e -> releaseCalendar().showBelow(releaseButton));
        sortBox.addActionListener(e -> {
            if (updating) return;
            selectedSort = (String) sortBox.getSelectedItem();
            search();
        });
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
        if (cityBox.getItemCount() > 1) {
            loadProgram(true);
            return;
        }
        message("Loading cinemas…");
        MovieUiWork.run(this, () -> new Filters(service.getCities(), service.getGenres()), data -> {
            if (data == null || data.cities().isEmpty()) {
                message(data == null ? "Could not load cinemas." : "No cinemas available.");
                return;
            }
            updating = true;
            for (String genre : data.genres()) genreBox.addItem(genre);
            for (String city : data.cities()) cityBox.addItem(city);
            updating = false;
            loadProgram(false);
        });
    }

    private void resetFilters() {
        updating = true;
        query.setText("");
        cityBox.setSelectedIndex(0);
        genreBox.setSelectedIndex(0);
        sortBox.setSelectedIndex(0);
        nightButton.setText(ANY_NIGHT + "  ▾");
        releaseButton.setText(ANY_TIME + "  ▾");
        selectedCity = null;
        selectedGenre = ALL_GENRES;
        selectedSort = MOST_POPULAR;
        selectedNight = null;
        selectedReleased = null;
        updating = false;
        if (cityBox.getItemCount() == 1) refresh();
        else loadProgram(false);
    }

    /**
     * load the program (the nights with shows, coming soon, release days) and run the search at
     * the same time; the shelves are drawn once both have arrived. keepShelves leaves the current
     * shelves on screen while they reload, for a return from the details screen.
     */
    private void loadProgram(boolean keepShelves) {
        int request = ++programRequest;
        String city = selectedCity;
        nightButton.setEnabled(false);
        releaseButton.setEnabled(false);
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
            nights.clear();
            for (CinemaProgram.Venue venue : data.getTheaters()) {
                for (List<LocalDate> dates : venue.getDates().values()) {
                    nights.addAll(dates);
                }
            }
            nightButton.setEnabled(true);
            releaseButton.setEnabled(true);
            if (selectedNight != null && !nights.contains(selectedNight)) {
                selectedNight = null;
                nightButton.setText(ANY_NIGHT + "  ▾");
                search();
            } else {
                render();
            }
        });
        search();
    }

    private CalendarPopup nightCalendar() {
        return new CalendarPopup(selectedNight, nights::contains, Collections.emptySet(), ANY_NIGHT, day -> {
            selectedNight = day;
            nightButton.setText((day == null ? ANY_NIGHT : nightLabel(day)) + "  ▾");
            search();
        });
    }

    private CalendarPopup releaseCalendar() {
        return new CalendarPopup(selectedReleased, day -> true, releaseDays(), ANY_TIME, day -> {
            selectedReleased = day;
            releaseButton.setText((day == null ? ANY_TIME : UiSupport.DATE.format(day)) + "  ▾");
            search();
        });
    }

    private static String nightLabel(LocalDate night) {
        return night.equals(LocalDate.now()) ? "Tonight" : UiSupport.day(night);
    }

    // release dates of the movies this screen can show, marked on the release calendar
    private Set<LocalDate> releaseDays() {
        Set<LocalDate> days = new TreeSet<>();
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
        grids.clear();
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

    // movies with advance sales stay under Coming Soon until release
    private void showShelves() {
        // with any night, a movie that opens later has only advance showtimes; it is listed under Coming Soon
        List<MovieVO> playing = new ArrayList<>();
        for (MovieVO movie : found) {
            if (selectedNight == null && opensLater(movie)) {
                continue;
            }
            playing.add(movie);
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

    // one grid per section
    private void addShelf(String heading, String subheading, List<MovieVO> movies, String empty) {
        shelves.add(Box.createVerticalStrut(20));
        shelves.add(UiSupport.label(heading, 18, Theme.TEXT, Font.BOLD));
        if (subheading != null) {
            shelves.add(Box.createVerticalStrut(5));
            shelves.add(UiSupport.label(subheading, 13, Theme.MUTED, Font.PLAIN));
        }
        shelves.add(Box.createVerticalStrut(10));
        if (movies.isEmpty()) {
            shelves.add(UiSupport.label(empty, 14, Theme.MUTED, Font.PLAIN));
            return;
        }
        JPanel grid = new JPanel(new GridLayout(0, columns, 12, 16));
        grid.setOpaque(false);
        grid.setAlignmentX(LEFT_ALIGNMENT);
        for (MovieVO movie : movies) {
            grid.add(card(movie));
        }
        grids.add(grid);
        shelves.add(grid);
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
        card.add(UiSupport.wrapped(movie.getTitle(), 110, 14, Theme.TEXT, Font.BOLD));
        card.add(Box.createVerticalStrut(4));
        card.add(UiSupport.label(detail, 12, Theme.MUTED, Font.PLAIN));
        // every card has the same size, so the posters line up whether a title takes one line or two
        UiSupport.fixSize(card, POSTER_WIDTH + 8, POSTER_HEIGHT + 76);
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

    private static JPanel option(String caption, javax.swing.JComponent control) {
        JPanel option = new JPanel(new BorderLayout(0, 4));
        option.setOpaque(false);
        option.add(UiSupport.label(caption, 13, Theme.MUTED, Font.PLAIN), BorderLayout.NORTH);
        option.add(control, BorderLayout.CENTER);
        return option;
    }

    private void message(String text) {
        grids.clear();
        shelves.removeAll();
        shelves.add(UiSupport.label(text, 14, Theme.MUTED, Font.PLAIN));
        shelves.revalidate();
        shelves.repaint();
    }
}
