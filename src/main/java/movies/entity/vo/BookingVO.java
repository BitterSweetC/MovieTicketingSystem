package movies.entity.vo;

import movies.entity.Money;
import movies.entity.enums.BookingStatus;
import movies.entity.enums.VenueType;
import movies.entity.po.Show;
import movies.entity.po.Ticket;
import movies.entity.po.area.ParkingSpace;
import movies.entity.po.area.Seat;
import movies.entity.po.booking.AdmissionBooking;
import movies.entity.po.booking.Booking;
import movies.entity.po.booking.ParkingBooking;
import movies.entity.po.booking.SeatBooking;
import movies.entity.po.theater.Theater;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * A booking as checkout and My Bookings show it. priceLines has one line per item with its price,
 * for example "Seat A5 (Luxury)  $22.00". totalPriceText is a plain amount such as "34.00".
 * payable: still on hold, so it can be paid. cancellable: on hold, or paid and the show has not started
 * (whether the customer may cancel a paid booking is checked when they try).
 */
public class BookingVO {

    private String bookingId;
    private Integer purchaseMemberLevel;

    public Integer getPurchaseMemberLevel() {
        return purchaseMemberLevel;
    }
    private String confirmationCode;
    private String customerId;
    private BookingStatus status;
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
    private int quantity;
    private List<String> locations;
    private List<String> priceLines;
    private String totalPriceText;
    private LocalDateTime createdAt;
    private LocalDateTime expiresAt;
    private LocalDateTime paidAt;
    private LocalDateTime cancelledAt;
    private boolean refunded;
    private boolean payable;
    private boolean cancellable;
    private List<TicketVO> tickets;

    public static BookingVO from(Booking booking, Theater theater, LocalDateTime now) {
        Show first = booking.getFirstShow();
        BookingVO vo = new BookingVO();
        vo.setBookingId(booking.getBookingId());
        vo.purchaseMemberLevel = booking.getPurchaseMemberLevel();
        vo.setConfirmationCode(booking.getConfirmationCode());
        vo.setCustomerId(booking.getCustomerId());
        vo.setStatus(booking.getStatus());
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
        vo.setQuantity(booking.getQuantity());
        vo.setLocations(booking.getLocationLabels());
        vo.setPriceLines(priceLines(booking));
        vo.setTotalPriceText(booking.calculateTotal().toString());
        vo.setCreatedAt(booking.getCreatedAt());
        vo.setExpiresAt(booking.getExpiresAt());
        vo.setPaidAt(booking.getPaidAt());
        vo.setCancelledAt(booking.getCancelledAt());
        vo.setRefunded(!booking.getRefundReference().isEmpty());
        boolean onHold = booking.getStatus() == BookingStatus.RESERVED && booking.isActive(now);
        boolean paidAndNotStarted = booking.getStatus() == BookingStatus.CONFIRMED && now.isBefore(first.getStartTime());
        vo.setPayable(onHold);
        vo.setCancellable(onHold || paidAndNotStarted);
        List<TicketVO> tickets = new ArrayList<>();
        for (Ticket ticket : booking.getTickets()) {
            tickets.add(TicketVO.from(ticket, booking, theater));
        }
        vo.setTickets(tickets);
        return vo;
    }

    // One line per seat or space, or one line for all the people of an outdoor booking.
    private static List<String> priceLines(Booking booking) {
        List<String> lines = new ArrayList<>();
        if (booking instanceof SeatBooking) {
            SeatBooking seats = (SeatBooking) booking;
            for (Seat seat : seats.getSeats()) {
                lines.add("Seat " + seat.getLabel() + " (" + seat.getCategory().getDisplayName() + ")  " + dollars(seats.getPriceOf(seat)));
            }
        } else if (booking instanceof ParkingBooking) {
            ParkingBooking parking = (ParkingBooking) booking;
            for (ParkingSpace space : parking.getParkingSpaces()) {
                lines.add("Parking space " + space.getLabel() + "  " + dollars(parking.getPriceOf(space)));
            }
        } else if (booking instanceof AdmissionBooking) {
            AdmissionBooking admission = (AdmissionBooking) booking;
            lines.add(admission.getLocationLabels().get(0) + " x " + dollars(admission.getPricePerPerson()) + "  " + dollars(admission.calculateTotal()));
        }
        if (booking.isDoubleFeature()) {
            lines.add("Second movie  included");
        }
        return lines;
    }

    private static String dollars(Money amount) {
        return "$" + amount;
    }

    public boolean isDoubleFeature() { return secondMovieTitle != null; }

    public String getBookingId() { return bookingId; }
    public void setBookingId(String bookingId) { this.bookingId = bookingId; }
    public String getConfirmationCode() { return confirmationCode; }
    public void setConfirmationCode(String confirmationCode) { this.confirmationCode = confirmationCode; }
    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }
    public BookingStatus getStatus() { return status; }
    public void setStatus(BookingStatus status) { this.status = status; }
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
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public List<String> getLocations() { return locations; }
    public void setLocations(List<String> locations) { this.locations = locations; }
    public List<String> getPriceLines() { return priceLines; }
    public void setPriceLines(List<String> priceLines) { this.priceLines = priceLines; }
    public String getTotalPriceText() { return totalPriceText; }
    public void setTotalPriceText(String totalPriceText) { this.totalPriceText = totalPriceText; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; }
    public LocalDateTime getPaidAt() { return paidAt; }
    public void setPaidAt(LocalDateTime paidAt) { this.paidAt = paidAt; }
    public LocalDateTime getCancelledAt() { return cancelledAt; }
    public void setCancelledAt(LocalDateTime cancelledAt) { this.cancelledAt = cancelledAt; }
    public boolean isRefunded() { return refunded; }
    public void setRefunded(boolean refunded) { this.refunded = refunded; }
    public boolean isPayable() { return payable; }
    public void setPayable(boolean payable) { this.payable = payable; }
    public boolean isCancellable() { return cancellable; }
    public void setCancellable(boolean cancellable) { this.cancellable = cancellable; }
    public List<TicketVO> getTickets() { return tickets; }
    public void setTickets(List<TicketVO> tickets) { this.tickets = tickets; }
}
