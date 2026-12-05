package movies.ui;

import movies.entity.vo.CinemaProgram;
import movies.entity.vo.MovieVO;
import movies.service.BookingSystem;
import movies.ui.components.UiSupport;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.basic.BasicMenuItemUI;
import javax.swing.plaf.basic.BasicPopupMenuUI;
import javax.swing.plaf.basic.BasicTextFieldUI;
import java.awt.*;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Function;

/** A theater's program and upcoming releases, grouped into poster shelves. */
public class BrowsePanel extends JPanel {
    private static final Color CANVAS = new Color(23, 24, 28);
    private static final Color SECONDARY = new Color(189, 192, 201);
    private static final Color TOOLBAR = new Color(16, 17, 20);
    private static final Color TOOLBAR_TEXT = new Color(247, 248, 250);
    private static final Color ACCENT = new Color(62, 146, 220);
    private final BookingSystem service;
    private final Navigator navigator;
    private final JButton cityButton = menuButton("City");
    private final JButton theaterButton = menuButton("Theater");
    private final JButton genreButton = menuButton("All genres");
    private final JButton sortButton = menuButton("Most popular");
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
    private List<String> cities = List.of();
    private List<String> genres = List.of();
    private String selectedCity;
    private CinemaProgram.Venue selectedTheater;
    private String selectedGenre = "All genres";
    private String selectedSort = "Most popular";
    private CinemaProgram program;
    private int generation;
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
        selectors.add(navOption("THEATER", theaterButton));
        selectors.add(navOption("GENRE", genreButton));
        selectors.add(navOption("SORT", sortButton));
        JButton reset = new JButton("Reset");
        reset.setForeground(new Color(181, 187, 197));
        reset.setFont(reset.getFont().deriveFont(Font.PLAIN, 13f));
        reset.setContentAreaFilled(false);
        reset.setBorder(new EmptyBorder(12, 8, 8, 0));
        reset.setFocusPainted(false);
        reset.setToolTipText("Reset city, theater, genre, sort, and search");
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
        cityButton.addActionListener(e -> showMenu(cityButton, cities, selectedCity, Function.identity(), name -> {
            if (!Objects.equals(selectedCity, name)) {
                selectedCity = name;
                cityButton.setText(name + "  ▾");
                selectedTheater = null;
                loadProgram();
            }
        }));
        theaterButton.addActionListener(e -> showMenu(theaterButton,
                program == null ? List.of() : program.getTheaters(), selectedTheater,
                CinemaProgram.Venue::getName, venue -> {
                    selectedTheater = venue;
                    theaterButton.setText(venue.getName() + "  ▾");
                    render();
                }));
        genreButton.addActionListener(e -> showMenu(genreButton, genres, selectedGenre,
                Function.identity(), value -> {
                    selectedGenre = value;
                    genreButton.setText(value + "  ▾");
                    render();
                }));
        sortButton.addActionListener(e -> showMenu(sortButton, List.of("Most popular", "Newest"),
                selectedSort, Function.identity(), value -> {
                    selectedSort = value;
                    sortButton.setText(value + "  ▾");
                    render();
                }));
        query.addActionListener(e -> render());
        search.addActionListener(e -> render());
        reset.addActionListener(e -> resetFilters());
    }

    private void resetFilters() {
        query.setText("");
        selectedGenre = "All genres";
        selectedSort = "Most popular";
        genreButton.setText(selectedGenre + "  ▾");
        sortButton.setText(selectedSort + "  ▾");

        if (cities.isEmpty()) {
            selectedCity = null;
            selectedTheater = null;
            cityButton.setText("City  ▾");
            theaterButton.setText("Theater  ▾");
            refresh();
            return;
        }
        String defaultCity = cities.contains("Los Angeles") ? "Los Angeles" : cities.get(0);
        boolean cityChanged = !defaultCity.equals(selectedCity);
        selectedCity = defaultCity;
        cityButton.setText(defaultCity + "  ▾");
        selectedTheater = null;
        if (cityChanged || program == null) {
            loadProgram();
        } else {
            selectedTheater = program.getTheaters().stream().findFirst().orElse(null);
            theaterButton.setText(selectedTheater == null ? "Theater  ▾" : selectedTheater.getName() + "  ▾");
            render();
        }
    }

    private static JButton menuButton(String text) {
        JButton button = new JButton(text + "  ▾");
        button.setFont(button.getFont().deriveFont(Font.BOLD, 14f));
        button.setForeground(TOOLBAR_TEXT);
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setBorder(new EmptyBorder(0, 0, 2, 0));
        button.getAccessibleContext().setAccessibleName(text);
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
                g.setColor(Color.WHITE);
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
        if (selectedCity != null) {
            loadProgram();
            return;
        }
        message("Loading cinemas…");
        MovieUiWork.run(this, () -> new Filters(service.getCities(), service.getGenres()), data -> {
            if (data == null || data.getCities().isEmpty()) {
                message(data == null ? "Could not load cinemas." : "No cinemas available.");
                return;
            }
            genres = new java.util.ArrayList<>();
            genres.add("All genres");
            genres.addAll(data.getGenres());
            cities = data.getCities();
            selectedCity = cities.contains("Los Angeles") ? "Los Angeles" : cities.get(0);
            cityButton.setText(selectedCity + "  ▾");
            loadProgram();
        });
    }

    private void loadProgram() {
        int request = ++generation;
        String selected = selectedCity;
        String previous = selectedTheater == null ? null : selectedTheater.getId();
        program = null;
        selectedTheater = null;
        theaterButton.setText("Theater  ▾");
        message("Loading movies…");
        MovieUiWork.run(this, () -> service.getCinemaProgram(selected), data -> {
            if (request != generation) return;
            if (data == null) {
                message("Could not load movies.");
                return;
            }
            program = data;
            selectedTheater = data.getTheaters().stream().filter(v -> v.getId().equals(previous))
                    .findFirst().orElseGet(() -> data.getTheaters().isEmpty() ? null : data.getTheaters().get(0));
            if (selectedTheater != null) {
                theaterButton.setText(selectedTheater.getName() + "  ▾");
            }
            render();
        });
    }

    private void render() {
        if (program == null) return;
        CinemaProgram.Venue venue = selectedTheater;
        if (venue == null) {
            message("No cinemas in this city.");
            return;
        }
        shelves.removeAll();
        addShelf("Movies in Theaters", venue.getMovies().stream()
                .filter(m -> !m.getReleaseDate().isAfter(program.getToday())).toList(), venue, false);
        addShelf("Coming Soon to Theaters", program.getUpcoming(), venue, true);
        shelves.revalidate();
        shelves.repaint();
    }

    private void addShelf(String heading, List<MovieVO> movies, CinemaProgram.Venue venue, boolean upcoming) {
        JPanel section = new JPanel(new BorderLayout(0, 9));
        section.setOpaque(false);
        section.setBorder(new EmptyBorder(8, 4, 16, 4));
        section.setAlignmentX(LEFT_ALIGNMENT);
        section.add(label(heading, 22), BorderLayout.NORTH);
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 0));
        row.setBackground(CANVAS);
        String title = query.getText().strip().toLowerCase(Locale.ROOT);
        Comparator<MovieVO> order = "Most popular".equals(selectedSort)
                ? Comparator.comparingInt(MovieVO::getViewCount).reversed()
                : Comparator.comparing(MovieVO::getReleaseDate).reversed();
        movies.stream().filter(m -> m.getTitle().toLowerCase(Locale.ROOT).contains(title))
                .filter(m -> "All genres".equals(selectedGenre) || m.getGenres().contains(selectedGenre))
                .sorted(order.thenComparing(MovieVO::getTitle)).forEach(m -> row.add(card(m, venue, upcoming)));
        if (row.getComponentCount() == 0) {
            section.add(label("No matching movies.", 14));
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

    private JButton card(MovieVO movie, CinemaProgram.Venue venue, boolean upcoming) {
        JButton button = new JButton();
        button.setLayout(new BorderLayout(0, 5));
        button.setContentAreaFilled(false);
        button.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        button.setPreferredSize(new Dimension(152, 262));
        button.setToolTipText(movie.getTitle());
        button.getAccessibleContext().setAccessibleName(movie.getTitle());
        button.add(MovieDetailsPanel.poster(movie, 144, 205), BorderLayout.NORTH);
        JLabel name = label(movie.getTitle(), 14);
        button.add(name);
        String detail = upcoming ? "Opens " + UiSupport.DATE.format(movie.getReleaseDate())
                : movie.getAgeRating() + "  ·  " + movie.getDurationMinutes() + " min";
        JLabel meta = label(detail, 12);
        meta.setForeground(SECONDARY);
        button.add(meta, BorderLayout.SOUTH);
        button.addActionListener(e -> {
            if (opening) return;
            opening = true;
            String selected = selectedCity;
            List<LocalDate> dates = venue.getDates().getOrDefault(movie.getMovieId(), List.of());
            MovieUiWork.run(this, () -> service.viewMovieDetails(movie.getMovieId()), result -> {
                opening = false;
                if (result != null && venue == selectedTheater)
                    navigator.showMovieDetails(result, selected, dates, venue.getId());
            });
        });
        return button;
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
