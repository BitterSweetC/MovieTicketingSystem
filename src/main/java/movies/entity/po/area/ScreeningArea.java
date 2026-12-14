package movies.entity.po.area;

import java.util.Objects;

// an auditorium, outdoor area or drive-in lot inside a theater. areaId is unique across all theaters
public abstract class ScreeningArea {

    private final String areaId;
    private final String name;

    protected ScreeningArea(String areaId, String name) {
        this.areaId = Objects.requireNonNull(areaId, "areaId");
        this.name = name == null ? "" : name;
    }

    // how many seats, admissions or parking spaces one show in this area can sell
    public abstract int getCapacity();

    // one line describing the area, for the showtimes screen
    public abstract String getDetails();

    public String getAreaId() { return areaId; }
    public String getName() { return name; }

    @Override
    public boolean equals(Object o) {
        return o instanceof ScreeningArea && areaId.equals(((ScreeningArea) o).areaId);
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
