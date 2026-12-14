package movies.dao;

import movies.entity.Money;
import movies.entity.vo.FoodOrderHistoryVO;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import movies.entity.vo.FoodProviderVO;
import movies.entity.vo.MenuItemVO;

public interface FoodProviderDao {
    // A paid food order that has not been refunded yet.
    final class UnrefundedOrder {
        private final long foodOrderId;
        private final Money total;
        private final String paymentReference;

        public UnrefundedOrder(long foodOrderId, Money total, String paymentReference) {
            this.foodOrderId = foodOrderId;
            this.total = total;
            this.paymentReference = paymentReference;
        }

        public long foodOrderId() { return foodOrderId; }
        public Money total() { return total; }
        public String paymentReference() { return paymentReference; }
    }

    List<FoodProviderVO> findByTheater(Connection connection, String theaterId) throws SQLException;
    List<MenuItemVO> findMenu(Connection connection, String providerId) throws SQLException;

    void insertOrder(Connection connection, String bookingId, FoodOrderHistoryVO order) throws SQLException;
    List<FoodOrderHistoryVO> findOrders(Connection connection, String customerId, String bookingId)
            throws SQLException;

    // Locks and returns the booking's food orders that are not refunded yet (used when the booking is cancelled).
    List<UnrefundedOrder> lockUnrefundedOrders(Connection connection, String bookingId) throws SQLException;
    void markRefunded(Connection connection, long foodOrderId, String refundReference) throws SQLException;
}
