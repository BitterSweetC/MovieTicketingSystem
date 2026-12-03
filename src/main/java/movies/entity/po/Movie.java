package movies.entity.po;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

// A film that can be shown.
public class Movie {

    private final String movieId;
    private final String title;
    private final String description;
    private final List<String> genres;
    private final String language;
    private final String ageRating;
    private final LocalDate releaseDate;
    private final LocalDate endDate;
    private final int durationMinutes;
    private int viewCount;
    private final String posterFile;

    public Movie(String movieId, String title, String description, List<String> genres, String language,
                 String ageRating, LocalDate releaseDate, LocalDate endDate, int durationMinutes,
                 int viewCount, String posterFile) {
        this.movieId = Objects.requireNonNull(movieId, "movieId");
        this.title = Objects.requireNonNull(title, "title");
        this.description = description == null ? "" : description;
        this.genres = genres == null ? List.of() : List.copyOf(genres);
        this.language = language == null ? "" : language;
        this.ageRating = ageRating == null ? "" : ageRating;
        this.releaseDate = Objects.requireNonNull(releaseDate, "releaseDate");
        this.endDate = Objects.requireNonNull(endDate, "endDate");
        if (endDate.isBefore(releaseDate)) {
            throw new IllegalArgumentException("endDate must not be before releaseDate");
        }
        if (durationMinutes <= 0) {
            throw new IllegalArgumentException("durationMinutes must be positive");
        }
        if (viewCount < 0) {
            throw new IllegalArgumentException("viewCount must not be negative");
        }
        this.durationMinutes = durationMinutes;
        this.viewCount = viewCount;
        this.posterFile = posterFile == null ? "" : posterFile;
    }

    /**
     * Search filter. Every filter is optional: null or blank means "any".
     * The title matches anywhere, ignoring case; the genre must be one of the movie's genres;
     * the release date keeps movies released on or after that date.
     */
    public boolean matches(String titleFilter, String genreFilter, LocalDate releasedOnOrAfter) {
        if (titleFilter != null && !titleFilter.isBlank()) {
            String needle = titleFilter.trim().toLowerCase(Locale.ROOT);
            if (!title.toLowerCase(Locale.ROOT).contains(needle)) {
                return false;
            }
        }
        if (genreFilter != null && !genreFilter.isBlank()) {
            String wanted = genreFilter.trim();
            if (genres.stream().noneMatch(g -> g.equalsIgnoreCase(wanted))) {
                return false;
            }
        }
        return releasedOnOrAfter == null || !releaseDate.isBefore(releasedOnOrAfter);
    }

    // True if the movie is in its run on that date (releaseDate to endDate, both included).
    public boolean isAvailableOnDate(LocalDate date) {
        return !date.isBefore(releaseDate) && !date.isAfter(endDate);
    }

    // One more view of the details page. The database is updated by MovieDao.
    public void incrementViewCount() {
        viewCount++;
    }

    public String getMovieId() { return movieId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public List<String> getGenres() { return genres; }
    public String getLanguage() { return language; }
    public String getAgeRating() { return ageRating; }
    public LocalDate getReleaseDate() { return releaseDate; }
    public LocalDate getEndDate() { return endDate; }
    public int getDurationMinutes() { return durationMinutes; }
    public int getViewCount() { return viewCount; }
    public String getPosterFile() { return posterFile; }

    @Override
    public boolean equals(Object o) {
        return o instanceof Movie other && movieId.equals(other.movieId);
    }

    @Override
    public int hashCode() {
        return movieId.hashCode();
    }

    @Override
    public String toString() {
        return title + " (" + movieId + ")";
    }
}
