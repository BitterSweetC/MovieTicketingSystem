package movies.entity.vo;

import movies.entity.enums.VenueType;
import movies.entity.po.theater.Theater;

import java.util.List;

// One theater on the showtimes screen with the showtimes of the chosen movie there.
public class TheaterShowtimesVO {

    private String theaterId;
    private String theaterName;
    private VenueType venueType;
    private String venueLabel;
    private String city;
    private String address;
    private List<ShowtimeVO> showtimes;

    public static TheaterShowtimesVO from(Theater theater, List<ShowtimeVO> showtimes) {
        TheaterShowtimesVO vo = new TheaterShowtimesVO();
        vo.setTheaterId(theater.getTheaterId());
        vo.setTheaterName(theater.getName());
        vo.setVenueType(theater.getVenueType());
        vo.setVenueLabel(theater.getVenueLabel());
        vo.setCity(theater.getCity());
        vo.setAddress(theater.getAddress());
        vo.setShowtimes(showtimes);
        return vo;
    }

    public String getTheaterId() { return theaterId; }
    public void setTheaterId(String theaterId) { this.theaterId = theaterId; }

    public String getTheaterName() { return theaterName; }
    public void setTheaterName(String theaterName) { this.theaterName = theaterName; }

    public VenueType getVenueType() { return venueType; }
    public void setVenueType(VenueType venueType) { this.venueType = venueType; }

    public String getVenueLabel() { return venueLabel; }
    public void setVenueLabel(String venueLabel) { this.venueLabel = venueLabel; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public List<ShowtimeVO> getShowtimes() { return showtimes; }
    public void setShowtimes(List<ShowtimeVO> showtimes) { this.showtimes = showtimes; }
}
