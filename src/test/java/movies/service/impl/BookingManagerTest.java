package movies.service.impl;

import movies.dao.BookingDao;
import movies.dao.MovieDao;
import movies.dao.ShowDao;
import movies.dao.TheaterDao;
import movies.dao.impl.BookingDaoImpl;
import movies.dao.impl.MovieDaoImpl;
import movies.dao.impl.ShowDaoImpl;
import movies.dao.impl.TheaterDaoImpl;
import movies.db.ConnectionFactory;
import movies.db.TransactionManager;
import movies.entity.Money;
import movies.entity.dto.AdmissionReservationDTO;
import movies.entity.dto.ParkingReservationDTO;
import movies.entity.dto.PaymentDTO;
import movies.entity.dto.SeatReservationDTO;
import movies.entity.enums.AccessibilityType;
import movies.entity.enums.BookingStatus;
import movies.entity.po.Show;
import movies.entity.po.area.DriveInScreeningArea;
import movies.entity.po.area.IndoorAuditorium;
import movies.entity.po.area.OutdoorScreeningArea;
import movies.entity.po.area.ParkingSpace;
import movies.entity.po.area.Seat;
import movies.entity.po.theater.IndoorTheater;
import movies.entity.vo.BookingVO;
import movies.entity.vo.TicketVO;
import movies.exception.BookingException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Book and pay against the real database (SQL Server with the sample data). Skipped when no database
 * is configured. Every booking a test makes is deleted afterwards, so the sample data stays as it was.
 */
class BookingManagerTest {

    // From the sample data: alice is a Basic customer, bob a Preferred one.
    private static final String BASIC = "C001";
    private static final String PREFERRED = "C002";

    private static ConnectionFactory connections;
    private static ShowDao showDao;
    private static TheaterDao theaterDao;
    private static BookingDao bookingDao;
    private static BookingManager manager;

    private final List<String> madeHere = new ArrayList<>();

    @BeforeAll
    static void connect() {
        try {
            connections = ConnectionFactory.fromProperties();
            connections.getConnection().close();
        } catch (RuntimeException | SQLException e) {
            Assumptions.abort("No database available: " + e.getMessage());
        }
        Clock clock = Clock.systemDefaultZone();
        MovieDao movieDao = new MovieDaoImpl(connections);
        theaterDao = new TheaterDaoImpl(connections);
        showDao = new ShowDaoImpl(connections, movieDao, theaterDao);
        bookingDao = new BookingDaoImpl(connections, showDao, clock);
        manager = managerAt(clock);
    }

    // A BookingManager whose "now" comes from that clock (the DAO uses the same clock).
    private static BookingManager managerAt(Clock clock) {
        BookingDao dao = new BookingDaoImpl(connections, showDao, clock);
        return new BookingManager(showDao, theaterDao, dao, new TransactionManager(connections),
                new MockPaymentServiceImpl(), clock);
    }

    // Deletes the bookings this test made.
    @AfterEach
    void deleteTestBookings() throws SQLException {
        try (Connection conn = connections.getConnection()) {
            for (String bookingId : madeHere) {
                for (String table : List.of("ticket", "booking_seat", "booking_parking", "booking_show", "booking")) {
                    try (PreparedStatement ps = conn.prepareStatement(
                            "DELETE FROM dbo." + table + " WHERE booking_id = ?")) {
                        ps.setString(1, bookingId);
                        ps.executeUpdate();
                    }
                }
            }
        }
    }

    // ----- indoor seats -----

    @Test
    void reservingHoldsTheSeatsForTenMinutesAtTheTheatersPrices() {
        Show show = indoorShow();
        List<Seat> seats = freeSeats(show, 2);
        BookingVO booking = reserveSeats(BASIC, show, seats);

        assertEquals(BookingStatus.RESERVED, booking.getStatus());
        assertTrue(booking.isPayable());
        assertEquals(8, booking.getConfirmationCode().length());
        IndoorTheater theater = (IndoorTheater) theaterDao.findByAreaId(show.getScreeningArea().getAreaId()).orElseThrow();
        Money expected = theater.getSeatPrice(show, seats.get(0)).plus(theater.getSeatPrice(show, seats.get(1)));
        assertEquals(expected.toString(), booking.getTotalPriceText());
        long holdMinutes = Duration.between(booking.getCreatedAt(), booking.getExpiresAt()).toMinutes();
        assertEquals(10, holdMinutes);
        assertTrue(takenSeats(show).contains(seats.get(0).getSeatId()));
    }

