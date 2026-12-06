package movies.entity.po.booking;

import movies.entity.Money;
import movies.entity.enums.AccessibilityType;
import movies.entity.enums.ScreenFormat;
import movies.entity.enums.SeatCategory;
import movies.entity.po.Movie;
import movies.entity.po.Show;
import movies.entity.po.Ticket;
import movies.entity.po.area.IndoorAuditorium;
import movies.entity.po.area.OutdoorScreeningArea;
import movies.entity.po.area.ParkingSpace;
import movies.entity.po.area.Seat;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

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
