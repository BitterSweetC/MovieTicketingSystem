package movies.entity.enums;

import java.util.List;

// Seat level in an indoor auditorium. The extra price is set by each theater, not here.
public enum SeatCategory {
    BASIC("Basic", List.of("Standard seat")),
    ENHANCED("Enhanced", List.of("Recliner", "Extra legroom")),
    LUXURY("Luxury", List.of("Lounge recliner", "More space", "First class service"));

    private final String displayName;
    private final List<String> facilities;

    SeatCategory(String displayName, List<String> facilities) {
        this.displayName = displayName;
        this.facilities = facilities;
    }

    public String getDisplayName() {
        return displayName;
    }

    // Facilities every seat of this category has.
    public List<String> getFacilities() {
        return facilities;
    }
}
