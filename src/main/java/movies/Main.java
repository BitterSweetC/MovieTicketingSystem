package movies;

import movies.dao.BookingDao;
import movies.dao.CustomerDao;
import movies.dao.FoodProviderDao;
import movies.dao.MovieDao;
import movies.dao.ShowDao;
import movies.dao.TheaterDao;
import movies.dao.impl.BookingDaoImpl;
import movies.dao.impl.AccountDaoImpl;
import movies.dao.impl.FoodProviderDaoImpl;
import movies.dao.impl.ServiceDaoImpl;
import movies.service.impl.FoodServiceImpl;
import movies.dao.impl.CustomerDaoImpl;
import movies.service.AccountService;
import movies.service.impl.AccountServiceImpl;
import movies.dao.impl.MovieDaoImpl;
import movies.dao.impl.ShowDaoImpl;
import movies.dao.impl.TheaterDaoImpl;
import movies.db.ConnectionFactory;
import movies.db.DatabaseLoader;
import movies.db.TransactionManager;
import movies.exception.DataAccessException;
import movies.service.BookingSystem;
import movies.service.PaymentService;
import movies.service.impl.BookingManager;
import movies.service.impl.BookingSystemImpl;
import movies.service.impl.MovieCatalog;
import movies.service.impl.MemberServices;
import movies.service.impl.MockPaymentServiceImpl;
import movies.ui.MainFrame;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.util.Locale;
import java.time.Clock;

// Wires the Impl classes together and starts Swing on the EDT.
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        start();
    }

    private static void start() {
        Locale.setDefault(Locale.ENGLISH);
        ConnectionFactory connections = openDatabase();

        Clock clock = Clock.systemDefaultZone();
        MovieDao movieDao = new MovieDaoImpl(connections);
        TheaterDao theaterDao = new TheaterDaoImpl(connections);
        ShowDao showDao = new ShowDaoImpl(connections, movieDao, theaterDao);
        BookingDao bookingDao = new BookingDaoImpl(connections, showDao, clock);
        TransactionManager transactions = new TransactionManager(connections);
        PaymentService payments = new MockPaymentServiceImpl();
        FoodProviderDao foodProviderDao = new FoodProviderDaoImpl();

        MovieCatalog movieCatalog = new MovieCatalog(movieDao, theaterDao, showDao, bookingDao, connections, clock);
        BookingManager bookingManager = new BookingManager(showDao, theaterDao, bookingDao, foodProviderDao, transactions, payments, clock);
        CustomerDao customerDao = new CustomerDaoImpl(clock);
        MemberServices members = new MemberServices(connections, payments, new ServiceDaoImpl(clock), customerDao, bookingDao, showDao, clock);
        BookingSystem bookingSystem = new BookingSystemImpl(movieCatalog, bookingManager, members, new FoodServiceImpl(foodProviderDao, members, payments));

        AccountService accounts = new AccountServiceImpl(connections, new AccountDaoImpl(clock), customerDao);
        SwingUtilities.invokeLater(() -> new MainFrame(bookingSystem, accounts).setVisible(true));
    }

    private static ConnectionFactory openDatabase() {
        try {
            ConnectionFactory connections = ConnectionFactory.fromProperties();
            new DatabaseLoader(connections, DatabaseLoader.DEFAULT_DIR).initializeIfEmpty();
            try (java.sql.Connection ignored = connections.getConnection()) {
                // Confirm that the application's database can be opened after first-time setup.
            }
            return connections;
        } catch (DataAccessException | java.sql.SQLException e) {
            JOptionPane.showMessageDialog(null, e.getMessage(), "Database not available", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
            return null;
        }
    }
}
