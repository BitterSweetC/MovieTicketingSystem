package movies.dao;

import movies.entity.Money;
import movies.entity.po.booking.Booking;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Bookings and their tickets. An active booking is CONFIRMED, or RESERVED with expires_at still in
 * the future. Methods that take a Connection run inside the caller's transaction (TransactionManager);
 * the others open their own connection.
 */
public interface BookingDao {

    // ----- what is taken (the seat map, parking list and admission screen use these too) -----

    // Seat ids held by an active booking of that show.
    Set<String> findTakenSeatIds(Connection conn, String showId);

    // Parking space ids held by an active booking of that show.
    Set<String> findTakenSpaceIds(Connection conn, String showId);

    // Total admissions sold by active bookings of that show.
    int countAdmissions(Connection conn, String showId);

    // ----- checks used while booking -----

    // The customer's member level: 0 basic, 1 preferred, or -1 if there is no such customer.
    int findMemberLevel(Connection conn, String customerId);

    // True if a booking already has that confirmation code.
    boolean isConfirmationCodeUsed(Connection conn, String confirmationCode);

    // ----- writing -----

    // Saves a new booking with its show(s) and its seats or parking spaces.
    void insert(Connection conn, Booking booking);

    // Saves the booking's status, payment, cancellation and refund details.
    void updateStatus(Connection conn, Booking booking);

    // Saves the e-tickets of a booking that was just paid.
    void insertTickets(Connection conn, Booking booking);

    // Marks every unpaid booking whose hold has run out as EXPIRED. Returns how many were changed.
    int expireOverdue(Connection conn, LocalDateTime now);

    // ----- reading -----

    /**
     * Reads a booking and locks its row until the transaction ends, so paying and cancelling the same
     * booking wait in line and can never both succeed.
     */
    Optional<Booking> lockById(Connection conn, String bookingId);

    // A customer's bookings, newest first.
    List<Booking> findByCustomer(String customerId);

    // The booking a ticket belongs to.
    Optional<Booking> findByTicketId(String ticketId);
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
