package movies.entity.vo;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * What the browse screen shows for one city, or for every city: each theater's movies and the
 * nights they play, the coming-soon list, and today's date.
 */
public class CinemaProgram {

    private List<Venue> theaters;
    private List<MovieVO> upcoming;
    private LocalDate today;

    public CinemaProgram() {
    }

    public CinemaProgram(List<Venue> theaters, List<MovieVO> upcoming, LocalDate today) {
        this.theaters = theaters;
        this.upcoming = upcoming;
        this.today = today;
    }

    public List<Venue> getTheaters() { return theaters; }
    public void setTheaters(List<Venue> theaters) { this.theaters = theaters; }

    public List<MovieVO> getUpcoming() { return upcoming; }
    public void setUpcoming(List<MovieVO> upcoming) { this.upcoming = upcoming; }

    public LocalDate getToday() { return today; }
    public void setToday(LocalDate today) { this.today = today; }

    /** One theater in the program. dates maps a movieId to the days that movie has shows here. */
    public static class Venue {

        private String id;
        private String name;
        private List<MovieVO> movies;
        private Map<String, List<LocalDate>> dates;

        public Venue() {
        }

        public Venue(String id, String name, List<MovieVO> movies, Map<String, List<LocalDate>> dates) {
            this.id = id;
            this.name = name;
            this.movies = movies;
            this.dates = dates;
        }

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public List<MovieVO> getMovies() { return movies; }
        public void setMovies(List<MovieVO> movies) { this.movies = movies; }

        public Map<String, List<LocalDate>> getDates() { return dates; }
        public void setDates(Map<String, List<LocalDate>> dates) { this.dates = dates; }

        // The theater picker shows venues by name.
        @Override
        public String toString() { return name; }
    }
}
