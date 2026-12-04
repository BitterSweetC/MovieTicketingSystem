package movies.entity.po.theater;

import movies.entity.po.area.ScreeningArea;
import movies.service.FoodProvider;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * A theater of one kind. It holds its screening areas and food providers; an area does
 * not point back to its theater. Each subclass says which areas it accepts and how many shows
 * one booking covers.
 */
public abstract class Theater {

    public static final String INDOOR = "INDOOR";
    public static final String OUTDOOR = "OUTDOOR";
    public static final String DRIVE_IN = "DRIVE_IN";

    private final String theaterId;
    private final String name;
    private final String city;
    private final String address;
    private final List<ScreeningArea> screeningAreas = new ArrayList<>();
    private final List<FoodProvider> foodProviders = new ArrayList<>();

    protected Theater(String theaterId, String name, String city, String address) {
        this.theaterId = Objects.requireNonNull(theaterId, "theaterId");
        this.name = name == null ? "" : name;
        this.city = city == null ? "" : city;
        this.address = address == null ? "" : address;
    }

    // True if this kind of theater can hold that kind of area.
    public abstract boolean supportsArea(ScreeningArea area);

    // 1 for indoor; 2 for outdoor and drive-in, which always sell a double feature.
    public abstract int getShowsPerBooking();

    // INDOOR, OUTDOOR or DRIVE_IN, as stored in theater.venue_type.
    public abstract String getVenueType();

    // "Indoor", "Outdoor" or "Drive-in", for the screens.
    public abstract String getVenueLabel();

    public void addScreeningArea(ScreeningArea area) {
        Objects.requireNonNull(area, "area");
        if (!supportsArea(area)) {
            throw new IllegalArgumentException(getVenueLabel() + " theater " + name
                    + " cannot hold a " + area.getClass().getSimpleName());
        }
        if (findScreeningArea(area.getAreaId()).isPresent()) {
            throw new IllegalArgumentException("Area " + area.getAreaId() + " already exists in " + name);
        }
        screeningAreas.add(area);
    }

    public Optional<ScreeningArea> findScreeningArea(String areaId) {
        return screeningAreas.stream().filter(a -> a.getAreaId().equals(areaId)).findFirst();
    }

    public int getNumberOfAreas() {
        return screeningAreas.size();
    }

    public List<ScreeningArea> getScreeningAreas() {
        return List.copyOf(screeningAreas);
    }

    public void addFoodProvider(FoodProvider provider) {
        foodProviders.add(Objects.requireNonNull(provider, "provider"));
    }

    // The first provider that passes the test, for example a check on its id or its class.
    public Optional<FoodProvider> findFoodProvider(Predicate<FoodProvider> test) {
        return foodProviders.stream().filter(test).findFirst();
    }

    public List<FoodProvider> getFoodProviders() {
        return List.copyOf(foodProviders);
    }

    public String getTheaterId() { return theaterId; }
    public String getName() { return name; }
    public String getCity() { return city; }
    public String getAddress() { return address; }

    @Override
    public boolean equals(Object o) {
        return o instanceof Theater other && theaterId.equals(other.theaterId);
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
