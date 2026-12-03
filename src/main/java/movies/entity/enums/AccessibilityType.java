package movies.entity.enums;

// Accessibility of a seat. NONE is stored as an empty string in seat.accessibility_type.
public enum AccessibilityType {
    NONE("", ""),
    WHEELCHAIR("WHEELCHAIR", "Wheelchair space"),
    COMPANION("COMPANION", "Companion seat");

    private final String dbValue;
    private final String displayName;

    AccessibilityType(String dbValue, String displayName) {
        this.dbValue = dbValue;
        this.displayName = displayName;
    }

    public String getDbValue() {
        return dbValue;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static AccessibilityType fromDb(String value) {
        if (value == null || value.isBlank()) {
            return NONE;
        }
        return valueOf(value.trim());
    }
}
