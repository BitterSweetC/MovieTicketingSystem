package movies.entity.enums;

// How the movie list is sorted.
public enum SortBy {
    // Most viewed first.
    POPULARITY("Most popular"),
    // Newest release first.
    RELEASE_DATE("Newest");

    private final String displayName;

    SortBy(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
