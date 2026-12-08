package movies.entity.po.booking;

import movies.entity.Money;
import movies.entity.po.Show;
import movies.entity.po.Ticket;
import movies.entity.po.area.ParkingSpace;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A drive-in booking: a double feature and one or more parking spaces. A space is sold per car
 * (passengers are not counted) at the first show's base price; the second movie is free. Each space
 * keeps the price it was sold at. One ticket per space, covering both shows.
 */
public class ParkingBooking extends Booking {

    // Space -> the price it was sold at, in the order the spaces were picked.
    private final Map<ParkingSpace, Money> spacePrices;

    public ParkingBooking(String bookingId, String confirmationCode, String customerId, List<Show> shows,
                          Map<ParkingSpace, Money> spacePrices, LocalDateTime createdAt, LocalDateTime expiresAt) {
        super(bookingId, confirmationCode, customerId, shows, createdAt, expiresAt);
        if (spacePrices == null || spacePrices.isEmpty()) {
            throw new IllegalArgumentException("A parking booking needs at least one space");
        }
        this.spacePrices = new LinkedHashMap<>(spacePrices);
    }

    @Override
    public int getQuantity() {
        return spacePrices.size();
    }

    // The sum of the space prices.
    @Override
    public Money calculateTotal() {
        Money total = Money.ZERO;
        for (Money price : spacePrices.values()) {
            total = total.plus(price);
        }
        return total;
    }

    @Override
    public List<String> getLocationLabels() {
        List<String> labels = new ArrayList<>();
        for (ParkingSpace space : spacePrices.keySet()) {
            labels.add(space.getLabel());
        }
        return labels;
    }

    // Ticket number i is for the i-th space.
    @Override
    protected Ticket createTicket(int index, String ticketId, LocalDateTime issuedAt) {
        return new Ticket(ticketId, null, getParkingSpaces().get(index), issuedAt);
    }

    // The booked spaces, in the order they were picked.
    public List<ParkingSpace> getParkingSpaces() {
        return new ArrayList<>(spacePrices.keySet());
    }

    // The price that space was sold at.
    public Money getPriceOf(ParkingSpace space) {
        return spacePrices.get(space);
    }
}
