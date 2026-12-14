package movies.dao.impl;

import java.sql.ResultSet;
import java.sql.PreparedStatement;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import movies.dao.ServiceDao;
import movies.entity.vo.BookingExtraVO;
import movies.entity.vo.ServiceVO;

public final class ServiceDaoImpl implements ServiceDao {
    // Times are written in the program's local time, like every other time the program saves.
    private final Clock clock;

    public ServiceDaoImpl() {
        this(Clock.systemDefaultZone());
    }

    public ServiceDaoImpl(Clock clock) {
        this.clock = clock;
    }

    @Override
    public List<BookingExtraVO> findTickets(Connection connection, String customerId, String ticketId) throws SQLException {
        String sql =
                "SELECT b.booking_id, b.confirmation_code, t.ticket_id, mv.title, th.theater_id,\n"
                + "       th.display_name, th.venue_type, a.pickup_point,\n"
                + "       CASE WHEN seat.seat_id IS NOT NULL THEN CONCAT('Seat ', seat.row_label, seat.column_number)\n"
                + "            WHEN park.space_id IS NOT NULL THEN CONCAT('Parking ', park.label)\n"
                + "            ELSE 'General admission' END AS location,\n"
                + "       seat.category, screening.start_time\n"
                + "FROM dbo.ticket t\n"
                + "JOIN dbo.booking b ON b.booking_id = t.booking_id\n"
                + "CROSS APPLY (\n"
                + "    SELECT TOP (1) ms.movie_id, ms.area_id, ms.start_time\n"
                + "    FROM dbo.booking_show bs JOIN dbo.movie_show ms ON ms.show_id = bs.show_id\n"
                + "    WHERE bs.booking_id = b.booking_id\n"
                + "    ORDER BY ms.start_time, ms.show_id\n"
                + ") screening\n"
                + "JOIN dbo.movie mv ON mv.movie_id = screening.movie_id\n"
                + "JOIN dbo.screening_area a ON a.area_id = screening.area_id\n"
                + "JOIN dbo.theater th ON th.theater_id = a.theater_id\n"
                + "LEFT JOIN dbo.seat seat ON seat.seat_id = t.seat_id\n"
                + "LEFT JOIN dbo.parking_space park ON park.space_id = t.space_id\n"
                + "WHERE b.customer_id = ? AND b.current_status = 'CONFIRMED'\n";
        if (ticketId != null) {
            sql += " AND t.ticket_id = ?";
        }
        List<BookingExtraVO> tickets = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql + " ORDER BY screening.start_time DESC, t.ticket_id")) {
            statement.setString(1, customerId);
            if (ticketId != null) {
                statement.setString(2, ticketId);
            }
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    tickets.add(new BookingExtraVO(rows.getString(1), rows.getString(2), rows.getString(3), rows.getString(4), rows.getString(5), rows.getString(6), rows.getString(7), rows.getString(8), rows.getString(9), rows.getString(10), rows.getTimestamp(11).toLocalDateTime()));
                }
            }
        }
        return Collections.unmodifiableList(tickets);
    }

    @Override
    public List<ServiceVO> findSeatServices(Connection connection, String category, String ticketId) throws SQLException {
        String sql =
                "SELECT s.service_id, s.display_name, s.description, s.is_once_per_ticket\n"
                + "FROM dbo.service s JOIN dbo.service_category sc ON sc.service_id = s.service_id\n"
                + "WHERE s.eligibility_type = 'SEAT_SERVICE' AND sc.category = ?\n"
                + "  AND (s.is_once_per_ticket = 0 OR NOT EXISTS (\n"
                + "      SELECT 1 FROM dbo.service_request r\n"
                + "      WHERE r.service_id = s.service_id AND r.ticket_id = ?\n"
                + "  ))\n"
                + "ORDER BY s.display_name\n";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, category);
            statement.setString(2, ticketId);
            return readServices(statement);
        }
    }

    @Override
    public List<ServiceVO> findMembershipServices(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT service_id, display_name, description, is_once_per_ticket\n"
                + "FROM dbo.service WHERE eligibility_type = 'MEMBERSHIP_SERVICE' ORDER BY display_name\n")) {
            return readServices(statement);
        }
    }

    private List<ServiceVO> readServices(java.sql.PreparedStatement statement) throws SQLException {
        List<ServiceVO> services = new ArrayList<>();
        try (ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                services.add(new ServiceVO(rows.getString(1), rows.getString(2), rows.getString(3), rows.getBoolean(4)));
            }
        }
        return Collections.unmodifiableList(services);
    }

    @Override
    public String insertRequest(Connection connection, String customerId, String serviceId, String ticketId) throws SQLException {
        String id = UUID.randomUUID().toString();
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO dbo.service_request (request_id, customer_id, service_id, ticket_id, requested_at)\n"
                + "VALUES (?, ?, ?, ?, ?)\n")) {
            statement.setString(1, id);
            statement.setString(2, customerId);
            statement.setString(3, serviceId);
            statement.setString(4, ticketId);
            statement.setTimestamp(5, Timestamp.valueOf(LocalDateTime.now(clock)));
            statement.executeUpdate();
        }
        return id;
    }
}
