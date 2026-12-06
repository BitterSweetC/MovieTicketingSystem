package movies.entity.enums;

// Kind of theater
public enum VenueType {
    INDOOR("Indoor"),
    OUTDOOR("Outdoor"),
    DRIVE_IN("Drive-in");

    private final String displayName;

    VenueType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
