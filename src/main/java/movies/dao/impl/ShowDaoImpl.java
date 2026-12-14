package movies.dao.impl;


import java.util.Arrays;
import java.util.Collections;
import movies.dao.MovieDao;
import movies.dao.ShowDao;
import movies.dao.TheaterDao;
import movies.db.ConnectionFactory;
import movies.entity.Money;
import movies.entity.po.Movie;
import movies.entity.po.Show;
import movies.entity.po.area.ScreeningArea;
import movies.entity.po.theater.Theater;
import movies.exception.DataAccessException;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeSet;

import static movies.dao.impl.JdbcSupport.getDateTime;
import static movies.dao.impl.JdbcSupport.placeholders;
import static movies.dao.impl.JdbcSupport.toTimestamp;

// read show rows, then attach the Movie (MovieDao) and the ScreeningArea (TheaterDao)
public class ShowDaoImpl implements ShowDao {

    private static final String COLUMNS = "s.show_id, s.movie_id, s.area_id, s.start_time, s.end_time, s.base_price, s.pair_id, s.sales_open_at";

    private final ConnectionFactory connections;
    private final MovieDao movieDao;
    private final TheaterDao theaterDao;

    public ShowDaoImpl(ConnectionFactory connections, MovieDao movieDao, TheaterDao theaterDao) {
        this.connections = connections;
        this.movieDao = movieDao;
        this.theaterDao = theaterDao;
    }

    @Override
    public Optional<Show> findById(String showId) {
        List<Show> shows = query("SELECT " + COLUMNS + " FROM dbo.movie_show s WHERE s.show_id = ?", showId);
        return shows.isEmpty() ? Optional.empty() : Optional.of(shows.get(0));
    }

    @Override
    public List<Show> findByCityDate(String city, LocalDate date) {
        boolean allCities = city == null || city.trim().isEmpty();
        String sql = "SELECT " + COLUMNS + " FROM dbo.movie_show s"
                + " JOIN dbo.screening_area a ON a.area_id = s.area_id"
                + " JOIN dbo.theater t ON t.theater_id = a.theater_id"
                + " WHERE s.start_time >= ? AND s.start_time < ?"
                + (allCities ? "" : " AND t.city = ?")
                + " ORDER BY s.start_time, s.show_id";
        Object[] params = allCities ? new Object[]{toTimestamp(date.atStartOfDay()), toTimestamp(date.plusDays(1).atStartOfDay())}
                : new Object[]{toTimestamp(date.atStartOfDay()), toTimestamp(date.plusDays(1).atStartOfDay()), city.trim()};
        return attach(readRows(sql, params), movieDao.findPlaying(city, date), city);
    }

    @Override
    public List<Show> findFromDate(String city, LocalDate from) {
        boolean allCities = city == null || city.trim().isEmpty();
        String sql = "SELECT " + COLUMNS + " FROM dbo.movie_show s"
                + " JOIN dbo.screening_area a ON a.area_id = s.area_id"
                + " JOIN dbo.theater t ON t.theater_id = a.theater_id"
                + " WHERE s.start_time >= ?"
                + (allCities ? "" : " AND t.city = ?")
                + " ORDER BY s.start_time, s.show_id";
        Object[] params = allCities ? new Object[]{toTimestamp(from.atStartOfDay())}
                : new Object[]{toTimestamp(from.atStartOfDay()), city.trim()};
        return attach(readRows(sql, params), movieDao.findAll(), city);
    }

    private List<Show> attach(List<Row> rows, List<Movie> titles, String city) {
        if (rows.isEmpty()) {
            return Collections.emptyList();
        }
        Map<String, Movie> movies = new HashMap<>();
        for (Movie movie : titles) {
            movies.put(movie.getMovieId(), movie);
        }
        Map<String, ScreeningArea> areas = new HashMap<>();
        for (Theater theater : theaterDao.findByCity(city)) {
            for (ScreeningArea area : theater.getScreeningAreas()) {
                areas.put(area.getAreaId(), area);
            }
        }
        return assemble(rows, movies, areas);
    }

    @Override
    public List<Show> findByMovieCityDate(String movieId, String city, LocalDate date) {
        boolean allCities = city == null || city.trim().isEmpty();
        String sql = "SELECT " + COLUMNS + " FROM dbo.movie_show s"
                + " JOIN dbo.screening_area a ON a.area_id = s.area_id"
                + " JOIN dbo.theater t ON t.theater_id = a.theater_id"
                + " WHERE s.movie_id = ? AND s.start_time >= ? AND s.start_time < ?"
                + (allCities ? "" : " AND t.city = ?")
                + " ORDER BY s.start_time, s.show_id";
        List<Object> params = new ArrayList<>(Arrays.asList(movieId, toTimestamp(date.atStartOfDay()), toTimestamp(date.plusDays(1).atStartOfDay())));
        if (!allCities) {
            params.add(city.trim());
        }
        return query(sql, params.toArray());
    }

