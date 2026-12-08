package movies.ui;

import movies.entity.enums.VenueType;
import movies.entity.vo.BookingVO;
import movies.entity.vo.MovieVO;
import movies.entity.vo.ShowtimeVO;
import movies.service.BookingSystem;
import movies.service.AccountService;
import movies.entity.vo.CustomerVO;
import javax.swing.JButton;
import javax.swing.JLabel;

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
 * Account screens lead to movie browsing and seat selection.
 */
public class MainFrame extends JFrame implements Navigator {

    private static final long serialVersionUID = 1L;

    static final String BROWSE = "browse";
    static final String DETAILS = "details";
    static final String SEATS = "seats";
    static final String PARKING = "parking";
    static final String ADMISSION = "admission";
    static final String MY_BOOKINGS = "myBookings";

    private final transient BookingSystem bookingSystem;
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);

    private final BrowsePanel browsePanel;
    private final MovieDetailsPanel detailsPanel;
    private final SeatSelectionPanel seatPanel;
    private final ParkingSelectionPanel parkingPanel;
    private final AdmissionPanel admissionPanel;
    private final MyBookingsPanel myBookingsPanel;

    private static final String LOGIN = "login";
    private static final String REGISTER = "register";

    private final JPanel accountBar = new JPanel(new BorderLayout());
    private final JLabel accountLabel = new JLabel();
    private final JButton upgradeButton = new JButton("Upgrade");
    private String currentCustomerId;
    private transient CustomerVO currentCustomer;
    private JDialog seatDialog;

    public MainFrame(BookingSystem bookingSystem, AccountService accounts) {
        super("Movie Ticketing");
        this.bookingSystem = bookingSystem;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        browsePanel = new BrowsePanel(bookingSystem, this);
        detailsPanel = new MovieDetailsPanel(bookingSystem, this);
        seatPanel = new SeatSelectionPanel(bookingSystem, this);
        parkingPanel = new ParkingSelectionPanel(bookingSystem, this);
        admissionPanel = new AdmissionPanel(bookingSystem, this);
        myBookingsPanel = new MyBookingsPanel(bookingSystem, this);
        content.add(browsePanel, BROWSE);
        content.add(detailsPanel, DETAILS);
        content.add(seatPanel, SEATS);
        content.add(parkingPanel, PARKING);
        content.add(admissionPanel, ADMISSION);
        content.add(myBookingsPanel, MY_BOOKINGS);
        // Adds the food and seat service buttons to My Bookings.
        new TicketExtras(this, bookingSystem, myBookingsPanel, this::isPreferred);

        content.add(new LoginPanel(accounts, this::onSignedIn, this::showRegistration), LOGIN);
        content.add(new RegisterPanel(accounts, this::showLogin), REGISTER);

        JButton logOut = new JButton("Log out");
        logOut.addActionListener(event -> showLogin());
        accountBar.add(accountLabel, BorderLayout.CENTER);
        upgradeButton.addActionListener(event ->
                new UpgradeDialog(this, bookingSystem, currentCustomerId, this::refreshAccountBar)
                        .setVisible(true));
        JButton myBookings = new JButton("My Bookings");
        myBookings.addActionListener(event -> showMyBookings());

        JButton accountCenter = new JButton("Account Center");
        accountCenter.addActionListener(event -> {
            try {
                new AccountCenterDialog(this, accounts, accounts.getProfile(currentCustomerId),
                        this::refreshAccountBar, this::showMyBookings).setVisible(true);
            } catch (RuntimeException error) {
                javax.swing.JOptionPane.showMessageDialog(this, error.getMessage(), "Account Center",
                        javax.swing.JOptionPane.ERROR_MESSAGE);
            }
        });

        JPanel accountActions = new JPanel();
        accountActions.add(accountCenter);
        accountActions.add(myBookings);
        accountActions.add(upgradeButton);
        accountActions.add(logOut);
        accountBar.add(accountActions, BorderLayout.EAST);
        getContentPane().add(accountBar, BorderLayout.NORTH);
        getContentPane().add(content, BorderLayout.CENTER);
        showLogin();
    }

    private void showLogin() {
        setCurrentCustomerId(null);
        currentCustomer = null;
        accountBar.setVisible(false);
        showAccountPage(LOGIN, 460);
    }

    private void showRegistration() {
        showAccountPage(REGISTER, 600);
    }

    private void showAccountPage(String page, int height) {
        setExtendedState(JFrame.NORMAL);
        cards.show(content, page);
        setSize(520, height);
        setLocationRelativeTo(null);
    }

    private void onSignedIn(CustomerVO customer) {
        setCurrentCustomerId(customer.customerId());
        refreshAccountBar(customer);
        setSize(1200, 1000);
        setLocationRelativeTo(null);
        showBrowse();
    }

    private boolean isPreferred() {
        return currentCustomer != null && currentCustomer.level() == 1;
    }

    private void refreshAccountBar(CustomerVO customer) {
        currentCustomer = customer;
        boolean preferred = customer.level() == 1;
        accountLabel.setText(customer.name() + (preferred ? "  |  Preferred" : "  |  Basic"));
        upgradeButton.setVisible(!preferred);
        accountBar.setVisible(true);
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
    public void showMovieDetails(MovieVO movie, String city, java.util.List<LocalDate> dates, LocalDate initialDate) {
        detailsPanel.show(movie, city, dates, initialDate);
        cards.show(content, DETAILS);
    }

    @Override
    public void showLastMovieDetails() {
        cards.show(content, DETAILS);
    }

    @Override
    public void showLastShowtimes() {
        if (seatDialog != null) {
            seatDialog.dispose();
            seatDialog = null;
        }
        detailsPanel.refreshShowtimes();
        cards.show(content, DETAILS);
    }

    @Override
    public void showSelectionFromMovieDetails(ShowtimeVO showtime) {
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
