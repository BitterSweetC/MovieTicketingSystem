package movies.service.impl;

import java.util.Collections;
import movies.dao.BookingDao;
import movies.dao.FoodProviderDao;
import movies.dao.ShowDao;
import movies.dao.TheaterDao;
import movies.db.TransactionManager;
import movies.entity.Money;
import movies.entity.dto.AdmissionReservationDTO;
import movies.entity.dto.ParkingReservationDTO;
import movies.entity.dto.PaymentDTO;
import movies.entity.dto.SeatReservationDTO;
import movies.entity.enums.BookingStatus;
import movies.entity.po.Show;
import movies.entity.po.Ticket;
import movies.entity.po.area.DriveInScreeningArea;
import movies.entity.po.area.IndoorAuditorium;
import movies.entity.po.area.OutdoorScreeningArea;
import movies.entity.po.area.ParkingSpace;
import movies.entity.po.area.Seat;
import movies.entity.po.booking.AdmissionBooking;
import movies.entity.po.booking.Booking;
import movies.entity.po.booking.ParkingBooking;
import movies.entity.po.booking.SeatBooking;
import movies.entity.po.theater.DriveInTheater;
import movies.entity.po.theater.IndoorTheater;
import movies.entity.po.theater.OutdoorTheater;
import movies.entity.po.theater.Theater;
import movies.entity.vo.BookingVO;
import movies.entity.vo.TicketVO;
import movies.exception.BookingException;
import movies.exception.DataAccessException;
import movies.exception.PaymentException;
import movies.service.PaymentService;

import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Every use case that changes data runs in one transaction. Reserving first locks the show rows, so
 * two customers can never get the same seat; paying and cancelling first lock the booking row, so they
 * can never both succeed. Every broken rule throws a BookingException with a message for the customer.
 */
public class BookingManager {

    // Members may book an early-booking show this long before everyone else (B09).
    static final int EARLY_BOOKING_HOURS = 24;

    // Letters and digits for confirmation codes, without look-alikes such as 0/O and 1/I.
    private static final String CODE_LETTERS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int CODE_LENGTH = 8;
    private static final int CODE_TRIES = 20;

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("EEE MMM d, h:mm a", Locale.ENGLISH);