    @Override
    public List<Show> findPair(String pairId) {
        if (pairId == null || pairId.trim().isEmpty()) {
            return Collections.emptyList();
        }
        return query("SELECT " + COLUMNS + " FROM dbo.movie_show s WHERE s.pair_id = ?"
                + " ORDER BY s.start_time, s.show_id", pairId);
    }

    @Override
    public void lockShows(Connection conn, Collection<String> showIds) {
        if (showIds.isEmpty()) {
            return;
        }
        List<String> ordered = new ArrayList<>(new TreeSet<>(showIds));
        String sql = "SELECT show_id FROM dbo.movie_show WITH (UPDLOCK, ROWLOCK) WHERE show_id IN ("
                + placeholders(ordered.size()) + ") ORDER BY show_id";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < ordered.size(); i++) {
                ps.setString(i + 1, ordered.get(i));
            }
            int found = 0;
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    found++;
                }
            }
            if (found != ordered.size()) {
                throw new DataAccessException("Show not found while locking " + ordered);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not lock shows " + ordered, e);
        }
    }

    // one row of the show table, kept until the connection is closed and the movie and area can be loaded
    private static final class Row {
        private final String showId;
        private final String movieId;
        private final String areaId;
        private final LocalDateTime start;
        private final LocalDateTime end;
        private final BigDecimal basePrice;
        private final String pairId;
        private final LocalDateTime salesOpenAt;

        private Row(String showId, String movieId, String areaId, LocalDateTime start, LocalDateTime end, BigDecimal basePrice, String pairId, LocalDateTime salesOpenAt) {
            this.showId = showId;
            this.movieId = movieId;
            this.areaId = areaId;
            this.start = start;
            this.end = end;
            this.basePrice = basePrice;
            this.pairId = pairId;
            this.salesOpenAt = salesOpenAt;
        }
    }

    private List<Show> query(String sql, Object... params) {
        List<Row> rows = readRows(sql, params);
        // movies and areas are shared by many shows: load each one once per query
        Map<String, Movie> movies = new HashMap<>();
        Map<String, ScreeningArea> areas = new HashMap<>();
        for (Row row : rows) {
            if (!movies.containsKey(row.movieId)) {
                Movie movie = movieDao.findById(row.movieId)
                        .orElseThrow(() -> new DataAccessException("Movie " + row.movieId + " of show " + row.showId + " not found"));
                movies.put(row.movieId, movie);
            }
            if (!areas.containsKey(row.areaId)) {
                String error = "Area " + row.areaId + " of show " + row.showId + " not found";
                Theater theater = theaterDao.findByAreaId(row.areaId)
                        .orElseThrow(() -> new DataAccessException(error));
                ScreeningArea area = theater.findScreeningArea(row.areaId)
                        .orElseThrow(() -> new DataAccessException(error));
                areas.put(row.areaId, area);
            }
        }
        return assemble(rows, movies, areas);
    }

    private List<Row> readRows(String sql, Object... params) {
        List<Row> rows = new ArrayList<>();
        try (Connection conn = connections.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new Row(rs.getString("show_id"), rs.getString("movie_id"), rs.getString("area_id"), getDateTime(rs, "start_time"), getDateTime(rs, "end_time"), rs.getBigDecimal("base_price"), rs.getString("pair_id"), getDateTime(rs, "sales_open_at")));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read shows", e);
        }
        return rows;
    }

    private List<Show> assemble(List<Row> rows, Map<String, Movie> movies, Map<String, ScreeningArea> areas) {
        List<Show> shows = new ArrayList<>();
        for (Row r : rows) {
            Movie movie = movies.get(r.movieId);
            ScreeningArea area = areas.get(r.areaId);
            if (movie == null || area == null) {
                throw new DataAccessException("Missing movie or area for show " + r.showId);
            }
            shows.add(new Show(r.showId, movie, area, r.start, r.end, Money.of(r.basePrice), r.pairId, r.salesOpenAt));
        }
        return shows;
    }

    @Override
    public Optional<SalesWindow> findSalesWindow(Connection connection, String showId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT start_time, sales_open_at FROM dbo.movie_show WHERE show_id = ?\n")) {
            statement.setString(1, showId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(new SalesWindow(getDateTime(rows, "start_time"), getDateTime(rows, "sales_open_at"))) : Optional.empty();
            }
        }
    }
}
