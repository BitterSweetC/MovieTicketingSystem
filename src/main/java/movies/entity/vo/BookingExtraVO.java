package movies.entity.vo;

import java.time.LocalDateTime;

public final class BookingExtraVO {
    private final String bookingId;
    private final String confirmationCode;
    private final String ticketId;
    private final String movieTitle;
    private final String theaterId;
    private final String theaterName;
    private final String venueType;
    private final String pickupPoint;
    private final String location;
    private final String seatCategory;
    private final LocalDateTime startTime;

    public BookingExtraVO(String bookingId,
        String confirmationCode,
        String ticketId,
        String movieTitle,
        String theaterId,
        String theaterName,
        String venueType,
        String pickupPoint,
        String location,
        String seatCategory,
        LocalDateTime startTime) {
        this.bookingId = bookingId;
        this.confirmationCode = confirmationCode;
        this.ticketId = ticketId;
        this.movieTitle = movieTitle;
        this.theaterId = theaterId;
        this.theaterName = theaterName;
        this.venueType = venueType;
        this.pickupPoint = pickupPoint;
        this.location = location;
        this.seatCategory = seatCategory;
        this.startTime = startTime;
    }

    public String bookingId() {
        return bookingId;
    }

    public String confirmationCode() {
        return confirmationCode;
    }

    public String ticketId() {
        return ticketId;
    }

    public String movieTitle() {
        return movieTitle;
    }

    public String theaterId() {
        return theaterId;
    }

    public String theaterName() {
        return theaterName;
    }

    public String venueType() {
        return venueType;
    }

    public String pickupPoint() {
        return pickupPoint;
    }

    public String location() {
        return location;
    }

    public String seatCategory() {
        return seatCategory;
    }

    public LocalDateTime startTime() {
        return startTime;
    }

    @Override
    public String toString() {
        return confirmationCode + " | " + movieTitle + " | " + theaterName + " | " + location;
    }
}