    private final ShowDao showDao;
    private final TheaterDao theaterDao;
    private final BookingDao bookingDao;
    private final FoodProviderDao foodOrders;
    private final TransactionManager transactions;
    private final PaymentService payments;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    public BookingManager(ShowDao showDao, TheaterDao theaterDao, BookingDao bookingDao, FoodProviderDao foodOrders,
                          TransactionManager transactions, PaymentService payments, Clock clock) {
        this.showDao = Objects.requireNonNull(showDao, "showDao");
        this.theaterDao = Objects.requireNonNull(theaterDao, "theaterDao");
        this.bookingDao = Objects.requireNonNull(bookingDao, "bookingDao");
        this.foodOrders = Objects.requireNonNull(foodOrders, "foodOrders");
        this.transactions = Objects.requireNonNull(transactions, "transactions");
        this.payments = Objects.requireNonNull(payments, "payments");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    // ----- reserve: one method per kind of theater -----

    // Indoor: holds the chosen seats of one show for 10 minutes.
    public BookingVO reserveSeats(SeatReservationDTO request) {
        if (request == null) {
            throw new BookingException("Please choose your seats.");
        }
        String customerId = requireCustomer(request.getCustomerId());
        List<String> seatIds = distinct(request.getSeatIds());
        if (seatIds.isEmpty()) {
            throw new BookingException("Please choose at least one seat.");
        }
        Show show = findShow(request.getShowId());
        Theater theater = theaterOf(show);
        if (!(theater instanceof IndoorTheater) || !(show.getScreeningArea() instanceof IndoorAuditorium)) {
            throw new BookingException("Seats can only be chosen for a show in an indoor theater.");
        }
        IndoorTheater indoor = (IndoorTheater) theater;
        IndoorAuditorium room = (IndoorAuditorium) show.getScreeningArea();
        if (show.isDoubleFeature()) {
            throw new BookingException("This show cannot be sold.");
        }
        Map<Seat, Money> prices = new LinkedHashMap<>();
        for (String seatId : seatIds) {
            Seat seat = room.findSeat(seatId).orElseThrow(() -> new BookingException("That seat is not in this auditorium."));
            prices.put(seat, indoor.getSeatPrice(show, seat));
        }

        LocalDateTime now = now();
        Booking booking = transactions.inTransaction(conn -> {
            checkCustomerMayBuy(conn, customerId, Collections.singletonList(show), now);
            showDao.lockShows(conn, Collections.singletonList(show.getShowId()));
            Set<String> taken = bookingDao.findTakenSeatIds(conn, show.getShowId());
            for (Seat seat : prices.keySet()) {
                if (taken.contains(seat.getSeatId())) {
                    throw new BookingException("Sorry, seat " + seat.getLabel() + " was just taken by someone else. Please choose another seat.");
                }
            }
            SeatBooking created = new SeatBooking(newBookingId(), newConfirmationCode(conn), customerId, show, prices, now, Booking.holdUntil(now, show.getStartTime()));
            bookingDao.insert(conn, created);
            return created;
        });
        return BookingVO.from(booking, theater, now);
    }

    // Drive-in: holds the chosen parking spaces for both movies of the double feature.
    public BookingVO reserveParkingSpaces(ParkingReservationDTO request) {
        if (request == null) {
            throw new BookingException("Please choose your parking spaces.");
        }
        String customerId = requireCustomer(request.getCustomerId());
        List<String> spaceIds = distinct(request.getSpaceIds());
        if (spaceIds.isEmpty()) {
            throw new BookingException("Please choose at least one parking space.");
        }
        Show show = findShow(request.getShowId());
        Theater theater = theaterOf(show);
        if (!(theater instanceof DriveInTheater) || !(show.getScreeningArea() instanceof DriveInScreeningArea)) {
            throw new BookingException("Parking spaces can only be chosen at a drive-in theater.");
        }
        DriveInScreeningArea lot = (DriveInScreeningArea) show.getScreeningArea();
        List<Show> pair = doubleFeature(show);
        Money pricePerSpace = pair.get(0).getBasePrice();
        Map<ParkingSpace, Money> prices = new LinkedHashMap<>();
        for (String spaceId : spaceIds) {
            ParkingSpace space = lot.findParkingSpace(spaceId).orElseThrow(() -> new BookingException("That parking space is not at this drive-in."));
            prices.put(space, pricePerSpace);
        }

        LocalDateTime now = now();
        Booking booking = transactions.inTransaction(conn -> {
            checkCustomerMayBuy(conn, customerId, pair, now);
            showDao.lockShows(conn, showIds(pair));
            // A space is free for the double feature only if it is free in both shows.
            Set<String> taken = new HashSet<>();
            for (Show part : pair) {
                taken.addAll(bookingDao.findTakenSpaceIds(conn, part.getShowId()));
            }
            for (ParkingSpace space : prices.keySet()) {
                if (taken.contains(space.getSpaceId())) {
                    throw new BookingException("Sorry, parking space " + space.getLabel() + " was just taken by someone else. Please choose another space.");
                }
            }
            ParkingBooking created = new ParkingBooking(newBookingId(), newConfirmationCode(conn), customerId, pair, prices, now, Booking.holdUntil(now, pair.get(0).getStartTime()));
            bookingDao.insert(conn, created);
            return created;
        });
        return BookingVO.from(booking, theater, now);
    }

    // Outdoor: holds a number of general admissions for both movies of the double feature.
    public BookingVO reserveAdmission(AdmissionReservationDTO request) {
        if (request == null || request.getAdmissionCount() <= 0) {
            throw new BookingException("Please choose how many people are coming.");
        }
        String customerId = requireCustomer(request.getCustomerId());
        int people = request.getAdmissionCount();
        Show show = findShow(request.getShowId());
        Theater theater = theaterOf(show);
        if (!(theater instanceof OutdoorTheater) || !(show.getScreeningArea() instanceof OutdoorScreeningArea)) {
            throw new BookingException("General admission is only sold at an outdoor theater.");
        }
        OutdoorScreeningArea field = (OutdoorScreeningArea) show.getScreeningArea();
        List<Show> pair = doubleFeature(show);

        LocalDateTime now = now();
        Booking booking = transactions.inTransaction(conn -> {
            checkCustomerMayBuy(conn, customerId, pair, now);
            showDao.lockShows(conn, showIds(pair));
            // Places left = the smaller of the two shows' remaining capacity.
            int left = field.getAdmissionCapacity();
            for (Show part : pair) {
                left = Math.min(left, field.getAdmissionCapacity() - bookingDao.countAdmissions(conn, part.getShowId()));
            }
            if (left <= 0) {
                throw new BookingException("Sorry, this double feature is sold out.");
            }
            if (people > left) {
                throw new BookingException("Only " + left + (left == 1 ? " place is" : " places are") + " left.");
            }
            AdmissionBooking created = new AdmissionBooking(newBookingId(), newConfirmationCode(conn), customerId, pair, people, pair.get(0).getBasePrice(), now, Booking.holdUntil(now, pair.get(0).getStartTime()));
            bookingDao.insert(conn, created);
            return created;
        });
        return BookingVO.from(booking, theater, now);
    }

    // ----- pay -----

    /**
     * Pays a booking that is still on hold, confirms it and issues its e-tickets. Paying a booking
     * that is already paid returns the same tickets and charges nothing (B08).
     */
    public List<TicketVO> checkout(PaymentDTO payment) {
        if (payment == null || payment.getBookingId() == null || payment.getBookingId().trim().isEmpty()) {
            throw new BookingException("Booking not found.");
        }
        String customerId = requireCustomer(payment.getCustomerId());
        LocalDateTime now = now();
        Booking booking = transactions.inTransaction(conn -> {
            Booking found = lockOwnBooking(conn, payment.getBookingId(), customerId);
            if (found.getStatus() == BookingStatus.CONFIRMED) {
                return found;
            }
            if (found.getStatus() == BookingStatus.CANCELLED) {
                throw new BookingException("This booking was cancelled, so it can't be paid.");
            }
            if (found.getStatus() == BookingStatus.EXPIRED || found.isHoldOver(now)) {
                throw new BookingException("Your hold ran out at " + TIME.format(found.getExpiresAt()) + ", so nothing was charged. Please book again.");
            }
            int purchaseMemberLevel = bookingDao.findMemberLevel(conn, customerId);
            String reference;
            try {
                reference = payments.pay(found.calculateTotal(), payment.getPaymentMethod());
            } catch (PaymentException e) {
                throw new BookingException(e.getMessage() + " Nothing was charged. You can try again until " + TIME.format(found.getExpiresAt()) + ".", e);
            }
            found.confirmPayment(reference, now);
            found.setPurchaseMemberLevel(purchaseMemberLevel);
            found.issueTickets(now);
            bookingDao.updateStatus(conn, found);
            bookingDao.insertTickets(conn, found);
            return found;
        });
        Theater theater = theaterOf(booking.getFirstShow());
        List<TicketVO> tickets = new ArrayList<>();
        for (Ticket ticket : booking.getTickets()) {
            tickets.add(TicketVO.from(ticket, booking, theater));
        }
        return tickets;
    }

    // ----- cancel -----

    /**
     * Cancels a booking of this customer and returns its new status.
     * On hold: cancelled at once and its places are free again (B02).
     * Paid: before the first show starts, with a full refund for a Preferred member and half for Basic.
     * Food ordered for the booking is refunded in full, since nothing has been picked up before the show.
     * Returns EXPIRED if the hold had already run out, and CANCELLED if it was already cancelled.
     */
    public BookingStatus cancelBooking(String customerId, String bookingId) {
        String customer = requireCustomer(customerId);
        if (bookingId == null || bookingId.trim().isEmpty()) {
            throw new BookingException("Booking not found.");
        }
        LocalDateTime now = now();
        return transactions.inTransaction(conn -> {
            Booking booking = lockOwnBooking(conn, bookingId, customer);
            BookingStatus status = booking.getStatus();
            if (status == BookingStatus.CANCELLED || status == BookingStatus.EXPIRED) {
                return status;
            }
            if (status == BookingStatus.RESERVED) {
                if (booking.expire(now)) {
                    bookingDao.updateStatus(conn, booking);
                    return BookingStatus.EXPIRED;
                }
                booking.cancelUnpaid(now);
                bookingDao.updateStatus(conn, booking);
                return BookingStatus.CANCELLED;
            }
            // Paid: a Preferred member gets everything back for the tickets, a Basic customer half. Food is refunded in full.
            if (!now.isBefore(booking.getFirstShow().getStartTime())) {
                throw new BookingException("The show has already started, so this booking can't be cancelled.");
            }
            Money amount = Booking.refundFor(booking.calculateTotal(), bookingDao.findMemberLevel(conn, customer));
            refundFoodOrders(conn, booking.getBookingId());
            String refund = refund(booking.getPaymentReference(), amount);
            booking.cancelPaid(now, refund);
            bookingDao.updateStatus(conn, booking);
            return BookingStatus.CANCELLED;
        });
    }

    // Refunds every food order of the booking that is not refunded yet and records the refund reference.
    private void refundFoodOrders(Connection conn, String bookingId) {
        try {
            for (FoodProviderDao.UnrefundedOrder order : foodOrders.lockUnrefundedOrders(conn, bookingId)) {
                foodOrders.markRefunded(conn, order.foodOrderId(), refund(order.paymentReference(), order.total()));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not refund the food orders: " + e.getMessage(), e);
        }
    }

    private String refund(String paymentReference, Money amount) {
        try {
            return payments.refund(paymentReference, amount);
        } catch (PaymentException e) {
            throw new BookingException("The refund failed: " + e.getMessage() + " Your booking was not changed.", e);
        }
    }

    // ----- My Bookings and e-tickets -----

    // The customer's bookings, newest first. Holds that ran out are marked EXPIRED first.
    public List<BookingVO> findBookingsByCustomerId(String customerId) {
        String customer = requireCustomer(customerId);
        LocalDateTime now = now();
        transactions.inTransaction(conn -> bookingDao.expireOverdue(conn, now));
        Map<String, Theater> theaters = new HashMap<>();
        List<BookingVO> result = new ArrayList<>();
        for (Booking booking : bookingDao.findByCustomer(customer)) {
            Show first = booking.getFirstShow();
            Theater theater = theaters.get(first.getScreeningArea().getAreaId());
            if (theater == null) {
                theater = theaterOf(first);
                theaters.put(first.getScreeningArea().getAreaId(), theater);
            }
            result.add(BookingVO.from(booking, theater, now));
        }
        return result;
    }

    // One e-ticket with its booking's movie, theater, time and confirmation code (B07).
    public TicketVO getTicketDetails(String ticketId) {
        if (ticketId == null || ticketId.trim().isEmpty()) {
            throw new BookingException("Ticket not found.");
        }
        Booking booking = bookingDao.findByTicketId(ticketId.trim()).orElseThrow(() -> new BookingException("Ticket not found."));
        Ticket ticket = booking.findTicket(ticketId.trim());
        if (ticket == null) {
            throw new BookingException("Ticket not found.");
        }
        return TicketVO.from(ticket, booking, theaterOf(booking.getFirstShow()));
    }

    // ----- rules shared by the use cases -----

    /**
     * Checks inside the transaction that the customer exists and may buy this show now: sales stop when
     * the (first) show starts. Preferred members alone may book during an early sales window
     * or before any movie in the booking is released.
     */
    private void checkCustomerMayBuy(Connection conn, String customerId, List<Show> shows, LocalDateTime now) {
        int level = bookingDao.findMemberLevel(conn, customerId);
        if (level < 0) {
            throw new BookingException("Customer not found. Please sign in again.");
        }
        Show firstShow = shows.get(0);
        if (!now.isBefore(firstShow.getStartTime())) {
            throw new BookingException("Sales for this show have closed: it has already started.");
        }
        LocalDateTime membersFrom = firstShow.getSalesOpenAt();
        if (membersFrom != null) {
            if (now.isBefore(membersFrom)) {
                throw new BookingException("Sales for this show open on " + WHEN.format(membersFrom) + " for Preferred members.");
            }
            LocalDateTime everyoneFrom = membersFrom.plusHours(EARLY_BOOKING_HOURS);
            if (now.isBefore(everyoneFrom) && level != 1) {
                throw new BookingException("Early booking: until " + WHEN.format(everyoneFrom) + " this show can only be booked by Preferred members.");
            }
        }
        if (level != 1) {
            for (Show show : shows) {
                if (now.toLocalDate().isBefore(show.getMovie().getReleaseDate())) {
                    throw new BookingException("Only Preferred members can book " + show.getMovie().getTitle()
                            + " before its release date, " + show.getMovie().getReleaseDate() + ".");
                }
            }
        }
    }

    // Both shows of a drive-in or outdoor double feature, earliest first, or an error if they don't pair.
    private List<Show> doubleFeature(Show show) {
        if (!show.isDoubleFeature()) {
            throw new BookingException("This show has no second movie, so the double feature cannot be sold.");
        }
        List<Show> pair = new ArrayList<>(showDao.findPair(show.getPairId()));
        pair.sort(Comparator.comparing(Show::getStartTime));
        if (pair.size() != 2 || !pair.contains(show) || !pair.get(0).isValidPartner(pair.get(1))) {
            throw new BookingException("The schedule of this double feature is incomplete, so it cannot be sold.");
        }
        return pair;
    }

    // Reads and locks a booking, and checks that it belongs to the customer.
    private Booking lockOwnBooking(Connection conn, String bookingId, String customerId) {
        Booking booking = bookingDao.lockById(conn, bookingId.trim()).orElseThrow(() -> new BookingException("Booking not found."));
        if (!booking.belongsTo(customerId)) {
            throw new BookingException("This booking belongs to another customer.");
        }
        return booking;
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

    private static String newBookingId() {
        return "BK-" + UUID.randomUUID();
    }

    private Show findShow(String showId) {
        if (showId == null || showId.trim().isEmpty()) {
            throw new BookingException("Show not found.");
        }
        return showDao.findById(showId.trim()).orElseThrow(() -> new BookingException("Show not found."));
    }

    private Theater theaterOf(Show show) {
        String areaId = show.getScreeningArea().getAreaId();
        return theaterDao.findByAreaId(areaId).orElseThrow(() -> new DataAccessException("No theater owns area " + areaId));
    }

    private static List<String> showIds(List<Show> shows) {
        List<String> ids = new ArrayList<>();
        for (Show show : shows) {
            ids.add(show.getShowId());
        }
        return ids;
    }

    // The signed-in customer's id, or an error if nobody is signed in.
    private static String requireCustomer(String customerId) {
        if (customerId == null || customerId.trim().isEmpty()) {
            throw new BookingException("Please sign in first.");
        }
        return customerId.trim();
    }

    // The ids without blanks or repeats, in the order they were picked.
    private static List<String> distinct(List<String> ids) {
        Set<String> unique = new LinkedHashSet<>();
        if (ids != null) {
            for (String id : ids) {
                if (id != null && !id.trim().isEmpty()) {
                    unique.add(id.trim());
                }
            }
        }
        return new ArrayList<>(unique);
    }

    // Now, to the second, like the datetime2(0) columns.
    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
    }
}
