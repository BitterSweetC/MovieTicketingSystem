package movies.dao.impl;

import movies.entity.enums.ScreenFormat;
import movies.entity.po.area.IndoorAuditorium;
import movies.entity.po.area.ScreeningArea;
import movies.entity.po.theater.IndoorTheater;
import movies.entity.po.theater.Theater;

import java.sql.ResultSet;
import java.sql.SQLException;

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
