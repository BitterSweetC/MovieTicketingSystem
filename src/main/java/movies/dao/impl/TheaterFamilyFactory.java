package movies.dao.impl;

import movies.entity.enums.VenueType;
import movies.entity.po.area.ScreeningArea;
import movies.entity.po.theater.Theater;

import java.sql.ResultSet;
import java.sql.SQLException;

interface TheaterFamilyFactory {
    Theater createTheater(String id, String name, String city, String address);

    ScreeningArea createArea(ResultSet row) throws SQLException;

    static TheaterFamilyFactory forType(VenueType type) {
        return switch (type) {
            case INDOOR -> new IndoorFamilyFactory();
            case OUTDOOR -> new OutdoorFamilyFactory();
            case DRIVE_IN -> new DriveInFamilyFactory();
        };
    }
}
