package movies.dao.impl;

import movies.dao.BookingDao;
import movies.dao.ShowDao;
import movies.db.ConnectionFactory;
import movies.exception.DataAccessException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static movies.dao.impl.JdbcSupport.toTimestamp;

/**
 * JDBC access to booking, booking_show, booking_seat, booking_parking and ticket. The kind of
 * booking is not stored: it comes from the show's screening area (indoor auditorium -> SeatBooking,
 * drive-in lot -> ParkingBooking, outdoor area -> AdmissionBooking), the same way areas get theirs.
 * "Now" comes from the program's clock, so Java and SQL always agree on whether a hold has run out.
 */
public class BookingDaoImpl implements BookingDao {

    // A booking holds its seats, spaces or admissions while it is active. The ? is "now".
    private static final String ACTIVE = "(b.current_status = 'CONFIRMED'"
            + " OR (b.current_status = 'RESERVED' AND b.expires_at > ?))";

    private final ConnectionFactory connections;
    private final ShowDao showDao;
    private final Clock clock;

    public BookingDaoImpl(ConnectionFactory connections, ShowDao showDao, Clock clock) {
        this.connections = connections;
        this.showDao = showDao;
        this.clock = clock;
    }

    // ----- what is taken -----

    @Override
    public Set<String> findTakenSeatIds(Connection conn, String showId) {
        String sql = "SELECT bs.seat_id FROM dbo.booking_seat bs"
                + " JOIN dbo.booking b ON b.booking_id = bs.booking_id"
                + " JOIN dbo.booking_show sh ON sh.booking_id = b.booking_id"
                + " WHERE sh.show_id = ? AND " + ACTIVE;
        return ids(conn, sql, "seat_id", showId, now());
    }

    @Override
    public Set<String> findTakenSpaceIds(Connection conn, String showId) {
        String sql = "SELECT bp.space_id FROM dbo.booking_parking bp"
                + " JOIN dbo.booking b ON b.booking_id = bp.booking_id"
                + " JOIN dbo.booking_show sh ON sh.booking_id = b.booking_id"
                + " WHERE sh.show_id = ? AND " + ACTIVE;
        return ids(conn, sql, "space_id", showId, now());
    }

    @Override
    public int countAdmissions(Connection conn, String showId) {
        String sql = "SELECT COALESCE(SUM(b.admission_count), 0) AS taken FROM dbo.booking b"
                + " JOIN dbo.booking_show sh ON sh.booking_id = b.booking_id"
                + " WHERE sh.show_id = ? AND " + ACTIVE;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, showId);
            ps.setTimestamp(2, now());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("taken") : 0;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not count admissions of show " + showId, e);
        }
    }

    // ----- checks used while booking -----

    @Override
    public int findMemberLevel(Connection conn, String customerId) {
        String sql = "SELECT member_level FROM dbo.customer WHERE customer_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("member_level") : -1;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read customer " + customerId, e);
        }
    }

    @Override
    public boolean isConfirmationCodeUsed(Connection conn, String confirmationCode) {
        String sql = "SELECT 1 FROM dbo.booking WHERE confirmation_code = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, confirmationCode);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not check confirmation code", e);
        }
    }

    // ----- small JDBC helpers -----

    // "Now" from the program's clock, to the second like the datetime2(0) columns.
    private Timestamp now() {
        return toTimestamp(LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS));
    }

    // The ids in one column of a query's rows.
    private static Set<String> ids(Connection conn, String sql, String column, Object... params) {
        return new HashSet<>(strings(conn, sql, column, params));
    }

    // The values in one column of a query's rows, in the order they come back.
    private static List<String> strings(Connection conn, String sql, String column, Object... params) {
        List<String> values = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    values.add(rs.getString(column));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read booking data: " + e.getMessage(), e);
        }
        return values;
    }
}
