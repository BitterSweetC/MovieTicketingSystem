package movies.entity.po.booking;

import java.util.Collections;
import movies.entity.Money;
import movies.entity.po.Show;
import movies.entity.po.Ticket;
import movies.entity.po.area.Seat;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * An indoor booking: one show and one or more seats. Each seat keeps the price it was sold at
 * (the show's base price plus the theater's surcharge for the seat's category), so a later price
 * change never changes a booking. One ticket per seat.
 */
public class SeatBooking extends Booking {

    // Seat -> the price it was sold at, in the order the seats were picked.
    private final Map<Seat, Money> seatPrices;

    public SeatBooking(String bookingId, String confirmationCode, String customerId, Show show, Map<Seat, Money> seatPrices, LocalDateTime createdAt, LocalDateTime expiresAt) {
        super(bookingId, confirmationCode, customerId, Collections.singletonList(show), createdAt, expiresAt);
        if (seatPrices == null || seatPrices.isEmpty()) {
            throw new IllegalArgumentException("A seat booking needs at least one seat");
        }
        this.seatPrices = new LinkedHashMap<>(seatPrices);
    }

    @Override
    public int getQuantity() {
        return seatPrices.size();
    }

    // The sum of the seat prices.
    @Override
    public Money calculateTotal() {
        Money total = Money.ZERO;
        for (Money price : seatPrices.values()) {
            total = total.plus(price);
        }
        return total;
    }

    @Override
    public List<String> getLocationLabels() {
        List<String> labels = new ArrayList<>();
        for (Seat seat : seatPrices.keySet()) {
            labels.add(seat.getLabel());
        }
        return labels;
    }

    // Ticket number i is for the i-th seat.
    @Override
    protected Ticket createTicket(int index, String ticketId, LocalDateTime issuedAt) {
        return new Ticket(ticketId, getSeats().get(index), null, issuedAt);
    }

    // The booked seats, in the order they were picked.
    public List<Seat> getSeats() {
        return new ArrayList<>(seatPrices.keySet());
    }

    // The price that seat was sold at.
    public Money getPriceOf(Seat seat) {
        return seatPrices.get(seat);
    }
}
