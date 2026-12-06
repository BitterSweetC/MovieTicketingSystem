package movies.entity.po.booking;

import movies.entity.Money;
import movies.entity.po.Show;
import movies.entity.po.Ticket;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * An outdoor booking: a double feature for a number of people. Outdoor theaters have no seats, so
 * nobody gets a place, only an admission. Price per person = the first show's base price; the second
 * movie is free. One general-admission ticket per person.
 */
public class AdmissionBooking extends Booking {

    private final int admissionCount;
    private final Money pricePerPerson;

    public AdmissionBooking(String bookingId, String confirmationCode, String customerId, List<Show> shows,
                            int admissionCount, Money pricePerPerson,
                            LocalDateTime createdAt, LocalDateTime expiresAt) {
        super(bookingId, confirmationCode, customerId, shows, createdAt, expiresAt);
        if (admissionCount <= 0) {
            throw new IllegalArgumentException("An admission booking is for at least one person");
        }
        this.admissionCount = admissionCount;
        this.pricePerPerson = Objects.requireNonNull(pricePerPerson, "pricePerPerson");
    }

    @Override
    public int getQuantity() {
        return admissionCount;
    }

    // People × the price per person.
    @Override
    public Money calculateTotal() {
        return pricePerPerson.times(admissionCount);
    }

    @Override
    public List<String> getLocationLabels() {
        String people = admissionCount == 1 ? "1 person" : admissionCount + " people";
        return List.of(people);
    }

    // Every ticket is a general admission: no seat and no space.
    @Override
    protected Ticket createTicket(int index, String ticketId, LocalDateTime issuedAt) {
        return new Ticket(ticketId, null, null, issuedAt);
    }

    public int getAdmissionCount() {
        return admissionCount;
    }

    public Money getPricePerPerson() {
        return pricePerPerson;
    }
}
