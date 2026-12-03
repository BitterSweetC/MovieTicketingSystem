package movies.entity.po.area;

import java.util.Objects;

// An auditorium, outdoor area or drive-in lot inside a theater. areaId is unique across all theaters.
public abstract class ScreeningArea {

    private final String areaId;
    private final String name;

    protected ScreeningArea(String areaId, String name) {
        this.areaId = Objects.requireNonNull(areaId, "areaId");
        this.name = name == null ? "" : name;
    }

    // How many seats, admissions or parking spaces one show in this area can sell.
    public abstract int getCapacity();

    // One line describing the area, for the showtimes screen.
    public abstract String getDetails();

    public String getAreaId() { return areaId; }
    public String getName() { return name; }

    @Override
    public boolean equals(Object o) {
        return o instanceof ScreeningArea other && areaId.equals(other.areaId);
    }

    @Override
    public int hashCode() {
        return areaId.hashCode();
    }

    @Override
    public String toString() {
        return name + " (" + areaId + ")";
    }
}
