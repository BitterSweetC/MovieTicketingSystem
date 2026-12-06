package movies.service.impl;

import movies.dao.BookingDao;
import movies.dao.ShowDao;
import movies.dao.TheaterDao;
import movies.db.TransactionManager;
import movies.service.PaymentService;

import java.time.Clock;
import java.util.Objects;

/**
 * "Book and pay": reserve seats, parking spaces or admissions, check out, cancel, My Bookings and
 * e-tickets. BookingSystemImpl forwards to it.
 *
 * Every use case that changes data runs in one transaction. Reserving first locks the show rows, so
 * two customers can never get the same seat; paying and cancelling first lock the booking row, so they
 * can never both succeed. Every broken rule throws a BookingException with a message for the customer.
 */
public class BookingManager {

    private final ShowDao showDao;
    private final TheaterDao theaterDao;
    private final BookingDao bookingDao;
    private final TransactionManager transactions;
    private final PaymentService payments;
    private final Clock clock;

    public BookingManager(ShowDao showDao, TheaterDao theaterDao, BookingDao bookingDao,
                          TransactionManager transactions, PaymentService payments, Clock clock) {
        this.showDao = Objects.requireNonNull(showDao, "showDao");
        this.theaterDao = Objects.requireNonNull(theaterDao, "theaterDao");
        this.bookingDao = Objects.requireNonNull(bookingDao, "bookingDao");
        this.transactions = Objects.requireNonNull(transactions, "transactions");
        this.payments = Objects.requireNonNull(payments, "payments");
        this.clock = Objects.requireNonNull(clock, "clock");
    }
}
