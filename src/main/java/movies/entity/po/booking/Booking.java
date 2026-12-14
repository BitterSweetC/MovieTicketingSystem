package movies.entity.po.booking;

import movies.entity.Money;
import movies.entity.enums.BookingStatus;
import movies.entity.po.Show;
import movies.entity.po.Ticket;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * One purchase: one show, or a double feature (two shows paid once). This class keeps the rules every
 * kind of booking shares: the hold time, paying, expiring, cancelling and issuing tickets.
 * Each subclass says what was booked, how it is priced and what each ticket points to.
 *
 * States: RESERVED (held, unpaid) -> CONFIRMED (paid), EXPIRED (hold ran out) or CANCELLED.
 * A CONFIRMED booking can still become CANCELLED before the show, with a refund: in full for a
 * Preferred member, half for a Basic customer.
 */
public abstract class Booking {

    // How long an unpaid booking holds its seats, spaces or admissions.
    public static final int HOLD_MINUTES = 10;
    public static final int BASIC_REFUND_PERCENT = 50;

    private final String bookingId;
    private final String confirmationCode;
    private final String customerId;
    private final List<Show> shows;
    private final LocalDateTime createdAt;
    private final LocalDateTime expiresAt;
    private BookingStatus status = BookingStatus.RESERVED;
    private LocalDateTime paidAt;
    private Integer purchaseMemberLevel;

    public Integer getPurchaseMemberLevel() {
        return purchaseMemberLevel;
    }

    public void setPurchaseMemberLevel(Integer purchaseMemberLevel) {
        this.purchaseMemberLevel = purchaseMemberLevel;
    }
    private LocalDateTime cancelledAt;
    private String paymentReference = "";
    private String refundReference = "";
    private final List<Ticket> tickets = new ArrayList<>();

    // A new booking starts RESERVED. shows has 1 show, or 2 for a double feature (earliest first).
    protected Booking(String bookingId, String confirmationCode, String customerId, List<Show> shows, LocalDateTime createdAt, LocalDateTime expiresAt) {
        this.bookingId = Objects.requireNonNull(bookingId, "bookingId");
        this.confirmationCode = Objects.requireNonNull(confirmationCode, "confirmationCode");
        this.customerId = Objects.requireNonNull(customerId, "customerId");
        if (shows == null || shows.isEmpty() || shows.size() > 2) {
            throw new IllegalArgumentException("A booking has 1 show, or 2 for a double feature");
        }
        shows.forEach(Objects::requireNonNull);
        this.shows = Collections.unmodifiableList(new ArrayList<>(shows));
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt");
        if (!expiresAt.isAfter(createdAt)) {
            throw new IllegalArgumentException("expiresAt must be after createdAt");
        }
    }

    /**
     * When the hold of a booking made now runs out: 10 minutes from now, or earlier if the show
     * starts sooner (the sales cutoff).
     */
    public static LocalDateTime holdUntil(LocalDateTime now, LocalDateTime cutoff) {
        LocalDateTime tenMinutes = now.plusMinutes(HOLD_MINUTES);
        if (cutoff.isBefore(tenMinutes)) {
            return cutoff;
        }
        return tenMinutes;
    }

    // What one booking of this kind holds, such as 3 seats, 2 spaces or 4 people.
    public abstract int getQuantity();

    // The price of the whole booking. Paid once, even for a double feature.
    public abstract Money calculateTotal();

    // The labels of what was booked, for example ["A5", "A6"], ["P12"] or ["4 people"].
    public abstract List<String> getLocationLabels();

    // The ticket number "index" (0, 1, 2, ...) of this booking: what that ticket points to.
    protected abstract Ticket createTicket(int index, String ticketId, LocalDateTime issuedAt);

    // ----- state rules -----

    // True while the booking holds its places: paid, or unpaid and still before expiresAt.
    public boolean isActive(LocalDateTime now) {
        if (status == BookingStatus.CONFIRMED) {
            return true;
        }
        return status == BookingStatus.RESERVED && now.isBefore(expiresAt);
    }

    // True if the booking is unpaid and its hold has run out, even if the status still says RESERVED.
    public boolean isHoldOver(LocalDateTime now) {
        return status == BookingStatus.RESERVED && !now.isBefore(expiresAt);
    }

