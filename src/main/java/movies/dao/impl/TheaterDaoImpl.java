package movies.dao.impl;

import movies.dao.TheaterDao;
import movies.db.ConnectionFactory;
import movies.entity.Money;
import movies.entity.enums.AccessibilityType;
import movies.entity.enums.ScreenFormat;
import movies.entity.enums.SeatCategory;
import movies.entity.enums.VenueType;
import movies.entity.po.area.DriveInScreeningArea;
import movies.entity.po.area.IndoorAuditorium;
import movies.entity.po.area.OutdoorScreeningArea;
import movies.entity.po.area.ParkingSpace;
import movies.entity.po.area.ScreeningArea;
import movies.entity.po.area.Seat;
import movies.entity.po.theater.DriveInTheater;
import movies.entity.po.theater.IndoorTheater;
import movies.entity.po.theater.OutdoorTheater;
import movies.entity.po.theater.Theater;
import movies.exception.DataAccessException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static movies.dao.impl.JdbcSupport.isBlank;

/**
 * Builds the Java theater subclass from theater.venue_type, and each area's subclass from its
 * theater Food providers are added by FoodProviderDao.
 */
public class TheaterDaoImpl implements TheaterDao {

    private static final String COLUMNS = "theater_id, display_name, city, address, venue_type";

    private final ConnectionFactory connections;

    public TheaterDaoImpl(ConnectionFactory connections) {
        this.connections = connections;
    }

    @Override
    public Optional<Theater> findById(String theaterId) {
        return load("SELECT " + COLUMNS + " FROM dbo.theater WHERE theater_id = ?", theaterId).stream().findFirst();
    }

    @Override
    public Optional<Theater> findByAreaId(String areaId) {
        String sql = "SELECT " + COLUMNS + " FROM dbo.theater WHERE theater_id ="
                + " (SELECT theater_id FROM dbo.screening_area WHERE area_id = ?)";
        return load(sql, areaId).stream().findFirst();
    }

    @Override
    public List<Theater> findByCity(String city) {
        if (isBlank(city)) {
            return load("SELECT " + COLUMNS + " FROM dbo.theater ORDER BY display_name");
        }
        return load("SELECT " + COLUMNS + " FROM dbo.theater WHERE city = ? ORDER BY display_name", city.trim());
    }

    @Override
    public List<String> findCities() {
        List<String> cities = new ArrayList<>();
        try (Connection conn = connections.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT DISTINCT city FROM dbo.theater ORDER BY city");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                cities.add(rs.getString("city"));
            }
            return cities;
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the cities", e);
        }
    }

    private List<Theater> load(String sql, String... params) {
        try (Connection conn = connections.getConnection()) {
            List<Theater> theaters = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                for (int i = 0; i < params.length; i++) {
                    ps.setString(i + 1, params[i]);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        theaters.add(newTheater(rs));
                    }
                }
            }
            for (Theater t : theaters) {
                loadAreas(conn, t);
                if (t instanceof IndoorTheater indoor) {
                    loadSurcharges(conn, indoor);
                }
            }
            return theaters;
        } catch (SQLException e) {
            throw new DataAccessException("Could not read theaters", e);
        }
    }

    private Theater newTheater(ResultSet rs) throws SQLException {
        String id = rs.getString("theater_id");
        String name = rs.getString("display_name");
        String city = rs.getString("city");
        String address = rs.getString("address");
        String typeText = rs.getString("venue_type");
        VenueType type;
        try {
            type = VenueType.valueOf(typeText.trim());
        } catch (IllegalArgumentException e) {
            throw new DataAccessException("Unknown venue_type '" + typeText + "' for theater " + id, e);
        }
        return switch (type) {
            case INDOOR -> new IndoorTheater(id, name, city, address);
            case OUTDOOR -> new OutdoorTheater(id, name, city, address);
            case DRIVE_IN -> new DriveInTheater(id, name, city, address);
        };
    }

    private void loadAreas(Connection conn, Theater theater) throws SQLException {
        String sql = "SELECT area_id, display_name, room_format, admission_capacity, pickup_point"
                + " FROM dbo.screening_area WHERE theater_id = ? ORDER BY display_name";
        List<ScreeningArea> areas = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, theater.getTheaterId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String id = rs.getString("area_id");
                    String name = rs.getString("display_name");
                    ScreeningArea area = switch (theater.getVenueType()) {
                        case INDOOR -> new IndoorAuditorium(id, name, ScreenFormat.fromDb(rs.getString("room_format")));
                        case OUTDOOR -> new OutdoorScreeningArea(id, name,
                                rs.getInt("admission_capacity"), rs.getString("pickup_point"));
                        case DRIVE_IN -> new DriveInScreeningArea(id, name);
                    };
                    areas.add(area);
                }
            }
        }
        for (ScreeningArea area : areas) {
            if (area instanceof IndoorAuditorium room) {
                loadSeats(conn, room);
            } else if (area instanceof DriveInScreeningArea lot) {
                loadParkingSpaces(conn, lot);
            }
            theater.addScreeningArea(area);
        }
    }

    private void loadSeats(Connection conn, IndoorAuditorium room) throws SQLException {
        String sql = "SELECT seat_id, row_label, column_number, category, accessibility_type"
                + " FROM dbo.seat WHERE area_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, room.getAreaId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    room.addSeat(new Seat(rs.getString("seat_id"), rs.getString("row_label"),
                            rs.getInt("column_number"), SeatCategory.valueOf(rs.getString("category")),
                            AccessibilityType.fromDb(rs.getString("accessibility_type"))));
                }
            }
        }
    }

    private void loadParkingSpaces(Connection conn, DriveInScreeningArea lot) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT space_id, label FROM dbo.parking_space WHERE area_id = ?")) {
            ps.setString(1, lot.getAreaId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lot.addParkingSpace(new ParkingSpace(rs.getString("space_id"), rs.getString("label")));
                }
            }
        }
    }

    private void loadSurcharges(Connection conn, IndoorTheater theater) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT category, surcharge FROM dbo.theater_seat_price WHERE theater_id = ?")) {
            ps.setString(1, theater.getTheaterId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    theater.setSeatSurcharge(SeatCategory.valueOf(rs.getString("category")),
                            Money.of(rs.getBigDecimal("surcharge")));
                }
            }
        }
    }
}
