package movies.ui;

import movies.entity.enums.VenueType;
import movies.entity.vo.BookingVO;
import movies.entity.vo.MovieVO;
import movies.entity.vo.ShowtimeVO;
import movies.service.BookingSystem;

import javax.swing.JFrame;
import javax.swing.JDialog;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.Dialog;
import java.awt.Rectangle;
import java.time.LocalDate;

/**
 * The main window: one CardLayout that switches between screens.
 * This first version holds the "find a movie" screens. The login and register cards, a top bar
 * (customer, badge, My Bookings, Upgrade, Log out), CheckoutDialog and My Bookings are added later.
 */
public class MainFrame extends JFrame implements Navigator {

    private static final long serialVersionUID = 1L;

    static final String BROWSE = "browse";
    static final String DETAILS = "details";
    static final String SHOWTIMES = "showtimes";
    static final String SEATS = "seats";
    static final String PARKING = "parking";
    static final String ADMISSION = "admission";
    static final String MY_BOOKINGS = "myBookings";

    private final transient BookingSystem bookingSystem;
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);

    private final BrowsePanel browsePanel;
    private final MovieDetailsPanel detailsPanel;
    private final ShowtimesPanel showtimesPanel;
    private final SeatSelectionPanel seatPanel;
    private final ParkingSelectionPanel parkingPanel;
    private final AdmissionPanel admissionPanel;
    private final MyBookingsPanel myBookingsPanel;

    private String currentCustomerId;
    private boolean selectionFromMovieDetails;
    private JDialog seatDialog;

    public MainFrame(BookingSystem bookingSystem) {
        super("Movie Ticketing");
        this.bookingSystem = bookingSystem;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(new Dimension(1200, 1000));

        browsePanel = new BrowsePanel(bookingSystem, this);
        detailsPanel = new MovieDetailsPanel(bookingSystem, this);
        showtimesPanel = new ShowtimesPanel(bookingSystem, this);
        seatPanel = new SeatSelectionPanel(bookingSystem, this);
        parkingPanel = new ParkingSelectionPanel(bookingSystem, this);
        admissionPanel = new AdmissionPanel(bookingSystem, this);
        myBookingsPanel = new MyBookingsPanel(bookingSystem, this);
        content.add(browsePanel, BROWSE);
        content.add(detailsPanel, DETAILS);
        content.add(showtimesPanel, SHOWTIMES);
        content.add(seatPanel, SEATS);
        content.add(parkingPanel, PARKING);
        content.add(admissionPanel, ADMISSION);
        content.add(myBookingsPanel, MY_BOOKINGS);

        getContentPane().add(content, BorderLayout.CENTER);
        setLocationRelativeTo(null);
        showBrowse();
    }

    public BookingSystem getBookingSystem() {
        return bookingSystem;
    }

    // Set by the login screen.
    public void setCurrentCustomerId(String customerId) {
        this.currentCustomerId = customerId;
    }

    @Override
    public String getCurrentCustomerId() {
        return currentCustomerId;
    }

    @Override
    public void showBrowse() {
        browsePanel.refresh();
        cards.show(content, BROWSE);
    }

    @Override
    public void showMovieDetails(MovieVO movie, String city, java.util.List<LocalDate> dates, String theaterId) {
        detailsPanel.show(movie, city, dates, theaterId);
        cards.show(content, DETAILS);
    }

    @Override
    public void showLastMovieDetails() {
        cards.show(content, DETAILS);
    }

    @Override
    public void showShowtimes(MovieVO movie, String city, LocalDate date, String theaterId) {
        selectionFromMovieDetails = false;
        showtimesPanel.show(movie, city, date, theaterId);
        cards.show(content, SHOWTIMES);
    }

    @Override
    public void showLastShowtimes() {
        if (seatDialog != null) {
            seatDialog.dispose();
            seatDialog = null;
        }
        if (selectionFromMovieDetails) {
            detailsPanel.refreshShowtimes();
            cards.show(content, DETAILS);
        } else {
            showtimesPanel.refresh();
            cards.show(content, SHOWTIMES);
        }
    }

    @Override
    public void showSelectionFromMovieDetails(ShowtimeVO showtime) {
        selectionFromMovieDetails = true;
        if (showtime.getVenueType() != VenueType.INDOOR) {
            showSelection(showtime);
            return;
        }
        SeatSelectionPanel selection = new SeatSelectionPanel(bookingSystem, this);
        JDialog dialog = new JDialog(this, "Choose seats", Dialog.ModalityType.APPLICATION_MODAL);
        seatDialog = dialog;
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setContentPane(selection);
        Rectangle screen = getGraphicsConfiguration().getBounds();
        dialog.setSize(Math.min(1160, screen.width - 80), Math.min(820, screen.height - 100));
        dialog.setLocationRelativeTo(this);
        selection.show(showtime, detailsPanel.currentMovie());
        dialog.setVisible(true);
        if (seatDialog == dialog) seatDialog = null;
    }

    // The poster of the movie the customer opened; for a double feature that is one of the two.
    private String posterOf(ShowtimeVO showtime) {
        MovieVO movie = detailsPanel.currentMovie();
        if (movie != null && movie.getPosterFile() != null && !movie.getPosterFile().isBlank()
                && (movie.getPosterFile().equals(showtime.getPosterFile())
                || movie.getPosterFile().equals(showtime.getSecondPosterFile()))) {
            return movie.getPosterFile();
        }
        return showtime.getPosterFile();
    }

    @Override
    public void showSelection(ShowtimeVO showtime) {
        switch (showtime.getVenueType()) {
            case DRIVE_IN -> {
                parkingPanel.show(showtime, posterOf(showtime));
                cards.show(content, PARKING);
            }
            case OUTDOOR -> {
                admissionPanel.show(showtime, posterOf(showtime));
                cards.show(content, ADMISSION);
            }
            case INDOOR -> {
                seatPanel.show(showtime);
                cards.show(content, SEATS);
            }
        }
    }

    @Override
    public void showCheckout(BookingVO booking) {
        if (seatDialog != null) {
            seatDialog.dispose();
            seatDialog = null;
            detailsPanel.refreshShowtimes();
        }
        new CheckoutDialog(this, this, bookingSystem, booking).setVisible(true);
    }

    @Override
    public void showMyBookings() {
        if (seatDialog != null) {
            seatDialog.dispose();
            seatDialog = null;
        }
        myBookingsPanel.refresh();
        cards.show(content, MY_BOOKINGS);
    }
}
