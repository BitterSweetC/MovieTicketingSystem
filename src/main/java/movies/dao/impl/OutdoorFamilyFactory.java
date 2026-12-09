package movies.dao.impl;

import movies.entity.po.area.OutdoorScreeningArea;
import movies.entity.po.area.ScreeningArea;
import movies.entity.po.theater.OutdoorTheater;
import movies.entity.po.theater.Theater;

import java.sql.ResultSet;
import java.sql.SQLException;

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
