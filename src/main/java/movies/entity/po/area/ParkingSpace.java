package movies.entity.po.area;

import java.util.Objects;

// a parking space in a drive-in lot. Free or taken is worked out per show, never stored here
public class ParkingSpace {

    private final String spaceId;
    private final String label;

    public ParkingSpace(String spaceId, String label) {
        this.spaceId = Objects.requireNonNull(spaceId, "spaceId");
        this.label = Objects.requireNonNull(label, "label");
    }

    public String getDetails() {
        return "Parking space " + label;
    }

    public String getSpaceId() { return spaceId; }
    public String getLabel() { return label; }

    @Override
    public boolean equals(Object o) {
        return o instanceof ParkingSpace && spaceId.equals(((ParkingSpace) o).spaceId);
    }

    @Override
    public int hashCode() {
        return spaceId.hashCode();
    }

    @Override
    public String toString() {
        return label;
    }
}
