package movies.dao.impl;

import movies.dao.BookingDao;
import movies.dao.ShowDao;
import movies.db.ConnectionFactory;
import movies.entity.Money;
import movies.entity.enums.BookingStatus;
import movies.entity.po.Show;
import movies.entity.po.Ticket;
import movies.entity.po.area.DriveInScreeningArea;
import movies.entity.po.area.IndoorAuditorium;
import movies.entity.po.area.ParkingSpace;
import movies.entity.po.area.ScreeningArea;
import movies.entity.po.area.Seat;
import movies.entity.po.booking.AdmissionBooking;
import movies.entity.po.booking.Booking;
import movies.entity.po.booking.ParkingBooking;
import movies.entity.po.booking.SeatBooking;
import movies.exception.DataAccessException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static movies.dao.impl.JdbcSupport.getDateTime;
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

    private static final String COLUMNS = "b.booking_id, b.confirmation_code, b.customer_id, b.current_status,"
            + " b.admission_count, b.total_price, b.created_at, b.expires_at, b.paid_at, b.cancelled_at, b.purchase_member_level,"
            + " b.payment_reference, b.refund_reference";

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

    // ----- writing -----

    @Override
    public void insert(Connection conn, Booking booking) {
        String sql = "INSERT INTO dbo.booking (booking_id, confirmation_code, customer_id, current_status,"
                + " admission_count, total_price, created_at, expires_at, paid_at, cancelled_at,"
                + " payment_reference, refund_reference) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        int admissions = 0;
        if (booking instanceof AdmissionBooking) {
            AdmissionBooking admission = (AdmissionBooking) booking;
            admissions = admission.getAdmissionCount();
        }
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, booking.getBookingId());
            ps.setString(2, booking.getConfirmationCode());
            ps.setString(3, booking.getCustomerId());
            ps.setString(4, booking.getStatus().name());
            ps.setInt(5, admissions);
            ps.setBigDecimal(6, booking.calculateTotal().getAmount());
            ps.setTimestamp(7, toTimestamp(booking.getCreatedAt()));
            ps.setTimestamp(8, toTimestamp(booking.getExpiresAt()));
            ps.setTimestamp(9, toTimestamp(booking.getPaidAt()));
            ps.setTimestamp(10, toTimestamp(booking.getCancelledAt()));
            ps.setString(11, booking.getPaymentReference());
            ps.setString(12, booking.getRefundReference());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not save booking " + booking.getBookingId(), e);
        }
        for (Show show : booking.getShows()) {
            update(conn, "INSERT INTO dbo.booking_show (booking_id, show_id) VALUES (?, ?)", booking.getBookingId(), show.getShowId());
        }
        if (booking instanceof SeatBooking) {
            SeatBooking seats = (SeatBooking) booking;
            for (Seat seat : seats.getSeats()) {
                update(conn, "INSERT INTO dbo.booking_seat (booking_id, seat_id, unit_price) VALUES (?, ?, ?)", booking.getBookingId(), seat.getSeatId(), seats.getPriceOf(seat).getAmount());
            }
        } else if (booking instanceof ParkingBooking) {
            ParkingBooking parking = (ParkingBooking) booking;
            for (ParkingSpace space : parking.getParkingSpaces()) {
                update(conn, "INSERT INTO dbo.booking_parking (booking_id, space_id, unit_price) VALUES (?, ?, ?)", booking.getBookingId(), space.getSpaceId(), parking.getPriceOf(space).getAmount());
            }
        }
    }

    @Override
    public void updateStatus(Connection conn, Booking booking) {
        update(conn, "UPDATE dbo.booking SET current_status = ?, paid_at = ?, cancelled_at = ?,"
                        + " payment_reference = ?, refund_reference = ?, purchase_member_level = ? WHERE booking_id = ?",
                booking.getStatus().name(), toTimestamp(booking.getPaidAt()), toTimestamp(booking.getCancelledAt()),
                booking.getPaymentReference(), booking.getRefundReference(), booking.getPurchaseMemberLevel(), booking.getBookingId());
    }

    @Override
    public void insertTickets(Connection conn, Booking booking) {
        String sql = "INSERT INTO dbo.ticket (ticket_id, booking_id, seat_id, space_id, issued_at)"
                + " VALUES (?, ?, ?, ?, ?)";
        for (Ticket ticket : booking.getTickets()) {
            String seatId = ticket.getSeat() == null ? null : ticket.getSeat().getSeatId();
            String spaceId = ticket.getParkingSpace() == null ? null : ticket.getParkingSpace().getSpaceId();
            update(conn, sql, ticket.getTicketId(), booking.getBookingId(), seatId, spaceId, toTimestamp(ticket.getIssuedAt()));
        }
    }

    @Override
    public int expireOverdue(Connection conn, LocalDateTime now) {
        return update(conn, "UPDATE dbo.booking SET current_status = 'EXPIRED'"
                + " WHERE current_status = 'RESERVED' AND expires_at <= ?", toTimestamp(now));
    }

    // ----- reading -----

    @Override
    public Optional<Booking> lockById(Connection conn, String bookingId) {
        String sql = "SELECT " + COLUMNS + " FROM dbo.booking b WITH (UPDLOCK, ROWLOCK) WHERE b.booking_id = ?";
        List<Row> rows = readRows(conn, sql, bookingId);
        if (rows.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(load(conn, rows.get(0), new HashMap<>()));
    }

    @Override
    public List<Booking> findByCustomer(String customerId) {
        String sql = "SELECT " + COLUMNS + " FROM dbo.booking b WHERE b.customer_id = ?"
                + " ORDER BY b.created_at DESC, b.booking_id";
        try (Connection conn = connections.getConnection()) {
            Map<String, Show> showCache = new HashMap<>();
            List<Booking> bookings = new ArrayList<>();
            for (Row row : readRows(conn, sql, customerId)) {
                bookings.add(load(conn, row, showCache));
            }
            return bookings;
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the bookings of customer " + customerId, e);
        }
    }

    @Override
    public Optional<Booking> findByTicketId(String ticketId) {
        String sql = "SELECT " + COLUMNS + " FROM dbo.booking b"
                + " JOIN dbo.ticket t ON t.booking_id = b.booking_id WHERE t.ticket_id = ?";
        try (Connection conn = connections.getConnection()) {
            List<Row> rows = readRows(conn, sql, ticketId);
            if (rows.isEmpty()) {
                return Optional.empty();
            }
            return Optional.of(load(conn, rows.get(0), new HashMap<>()));
        } catch (SQLException e) {
            throw new DataAccessException("Could not read ticket " + ticketId, e);
        }
    }

    // ----- turning rows into a Booking -----

    // One row of the booking table, kept until its result set is closed.
    private static final class Row {
        private String bookingId;
        private String confirmationCode;
        private String customerId;
        private BookingStatus status;
        private int admissionCount;
        private BigDecimal totalPrice;
        private LocalDateTime createdAt;
        private LocalDateTime expiresAt;
        private LocalDateTime paidAt;
        private Integer purchaseMemberLevel;
        private LocalDateTime cancelledAt;
        private String paymentReference;
        private String refundReference;
    }

    private List<Row> readRows(Connection conn, String sql, String param) {
        List<Row> rows = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Row row = new Row();
                    row.bookingId = rs.getString("booking_id");
                    row.confirmationCode = rs.getString("confirmation_code");
                    row.customerId = rs.getString("customer_id");
                    row.status = BookingStatus.valueOf(rs.getString("current_status"));
                    row.admissionCount = rs.getInt("admission_count");
                    row.totalPrice = rs.getBigDecimal("total_price");
                    row.createdAt = getDateTime(rs, "created_at");
                    row.expiresAt = getDateTime(rs, "expires_at");
                    row.paidAt = getDateTime(rs, "paid_at");
                    int memberLevel = rs.getInt("purchase_member_level");
                    row.purchaseMemberLevel = rs.wasNull() ? null : memberLevel;
                    row.cancelledAt = getDateTime(rs, "cancelled_at");
                    row.paymentReference = rs.getString("payment_reference");
                    row.refundReference = rs.getString("refund_reference");
                    rows.add(row);
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read bookings", e);
        }
        return rows;
    }

    // Builds the right kind of Booking from its row, its shows, its seats or spaces, and its tickets.
    private Booking load(Connection conn, Row row, Map<String, Show> showCache) {
        List<Show> shows = new ArrayList<>();
        for (String showId : strings(conn, "SELECT show_id FROM dbo.booking_show WHERE booking_id = ?", "show_id", row.bookingId)) {
            Show show = showCache.get(showId);
            if (show == null) {
                show = showDao.findById(showId).orElseThrow(() -> new DataAccessException("Show " + showId + " of booking " + row.bookingId + " not found"));
                showCache.put(showId, show);
            }
            shows.add(show);
        }
        if (shows.isEmpty()) {
            throw new DataAccessException("Booking " + row.bookingId + " has no show");
        }
        shows.sort(Comparator.comparing(Show::getStartTime));

        Booking booking;
        ScreeningArea area = shows.get(0).getScreeningArea();
        if (area instanceof IndoorAuditorium) {
            IndoorAuditorium room = (IndoorAuditorium) area;
            booking = new SeatBooking(row.bookingId, row.confirmationCode, row.customerId, shows.get(0), seatPrices(conn, row.bookingId, room), row.createdAt, row.expiresAt);
        } else if (area instanceof DriveInScreeningArea) {
            DriveInScreeningArea lot = (DriveInScreeningArea) area;
            booking = new ParkingBooking(row.bookingId, row.confirmationCode, row.customerId, shows, spacePrices(conn, row.bookingId, lot), row.createdAt, row.expiresAt);
        } else {
            if (row.admissionCount <= 0) {
                throw new DataAccessException("Outdoor booking " + row.bookingId + " has no admissions");
            }
            BigDecimal perPerson = row.totalPrice.divide(BigDecimal.valueOf(row.admissionCount), 2, RoundingMode.HALF_UP);
            booking = new AdmissionBooking(row.bookingId, row.confirmationCode, row.customerId, shows, row.admissionCount, Money.of(perPerson), row.createdAt, row.expiresAt);
        }
        booking.setPurchaseMemberLevel(row.purchaseMemberLevel);
        booking.restoreSavedState(row.status, row.paidAt, row.cancelledAt, row.paymentReference, row.refundReference, tickets(conn, row.bookingId, area));
        return booking;
    }

    // The booked seats with their prices, in screen order (front row first).
    private Map<Seat, Money> seatPrices(Connection conn, String bookingId, IndoorAuditorium room) {
        Map<String, BigDecimal> prices = pricesById(conn, "SELECT seat_id AS id, unit_price FROM dbo.booking_seat WHERE booking_id = ?", bookingId);
        Map<Seat, Money> result = new LinkedHashMap<>();
        for (Seat seat : room.getSeats()) {
            if (prices.containsKey(seat.getSeatId())) {
                result.put(seat, Money.of(prices.get(seat.getSeatId())));
            }
        }
        if (result.size() != prices.size()) {
            throw new DataAccessException("A seat of booking " + bookingId + " is not in " + room.getName());
        }
        return result;
    }

    // The booked parking spaces with their prices, in label order.
    private Map<ParkingSpace, Money> spacePrices(Connection conn, String bookingId, DriveInScreeningArea lot) {
        Map<String, BigDecimal> prices = pricesById(conn, "SELECT space_id AS id, unit_price FROM dbo.booking_parking WHERE booking_id = ?", bookingId);
        Map<ParkingSpace, Money> result = new LinkedHashMap<>();
        for (ParkingSpace space : lot.getParkingSpaces()) {
            if (prices.containsKey(space.getSpaceId())) {
                result.put(space, Money.of(prices.get(space.getSpaceId())));
            }
        }
        if (result.size() != prices.size()) {
            throw new DataAccessException("A parking space of booking " + bookingId + " is not in " + lot.getName());
        }
        return result;
    }

    // The booking's tickets, with the seat or space each one points to.
    private List<Ticket> tickets(Connection conn, String bookingId, ScreeningArea area) {
        String sql = "SELECT ticket_id, seat_id, space_id, issued_at FROM dbo.ticket WHERE booking_id = ?"
                + " ORDER BY issued_at, ticket_id";
        List<Ticket> tickets = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, bookingId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Seat seat = null;
                    ParkingSpace space = null;
                    String seatId = rs.getString("seat_id");
                    String spaceId = rs.getString("space_id");
                    if (seatId != null && area instanceof IndoorAuditorium) {
                        IndoorAuditorium room = (IndoorAuditorium) area;
                        seat = room.findSeat(seatId).orElse(null);
                    }
                    if (spaceId != null && area instanceof DriveInScreeningArea) {
                        DriveInScreeningArea lot = (DriveInScreeningArea) area;
                        space = lot.findParkingSpace(spaceId).orElse(null);
                    }
                    tickets.add(new Ticket(rs.getString("ticket_id"), seat, space, getDateTime(rs, "issued_at")));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the tickets of booking " + bookingId, e);
        }
        tickets.sort(Comparator.comparingInt(ticket -> position(ticket, area)));
        return tickets;
    }

    // Where a ticket's seat or space is in the area (front row first), so tickets come in seat order.
    private static int position(Ticket ticket, ScreeningArea area) {
        if (ticket.getSeat() != null && area instanceof IndoorAuditorium) {
            IndoorAuditorium room = (IndoorAuditorium) area;
            return room.getSeats().indexOf(ticket.getSeat());
        }
        if (ticket.getParkingSpace() != null && area instanceof DriveInScreeningArea) {
            DriveInScreeningArea lot = (DriveInScreeningArea) area;
            return lot.getParkingSpaces().indexOf(ticket.getParkingSpace());
        }
        return 0;
    }

    // ----- small JDBC helpers -----

    // "Now" from the program's clock, to the second like the datetime2(0) columns.
    private Timestamp now() {
        return toTimestamp(LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS));
    }

    // Runs an INSERT or UPDATE with the given parameters and returns the number of rows changed.
    private static int update(Connection conn, String sql, Object... params) {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not save booking data: " + e.getMessage(), e);
        }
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

    // id -> unit price, from a query that returns the columns "id" and "unit_price".
    private static Map<String, BigDecimal> pricesById(Connection conn, String sql, String bookingId) {
        Map<String, BigDecimal> prices = new HashMap<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, bookingId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    prices.put(rs.getString("id"), rs.getBigDecimal("unit_price"));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the prices of booking " + bookingId, e);
        }
        return prices;
    }

    @Override
    public boolean lockConfirmedBooking(Connection connection, String customerId, String bookingId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT booking_id FROM dbo.booking WITH (UPDLOCK, ROWLOCK)\n"
                + "WHERE booking_id = ? AND customer_id = ? AND current_status = 'CONFIRMED'\n")) {
            statement.setString(1, bookingId);
            statement.setString(2, customerId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next();
            }
        }
    }

    @Override
    public Optional<RefundDetails> findRefundDetails(Connection connection, String bookingId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT b.payment_reference, b.total_price, MIN(ms.start_time)\n"
                + "FROM dbo.booking b JOIN dbo.booking_show bs ON bs.booking_id = b.booking_id\n"
                + "JOIN dbo.movie_show ms ON ms.show_id = bs.show_id\n"
                + "WHERE b.booking_id = ?\n"
                + "GROUP BY b.payment_reference, b.total_price\n")) {
            statement.setString(1, bookingId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(new RefundDetails(rows.getString(1), Money.of(rows.getBigDecimal(2)), rows.getTimestamp(3).toLocalDateTime())) : Optional.empty();
            }
        }
    }

    @Override
    public void markRefunded(Connection connection, String bookingId, LocalDateTime cancelledAt, String refundReference) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE dbo.booking SET current_status = 'CANCELLED',\n"
                + "    cancelled_at = ?, refund_reference = ?\n"
                + "WHERE booking_id = ?\n")) {
            statement.setTimestamp(1, Timestamp.valueOf(cancelledAt));
            statement.setString(2, refundReference);
            statement.setString(3, bookingId);
            statement.executeUpdate();
        }
    }
}
