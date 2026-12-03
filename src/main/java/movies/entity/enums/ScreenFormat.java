package movies.entity.enums;

// Format of an indoor auditorium. Stored in screening_area.room_format.
public enum ScreenFormat {
    REGULAR("Regular"),
    THREE_D("3D"),
    DOLBY("Dolby");

    private final String displayName;

    ScreenFormat(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    // Reads the database value; an empty value (outdoor and drive-in areas) gives null.
    public static ScreenFormat fromDb(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return valueOf(value.trim());
    }
}
