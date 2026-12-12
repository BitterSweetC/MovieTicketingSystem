package movies.dao;

import movies.entity.po.Movie;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

// read movies and their genres; raise the view count
public interface MovieDao {

    Optional<Movie> findById(String movieId);

    // movies with at least one show in that city on that date; a blank city means every city. No duplicates
    List<Movie> findPlaying(String city, LocalDate date);

    List<Movie> findAll();

    // add 1 to view_count in one statement, so no click is lost; return false if the movie does not exist
    boolean incrementViewCount(String movieId);

    // every genre used by some movie, A to Z, for the search screen
    List<String> findAllGenres();
}
