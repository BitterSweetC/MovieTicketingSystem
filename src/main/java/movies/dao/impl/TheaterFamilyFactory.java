package movies.dao.impl;

import movies.entity.enums.ScreenFormat;
import movies.entity.enums.VenueType;
import movies.entity.po.area.DriveInScreeningArea;
import movies.entity.po.area.IndoorAuditorium;
import movies.entity.po.area.OutdoorScreeningArea;
import movies.entity.po.area.ScreeningArea;
import movies.entity.po.theater.DriveInTheater;
import movies.entity.po.theater.IndoorTheater;
import movies.entity.po.theater.OutdoorTheater;
import movies.entity.po.theater.Theater;

import java.sql.ResultSet;
import java.sql.SQLException;

// Each concrete factory creates one compatible theater and screening-area family.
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

final class IndoorFamilyFactory implements TheaterFamilyFactory {
    @Override
    public Theater createTheater(String id, String name, String city, String address) {
        return new IndoorTheater(id, name, city, address);
    }

    @Override
    public ScreeningArea createArea(ResultSet row) throws SQLException {
        return new IndoorAuditorium(row.getString("area_id"), row.getString("display_name"),
                ScreenFormat.fromDb(row.getString("room_format")));
    }
}

final class OutdoorFamilyFactory implements TheaterFamilyFactory {
    @Override
    public Theater createTheater(String id, String name, String city, String address) {
        return new OutdoorTheater(id, name, city, address);
    }

    @Override
    public ScreeningArea createArea(ResultSet row) throws SQLException {
        return new OutdoorScreeningArea(row.getString("area_id"), row.getString("display_name"),
                row.getInt("admission_capacity"), row.getString("pickup_point"));
    }
}

final class DriveInFamilyFactory implements TheaterFamilyFactory {
    @Override
    public Theater createTheater(String id, String name, String city, String address) {
        return new DriveInTheater(id, name, city, address);
    }

    @Override
    public ScreeningArea createArea(ResultSet row) throws SQLException {
        return new DriveInScreeningArea(row.getString("area_id"), row.getString("display_name"));
    }
}