    @Test
    void aSeatThatIsHeldCannotBeReservedAgain() {
        Show show = indoorShow();
        List<Seat> seats = freeSeats(show, 1);
        reserveSeats(BASIC, show, seats);
        BookingException e = assertThrows(BookingException.class, () -> reserveSeats(PREFERRED, show, seats));
        assertTrue(e.getMessage().contains("just taken"), e.getMessage());
    }

    @Test
    void twoCustomersRacingForTheSameSeatNeverBothGetIt() throws Exception {
        Show show = indoorShow();
        for (int round = 0; round < 3; round++) {
            List<Seat> seat = freeSeats(show, 1);
            CountDownLatch start = new CountDownLatch(1);
            ExecutorService pool = Executors.newFixedThreadPool(2);
            try {
                Future<BookingVO> first = pool.submit(racer(start, BASIC, show, seat));
                Future<BookingVO> second = pool.submit(racer(start, PREFERRED, show, seat));
                start.countDown();
                int won = 0;
                int lost = 0;
                for (Future<BookingVO> result : List.of(first, second)) {
                    try {
                        madeHere.add(result.get().getBookingId());
                        won++;
                    } catch (ExecutionException e) {
                        assertTrue(e.getCause() instanceof BookingException, String.valueOf(e.getCause()));
                        lost++;
                    }
                }
                assertEquals(1, won, "exactly one customer gets the seat");
                assertEquals(1, lost);
            } finally {
                pool.shutdownNow();
            }
        }
    }

    // ----- paying -----

    @Test
    void payingConfirmsTheBookingAndPayingAgainReturnsTheSameTickets() {
        Show show = indoorShow();
        List<Seat> seats = freeSeats(show, 2);
        BookingVO booking = reserveSeats(BASIC, show, seats);

        List<TicketVO> tickets = manager.checkout(payment(BASIC, booking, "CARD"));
        assertEquals(2, tickets.size());
        assertEquals(seats.get(0).getLabel(), tickets.get(0).getLocationLabel());
        assertEquals(booking.getConfirmationCode(), tickets.get(0).getConfirmationCode());

        List<TicketVO> again = manager.checkout(payment(BASIC, booking, "CARD"));
        assertEquals(tickets.get(0).getTicketId(), again.get(0).getTicketId());
        assertEquals(2, ticketRows(booking.getBookingId()));
        assertEquals(BookingStatus.CONFIRMED, myBooking(BASIC, booking).getStatus());
    }

    @Test
    void aDeclinedPaymentKeepsTheHoldSoTheCustomerCanTryAgain() {
        Show show = indoorShow();
        BookingVO booking = reserveSeats(BASIC, show, freeSeats(show, 1));

        BookingException e = assertThrows(BookingException.class,
                () -> manager.checkout(payment(BASIC, booking, "DECLINE")));
        assertTrue(e.getMessage().contains("declined"), e.getMessage());
        assertEquals(BookingStatus.RESERVED, myBooking(BASIC, booking).getStatus());
        assertEquals(1, manager.checkout(payment(BASIC, booking, "CASH")).size());
    }

    @Test
    void aHoldThatRanOutCannotBePaid() {
        Show show = indoorShow();
        BookingVO booking = reserveSeats(BASIC, show, freeSeats(show, 1));
        BookingManager elevenMinutesLater = managerAt(Clock.offset(Clock.systemDefaultZone(), Duration.ofMinutes(11)));

        BookingException e = assertThrows(BookingException.class,
                () -> elevenMinutesLater.checkout(payment(BASIC, booking, "CARD")));
        assertTrue(e.getMessage().contains("hold ran out"), e.getMessage());
        assertEquals(BookingStatus.EXPIRED, elevenMinutesLater.cancelBooking(BASIC, booking.getBookingId()));
    }

