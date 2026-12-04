package movies.dao.impl;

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
        Set<String> taken = ids(conn, sql, showId, "seat_id");

        // Demo occupancy for every indoor show, including shows added after the initial seed.
        // The show's id changes the ordering, so each show gets its own stable distribution.
        // Keep this in the availability query so callers share one source of occupied seats.
        String demoSql = "WITH available_seats AS ("
                + " SELECT s.seat_id,"
                + " ROW_NUMBER() OVER (ORDER BY CHECKSUM(sh.show_id, s.seat_id), s.seat_id) AS seat_rank,"
                + " COUNT(*) OVER () AS seat_count"
                + " FROM dbo.movie_show sh JOIN dbo.seat s ON s.area_id = sh.area_id"
                + " WHERE sh.show_id = ? AND s.accessibility_type = ''"
                + ") SELECT seat_id FROM available_seats"
                + " WHERE seat_rank <= CASE WHEN seat_count / 10 < 2 THEN 2"
                + " WHEN seat_count / 10 > 16 THEN 16 ELSE seat_count / 10 END";
        taken.addAll(ids(conn, demoSql, showId, "seat_id"));
        return taken;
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
}
