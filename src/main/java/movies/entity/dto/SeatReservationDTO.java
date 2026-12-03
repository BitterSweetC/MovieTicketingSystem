package movies.entity.dto;

import java.util.List;

// Sent by the seat selection screen: the seats picked for one indoor show.
public class SeatReservationDTO {

    private String customerId;
    private String showId;
    private List<String> seatIds;

    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }

    public String getShowId() { return showId; }
    public void setShowId(String showId) { this.showId = showId; }

    public List<String> getSeatIds() { return seatIds; }
    public void setSeatIds(List<String> seatIds) { this.seatIds = seatIds; }
}
