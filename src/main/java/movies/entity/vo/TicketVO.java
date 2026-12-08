package movies.entity.vo;

import movies.entity.enums.BookingStatus;
import movies.entity.enums.SeatCategory;
import movies.entity.enums.VenueType;
import movies.entity.po.Show;
import movies.entity.po.Ticket;
import movies.entity.po.booking.Booking;
import movies.entity.po.theater.Theater;

import java.time.LocalDateTime;

/**
 * One e-ticket as the screens show it (B07): the movie or both movies of a double feature, the theater,
 * area and time, the seat, parking space or "General admission", and the booking's confirmation code.
 * seatCategory is null unless the ticket is for an indoor seat (seat services need it).
 */
public class TicketVO {

    private String ticketId;
    private String bookingId;
    private String confirmationCode;
    private String customerId;
    private BookingStatus bookingStatus;
    private VenueType venueType;
    private String theaterId;
    private String theaterName;
    private String theaterAddress;
    private String areaName;
    private String movieTitle;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String secondMovieTitle;
    private LocalDateTime secondStartTime;
    private LocalDateTime secondEndTime;
    private String locationLabel;
    private SeatCategory seatCategory;
    private LocalDateTime issuedAt;

    public static TicketVO from(Ticket ticket, Booking booking, Theater theater) {
        Show first = booking.getFirstShow();
        TicketVO vo = new TicketVO();
        vo.setTicketId(ticket.getTicketId());
        vo.setBookingId(booking.getBookingId());
        vo.setConfirmationCode(booking.getConfirmationCode());
        vo.setCustomerId(booking.getCustomerId());
        vo.setBookingStatus(booking.getStatus());
        vo.setVenueType(theater.getVenueType());
        vo.setTheaterId(theater.getTheaterId());
        vo.setTheaterName(theater.getName());
        vo.setTheaterAddress(theater.getAddress());
        vo.setAreaName(first.getScreeningArea().getName());
        vo.setMovieTitle(first.getMovie().getTitle());
        vo.setStartTime(first.getStartTime());
        vo.setEndTime(first.getEndTime());
        if (booking.isDoubleFeature()) {
            Show second = booking.getShows().get(1);
            vo.setSecondMovieTitle(second.getMovie().getTitle());
            vo.setSecondStartTime(second.getStartTime());
            vo.setSecondEndTime(second.getEndTime());
        }
        vo.setLocationLabel(ticket.getLocationLabel());
        if (ticket.getSeat() != null) {
            vo.setSeatCategory(ticket.getSeat().getCategory());
        }
        vo.setIssuedAt(ticket.getIssuedAt());
        return vo;
    }

    public boolean isDoubleFeature() { return secondMovieTitle != null; }

    public String getTicketId() { return ticketId; }
    public void setTicketId(String ticketId) { this.ticketId = ticketId; }
    public String getBookingId() { return bookingId; }
    public void setBookingId(String bookingId) { this.bookingId = bookingId; }
    public String getConfirmationCode() { return confirmationCode; }
    public void setConfirmationCode(String confirmationCode) { this.confirmationCode = confirmationCode; }
    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }
    public BookingStatus getBookingStatus() { return bookingStatus; }
    public void setBookingStatus(BookingStatus bookingStatus) { this.bookingStatus = bookingStatus; }
    public VenueType getVenueType() { return venueType; }
    public void setVenueType(VenueType venueType) { this.venueType = venueType; }
    public String getTheaterId() { return theaterId; }
    public void setTheaterId(String theaterId) { this.theaterId = theaterId; }
    public String getTheaterName() { return theaterName; }
    public void setTheaterName(String theaterName) { this.theaterName = theaterName; }
    public String getTheaterAddress() { return theaterAddress; }
    public void setTheaterAddress(String theaterAddress) { this.theaterAddress = theaterAddress; }
    public String getAreaName() { return areaName; }
    public void setAreaName(String areaName) { this.areaName = areaName; }
    public String getMovieTitle() { return movieTitle; }
    public void setMovieTitle(String movieTitle) { this.movieTitle = movieTitle; }
    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }
    public String getSecondMovieTitle() { return secondMovieTitle; }
    public void setSecondMovieTitle(String secondMovieTitle) { this.secondMovieTitle = secondMovieTitle; }
    public LocalDateTime getSecondStartTime() { return secondStartTime; }
    public void setSecondStartTime(LocalDateTime secondStartTime) { this.secondStartTime = secondStartTime; }
    public LocalDateTime getSecondEndTime() { return secondEndTime; }
    public void setSecondEndTime(LocalDateTime secondEndTime) { this.secondEndTime = secondEndTime; }
    public String getLocationLabel() { return locationLabel; }
    public void setLocationLabel(String locationLabel) { this.locationLabel = locationLabel; }
    public SeatCategory getSeatCategory() { return seatCategory; }
    public void setSeatCategory(SeatCategory seatCategory) { this.seatCategory = seatCategory; }
    public LocalDateTime getIssuedAt() { return issuedAt; }
    public void setIssuedAt(LocalDateTime issuedAt) { this.issuedAt = issuedAt; }
}
