package movies.entity.po;

import movies.entity.po.area.ParkingSpace;
import movies.entity.po.area.Seat;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * One e-ticket of a paid booking. It points to a seat (indoor), a parking space (drive-in), or to
 * nothing for one outdoor general admission. For a double feature the same ticket covers both shows.
 */
public class Ticket {

    private final String ticketId;
    private final Seat seat;
    private final ParkingSpace parkingSpace;
    private final LocalDateTime issuedAt;

    // seat and parkingSpace may be null, but never both set.
    public Ticket(String ticketId, Seat seat, ParkingSpace parkingSpace, LocalDateTime issuedAt) {
        this.ticketId = Objects.requireNonNull(ticketId, "ticketId");
        if (seat != null && parkingSpace != null) {
            throw new IllegalArgumentException("A ticket is for a seat or a parking space, not both");
        }
        this.seat = seat;
        this.parkingSpace = parkingSpace;
        this.issuedAt = Objects.requireNonNull(issuedAt, "issuedAt");
    }

    // What the ticket admits: a seat label such as "A5", a space label such as "P12", or "General admission".
    public String getLocationLabel() {
        if (seat != null) {
            return seat.getLabel();
        }
        if (parkingSpace != null) {
            return parkingSpace.getLabel();
        }
        return "General admission";
    }

    public String getTicketId() { return ticketId; }

    // Null unless the ticket is for an indoor seat.
    public Seat getSeat() { return seat; }

    // Null unless the ticket is for a drive-in parking space.
    public ParkingSpace getParkingSpace() { return parkingSpace; }

    public LocalDateTime getIssuedAt() { return issuedAt; }

    @Override
    public boolean equals(Object o) {
        return o instanceof Ticket && ticketId.equals(((Ticket) o).ticketId);
    }

    @Override
    public int hashCode() {
        return ticketId.hashCode();
    }

    @Override
    public String toString() {
        return ticketId + " " + getLocationLabel();
    }
}
