package movies.dao.impl;

import java.time.LocalDateTime;
import java.sql.Timestamp;
import java.util.Optional;
import movies.entity.Money;
import movies.dao.BookingDao;
import movies.exception.DataAccessException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Set;

public class BookingDaoImpl implements BookingDao {

    // A booking holds its seats, spaces or admissions while it is active.
    private static final String ACTIVE = "(b.current_status = 'CONFIRMED'"
            + " OR (b.current_status = 'RESERVED' AND b.expires_at > SYSDATETIME()))";

    @Override
    public Set<String> findTakenSeatIds(Connection conn, String showId) {
        String sql = "SELECT bs.seat_id FROM dbo.booking_seat bs"
                + " JOIN dbo.booking b ON b.booking_id = bs.booking_id"
                + " JOIN dbo.booking_show sh ON sh.booking_id = b.booking_id"
                + " WHERE sh.show_id = ? AND " + ACTIVE;
        return ids(conn, sql, showId, "seat_id");
    }

    @Override
    public Set<String> findTakenSpaceIds(Connection conn, String showId) {
        String sql = "SELECT bp.space_id FROM dbo.booking_parking bp"
                + " JOIN dbo.booking b ON b.booking_id = bp.booking_id"
                + " JOIN dbo.booking_show sh ON sh.booking_id = b.booking_id"
                + " WHERE sh.show_id = ? AND " + ACTIVE;
        return ids(conn, sql, showId, "space_id");
    }

    @Override
    public int countAdmissions(Connection conn, String showId) {
        String sql = "SELECT COALESCE(SUM(b.admission_count), 0) AS taken FROM dbo.booking b"
                + " JOIN dbo.booking_show sh ON sh.booking_id = b.booking_id"
                + " WHERE sh.show_id = ? AND " + ACTIVE;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, showId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("taken") : 0;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not count admissions of show " + showId, e);
        }
    }

    private Set<String> ids(Connection conn, String sql, String showId, String column) {
        Set<String> ids = new HashSet<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, showId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getString(column));
                }
            }
            return ids;
        } catch (SQLException e) {
            throw new DataAccessException("Could not read what is taken for show " + showId, e);
        }
    }

    @Override
    public boolean lockConfirmedBooking(Connection connection, String customerId, String bookingId)
            throws SQLException {
        try (var statement = connection.prepareStatement("""
                SELECT booking_id FROM dbo.booking WITH (UPDLOCK, ROWLOCK)
                WHERE booking_id = ? AND customer_id = ? AND current_status = 'CONFIRMED'
                """)) {
            statement.setString(1, bookingId);
            statement.setString(2, customerId);
            try (var rows = statement.executeQuery()) {
                return rows.next();
            }
        }
    }

    @Override
    public Optional<RefundDetails> findRefundDetails(Connection connection, String bookingId) throws SQLException {
        try (var statement = connection.prepareStatement("""
                SELECT b.payment_reference, b.total_price, MIN(ms.start_time)
                FROM dbo.booking b JOIN dbo.booking_show bs ON bs.booking_id = b.booking_id
                JOIN dbo.movie_show ms ON ms.show_id = bs.show_id
                WHERE b.booking_id = ?
                GROUP BY b.payment_reference, b.total_price
                """)) {
            statement.setString(1, bookingId);
            try (var rows = statement.executeQuery()) {
                return rows.next()
                        ? Optional.of(new RefundDetails(rows.getString(1), Money.of(rows.getBigDecimal(2)),
                                rows.getTimestamp(3).toLocalDateTime()))
                        : Optional.empty();
            }
        }
    }

    @Override
    public void markRefunded(Connection connection, String bookingId, LocalDateTime cancelledAt, String refundReference)
            throws SQLException {
        try (var statement = connection.prepareStatement("""
                UPDATE dbo.booking SET current_status = 'CANCELLED',
                    cancelled_at = ?, refund_reference = ?
                WHERE booking_id = ?
                """)) {
            statement.setTimestamp(1, Timestamp.valueOf(cancelledAt));
            statement.setString(2, refundReference);
            statement.setString(3, bookingId);
            statement.executeUpdate();
        }
    }
}
