package movies.entity.po;

import movies.entity.Money;
import movies.entity.po.area.ScreeningArea;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * One showing of one movie in one screening area at one time.
 * A double feature is two Shows that share a pairId and are sold in one booking.
 * Times are half-open [startTime, endTime), so back-to-back shows do not conflict.
 */
public class Show {

    private final String showId;
    private final Movie movie;
    private final ScreeningArea screeningArea;
    private final LocalDateTime startTime;
    private final LocalDateTime endTime;
    private final Money basePrice;
    private final String pairId;
    private final LocalDateTime salesOpenAt;

    public Show(String showId, Movie movie, ScreeningArea screeningArea, LocalDateTime startTime,
                LocalDateTime endTime, Money basePrice, String pairId, LocalDateTime salesOpenAt) {
        this.showId = Objects.requireNonNull(showId, "showId");
        this.movie = Objects.requireNonNull(movie, "movie");
        this.screeningArea = Objects.requireNonNull(screeningArea, "screeningArea");
        this.startTime = Objects.requireNonNull(startTime, "startTime");
        this.endTime = Objects.requireNonNull(endTime, "endTime");
        this.basePrice = Objects.requireNonNull(basePrice, "basePrice");
        if (basePrice.isNegative()) {
            throw new IllegalArgumentException("basePrice must not be negative");
        }
        this.pairId = pairId == null ? "" : pairId;
        this.salesOpenAt = salesOpenAt;
    }

    // The end is after the start and the show does not cross midnight.
    public boolean isTimeValid() {
        return endTime.isAfter(startTime) && endTime.toLocalDate().equals(startTime.toLocalDate());
    }

    // True if both shows are in the same area and their times overlap.
    public boolean conflictsWith(Show other) {
        if (other == null || other.showId.equals(showId)) {
            return false;
        }
        if (!screeningArea.getAreaId().equals(other.screeningArea.getAreaId())) {
            return false;
        }
        return startTime.isBefore(other.endTime) && other.startTime.isBefore(endTime);
    }

    public boolean isOnDate(LocalDate date) {
        return startTime.toLocalDate().equals(date);
    }

    // A single show sells until it starts. For a pair, use the first show's start.
    public boolean isBookable(LocalDateTime now) {
        return now.isBefore(startTime);
    }

    public boolean isDoubleFeature() {
        return !pairId.isEmpty();
    }

    /**
     * True if the other show is a valid partner for a double feature: same pairId,
     * same area, same date, a different movie, and no overlap.
     */
    public boolean isValidPartner(Show other) {
        return other != null
                && isDoubleFeature()
                && !other.showId.equals(showId)
                && pairId.equals(other.pairId)
                && screeningArea.getAreaId().equals(other.screeningArea.getAreaId())
                && startTime.toLocalDate().equals(other.startTime.toLocalDate())
                && !movie.equals(other.movie)
                && !conflictsWith(other);
    }

    public String getShowId() { return showId; }
    public Movie getMovie() { return movie; }
    public ScreeningArea getScreeningArea() { return screeningArea; }
    public LocalDateTime getStartTime() { return startTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public Money getBasePrice() { return basePrice; }
    public String getPairId() { return pairId; }
    // Null unless the show has early booking.
    public LocalDateTime getSalesOpenAt() { return salesOpenAt; }

    @Override
    public boolean equals(Object o) {
        return o instanceof Show other && showId.equals(other.showId);
    }

    @Override
    public int hashCode() {
        return showId.hashCode();
    }

    @Override
    public String toString() {
        return showId + " " + movie.getTitle() + " " + startTime;
    }
}
