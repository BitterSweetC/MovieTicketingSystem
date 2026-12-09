package movies.dao;

import movies.entity.vo.FoodOrderHistoryVO;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import movies.entity.vo.FoodProviderVO;
import movies.entity.vo.MenuItemVO;

public interface FoodProviderDao {
    List<FoodProviderVO> findByTheater(Connection connection, String theaterId) throws SQLException;
    List<MenuItemVO> findMenu(Connection connection, String providerId) throws SQLException;

    void insertOrder(Connection connection, String bookingId, FoodOrderHistoryVO order) throws SQLException;
    List<FoodOrderHistoryVO> findOrders(Connection connection, String customerId, String bookingId)
            throws SQLException;
}
