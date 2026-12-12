package movies.entity.dto;

import movies.entity.enums.SortBy;

import java.time.LocalDate;

/**
 * browse and search filters. viewingDate is the night out; null means any night from today on.
 * releaseDate keeps movies released on or after it. Blank or null filters mean "any"; a blank
 * city means every city.
 */
public class MovieSearchDTO {

    private String city;
    private LocalDate viewingDate;
    private String title;
    private String genre;
    private LocalDate releaseDate;
    private SortBy sortBy;

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public LocalDate getViewingDate() { return viewingDate; }
    public void setViewingDate(LocalDate viewingDate) { this.viewingDate = viewingDate; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getGenre() { return genre; }
    public void setGenre(String genre) { this.genre = genre; }

    public LocalDate getReleaseDate() { return releaseDate; }
    public void setReleaseDate(LocalDate releaseDate) { this.releaseDate = releaseDate; }

    public SortBy getSortBy() { return sortBy; }
    public void setSortBy(SortBy sortBy) { this.sortBy = sortBy; }
}