    @Test
    void onlyTheCustomerWhoBookedCanPayOrCancel() {
        Show show = indoorShow();
        BookingVO booking = reserveSeats(BASIC, show, freeSeats(show, 1));
        assertThrows(BookingException.class, () -> manager.checkout(payment(PREFERRED, booking, "CARD")));
        assertThrows(BookingException.class, () -> manager.cancelBooking(PREFERRED, booking.getBookingId()));
    }

    @Test
    void nobodySignedInCannotBook() {
        Show show = indoorShow();
        BookingException e = assertThrows(BookingException.class, () -> reserveSeats(null, show, freeSeats(show, 1)));
        assertEquals("Please sign in first.", e.getMessage());
    }

    // ----- cancelling -----

    @Test
    void cancellingAHoldFreesTheSeatsAtOnce() {
        Show show = indoorShow();
        List<Seat> seats = freeSeats(show, 1);
        BookingVO booking = reserveSeats(BASIC, show, seats);

        assertEquals(BookingStatus.CANCELLED, manager.cancelBooking(BASIC, booking.getBookingId()));
        assertFalse(takenSeats(show).contains(seats.get(0).getSeatId()));
        assertThrows(BookingException.class, () -> manager.checkout(payment(BASIC, booking, "CARD")));
        assertEquals(BookingStatus.CANCELLED, manager.cancelBooking(BASIC, booking.getBookingId()));
    }

    @Test
    void aBasicCustomerCannotCancelAPaidBooking() {
        Show show = indoorShow();
        BookingVO booking = reserveSeats(BASIC, show, freeSeats(show, 1));
        manager.checkout(payment(BASIC, booking, "CARD"));
        BookingException e = assertThrows(BookingException.class,
                () -> manager.cancelBooking(BASIC, booking.getBookingId()));
        assertTrue(e.getMessage().contains("Preferred"), e.getMessage());
        assertEquals(BookingStatus.CONFIRMED, myBooking(BASIC, booking).getStatus());
    }

    @Test
    void aPreferredMemberCancelsAPaidBookingWithAFullRefund() {
        Show show = indoorShow();
        List<Seat> seats = freeSeats(show, 1);
        BookingVO booking = reserveSeats(PREFERRED, show, seats);
        manager.checkout(payment(PREFERRED, booking, "CARD"));

        assertEquals(BookingStatus.CANCELLED, manager.cancelBooking(PREFERRED, booking.getBookingId()));
        BookingVO after = myBooking(PREFERRED, booking);
        assertTrue(after.isRefunded());
        assertFalse(after.isCancellable());
        assertFalse(takenSeats(show).contains(seats.get(0).getSeatId()));
    }

    // ----- double features -----

    @Test
    void aDriveInBookingHoldsTheSpacesForBothMoviesAndChargesOnce() {
        Show show = firstOfPair("DRIVE_IN");
        DriveInScreeningArea lot = (DriveInScreeningArea) show.getScreeningArea();
        List<Show> pair = showDao.findPair(show.getPairId());
        List<ParkingSpace> spaces = new ArrayList<>();
        Set<String> taken = takenSpaces(pair);
        for (ParkingSpace space : lot.getParkingSpaces()) {
            if (!taken.contains(space.getSpaceId()) && spaces.size() < 2) {
                spaces.add(space);
            }
        }
        ParkingReservationDTO request = new ParkingReservationDTO();
        request.setCustomerId(BASIC);
        request.setShowId(pair.get(1).getShowId());
        request.setSpaceIds(List.of(spaces.get(0).getSpaceId(), spaces.get(1).getSpaceId()));
        BookingVO booking = remember(manager.reserveParkingSpaces(request));

        assertTrue(booking.isDoubleFeature());
        assertEquals(show.getBasePrice().times(2).toString(), booking.getTotalPriceText());
        Set<String> nowTaken = takenSpaces(List.of(pair.get(1)));
        assertTrue(nowTaken.contains(spaces.get(0).getSpaceId()), "held in the second show too");
        List<TicketVO> tickets = manager.checkout(payment(BASIC, booking, "CARD"));
        assertEquals(2, tickets.size());
        assertNotNull(tickets.get(0).getSecondMovieTitle());
        assertNull(tickets.get(0).getSeatCategory());
    }

