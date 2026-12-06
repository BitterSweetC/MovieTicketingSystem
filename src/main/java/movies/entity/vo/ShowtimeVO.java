package movies.entity.vo;

import movies.entity.enums.VenueType;

import java.time.LocalDateTime;

/**
 * One choice on the showtimes screen: a single show, or a double feature (both movies).
 * showId is the show to pass to the selection screens (the first show of a pair).
 * venueType picks the selection screen: seats, admissions or parking.
 * priceText is a plain amount such as "12.00": the base price, or the pair's price.
 * sellable is false when sales have closed or the double feature has no valid partner; note says why.
 */
public class ShowtimeVO {

    private String showId;
    private VenueType venueType;
    private String theaterName;
    private String areaName;
    private String formatLabel;
    private String movieTitle;
    private String posterFile;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String secondShowId;
    private String secondMovieTitle;
    private String secondPosterFile;
    private LocalDateTime secondStartTime;
    private LocalDateTime secondEndTime;
    private String priceText;
    private boolean sellable;
    private String note;

    public boolean isDoubleFeature() { return secondShowId != null; }

    public String getShowId() { return showId; }
    public void setShowId(String showId) { this.showId = showId; }

    public VenueType getVenueType() { return venueType; }
    public void setVenueType(VenueType venueType) { this.venueType = venueType; }

    public String getTheaterName() { return theaterName; }
    public void setTheaterName(String theaterName) { this.theaterName = theaterName; }

    public String getAreaName() { return areaName; }
    public void setAreaName(String areaName) { this.areaName = areaName; }

    public String getFormatLabel() { return formatLabel; }
    public void setFormatLabel(String formatLabel) { this.formatLabel = formatLabel; }

    public String getMovieTitle() { return movieTitle; }
    public void setMovieTitle(String movieTitle) { this.movieTitle = movieTitle; }

    public String getPosterFile() { return posterFile; }
    public void setPosterFile(String posterFile) { this.posterFile = posterFile; }

    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }

    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }

    public String getSecondShowId() { return secondShowId; }
    public void setSecondShowId(String secondShowId) { this.secondShowId = secondShowId; }

    public String getSecondMovieTitle() { return secondMovieTitle; }
    public void setSecondMovieTitle(String secondMovieTitle) { this.secondMovieTitle = secondMovieTitle; }

    public String getSecondPosterFile() { return secondPosterFile; }
    public void setSecondPosterFile(String secondPosterFile) { this.secondPosterFile = secondPosterFile; }

    public LocalDateTime getSecondStartTime() { return secondStartTime; }
    public void setSecondStartTime(LocalDateTime secondStartTime) { this.secondStartTime = secondStartTime; }

    public LocalDateTime getSecondEndTime() { return secondEndTime; }
    public void setSecondEndTime(LocalDateTime secondEndTime) { this.secondEndTime = secondEndTime; }

    public String getPriceText() { return priceText; }
    public void setPriceText(String priceText) { this.priceText = priceText; }

    public boolean isSellable() { return sellable; }
    public void setSellable(boolean sellable) { this.sellable = sellable; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
}
