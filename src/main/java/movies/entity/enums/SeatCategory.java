package movies.entity.enums;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

// seat level in an indoor auditorium. The extra price is set by each theater, not here
public enum SeatCategory {
    BASIC("Basic", Collections.unmodifiableList(Arrays.asList("Standard seat"))),
    ENHANCED("Enhanced", Collections.unmodifiableList(Arrays.asList("Recliner", "Extra legroom"))),
    LUXURY("Luxury", Collections.unmodifiableList(Arrays.asList("Lounge recliner", "More space", "First class service")));

    private final String displayName;
    private final List<String> facilities;

    SeatCategory(String displayName, List<String> facilities) {
        this.displayName = displayName;
        this.facilities = facilities;
    }

    public String getDisplayName() {
        return displayName;
    }

    // facilities every seat of this category has
    public List<String> getFacilities() {
        return facilities;
    }
}