    @Test
    void anOutdoorBookingSellsPlacesUpToTheSmallerRemainingCapacity() {
        Show show = firstOfPair("OUTDOOR");
        OutdoorScreeningArea field = (OutdoorScreeningArea) show.getScreeningArea();
        int left = remainingPlaces(show, field);

        BookingVO booking = remember(manager.reserveAdmission(admission(BASIC, show, 3)));
        assertEquals(show.getBasePrice().times(3).toString(), booking.getTotalPriceText());
        assertEquals(left - 3, remainingPlaces(show, field));

        BookingException e = assertThrows(BookingException.class,
                () -> manager.reserveAdmission(admission(BASIC, show, left)));
        assertTrue(e.getMessage().contains("left") || e.getMessage().contains("sold out"), e.getMessage());
        assertEquals(3, manager.checkout(payment(BASIC, booking, "CARD")).size());
    }

    // ----- sales windows -----

    @Test
    void aShowThatHasStartedCannotBeBooked() {
        Show started = showWhere("t.venue_type = 'INDOOR' AND s.pair_id = '' AND s.start_time < ?"
                + " ORDER BY s.start_time DESC");
        BookingException e = assertThrows(BookingException.class,
                () -> reserveSeats(BASIC, started, firstSeats(started, 1)));
        assertTrue(e.getMessage().contains("closed"), e.getMessage());
    }

    @Test
    void anEarlyBookingShowIsForMembersDuringItsFirstDayOnSale() {
        Show show = showWhere("t.venue_type = 'INDOOR' AND s.pair_id = '' AND s.sales_open_at > ?"
                + " ORDER BY s.start_time");
        List<Seat> seats = freeSeats(show, 1);
        BookingException tooEarly = assertThrows(BookingException.class, () -> reserveSeats(PREFERRED, show, seats));
        assertTrue(tooEarly.getMessage().contains("open"), tooEarly.getMessage());

        LocalDateTime inMembersHour = show.getSalesOpenAt().plusHours(1);
        BookingManager then = managerAt(Clock.fixed(inMembersHour.atZone(ZoneId.systemDefault()).toInstant(),
                ZoneId.systemDefault()));
        BookingException basic = assertThrows(BookingException.class, () -> remember(then.reserveSeats(
                seatRequest(BASIC, show, seats))));
        assertTrue(basic.getMessage().contains("Preferred"), basic.getMessage());
        assertEquals(BookingStatus.RESERVED, remember(then.reserveSeats(seatRequest(PREFERRED, show, seats))).getStatus());
    }

    // ----- e-ticket -----

    @Test
    void anETicketShowsTheMovieTheaterSeatAndCode() {
        Show show = indoorShow();
        List<Seat> seats = freeSeats(show, 1);
        BookingVO booking = reserveSeats(BASIC, show, seats);
        TicketVO ticket = manager.checkout(payment(BASIC, booking, "CARD")).get(0);

        TicketVO details = manager.getTicketDetails(ticket.getTicketId());
        assertEquals(show.getMovie().getTitle(), details.getMovieTitle());
        assertEquals(seats.get(0).getLabel(), details.getLocationLabel());
        assertEquals(seats.get(0).getCategory(), details.getSeatCategory());
        assertEquals(booking.getConfirmationCode(), details.getConfirmationCode());
        assertEquals(booking.getTheaterName(), details.getTheaterName());
        assertThrows(BookingException.class, () -> manager.getTicketDetails("TK-missing"));
    }

    // ----- helpers -----

    private BookingVO reserveSeats(String customerId, Show show, List<Seat> seats) {
        return remember(manager.reserveSeats(seatRequest(customerId, show, seats)));
    }

    private BookingVO remember(BookingVO booking) {
        madeHere.add(booking.getBookingId());
        return booking;
    }

    private static SeatReservationDTO seatRequest(String customerId, Show show, List<Seat> seats) {
        SeatReservationDTO request = new SeatReservationDTO();
        request.setCustomerId(customerId);
        request.setShowId(show.getShowId());
        List<String> ids = new ArrayList<>();
        for (Seat seat : seats) {
            ids.add(seat.getSeatId());
        }
        request.setSeatIds(ids);
        return request;
    }

    private static AdmissionReservationDTO admission(String customerId, Show show, int people) {
        AdmissionReservationDTO request = new AdmissionReservationDTO();
        request.setCustomerId(customerId);
        request.setShowId(show.getShowId());
        request.setAdmissionCount(people);
        return request;
    }

