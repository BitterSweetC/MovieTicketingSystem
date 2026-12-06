package movies.entity.po.booking;

import java.time.LocalDateTime;

/**
 * One purchase: one show, or a double feature (two shows paid once). This class keeps the rules every
 * kind of booking shares: the hold time, paying, expiring, cancelling and issuing tickets.
 * Each subclass says what was booked, how it is priced and what each ticket points to.
 *
 * States: RESERVED (held, unpaid) -> CONFIRMED (paid), EXPIRED (hold ran out) or CANCELLED.
 * A CONFIRMED booking can still become CANCELLED when a member cancels it with a refund.
 */
public abstract class Booking {

    // How long an unpaid booking holds its seats, spaces or admissions.
    public static final int HOLD_MINUTES = 10;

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
}
