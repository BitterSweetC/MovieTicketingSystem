package movies.dao;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Optional;
import movies.entity.Money;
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

    boolean lockConfirmedBooking(Connection connection, String customerId, String bookingId) throws SQLException;

    Optional<RefundDetails> findRefundDetails(Connection connection, String bookingId) throws SQLException;

    void markRefunded(Connection connection, String bookingId, LocalDateTime cancelledAt, String refundReference)
            throws SQLException;

    final class RefundDetails {
        public final String paymentReference;
        public final Money totalPrice;
        public final LocalDateTime firstShowTime;

        public RefundDetails(String paymentReference, Money totalPrice, LocalDateTime firstShowTime) {
            this.paymentReference = paymentReference;
            this.totalPrice = totalPrice;
            this.firstShowTime = firstShowTime;
        }
    }
}
