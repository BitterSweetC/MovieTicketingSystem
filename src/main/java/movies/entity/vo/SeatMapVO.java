package movies.entity.vo;

import java.time.LocalDateTime;
import java.util.List;

/**
 * The seat map of one indoor show. rows lists the row labels front to back; maxSeatNumber
 * is the grid width. A row may have gaps (a seat number that does not exist), so the screen
 * places each seat by row and number.
 */
public class SeatMapVO {

    private String showId;
    private String movieTitle;
    private String theaterName;
    private String areaName;
    private String formatLabel;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private List<String> rows;
    private int maxSeatNumber;
    private List<SeatVO> seats;
    private int freeSeats;

    public String getShowId() { return showId; }
    public void setShowId(String showId) { this.showId = showId; }

    public String getMovieTitle() { return movieTitle; }
    public void setMovieTitle(String movieTitle) { this.movieTitle = movieTitle; }

    public String getTheaterName() { return theaterName; }
    public void setTheaterName(String theaterName) { this.theaterName = theaterName; }

    public String getAreaName() { return areaName; }
    public void setAreaName(String areaName) { this.areaName = areaName; }

    public String getFormatLabel() { return formatLabel; }
    public void setFormatLabel(String formatLabel) { this.formatLabel = formatLabel; }

    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }

    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }

    public List<String> getRows() { return rows; }
    public void setRows(List<String> rows) { this.rows = rows; }

    public int getMaxSeatNumber() { return maxSeatNumber; }
    public void setMaxSeatNumber(int maxSeatNumber) { this.maxSeatNumber = maxSeatNumber; }

    public List<SeatVO> getSeats() { return seats; }
    public void setSeats(List<SeatVO> seats) { this.seats = seats; }

    public int getFreeSeats() { return freeSeats; }
    public void setFreeSeats(int freeSeats) { this.freeSeats = freeSeats; }
}
