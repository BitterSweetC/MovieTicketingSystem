package movies.entity.vo;

import java.time.LocalDateTime;

public record BookingExtraVO(String bookingId, String confirmationCode, String ticketId,
                             String movieTitle, String theaterId, String theaterName,
                             String venueType, String pickupPoint, String location,
                             String seatCategory, LocalDateTime startTime) {
    @Override
    public String toString() {
        return confirmationCode + " | " + movieTitle + " | " + theaterName + " | " + location;
    }
}
