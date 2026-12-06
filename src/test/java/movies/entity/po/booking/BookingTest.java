package movies.entity.po.booking;

import movies.entity.enums.AccessibilityType;
import movies.entity.enums.SeatCategory;
import movies.entity.po.Ticket;
import movies.entity.po.area.ParkingSpace;
import movies.entity.po.area.Seat;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

// The booking rules and the three kinds of booking, without a database.
class BookingTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 5, 18, 0);
    private static final LocalDateTime SHOW_START = NOW.plusHours(2);
    private final Seat a1 = new Seat("R1-A1", "A", 1, SeatCategory.LUXURY, AccessibilityType.NONE);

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

    @Test
    void aTicketIsNeverForASeatAndASpaceTogether() {
        ParkingSpace space = new ParkingSpace("L1-P1", "P1");
        assertThrows(IllegalArgumentException.class, () -> new Ticket("TK-1", a1, space, NOW));
    }
}
