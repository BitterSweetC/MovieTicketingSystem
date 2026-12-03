package movies.entity.po.area;

// An outdoor area without seats: it sells general admissions up to its capacity.
public class OutdoorScreeningArea extends ScreeningArea {

    private final int admissionCapacity;
    private final String pickupPoint;

    public OutdoorScreeningArea(String areaId, String name, int admissionCapacity, String pickupPoint) {
        super(areaId, name);
        if (admissionCapacity < 0) {
            throw new IllegalArgumentException("admissionCapacity must not be negative");
        }
        this.admissionCapacity = admissionCapacity;
        this.pickupPoint = pickupPoint == null ? "" : pickupPoint;
    }

    public int getAdmissionCapacity() {
        return admissionCapacity;
    }

    // Where delivered food is handed over.
    public String getPickupPoint() {
        return pickupPoint;
    }

    @Override
    public int getCapacity() {
        return admissionCapacity;
    }

    @Override
    public String getDetails() {
        return getName() + " · open air · " + admissionCapacity + " admissions";
    }
}
