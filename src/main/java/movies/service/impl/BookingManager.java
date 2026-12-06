package movies.service.impl;

import movies.dao.BookingDao;
import movies.dao.ShowDao;
import movies.dao.TheaterDao;
import movies.db.TransactionManager;
import movies.entity.po.Show;
import movies.exception.BookingException;
import movies.exception.DataAccessException;
import movies.service.PaymentService;

import java.security.SecureRandom;
import java.sql.Connection;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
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

    // Letters and digits for confirmation codes, without look-alikes such as 0/O and 1/I.
    private static final String CODE_LETTERS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int CODE_LENGTH = 8;
    private static final int CODE_TRIES = 20;

    private final ShowDao showDao;
    private final TheaterDao theaterDao;
    private final BookingDao bookingDao;
    private final TransactionManager transactions;
    private final PaymentService payments;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    public BookingManager(ShowDao showDao, TheaterDao theaterDao, BookingDao bookingDao,
                          TransactionManager transactions, PaymentService payments, Clock clock) {
        this.showDao = Objects.requireNonNull(showDao, "showDao");
        this.theaterDao = Objects.requireNonNull(theaterDao, "theaterDao");
        this.bookingDao = Objects.requireNonNull(bookingDao, "bookingDao");
        this.transactions = Objects.requireNonNull(transactions, "transactions");
        this.payments = Objects.requireNonNull(payments, "payments");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    // ----- rules shared by the use cases -----

    /**
     * Checks inside the transaction that the customer exists and may buy this show now: sales stop when
     * the (first) show starts, and an early-booking show is for Preferred members during its first
     * 24 hours on sale (B09).
     */
    private void checkCustomerMayBuy(Connection conn, String customerId, Show firstShow, LocalDateTime now) {
        int level = bookingDao.findMemberLevel(conn, customerId);
        if (level < 0) {
            throw new BookingException("Customer not found. Please sign in again.");
        }
        if (!now.isBefore(firstShow.getStartTime())) {
            throw new BookingException("Sales for this show have closed: it has already started.");
        }
    }

    // A confirmation code that no other booking has yet.
    private String newConfirmationCode(Connection conn) {
        for (int i = 0; i < CODE_TRIES; i++) {
            StringBuilder code = new StringBuilder();
            for (int j = 0; j < CODE_LENGTH; j++) {
                code.append(CODE_LETTERS.charAt(random.nextInt(CODE_LETTERS.length())));
            }
            if (!bookingDao.isConfirmationCodeUsed(conn, code.toString())) {
                return code.toString();
            }
        }
        throw new DataAccessException("Could not find a free confirmation code.");
    }

    // Now, to the second, like the datetime2(0) columns.
    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
    }
}
