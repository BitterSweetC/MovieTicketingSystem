package movies.entity.po;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

// a film that can be shown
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

    public Movie(String movieId, String title, String description, List<String> genres, String language, String ageRating, LocalDate releaseDate, LocalDate endDate, int durationMinutes, int viewCount, String posterFile) {
        this.movieId = Objects.requireNonNull(movieId, "movieId");
        this.title = Objects.requireNonNull(title, "title");
        this.description = description == null ? "" : description;
        if (genres == null) {
            this.genres = Collections.emptyList();
        } else {
            genres.forEach(Objects::requireNonNull);
            this.genres = Collections.unmodifiableList(new ArrayList<>(genres));
        }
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
     * search filter. Every filter is optional: null or blank means "any".
     * The title matches anywhere, ignoring case; the genre must be one of the movie's genres;
     * the release date keeps movies released on or after that date.
     */
    public boolean matches(String titleFilter, String genreFilter, LocalDate releasedOnOrAfter) {
        if (titleFilter != null && !titleFilter.trim().isEmpty()) {
            String needle = titleFilter.trim().toLowerCase(Locale.ROOT);
            if (!title.toLowerCase(Locale.ROOT).contains(needle)) {
                return false;
            }
        }
        if (genreFilter != null && !genreFilter.trim().isEmpty()) {
            String wanted = genreFilter.trim();
            boolean found = false;
            for (String genre : genres) {
                if (genre.equalsIgnoreCase(wanted)) {
                    found = true;
                    break;
                }
            }
            if (!found) {
                return false;
            }
        }
        return releasedOnOrAfter == null || !releaseDate.isBefore(releasedOnOrAfter);
    }

    // true if the movie is in its run on that date
    public boolean isAvailableOnDate(LocalDate date) {
        return !date.isBefore(releaseDate) && !date.isAfter(endDate);
    }

    // one more view of the details page. The database is updated by MovieDao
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
        return o instanceof Movie && movieId.equals(((Movie) o).movieId);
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
