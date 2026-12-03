package movies.entity.dto;

// Sent by the admission screen: how many people are coming to an outdoor double feature.
public class AdmissionReservationDTO {

    private String customerId;
    private String showId;
    private int admissionCount;

    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }

    public String getShowId() { return showId; }
    public void setShowId(String showId) { this.showId = showId; }

    public int getAdmissionCount() { return admissionCount; }
    public void setAdmissionCount(int admissionCount) { this.admissionCount = admissionCount; }
}
