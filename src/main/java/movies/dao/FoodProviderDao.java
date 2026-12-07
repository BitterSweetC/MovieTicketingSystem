package movies.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import movies.entity.vo.FoodProviderVO;
import movies.entity.vo.MenuItemVO;

public interface FoodProviderDao {
    List<FoodProviderVO> findByTheater(Connection connection, String theaterId) throws SQLException;
    List<MenuItemVO> findMenu(Connection connection, String providerId) throws SQLException;
}
