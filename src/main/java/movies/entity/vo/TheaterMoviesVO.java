package movies.entity.vo;

import java.util.List;

/** A theater and the movies with upcoming shows on the selected day. */
public class TheaterMoviesVO {

    private String theaterId;
    private String name;
    private String address;
    private String venueLabel;
    private List<MovieVO> movies;

    public TheaterMoviesVO() {
    }

    public TheaterMoviesVO(String theaterId, String name, String address, String venueLabel, List<MovieVO> movies) {
        this.theaterId = theaterId;
        this.name = name;
        this.address = address;
        this.venueLabel = venueLabel;
        this.movies = movies;
    }

    public String getTheaterId() { return theaterId; }
    public void setTheaterId(String theaterId) { this.theaterId = theaterId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getVenueLabel() { return venueLabel; }
    public void setVenueLabel(String venueLabel) { this.venueLabel = venueLabel; }

    public List<MovieVO> getMovies() { return movies; }
    public void setMovies(List<MovieVO> movies) { this.movies = movies; }
}
