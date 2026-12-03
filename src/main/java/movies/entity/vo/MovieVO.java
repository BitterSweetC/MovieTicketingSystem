package movies.entity.vo;

import movies.entity.po.Movie;

import java.time.LocalDate;
import java.util.List;

// A movie as shown on the browse screen and the details view, with its view count.
public class MovieVO {

    private String movieId;
    private String title;
    private String description;
    private List<String> genres;
    private String language;
    private String ageRating;
    private LocalDate releaseDate;
    private LocalDate endDate;
    private int durationMinutes;
    private int viewCount;
    private String posterFile;

    public static MovieVO from(Movie movie) {
        MovieVO vo = new MovieVO();
        vo.setMovieId(movie.getMovieId());
        vo.setTitle(movie.getTitle());
        vo.setDescription(movie.getDescription());
        vo.setGenres(movie.getGenres());
        vo.setLanguage(movie.getLanguage());
        vo.setAgeRating(movie.getAgeRating());
        vo.setReleaseDate(movie.getReleaseDate());
        vo.setEndDate(movie.getEndDate());
        vo.setDurationMinutes(movie.getDurationMinutes());
        vo.setViewCount(movie.getViewCount());
        vo.setPosterFile(movie.getPosterFile());
        return vo;
    }

    public String getMovieId() { return movieId; }
    public void setMovieId(String movieId) { this.movieId = movieId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public List<String> getGenres() { return genres; }
    public void setGenres(List<String> genres) { this.genres = genres; }

    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }

    public String getAgeRating() { return ageRating; }
    public void setAgeRating(String ageRating) { this.ageRating = ageRating; }

    public LocalDate getReleaseDate() { return releaseDate; }
    public void setReleaseDate(LocalDate releaseDate) { this.releaseDate = releaseDate; }

    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }

    public int getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; }

    public int getViewCount() { return viewCount; }
    public void setViewCount(int viewCount) { this.viewCount = viewCount; }

    public String getPosterFile() { return posterFile; }
    public void setPosterFile(String posterFile) { this.posterFile = posterFile; }
}