    private static PaymentDTO payment(String customerId, BookingVO booking, String method) {
        PaymentDTO payment = new PaymentDTO();
        payment.setCustomerId(customerId);
        payment.setBookingId(booking.getBookingId());
        payment.setPaymentMethod(method);
        return payment;
    }

    private static Callable<BookingVO> racer(CountDownLatch start, String customerId, Show show, List<Seat> seat) {
        return () -> {
            start.await();
            return manager.reserveSeats(seatRequest(customerId, show, seat));
        };
    }

    private static BookingVO myBooking(String customerId, BookingVO booking) {
        for (BookingVO mine : manager.findBookingsByCustomerId(customerId)) {
            if (mine.getBookingId().equals(booking.getBookingId())) {
                return mine;
            }
        }
        throw new AssertionError("Booking " + booking.getBookingId() + " is not in My Bookings");
    }

    // An indoor single show that starts in more than three hours and is open to everyone.
    private static Show indoorShow() {
        return showWhere("t.venue_type = 'INDOOR' AND s.pair_id = '' AND s.sales_open_at IS NULL"
                + " AND s.start_time > DATEADD(HOUR, 3, ?) ORDER BY s.start_time, s.show_id");
    }

    // The first show of a double feature at that kind of theater, starting in more than three hours.
    private static Show firstOfPair(String venueType) {
        return showWhere("t.venue_type = '" + venueType + "' AND s.pair_id <> '' AND s.sales_open_at IS NULL"
                + " AND s.start_time > DATEADD(HOUR, 3, ?)"
                + " AND NOT EXISTS (SELECT 1 FROM dbo.movie_show o WHERE o.pair_id = s.pair_id"
                + " AND o.start_time < s.start_time) ORDER BY s.start_time, s.show_id");
    }

    // The first show matching the condition; the ? in it is "now".
    private static Show showWhere(String condition) {
        String sql = "SELECT TOP 1 s.show_id FROM dbo.movie_show s"
                + " JOIN dbo.screening_area a ON a.area_id = s.area_id"
                + " JOIN dbo.theater t ON t.theater_id = a.theater_id WHERE " + condition;
        try (Connection conn = connections.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS)));
            try (ResultSet rs = ps.executeQuery()) {
                Assumptions.assumeTrue(rs.next(), "The sample data has no show for: " + condition);
                return showDao.findById(rs.getString(1)).orElseThrow();
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    // Some ordinary seats of the show that nobody holds right now.
    private static List<Seat> freeSeats(Show show, int count) {
        Set<String> taken = takenSeats(show);
        List<Seat> free = new ArrayList<>();
        for (Seat seat : ((IndoorAuditorium) show.getScreeningArea()).getSeats()) {
            if (free.size() < count && !taken.contains(seat.getSeatId())
                    && seat.getAccessibilityType() == AccessibilityType.NONE) {
                free.add(seat);
            }
        }
        Assumptions.assumeTrue(free.size() == count, "Not enough free seats in " + show);
        return free;
    }

    private static List<Seat> firstSeats(Show show, int count) {
        return ((IndoorAuditorium) show.getScreeningArea()).getSeats().subList(0, count);
    }

    private static Set<String> takenSeats(Show show) {
        try (Connection conn = connections.getConnection()) {
            return bookingDao.findTakenSeatIds(conn, show.getShowId());
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Set<String> takenSpaces(List<Show> shows) {
        try (Connection conn = connections.getConnection()) {
            Set<String> taken = new java.util.HashSet<>();
            for (Show show : shows) {
                taken.addAll(bookingDao.findTakenSpaceIds(conn, show.getShowId()));
            }
            return taken;
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    private static int remainingPlaces(Show show, OutdoorScreeningArea field) {
        try (Connection conn = connections.getConnection()) {
            int left = field.getAdmissionCapacity();
            for (Show part : showDao.findPair(show.getPairId())) {
                left = Math.min(left, field.getAdmissionCapacity() - bookingDao.countAdmissions(conn, part.getShowId()));
            }
            return left;
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    private static int ticketRows(String bookingId) {
        try (Connection conn = connections.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM dbo.ticket WHERE booking_id = ?")) {
            ps.setString(1, bookingId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }
}
