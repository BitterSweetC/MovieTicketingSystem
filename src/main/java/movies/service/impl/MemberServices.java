package movies.service.impl;

import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Connection;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import movies.dao.ServiceDao;
import movies.entity.enums.BookingStatus;
import movies.entity.vo.BookingExtraVO;
import movies.entity.vo.ServiceVO;
import movies.db.ConnectionFactory;
import movies.entity.Money;
import movies.entity.dto.PaymentDTO;
import movies.entity.vo.CustomerVO;
import movies.exception.BookingException;
import movies.exception.DataAccessException;
import movies.service.PaymentService;

public final class MemberServices {
    public static final Money UPGRADE_FEE = Money.of("40.00");

    private final ConnectionFactory connections;
    private final PaymentService payments;
    private final ServiceDao services;
    private final Clock clock;

    public MemberServices(ConnectionFactory connections, PaymentService payments, ServiceDao services, Clock clock) {
        this.connections = connections;
        this.payments = payments;
        this.services = services;
        this.clock = clock;
    }

    public CustomerVO purchaseUpgrade(String customerId, PaymentDTO payment) {
        String select = """
                SELECT full_name, member_level FROM dbo.customer WITH (UPDLOCK, ROWLOCK)
                WHERE customer_id = ?
                """;
        String update = """
                UPDATE dbo.customer
                SET member_level = 1, upgraded_at = SYSUTCDATETIME(), upgrade_payment_reference = ?
                WHERE customer_id = ? AND member_level = 0
                """;
        try (var connection = connections.getConnection()) {
            connection.setAutoCommit(false);
            try {
                String name;
                try (var statement = connection.prepareStatement(select)) {
                    statement.setString(1, customerId);
                    try (var rows = statement.executeQuery()) {
                        if (!rows.next()) {
                            throw new BookingException("Customer not found.");
                        }
                        if (rows.getInt("member_level") == 1) {
                            throw new BookingException("You are already a Preferred member.");
                        }
                        name = rows.getString("full_name");
                    }
                }
                String reference = payments.pay(UPGRADE_FEE, payment.getPaymentMethod());
                try (var statement = connection.prepareStatement(update)) {
                    statement.setString(1, reference);
                    statement.setString(2, customerId);
                    if (statement.executeUpdate() != 1) {
                        throw new BookingException("The membership could not be updated.");
                    }
                }
                connection.commit();
                return new CustomerVO(customerId, name, 1);
            } catch (SQLException | RuntimeException error) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    error.addSuppressed(rollbackError);
                }
                throw error;
            }
        } catch (SQLException error) {
            throw new DataAccessException("Could not save the membership upgrade.", error);
        }
    }

    public CustomerVO getCustomer(String customerId) {
        return read(connection -> getCustomer(connection, customerId));
    }

    CustomerVO getCustomer(Connection connection, String customerId) throws SQLException {
        try (var statement = connection.prepareStatement("""
                SELECT full_name, member_level FROM dbo.customer WHERE customer_id = ?
                """)) {
            statement.setString(1, customerId);
            try (var rows = statement.executeQuery()) {
                if (!rows.next()) {
                    throw new BookingException("Customer not found.");
                }
                return new CustomerVO(customerId, rows.getString(1), rows.getInt(2));
            }
        }
    }

    public List<BookingExtraVO> getConfirmedTickets(String customerId) {
        return read(connection -> services.findTickets(connection, customerId, null));
    }

    BookingExtraVO requireTicket(Connection connection, String customerId, String ticketId) throws SQLException {
        if (ticketId == null || ticketId.isBlank()) {
            throw new BookingException("Select a confirmed ticket.");
        }
        return services.findTickets(connection, customerId, ticketId).stream().findFirst()
                .orElseThrow(() -> new BookingException("Select a confirmed ticket from your own account."));
    }

    void requireSeatServiceWindow(BookingExtraVO ticket) {
        LocalDateTime now = LocalDateTime.now(clock);
        if (!"LUXURY".equals(ticket.seatCategory()) || now.isBefore(ticket.startTime())
                || !now.isBefore(ticket.startTime().plusMinutes(15))) {
            throw new BookingException("Seat services are available on Luxury tickets during the first 15 minutes.");
        }
    }

    public List<ServiceVO> getAvailableServices(String customerId, String ticketId) {
        return read(connection -> {
            if (ticketId == null) {
                return getCustomer(connection, customerId).level() == 1
                        ? services.findMembershipServices(connection) : List.of();
            }
            BookingExtraVO ticket = requireTicket(connection, customerId, ticketId);
            LocalDateTime now = LocalDateTime.now(clock);
            if (!"LUXURY".equals(ticket.seatCategory()) || now.isBefore(ticket.startTime())
                    || !now.isBefore(ticket.startTime().plusMinutes(15))) {
                return List.of();
            }
            return services.findSeatServices(connection, ticket.seatCategory(), ticketId);
        });
    }

    public String requestService(String customerId, String serviceId, String ticketId) {
        return inTransaction(connection -> {
            BookingExtraVO ticket = requireTicket(connection, customerId, ticketId);
            lockConfirmedBooking(connection, customerId, ticket.bookingId());
            requireSeatServiceWindow(ticket);
            if ("SV002".equals(serviceId)) {
                throw new BookingException("Use Order food and select seat delivery.");
            }
            boolean eligible = services.findSeatServices(connection, ticket.seatCategory(), ticketId).stream()
                    .anyMatch(service -> service.serviceId().equals(serviceId));
            if (!eligible) {
                throw new BookingException("That service is unavailable or has already been requested.");
            }
            return services.insertRequest(connection, customerId, serviceId, ticketId);
        });
    }

    void lockConfirmedBooking(Connection connection, String customerId, String bookingId) throws SQLException {
        try (var statement = connection.prepareStatement("""
                SELECT booking_id FROM dbo.booking WITH (UPDLOCK, ROWLOCK)
                WHERE booking_id = ? AND customer_id = ? AND current_status = 'CONFIRMED'
                """)) {
            statement.setString(1, bookingId);
            statement.setString(2, customerId);
            try (var rows = statement.executeQuery()) {
                if (!rows.next()) {
                    throw new BookingException("The booking is no longer confirmed.");
                }
            }
        }
    }

    public void requireBookingWindow(String customerId, String showId) {
        read(connection -> {
            CustomerVO customer = getCustomer(connection, customerId);
            try (var statement = connection.prepareStatement("""
                    SELECT start_time, sales_open_at FROM dbo.movie_show WHERE show_id = ?
                    """)) {
                statement.setString(1, showId);
                try (var rows = statement.executeQuery()) {
                    if (!rows.next()) {
                        throw new BookingException("Show not found.");
                    }
                    LocalDateTime now = LocalDateTime.now(clock);
                    if (!now.isBefore(rows.getTimestamp(1).toLocalDateTime())) {
                        throw new BookingException("Sales are closed. The show has started.");
                    }
                    Timestamp salesOpenAt = rows.getTimestamp(2);
                    if (salesOpenAt != null) {
                        LocalDateTime opens = salesOpenAt.toLocalDateTime();
                        if (customer.level() == 0) {
                            opens = opens.plusHours(24);
                        }
                        if (now.isBefore(opens)) {
                            throw new BookingException("Sales for your membership open at " + opens + ".");
                        }
                    }
                }
            }
            return null;
        });
    }

    public BookingStatus cancelConfirmedBooking(String customerId, String bookingId) {
        return inTransaction(connection -> {
            if (getCustomer(connection, customerId).level() != 1) {
                throw new BookingException("Only Preferred members can refund paid bookings.");
            }
            lockConfirmedBooking(connection, customerId, bookingId);
            String refundReference;
            try (var statement = connection.prepareStatement("""
                    SELECT b.payment_reference, b.total_price, MIN(ms.start_time)
                    FROM dbo.booking b JOIN dbo.booking_show bs ON bs.booking_id = b.booking_id
                    JOIN dbo.movie_show ms ON ms.show_id = bs.show_id
                    WHERE b.booking_id = ?
                    GROUP BY b.payment_reference, b.total_price
                    """)) {
                statement.setString(1, bookingId);
                try (var rows = statement.executeQuery()) {
                    if (!rows.next() || !LocalDateTime.now(clock).isBefore(rows.getTimestamp(3).toLocalDateTime())) {
                        throw new BookingException("A paid booking can only be cancelled before the first show.");
                    }
                    refundReference = payments.refund(rows.getString(1), Money.of(rows.getBigDecimal(2)));
                }
            }
            try (var statement = connection.prepareStatement("""
                    UPDATE dbo.booking SET current_status = 'CANCELLED',
                        cancelled_at = ?, refund_reference = ?
                    WHERE booking_id = ?
                    """)) {
                statement.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now(clock)));
                statement.setString(2, refundReference);
                statement.setString(3, bookingId);
                statement.executeUpdate();
            }
            return BookingStatus.CANCELLED;
        });
    }

    @FunctionalInterface
    interface SqlWork<T> {
        T run(Connection connection) throws SQLException;
    }

    <T> T read(SqlWork<T> work) {
        try (var connection = connections.getConnection()) {
            return work.run(connection);
        } catch (SQLException error) {
            throw new DataAccessException("Could not load membership or booking information.", error);
        }
    }

    <T> T inTransaction(SqlWork<T> work) {
        try (var connection = connections.getConnection()) {
            connection.setAutoCommit(false);
            try {
                T result = work.run(connection);
                connection.commit();
                return result;
            } catch (SQLException | RuntimeException error) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    error.addSuppressed(rollbackError);
                }
                throw error;
            }
        } catch (SQLException error) {
            throw new DataAccessException("Could not save the request.", error);
        }
    }
}
