package movies.dao.impl;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import movies.dao.FoodProviderDao;
import movies.entity.Money;
import movies.entity.vo.FoodProviderVO;
import movies.entity.vo.MenuItemVO;

public final class FoodProviderDaoImpl implements FoodProviderDao {
    @Override
    public List<FoodProviderVO> findByTheater(Connection connection, String theaterId) throws SQLException {
        String sql = """
                SELECT p.provider_id, p.display_name, p.fulfillment_type, p.location
                FROM dbo.food_provider p
                JOIN dbo.theater_food_provider link ON link.provider_id = p.provider_id
                JOIN dbo.theater theater ON theater.theater_id = link.theater_id
                WHERE link.theater_id = ?
                  AND (theater.venue_type <> 'OUTDOOR' OR p.fulfillment_type = 'DELIVERY')
                ORDER BY p.display_name
                """;
        List<FoodProviderVO> providers = new ArrayList<>();
        try (var statement = connection.prepareStatement(sql)) {
            statement.setString(1, theaterId);
            try (var rows = statement.executeQuery()) {
                while (rows.next()) {
                    providers.add(new FoodProviderVO(rows.getString(1), rows.getString(2),
                            rows.getString(3), rows.getString(4)));
                }
            }
        }
        return List.copyOf(providers);
    }

    @Override
    public List<MenuItemVO> findMenu(Connection connection, String providerId) throws SQLException {
        List<MenuItemVO> menu = new ArrayList<>();
        try (var statement = connection.prepareStatement("""
                SELECT item_name, price FROM dbo.menu_item
                WHERE provider_id = ? ORDER BY item_name
                """)) {
            statement.setString(1, providerId);
            try (var rows = statement.executeQuery()) {
                while (rows.next()) {
                    menu.add(new MenuItemVO(rows.getString(1), Money.of(rows.getBigDecimal(2))));
                }
            }
        }
        return List.copyOf(menu);
    }
}
