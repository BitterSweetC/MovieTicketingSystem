package movies.dao.impl;

import movies.entity.po.area.DriveInScreeningArea;
import movies.entity.po.area.ScreeningArea;
import movies.entity.po.theater.DriveInTheater;
import movies.entity.po.theater.Theater;

import java.sql.ResultSet;
import java.sql.SQLException;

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
