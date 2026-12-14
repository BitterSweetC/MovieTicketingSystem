package movies.service.impl;

import java.util.Collections;
import java.sql.SQLException;
import java.sql.Connection;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import movies.dao.BookingDao;
import movies.dao.CustomerDao;
import movies.dao.ServiceDao;
import movies.dao.ShowDao;
import movies.entity.enums.BookingStatus;
import movies.entity.vo.BookingExtraVO;
import movies.entity.vo.ServiceVO;
import movies.db.ConnectionFactory;
import movies.entity.Money;
import movies.entity.po.booking.Booking;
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
    private final CustomerDao customers;
    private final BookingDao bookings;
    private final ShowDao shows;

    public MemberServices(ConnectionFactory connections, PaymentService payments, ServiceDao services, CustomerDao customers, BookingDao bookings, ShowDao shows, Clock clock) {
        this.connections = connections;
        this.payments = payments;
        this.services = services;
        this.customers = customers;
        this.bookings = bookings;
        this.shows = shows;
        this.clock = clock;
    }

    public CustomerVO purchaseUpgrade(String customerId, PaymentDTO payment) {
        return inTransaction(connection -> {
            CustomerVO customer = customers.findMembership(connection, customerId, true).orElseThrow(() -> new BookingException("Customer not found."));
            if (customer.level() == 1) {
                throw new BookingException("You are already a Preferred member.");
            }
            String reference = payments.pay(UPGRADE_FEE, payment.getPaymentMethod());
            if (!customers.upgradeMembership(connection, customerId, reference)) {
                throw new BookingException("The membership could not be updated.");
            }
            return new CustomerVO(customerId, customer.name(), 1);
        }, "Could not save the membership upgrade.");
    }

    public CustomerVO getCustomer(String customerId) {
        return read(connection -> getCustomer(connection, customerId));
    }

    CustomerVO getCustomer(Connection connection, String customerId) throws SQLException {
        return customers.findMembership(connection, customerId, false).orElseThrow(() -> new BookingException("Customer not found."));
    }

    public List<BookingExtraVO> getConfirmedTickets(String customerId) {
        return read(connection -> services.findTickets(connection, customerId, null));
    }

    BookingExtraVO requireTicket(Connection connection, String customerId, String ticketId) throws SQLException {
        if (ticketId == null || ticketId.trim().isEmpty()) {
            throw new BookingException("Select a confirmed ticket.");
        }
        List<BookingExtraVO> tickets = services.findTickets(connection, customerId, ticketId);
        if (tickets.isEmpty()) {
            throw new BookingException("Select a confirmed ticket from your own account.");
        }
        return tickets.get(0);
    }

    LocalDateTime currentTime() {
        return LocalDateTime.now(clock);
    }

    void requireSeatServiceWindow(BookingExtraVO ticket) {
        LocalDateTime now = LocalDateTime.now(clock);
        if (!"LUXURY".equals(ticket.seatCategory()) || now.isBefore(ticket.startTime()) || !now.isBefore(ticket.startTime().plusMinutes(15))) {
            throw new BookingException("Seat services are available on Luxury tickets during the first 15 minutes.");
        }
    }

    public List<ServiceVO> getAvailableServices(String customerId, String ticketId) {
        return read(connection -> {
            if (ticketId == null) {
                return getCustomer(connection, customerId).level() == 1 ? services.findMembershipServices(connection) : Collections.emptyList();
            }
            BookingExtraVO ticket = requireTicket(connection, customerId, ticketId);
            LocalDateTime now = LocalDateTime.now(clock);
            if (!"LUXURY".equals(ticket.seatCategory()) || now.isBefore(ticket.startTime()) || !now.isBefore(ticket.startTime().plusMinutes(15))) {
                return Collections.emptyList();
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
            boolean eligible = false;
            for (ServiceVO service : services.findSeatServices(connection, ticket.seatCategory(), ticketId)) {
                if (service.serviceId().equals(serviceId)) {
                    eligible = true;
                    break;
                }
            }
            if (!eligible) {
                throw new BookingException("That service is unavailable or has already been requested.");
            }
            return services.insertRequest(connection, customerId, serviceId, ticketId);
        });
    }

    void lockConfirmedBooking(Connection connection, String customerId, String bookingId) throws SQLException {
        if (!bookings.lockConfirmedBooking(connection, customerId, bookingId)) {
            throw new BookingException("The booking is no longer confirmed.");
        }
    }

    public void requireBookingWindow(String customerId, String showId) {
        read(connection -> {
            CustomerVO customer = getCustomer(connection, customerId);
            ShowDao.SalesWindow window = shows.findSalesWindow(connection, showId).orElseThrow(() -> new BookingException("Show not found."));
            LocalDateTime now = LocalDateTime.now(clock);
            if (!now.isBefore(window.startTime)) {
                throw new BookingException("Sales are closed. The show has started.");
            }
            if (window.salesOpenAt != null) {
                LocalDateTime opens = customer.level() == 0 ? window.salesOpenAt.plusHours(24) : window.salesOpenAt;
                if (now.isBefore(opens)) {
                    throw new BookingException("Sales for your membership open at " + opens + ".");
                }
            }
            return null;
        });
    }

    public BookingStatus cancelConfirmedBooking(String customerId, String bookingId) {
        return inTransaction(connection -> {
            int level = getCustomer(connection, customerId).level();
            lockConfirmedBooking(connection, customerId, bookingId);
            BookingDao.RefundDetails details = bookings.findRefundDetails(connection, bookingId).orElse(null);
            if (details == null || !LocalDateTime.now(clock).isBefore(details.firstShowTime)) {
                throw new BookingException("A paid booking can only be cancelled before the first show.");
            }
            String reference = payments.refund(details.paymentReference, Booking.refundFor(details.totalPrice, level));
            bookings.markRefunded(connection, bookingId, LocalDateTime.now(clock), reference);
            return BookingStatus.CANCELLED;
        });
    }

    @FunctionalInterface
    interface SqlWork<T> {
        T run(Connection connection) throws SQLException;
    }

    <T> T read(SqlWork<T> work) {
        try (Connection connection = connections.getConnection()) {
            return work.run(connection);
        } catch (SQLException error) {
            throw new DataAccessException("Could not load membership or booking information.", error);
        }
    }

    <T> T inTransaction(SqlWork<T> work) {
        return inTransaction(work, "Could not save the request.");
    }

    private <T> T inTransaction(SqlWork<T> work, String errorMessage) {
        try (Connection connection = connections.getConnection()) {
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
            throw new DataAccessException(errorMessage, error);
        }
    }
}
