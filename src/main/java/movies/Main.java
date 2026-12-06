package movies;

import movies.dao.BookingDao;
import movies.dao.MovieDao;
import movies.dao.ShowDao;
import movies.dao.TheaterDao;
import movies.dao.impl.BookingDaoImpl;
import movies.dao.impl.MovieDaoImpl;
import movies.dao.impl.ShowDaoImpl;
import movies.dao.impl.TheaterDaoImpl;
import movies.db.ConnectionFactory;
import movies.db.DatabaseLoader;
import movies.exception.DataAccessException;
import movies.service.BookingSystem;
import movies.service.impl.BookingSystemImpl;
import movies.service.impl.MovieCatalog;
import movies.ui.MainFrame;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.time.Clock;

// Wires the Impl classes together and starts Swing on the EDT.
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        ConnectionFactory connections;
        try {
            connections = ConnectionFactory.fromProperties();
            new DatabaseLoader(connections, DatabaseLoader.DEFAULT_DIR).initializeIfEmpty();
            try (java.sql.Connection ignored = connections.getConnection()) {
                // Confirm that the application's database can be opened after first-time setup.
            }
        } catch (DataAccessException e) {
            JOptionPane.showMessageDialog(null, e.getMessage(), "Database not available", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
            return;
        } catch (java.sql.SQLException e) {
            JOptionPane.showMessageDialog(null, e.getMessage(), "Database not available", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
            return;
        }

        Clock clock = Clock.systemDefaultZone();
        MovieDao movieDao = new MovieDaoImpl(connections);
        TheaterDao theaterDao = new TheaterDaoImpl(connections);
        ShowDao showDao = new ShowDaoImpl(connections, movieDao, theaterDao);
        BookingDao bookingDao = new BookingDaoImpl(connections, showDao, clock);

        MovieCatalog movieCatalog = new MovieCatalog(movieDao, theaterDao, showDao, bookingDao, connections, clock);
        BookingSystem bookingSystem = new BookingSystemImpl(movieCatalog);

        SwingUtilities.invokeLater(() -> new MainFrame(bookingSystem).setVisible(true));
    }
}