    // RESERVED -> CONFIRMED. Refused if the hold has run out or the booking is not RESERVED.
    public void confirmPayment(String reference, LocalDateTime now) {
        if (status != BookingStatus.RESERVED || isHoldOver(now)) {
            throw new IllegalStateException("Only a booking that is still on hold can be paid");
        }
        if (reference == null || reference.trim().isEmpty()) {
            throw new IllegalArgumentException("A payment needs a reference");
        }
        status = BookingStatus.CONFIRMED;
        paidAt = now;
        paymentReference = reference;
    }

    // RESERVED and past expiresAt -> EXPIRED. Returns true if the status changed.
    public boolean expire(LocalDateTime now) {
        if (!isHoldOver(now)) {
            return false;
        }
        status = BookingStatus.EXPIRED;
        return true;
    }

    // An unpaid booking still on hold -> CANCELLED. Its places are free again at once.
    public void cancelUnpaid(LocalDateTime now) {
        if (status != BookingStatus.RESERVED || isHoldOver(now)) {
            throw new IllegalStateException("Only a booking that is still on hold can be cancelled without paying");
        }
        status = BookingStatus.CANCELLED;
        cancelledAt = now;
    }

    // How much of a paid booking comes back on cancelling: all of it for a Preferred member (level 1), half for Basic.
    public static Money refundFor(Money paid, int memberLevel) {
        return memberLevel == 1 ? paid : paid.percent(BASIC_REFUND_PERCENT);
    }

    // A paid booking -> CANCELLED, after the money was given back (refundReference).
    public void cancelPaid(LocalDateTime now, String refundReference) {
        if (status != BookingStatus.CONFIRMED) {
            throw new IllegalStateException("Only a paid booking can be refunded");
        }
        if (refundReference == null || refundReference.trim().isEmpty()) {
            throw new IllegalArgumentException("A refund needs a reference");
        }
        status = BookingStatus.CANCELLED;
        cancelledAt = now;
        this.refundReference = refundReference;
    }

    // Makes the e-tickets of a paid booking, one per seat, space or person. Only done once.
    public List<Ticket> issueTickets(LocalDateTime issuedAt) {
        if (status != BookingStatus.CONFIRMED) {
            throw new IllegalStateException("Tickets are issued only after payment");
        }
        if (tickets.isEmpty()) {
            for (int i = 0; i < getQuantity(); i++) {
                tickets.add(createTicket(i, "TK-" + UUID.randomUUID(), issuedAt));
            }
        }
        return getTickets();
    }

    /**
     * Puts back what was saved in the database. Only BookingDao calls this when it reads a
     * booking back; the rules above are used for every change.
     */
    public void restoreSavedState(BookingStatus status, LocalDateTime paidAt, LocalDateTime cancelledAt, String paymentReference, String refundReference, List<Ticket> tickets) {
        this.status = Objects.requireNonNull(status, "status");
        this.paidAt = paidAt;
        this.cancelledAt = cancelledAt;
        this.paymentReference = paymentReference == null ? "" : paymentReference;
        this.refundReference = refundReference == null ? "" : refundReference;
        this.tickets.clear();
        if (tickets != null) {
            this.tickets.addAll(tickets);
        }
    }

    // ----- other questions about the booking -----

    public boolean belongsTo(String customerId) {
        return this.customerId.equals(customerId);
    }

    public boolean isDoubleFeature() {
        return shows.size() == 2;
    }

    // The show that starts first. Sales and cancellation stop when it starts.
    public Show getFirstShow() {
        return shows.get(0);
    }

    // The ticket with that id, or null if it is not one of this booking's tickets.
    public Ticket findTicket(String ticketId) {
        for (Ticket ticket : tickets) {
            if (ticket.getTicketId().equals(ticketId)) {
                return ticket;
            }
        }
        return null;
    }

    public String getBookingId() { return bookingId; }
    public String getConfirmationCode() { return confirmationCode; }
    public String getCustomerId() { return customerId; }
    public List<Show> getShows() { return shows; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public BookingStatus getStatus() { return status; }
    public LocalDateTime getPaidAt() { return paidAt; }
    public LocalDateTime getCancelledAt() { return cancelledAt; }
    public String getPaymentReference() { return paymentReference; }
    public String getRefundReference() { return refundReference; }
    public List<Ticket> getTickets() {
        tickets.forEach(Objects::requireNonNull);
        return Collections.unmodifiableList(new ArrayList<>(tickets));
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Booking && bookingId.equals(((Booking) o).bookingId);
    }

    @Override
    public int hashCode() {
        return bookingId.hashCode();
    }

    @Override
    public String toString() {
        return bookingId + " " + confirmationCode + " " + status;
    }
}
