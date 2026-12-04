package movies.dao;

import java.sql.Connection;
import java.util.Set;

/**
 * Bookings. The three read queries below were added first because the seat map,
 * parking list and admission screen need them. An active booking is
 * CONFIRMED, or RESERVED with expires_at still in the future.
 */
public interface BookingDao {

    // Seat ids held by an active booking of that show.
    Set<String> findTakenSeatIds(Connection conn, String showId);

    // Parking space ids held by an active booking of that show.
    Set<String> findTakenSpaceIds(Connection conn, String showId);

    // Total admissions sold by active bookings of that show.
    int countAdmissions(Connection conn, String showId);
}
