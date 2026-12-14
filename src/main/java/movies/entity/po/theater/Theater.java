package movies.entity.po.theater;

import movies.entity.enums.VenueType;
import movies.entity.po.area.ScreeningArea;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * a theater of one kind. It holds its screening areas; an area does
 * not point back to its theater. Each subclass says which areas it accepts and how many shows
 * one booking covers.
 */
public abstract class Theater {

    private final String theaterId;
    private final String name;
    private final String city;
    private final String address;
    private final List<ScreeningArea> screeningAreas = new ArrayList<>();

    protected Theater(String theaterId, String name, String city, String address) {
        this.theaterId = Objects.requireNonNull(theaterId, "theaterId");
        this.name = name == null ? "" : name;
        this.city = city == null ? "" : city;
        this.address = address == null ? "" : address;
    }

    // true if this kind of theater can hold that kind of area
    public abstract boolean supportsArea(ScreeningArea area);

    // 1 for indoor; 2 for outdoor and drive-in, which always sell a double feature
    public abstract int getShowsPerBooking();

    // match theater.venue_type, which the DAO reads to pick the subclass
    public abstract VenueType getVenueType();

    // "Indoor", "Outdoor" or "Drive-in", for the screens
    public String getVenueLabel() {
        return getVenueType().getDisplayName();
    }

    public void addScreeningArea(ScreeningArea area) {
        Objects.requireNonNull(area, "area");
        if (!supportsArea(area)) {
            throw new IllegalArgumentException(getVenueLabel() + " theater " + name + " cannot hold a " + area.getClass().getSimpleName());
        }
        if (findScreeningArea(area.getAreaId()).isPresent()) {
            throw new IllegalArgumentException("Area " + area.getAreaId() + " already exists in " + name);
        }
        screeningAreas.add(area);
    }

    public Optional<ScreeningArea> findScreeningArea(String areaId) {
        for (ScreeningArea area : screeningAreas) {
            if (area.getAreaId().equals(areaId)) {
                return Optional.of(area);
            }
        }
        return Optional.empty();
    }

    public int getNumberOfAreas() {
        return screeningAreas.size();
    }

    public List<ScreeningArea> getScreeningAreas() {
        return Collections.unmodifiableList(new ArrayList<>(screeningAreas));
    }

    public String getTheaterId() { return theaterId; }
    public String getName() { return name; }
    public String getCity() { return city; }
    public String getAddress() { return address; }

    @Override
    public boolean equals(Object o) {
        return o instanceof Theater && theaterId.equals(((Theater) o).theaterId);
    }

    @Override
    public int hashCode() {
        return theaterId.hashCode();
    }

    @Override
    public String toString() {
        return name + " (" + theaterId + ")";
    }
}
