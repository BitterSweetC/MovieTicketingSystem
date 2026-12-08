package movies.dao;

import java.sql.SQLException;
import java.time.LocalDateTime;
import movies.entity.po.Show;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

// Reads shows and locks them while a booking is saved.
public interface ShowDao {

    Optional<Show> findById(String showId);

    /** Reads a day's shows in one batch, including both parts of each double feature. */
    List<Show> findByCityDate(String city, LocalDate date);

    // Every show in the city from that day on, earliest first; a blank city means every city.
    List<Show> findFromDate(String city, LocalDate from);

    // Shows of one movie in a city on a date, earliest first; a blank city means every city.
    List<Show> findByMovieCityDate(String movieId, String city, LocalDate date);

    // Both shows of a double feature, earliest first.
    List<Show> findPair(String pairId);

    /**
     * Locks the show rows (UPDLOCK, ROWLOCK) inside the caller's transaction, lower show_id first,
     * so two bookings for the same show wait in line.
     */
    void lockShows(Connection conn, Collection<String> showIds);

    Optional<SalesWindow> findSalesWindow(Connection connection, String showId) throws SQLException;

    final class SalesWindow {
        public final LocalDateTime startTime;
        public final LocalDateTime salesOpenAt;

        public SalesWindow(LocalDateTime startTime, LocalDateTime salesOpenAt) {
            this.startTime = startTime;
            this.salesOpenAt = salesOpenAt;
        }
    }
}
