package movies.entity.po.booking;

import movies.entity.Money;
import movies.entity.enums.AccessibilityType;
import movies.entity.enums.BookingStatus;
import movies.entity.enums.ScreenFormat;
import movies.entity.enums.SeatCategory;
import movies.entity.po.Movie;
import movies.entity.po.Show;
import movies.entity.po.Ticket;
import movies.entity.po.area.DriveInScreeningArea;
import movies.entity.po.area.IndoorAuditorium;
import movies.entity.po.area.OutdoorScreeningArea;
import movies.entity.po.area.ParkingSpace;
import movies.entity.po.area.Seat;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// The booking rules and the three kinds of booking, without a database.
class BookingTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 5, 18, 0);
    private static final LocalDateTime SHOW_START = NOW.plusHours(2);

    private final Movie movie = movie("M1", "First Movie");
    private final Movie secondMovie = movie("M2", "Second Movie");
    private final Seat a1 = new Seat("R1-A1", "A", 1, SeatCategory.LUXURY, AccessibilityType.NONE);
    private final Seat c4 = new Seat("R1-C4", "C", 4, SeatCategory.BASIC, AccessibilityType.NONE);

    // ----- hold time -----

    @Test
    void holdIsTenMinutesWhenTheShowIsLater() {
        assertEquals(NOW.plusMinutes(10), Booking.holdUntil(NOW, SHOW_START));
    }

    @Test
    void holdStopsAtTheCutoffWhenTheShowStartsSooner() {
        LocalDateTime startsSoon = NOW.plusMinutes(4);
        assertEquals(startsSoon, Booking.holdUntil(NOW, startsSoon));
    }

    // ----- the three kinds -----

    @Test
    void seatBookingCostsTheSumOfItsSeatPrices() {
        SeatBooking booking = seatBooking();
        assertEquals(2, booking.getQuantity());
        assertEquals(Money.of("34.00"), booking.calculateTotal());
        assertEquals(List.of("A1", "C4"), booking.getLocationLabels());
        assertEquals(Money.of("22.00"), booking.getPriceOf(a1));
        assertFalse(booking.isDoubleFeature());
    }

    @Test
    void parkingBookingChargesEachSpaceOnceForBothMovies() {
        ParkingBooking booking = parkingBooking();
        assertTrue(booking.isDoubleFeature());
        assertEquals(2, booking.getQuantity());
        assertEquals(Money.of("30.00"), booking.calculateTotal());
        assertEquals(List.of("P1", "P2"), booking.getLocationLabels());
    }

    @Test
    void admissionBookingIsPeopleTimesThePricePerPerson() {
        AdmissionBooking booking = admissionBooking(3);
        assertEquals(3, booking.getQuantity());
        assertEquals(Money.of("36.00"), booking.calculateTotal());
        assertEquals(List.of("3 people"), booking.getLocationLabels());
        assertEquals(List.of("1 person"), admissionBooking(1).getLocationLabels());
    }

    // ----- states -----

    @Test
    void aNewBookingIsReservedAndHoldsItsPlacesUntilItExpires() {
        SeatBooking booking = seatBooking();
        assertEquals(BookingStatus.RESERVED, booking.getStatus());
        assertTrue(booking.isActive(NOW.plusMinutes(9)));
        assertFalse(booking.isActive(NOW.plusMinutes(10)));
        assertTrue(booking.isHoldOver(NOW.plusMinutes(10)));
    }

    @Test
    void payingConfirmsTheBookingAndKeepsItsPlaces() {
        SeatBooking booking = seatBooking();
        booking.confirmPayment("PAY-1", NOW.plusMinutes(2));
        assertEquals(BookingStatus.CONFIRMED, booking.getStatus());
        assertEquals("PAY-1", booking.getPaymentReference());
        assertEquals(NOW.plusMinutes(2), booking.getPaidAt());
        assertTrue(booking.isActive(NOW.plusDays(1)));
    }

    @Test
    void payingAfterTheHoldRanOutIsRefused() {
        SeatBooking booking = seatBooking();
        assertThrows(IllegalStateException.class, () -> booking.confirmPayment("PAY-1", NOW.plusMinutes(10)));
        assertEquals(BookingStatus.RESERVED, booking.getStatus());
    }

    @Test
    void expireOnlyChangesAnUnpaidBookingWhoseHoldRanOut() {
        SeatBooking booking = seatBooking();
        assertFalse(booking.expire(NOW.plusMinutes(5)));
        assertTrue(booking.expire(NOW.plusMinutes(11)));
        assertEquals(BookingStatus.EXPIRED, booking.getStatus());
        assertFalse(booking.isActive(NOW.plusMinutes(11)));
    }

    @Test
    void cancellingAnUnpaidBookingFreesItsPlaces() {
        SeatBooking booking = seatBooking();
        booking.cancelUnpaid(NOW.plusMinutes(1));
        assertEquals(BookingStatus.CANCELLED, booking.getStatus());
        assertEquals(NOW.plusMinutes(1), booking.getCancelledAt());
        assertFalse(booking.isActive(NOW.plusMinutes(2)));
    }

    @Test
    void aPaidBookingIsCancelledOnlyWithARefund() {
        SeatBooking booking = seatBooking();
        assertThrows(IllegalStateException.class, () -> booking.cancelPaid(NOW, "RF-1"));
        booking.confirmPayment("PAY-1", NOW.plusMinutes(1));
        assertThrows(IllegalStateException.class, () -> booking.cancelUnpaid(NOW.plusMinutes(2)));
        booking.cancelPaid(NOW.plusMinutes(3), "RF-1");
        assertEquals(BookingStatus.CANCELLED, booking.getStatus());
        assertEquals("RF-1", booking.getRefundReference());
        assertFalse(booking.isActive(NOW.plusMinutes(4)));
    }

    // ----- tickets -----

    @Test
    void ticketsAreIssuedOnlyAfterPayment() {
        SeatBooking booking = seatBooking();
        assertThrows(IllegalStateException.class, () -> booking.issueTickets(NOW));
    }

    @Test
    void aSeatBookingGetsOneTicketPerSeatAndOnlyOnce() {
        SeatBooking booking = seatBooking();
        booking.confirmPayment("PAY-1", NOW.plusMinutes(1));
        List<Ticket> first = booking.issueTickets(NOW.plusMinutes(1));
        List<Ticket> again = booking.issueTickets(NOW.plusMinutes(2));
        assertEquals(2, first.size());
        assertEquals(first, again);
        assertEquals(a1, first.get(0).getSeat());
        assertEquals("C4", first.get(1).getLocationLabel());
        assertTrue(first.get(0).getTicketId().startsWith("TK-"));
        assertNotNull(booking.findTicket(first.get(1).getTicketId()));
        assertNull(booking.findTicket("TK-unknown"));
    }

    @Test
    void parkingAndAdmissionTicketsPointToASpaceOrToNothing() {
        ParkingBooking parking = parkingBooking();
        parking.confirmPayment("PAY-2", NOW.plusMinutes(1));
        List<Ticket> spaces = parking.issueTickets(NOW.plusMinutes(1));
        assertEquals("P1", spaces.get(0).getLocationLabel());
        assertNull(spaces.get(0).getSeat());

        AdmissionBooking admission = admissionBooking(2);
        admission.confirmPayment("PAY-3", NOW.plusMinutes(1));
        List<Ticket> people = admission.issueTickets(NOW.plusMinutes(1));
        assertEquals(2, people.size());
        assertEquals("General admission", people.get(1).getLocationLabel());
    }

    // ----- refused bookings -----

    @Test
    void aBookingNeedsSomethingToBook() {
        assertThrows(IllegalArgumentException.class, () -> new SeatBooking("B", "ABCDEFGH", "C1",
                indoorShow(), Map.of(), NOW, NOW.plusMinutes(10)));
        assertThrows(IllegalArgumentException.class, () -> new AdmissionBooking("B", "ABCDEFGH", "C1",
                outdoorPair(), 0, Money.of("12"), NOW, NOW.plusMinutes(10)));
    }

    @Test
    void aBookingHasOneOrTwoShowsAndAHoldAfterItWasMade() {
        Show show = indoorShow();
        assertThrows(IllegalArgumentException.class, () -> new AdmissionBooking("B", "ABCDEFGH", "C1",
                List.of(show, show, show), 1, Money.of("12"), NOW, NOW.plusMinutes(10)));
        assertThrows(IllegalArgumentException.class, () -> new AdmissionBooking("B", "ABCDEFGH", "C1",
                List.of(show), 1, Money.of("12"), NOW, NOW));
    }

    @Test
    void aTicketIsNeverForASeatAndASpaceTogether() {
        ParkingSpace space = new ParkingSpace("L1-P1", "P1");
        assertThrows(IllegalArgumentException.class, () -> new Ticket("TK-1", a1, space, NOW));
    }

    // ----- test data -----

    private SeatBooking seatBooking() {
        Map<Seat, Money> prices = new LinkedHashMap<>();
        prices.put(a1, Money.of("22.00"));
        prices.put(c4, Money.of("12.00"));
        return new SeatBooking("BK-1", "ABCDEFGH", "C001", indoorShow(), prices,
                NOW, Booking.holdUntil(NOW, SHOW_START));
    }

    private ParkingBooking parkingBooking() {
        Map<ParkingSpace, Money> prices = new LinkedHashMap<>();
        prices.put(new ParkingSpace("L1-P1", "P1"), Money.of("15.00"));
        prices.put(new ParkingSpace("L1-P2", "P2"), Money.of("15.00"));
        DriveInScreeningArea lot = new DriveInScreeningArea("L1", "Lot");
        List<Show> pair = List.of(
                new Show("S1", movie, lot, SHOW_START, SHOW_START.plusHours(2), Money.of("15"), "PAIR", null),
                new Show("S2", secondMovie, lot, SHOW_START.plusHours(2), SHOW_START.plusHours(4),
                        Money.of("18"), "PAIR", null));
        return new ParkingBooking("BK-2", "JKLMNPQR", "C001", pair, prices,
                NOW, Booking.holdUntil(NOW, SHOW_START));
    }

    private AdmissionBooking admissionBooking(int people) {
        return new AdmissionBooking("BK-3", "STUVWXYZ", "C001", outdoorPair(), people, Money.of("12.00"),
                NOW, Booking.holdUntil(NOW, SHOW_START));
    }

    private Show indoorShow() {
        IndoorAuditorium room = new IndoorAuditorium("R1", "Room 1", ScreenFormat.REGULAR);
        room.addSeat(a1);
        room.addSeat(c4);
        return new Show("S0", movie, room, SHOW_START, SHOW_START.plusHours(2), Money.of("12"), "", null);
    }

    private List<Show> outdoorPair() {
        OutdoorScreeningArea field = new OutdoorScreeningArea("F1", "Field", 100, "Gate");
        return List.of(
                new Show("S3", movie, field, SHOW_START, SHOW_START.plusHours(2), Money.of("12"), "P", null),
                new Show("S4", secondMovie, field, SHOW_START.plusHours(2), SHOW_START.plusHours(4),
                        Money.of("14"), "P", null));
    }

    private static Movie movie(String id, String title) {
        return new Movie(id, title, "", List.of("Drama"), "English", "PG", LocalDate.of(2026, 11, 1),
                LocalDate.of(2027, 1, 31), 110, 0, "");
    }
}
