package movies.entity.dto;

import java.util.List;

// Sent by the parking selection screen: the spaces picked for a drive-in double feature.
public class ParkingReservationDTO {

    private String customerId;
    private String showId;
    private List<String> spaceIds;

    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }

    public String getShowId() { return showId; }
    public void setShowId(String showId) { this.showId = showId; }

    public List<String> getSpaceIds() { return spaceIds; }
    public void setSpaceIds(List<String> spaceIds) { this.spaceIds = spaceIds; }
}
