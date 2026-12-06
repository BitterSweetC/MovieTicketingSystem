package movies.ui;

import movies.entity.vo.MovieVO;
import movies.entity.vo.ShowtimeVO;
import movies.entity.vo.TheaterShowtimesVO;
import movies.service.BookingSystem;
import movies.ui.components.UiSupport;

import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Movie details and where it plays: each showtime with its theater, type, area, format,
 * times and price. A double feature shows both movies.
 */
public class ShowtimesPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final String[] COLUMNS = {"Theater", "Type", "Address", "Area", "Format", "Time", "Movie", "Price", "Note"};

    private final transient BookingSystem bookingSystem;
    private final transient Navigator navigator;
    private final JPanel details = new JPanel();
    private final JLabel status = new JLabel(" ");
    private final DefaultTableModel model = new DefaultTableModel(COLUMNS, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final JButton chooseButton = new JButton("Choose");
    private final transient List<ShowtimeVO> rows = new ArrayList<>();

    private transient MovieVO movie;
    private String city;
    private LocalDate date;
    private String theaterId;
    private int showtimeRequest;

    public ShowtimesPanel(BookingSystem bookingSystem, Navigator navigator) {
        super(new BorderLayout());
        this.bookingSystem = bookingSystem;
        this.navigator = navigator;

        JPanel top = new JPanel(new BorderLayout());
        JPanel nav = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton back = new JButton("Back to movie details");
        back.addActionListener(e -> navigator.showLastMovieDetails());
        nav.add(back);
        JPanel steps = new JPanel(new FlowLayout(FlowLayout.LEFT));
        steps.add(new JLabel("Step 2 of 4 · Choose a showtime and screening area"));
        JPanel navigation = new JPanel(new BorderLayout());
        navigation.add(nav, BorderLayout.WEST);
        navigation.add(steps, BorderLayout.EAST);
        top.add(navigation, BorderLayout.NORTH);
        details.setLayout(new BoxLayout(details, BoxLayout.Y_AXIS));
        top.add(details, BorderLayout.CENTER);
        top.add(status, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(e -> updateButton());
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        chooseButton.setEnabled(false);
        chooseButton.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row >= 0) {
                navigator.showSelection(rows.get(row));
            }
        });
        bottom.add(chooseButton);
        add(bottom, BorderLayout.SOUTH);
    }

    // Shows the movie and loads its showtimes in that city on that date.
    public void show(MovieVO movie, String city, LocalDate date, String theaterId) {
        this.movie = movie;
        this.city = city;
        this.date = date;
        this.theaterId = theaterId;
        refresh();
    }

    // Called each time the screen is shown: showtimes and availability may have changed.
    public void refresh() {
        if (movie == null) {
            return;
        }
        details.removeAll();
        details.add(new JLabel(movie.getTitle()));
        details.add(new JLabel(movie.getAgeRating() + ", " + movie.getDurationMinutes() + " min, "
                + String.join(", ", movie.getGenres()) + ", " + movie.getLanguage()));
        details.add(new JLabel("In theaters " + UiSupport.DATE.format(movie.getReleaseDate()) + " to "
                + UiSupport.DATE.format(movie.getEndDate()) + ", " + movie.getViewCount() + " views"));
        JTextArea description = new JTextArea(movie.getDescription(), 2, 60);
        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        description.setEditable(false);
        description.setAlignmentX(LEFT_ALIGNMENT);
        details.add(description);
        details.revalidate();

        rows.clear();
        model.setRowCount(0);
        String movieId = movie.getMovieId();
        String selectedCity = city;
        LocalDate selectedDate = date;
        String selectedTheater = theaterId;
        int request = ++showtimeRequest;
        status.setText("Loading showtimes...");
        updateButton();
        MovieUiWork.run(this, () -> bookingSystem.findShows(movieId, selectedCity, selectedDate), theaters -> {
            if (request != showtimeRequest) {
                return;
            }
            if (theaters == null) {
                status.setText("Could not load the showtimes.");
                return;
            }
            for (TheaterShowtimesVO theater : theaters) {
                if (!theater.getTheaterId().equals(selectedTheater)) {
                    continue;
                }
                for (ShowtimeVO showtime : theater.getShowtimes()) {
                    rows.add(showtime);
                    model.addRow(new Object[]{theater.getTheaterName(), theater.getVenueLabel(),
                            theater.getAddress() + ", " + theater.getCity(), showtime.getAreaName(),
                            showtime.getFormatLabel(), times(showtime), movies(showtime),
                            UiSupport.money(showtime.getPriceText())
                                    + (showtime.isDoubleFeature() ? " for both" : ""), showtime.getNote()});
                }
            }
            status.setText(rows.isEmpty()
                    ? "No more shows of " + movie.getTitle() + " at this theater on " + UiSupport.day(selectedDate) + "."
                    : "Showtimes at this theater on " + UiSupport.day(selectedDate) + ". Select a row and press Choose.");
            updateButton();
        });
    }

    private static String times(ShowtimeVO s) {
        String first = UiSupport.time(s.getStartTime()) + " – " + UiSupport.time(s.getEndTime());
        return s.isDoubleFeature()
                ? first + ", " + UiSupport.time(s.getSecondStartTime()) + " – " + UiSupport.time(s.getSecondEndTime())
                : first;
    }

    private static String movies(ShowtimeVO s) {
        return s.isDoubleFeature() ? s.getMovieTitle() + " + " + s.getSecondMovieTitle() : s.getMovieTitle();
    }

    private void updateButton() {
        int row = table.getSelectedRow();
        chooseButton.setEnabled(row >= 0 && row < rows.size() && rows.get(row).isSellable());
    }
}
