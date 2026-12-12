package movies.entity.enums;

// how the movie list is sorted
public enum SortBy {
    // most viewed first
    POPULARITY("Most popular"),
    // newest release first
    RELEASE_DATE("Newest");

    private final String displayName;

    SortBy(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
