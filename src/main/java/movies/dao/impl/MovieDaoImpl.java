package movies.dao.impl;

import java.util.Collections;
import movies.dao.MovieDao;
import movies.db.ConnectionFactory;
import movies.entity.po.Movie;
import movies.exception.DataAccessException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static movies.dao.impl.JdbcSupport.getDate;
import static movies.dao.impl.JdbcSupport.placeholders;
import static movies.dao.impl.JdbcSupport.toTimestamp;

public class MovieDaoImpl implements MovieDao {

    // one movie row before its genres are loaded
    private static final class MovieRow {
        private final String id;
        private final String title;
        private final String description;
        private final String language;
        private final String ageRating;
        private final LocalDate releaseDate;
        private final LocalDate endDate;
        private final int durationMinutes;
        private final int viewCount;
        private final String posterFile;

        MovieRow(String id, String title, String description, String language, String ageRating, LocalDate releaseDate, LocalDate endDate, int durationMinutes, int viewCount, String posterFile) {
            this.id = id;
            this.title = title;
            this.description = description;
            this.language = language;
            this.ageRating = ageRating;
            this.releaseDate = releaseDate;
            this.endDate = endDate;
            this.durationMinutes = durationMinutes;
            this.viewCount = viewCount;
            this.posterFile = posterFile;
        }

        String getId() { return id; }
        String getTitle() { return title; }
        String getDescription() { return description; }
        String getLanguage() { return language; }
        String getAgeRating() { return ageRating; }
        LocalDate getReleaseDate() { return releaseDate; }
        LocalDate getEndDate() { return endDate; }
        int getDurationMinutes() { return durationMinutes; }
        int getViewCount() { return viewCount; }
        String getPosterFile() { return posterFile; }
    }

    private static final String COLUMNS = "m.movie_id, m.title, m.description, m.audio_language, m.age_rating, "
            + "m.release_date, m.end_date, m.duration_minutes, m.view_count, m.poster_file";

    private final ConnectionFactory connections;

    public MovieDaoImpl(ConnectionFactory connections) {
        this.connections = connections;
    }

    @Override
    public Optional<Movie> findById(String movieId) {
        List<Movie> found = query("SELECT " + COLUMNS + " FROM dbo.movie m WHERE m.movie_id = ?", movieId);
        return found.isEmpty() ? Optional.empty() : Optional.of(found.get(0));
    }

    @Override
    public List<Movie> findPlaying(String city, LocalDate date) {
        boolean allCities = city == null || city.trim().isEmpty();
        String sql = "SELECT DISTINCT " + COLUMNS + " FROM dbo.movie m"
                + " JOIN dbo.movie_show s ON s.movie_id = m.movie_id"
                + " JOIN dbo.screening_area a ON a.area_id = s.area_id"
                + " JOIN dbo.theater t ON t.theater_id = a.theater_id"
                + " WHERE s.start_time >= ? AND s.start_time < ?"
                + (allCities ? "" : " AND t.city = ?")
                + " ORDER BY m.movie_id";
        Object[] params = allCities ? new Object[]{toTimestamp(date.atStartOfDay()), toTimestamp(date.plusDays(1).atStartOfDay())}
                : new Object[]{toTimestamp(date.atStartOfDay()), toTimestamp(date.plusDays(1).atStartOfDay()), city.trim()};
        return query(sql, params);
    }

    @Override
    public List<Movie> findAll() {
        return query("SELECT " + COLUMNS + " FROM dbo.movie m ORDER BY m.movie_id");
    }

    @Override
    public boolean incrementViewCount(String movieId) {
        String sql = "UPDATE dbo.movie SET view_count = view_count + 1 WHERE movie_id = ?";
        try (Connection conn = connections.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, movieId);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DataAccessException("Could not update the view count of movie " + movieId, e);
        }
    }

    @Override
    public List<String> findAllGenres() {
        String sql = "SELECT DISTINCT genre FROM dbo.movie_genre ORDER BY genre";
        List<String> genres = new ArrayList<>();
        try (Connection conn = connections.getConnection(); PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                genres.add(rs.getString("genre"));
            }
            return genres;
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the genres", e);
        }
    }

    // run a movie query and fill in the genres of every movie found
    private List<Movie> query(String sql, Object... params) {
        try (Connection conn = connections.getConnection()) {
            Map<String, MovieRow> rows = new LinkedHashMap<>();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                for (int i = 0; i < params.length; i++) {
                    ps.setObject(i + 1, params[i]);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String id = rs.getString("movie_id");
                        rows.put(id, new MovieRow(id, rs.getString("title"), rs.getString("description"), rs.getString("audio_language"), rs.getString("age_rating"), getDate(rs, "release_date"), getDate(rs, "end_date"), rs.getInt("duration_minutes"), rs.getInt("view_count"), rs.getString("poster_file")));
                    }
                }
            }
            Map<String, List<String>> genres = loadGenres(conn, new ArrayList<>(rows.keySet()));
            List<Movie> movies = new ArrayList<>();
            for (MovieRow row : rows.values()) {
                movies.add(new Movie(row.getId(), row.getTitle(), row.getDescription(), genres.getOrDefault(row.getId(), Collections.emptyList()), row.getLanguage(), row.getAgeRating(), row.getReleaseDate(), row.getEndDate(), row.getDurationMinutes(), row.getViewCount(), row.getPosterFile()));
            }
            return movies;
        } catch (SQLException e) {
            throw new DataAccessException("Could not read movies", e);
        }
    }

    private Map<String, List<String>> loadGenres(Connection conn, List<String> movieIds) throws SQLException {
        Map<String, List<String>> genres = new HashMap<>();
        if (movieIds.isEmpty()) {
            return genres;
        }
        String sql = "SELECT movie_id, genre FROM dbo.movie_genre WHERE movie_id IN ("
                + placeholders(movieIds.size()) + ") ORDER BY movie_id, genre";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < movieIds.size(); i++) {
                ps.setString(i + 1, movieIds.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String movieId = rs.getString("movie_id");
                    if (!genres.containsKey(movieId)) {
                        genres.put(movieId, new ArrayList<>());
                    }
                    genres.get(movieId).add(rs.getString("genre"));
                }
            }
        }
        return genres;
    }
}
