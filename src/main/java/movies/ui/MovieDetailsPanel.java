package movies.ui;

import movies.util.Copies;
import java.util.ArrayList;
import java.util.Collections;
import movies.entity.vo.MovieVO;
import movies.entity.vo.ShowtimeVO;
import movies.entity.vo.TheaterShowtimesVO;
import movies.service.BookingSystem;
import movies.ui.components.Theme;
import movies.ui.components.UiSupport;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * a film's information and, for the chosen night, every cinema showing it with its showtimes:
 * in one city, or in every city grouped by city. Clicking a showtime opens its seat, parking or
 * admission screen.
 */
public class MovieDetailsPanel extends JPanel {
    private final BookingSystem bookingSystem;
    private final Navigator navigator;
    private final JPanel page = new JPanel();
    private final JPanel dateRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 9, 0));
    private final JPanel results = new JPanel();
    private MovieVO movie;
    private String city; // null: every city
    private List<LocalDate> dates = Collections.emptyList();
    private LocalDate selectedDate;
    private int showtimeRequest; // only the newest request may fill the list

    public MovieDetailsPanel(BookingSystem bookingSystem, Navigator navigator) {
        super(new BorderLayout());
        this.bookingSystem = bookingSystem;
        this.navigator = navigator;
        add(UiSupport.backBar("Back to movies", navigator::showBrowse), BorderLayout.NORTH);
        page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));
        page.setBackground(Theme.BACKGROUND);
        page.setBorder(new EmptyBorder(22, 28, 34, 28));
        add(UiSupport.scroll(page), BorderLayout.CENTER);
        dateRow.setBackground(Theme.BACKGROUND);
        results.setLayout(new BoxLayout(results, BoxLayout.Y_AXIS));
        results.setOpaque(false);
        results.setAlignmentX(LEFT_ALIGNMENT);
    }

    // dates: the nights this movie plays; initialDate: the night picked on the browse screen, or null for the first one
    public void show(MovieVO movie, String city, List<LocalDate> dates, LocalDate initialDate) {
        this.movie = movie;
        this.city = city;
        this.dates = Copies.list(dates);
        selectedDate = initialDate != null && dates.contains(initialDate) ? initialDate : dates.isEmpty() ? null : dates.get(0);
        page.removeAll();
        page.add(hero(movie));
        page.add(Box.createVerticalStrut(28));
        page.add(UiSupport.label("Showtimes " + where(), 23, Theme.TEXT, Font.BOLD));
        page.add(Box.createVerticalStrut(5));
        page.add(UiSupport.label("Select a night, a cinema and a showtime.", 13, Theme.MUTED, Font.PLAIN));
        page.add(Box.createVerticalStrut(18));
        if (!dates.isEmpty()) {
            buildDateButtons();
            page.add(UiSupport.strip(dateRow));
            page.add(Box.createVerticalStrut(18));
        }
        page.add(results);
        refreshShowtimes();
        page.revalidate();
        page.repaint();
    }

    public void refreshShowtimes() {
        if (movie == null) return;
        int request = ++showtimeRequest;
        String movieId = movie.getMovieId();
        String selectedCity = city;
        LocalDate date = selectedDate;
        results.removeAll();
        results.add(message(date == null ? "Showtimes " + where() + " have not been announced yet." : "Loading showtimes…"));
        results.revalidate();
        results.repaint();
        if (date == null) return;
        MovieUiWork.run(this, () -> bookingSystem.findShows(movieId, selectedCity, date), theaters -> {
            if (request != showtimeRequest) return; // another night or movie was picked in the meantime
            results.removeAll();
            if (theaters == null) {
                results.add(message("Could not load showtimes. Select this date to try again."));
            } else if (theaters.isEmpty()) {
                results.add(message("No remaining showtimes " + where() + " on " + UiSupport.day(date) + "."));
            } else {
                // findShows sorts by city, so with every city each city's cinemas come together under its name
                String shownCity = null;
                for (TheaterShowtimesVO theater : theaters) {
                    if (selectedCity == null && !theater.getCity().equals(shownCity)) {
                        shownCity = theater.getCity();
                        results.add(cityHeader(shownCity, theaters));
                    }
                    results.add(theaterCard(theater));
                    results.add(Box.createVerticalStrut(16));
                }
            }
            results.revalidate();
            results.repaint();
        });
    }

    private JPanel hero(MovieVO movie) {
        JPanel facts = new JPanel();
        facts.setLayout(new BoxLayout(facts, BoxLayout.Y_AXIS));
        facts.setOpaque(false);
        facts.add(UiSupport.wrapped(movie.getTitle(), 460, 31, Theme.TEXT, Font.BOLD));
        facts.add(Box.createVerticalStrut(12));
        facts.add(UiSupport.label(movie.getAgeRating() + "  ·  " + movie.getDurationMinutes() + " min  ·  " + movie.getLanguage(), 15, Theme.TEXT, Font.PLAIN));
        facts.add(Box.createVerticalStrut(12));
        facts.add(UiSupport.label(String.join("  ·  ", movie.getGenres()), 14, Theme.MUTED, Font.PLAIN));
        facts.add(Box.createVerticalStrut(10));
        facts.add(UiSupport.label((movie.getReleaseDate().isAfter(LocalDate.now()) ? "Opens " : "Released ") + UiSupport.DATE.format(movie.getReleaseDate()), 13, Theme.MUTED, Font.PLAIN));
        facts.add(Box.createVerticalStrut(26));
        facts.add(UiSupport.label("About the movie", 17, Theme.TEXT, Font.BOLD));
        facts.add(Box.createVerticalStrut(9));
        facts.add(UiSupport.wrapped(movie.getDescription(), 460, 15, Theme.TEXT, Font.PLAIN));

        JPanel hero = new JPanel(new BorderLayout(30, 0));
        hero.setBackground(Theme.SURFACE);
        hero.setBorder(new EmptyBorder(26, 26, 26, 26));
        hero.setAlignmentX(LEFT_ALIGNMENT);
        hero.add(UiSupport.poster(movie.getPosterFile(), 210, 310), BorderLayout.WEST);
        hero.add(facts, BorderLayout.CENTER);
        return hero;
    }

    private void buildDateButtons() {
        dateRow.removeAll();
        for (LocalDate day : dates) {
            JButton button = UiSupport.button(UiSupport.day(day), day.equals(selectedDate) ? Theme.ACCENT : Theme.SURFACE);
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

    private static JLabel cityHeader(String name, List<TheaterShowtimesVO> theaters) {
        int count = 0;
        for (TheaterShowtimesVO theater : theaters) {
            if (theater.getCity().equals(name)) {
                count++;
            }
        }
        JLabel header = UiSupport.label(name + "   ·   " + count + (count == 1 ? " cinema" : " cinemas"), 19, Theme.TEXT, Font.BOLD);
        header.setBorder(new EmptyBorder(14, 2, 10, 0));
        return header;
    }

    private JPanel theaterCard(TheaterShowtimesVO theater) {
        JPanel card = UiSupport.card();
        card.add(UiSupport.label(theater.getTheaterName(), 20, Theme.TEXT, Font.BOLD));
        card.add(Box.createVerticalStrut(5));
        card.add(UiSupport.label(theater.getVenueLabel() + "  ·  " + theater.getAddress(), 13, Theme.MUTED, Font.PLAIN));
        // one row per area and its format (B11), with the times in order
        List<ShowtimeVO> shows = new ArrayList<>(theater.getShowtimes());
        shows.sort(Comparator.comparing(ShowtimeVO::getStartTime));
        Map<String, List<ShowtimeVO>> byArea = new LinkedHashMap<>();
        for (ShowtimeVO show : shows) {
            String area = show.getAreaName();
            String format = show.getFormatLabel();
            if (format != null && !format.trim().isEmpty()) {
                area += "  ·  " + format;
            }
            if (!byArea.containsKey(area)) {
                byArea.put(area, new ArrayList<>());
            }
            byArea.get(area).add(show);
        }
        for (Map.Entry<String, List<ShowtimeVO>> area : byArea.entrySet()) {
            card.add(Box.createVerticalStrut(20));
            card.add(UiSupport.label(area.getKey(), 15, Theme.TEXT, Font.BOLD));
            card.add(Box.createVerticalStrut(10));
            JPanel times = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
            times.setOpaque(false);
            times.setAlignmentX(LEFT_ALIGNMENT);
            ShowtimeVO pair = null;
            for (ShowtimeVO show : area.getValue()) {
                if (pair == null && show.isDoubleFeature()) {
                    pair = show;
                }
                JButton time = UiSupport.button(UiSupport.time(show.getStartTime()) + "  ·  " + UiSupport.money(show.getPriceText()), new Color(50, 52, 58));
                time.setEnabled(show.isSellable());
                time.setToolTipText(show.getNote() == null || show.getNote().trim().isEmpty() ? null : show.getNote());
                time.addActionListener(e -> navigator.showSelectionFromMovieDetails(show));
                times.add(time);
            }
            card.add(times);

            if (pair != null) {
                card.add(Box.createVerticalStrut(10));
                card.add(UiSupport.label("Double feature: " + pair.getMovieTitle() + " + " + pair.getSecondMovieTitle() + "  ·  one ticket covers both films", 13, Theme.MUTED, Font.PLAIN));
            }
        }
        return card;
    }

    private static JPanel message(String text) {
        JPanel card = UiSupport.card();
        card.add(UiSupport.label(text, 14, Theme.MUTED, Font.PLAIN));
        return card;
    }
}
