package movies.dao.impl;

import movies.entity.vo.FoodOrderHistoryVO;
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
                    providers.add(new FoodProviderVO(rows.getString(1), rows.getString(2), rows.getString(3), rows.getString(4)));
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

    @Override
    public void insertOrder(Connection connection, String bookingId, FoodOrderHistoryVO order) throws SQLException {
        try (var statement = connection.prepareStatement("""
                INSERT INTO dbo.food_order_history (booking_id, items, total_amount, fulfillment, payment_reference, preferred_discount)
                VALUES (?, ?, ?, ?, ?, ?)
                """)) {
            statement.setString(1, bookingId);
            statement.setString(2, order.items());
            statement.setBigDecimal(3, order.total().getAmount());
            statement.setString(4, order.fulfillment());
            statement.setString(5, order.paymentReference());
            statement.setBigDecimal(6, order.preferredDiscount() == null ? null : order.preferredDiscount().getAmount());
            statement.executeUpdate();
        }
    }

    @Override
    public List<FoodOrderHistoryVO> findOrders(Connection connection, String customerId, String bookingId)
            throws SQLException {
        List<FoodOrderHistoryVO> orders = new java.util.ArrayList<>();
        try (var statement = connection.prepareStatement("""
                SELECT f.items, f.total_amount, f.fulfillment, f.payment_reference, f.preferred_discount, f.refund_reference
                FROM dbo.food_order_history f JOIN dbo.booking b ON b.booking_id = f.booking_id
                WHERE b.customer_id = ? AND b.booking_id = ?
                ORDER BY f.food_order_id DESC
                """)) {
            statement.setString(1, customerId);
            statement.setString(2, bookingId);
            try (var rows = statement.executeQuery()) {
                while (rows.next()) {
                    var discount = rows.getBigDecimal(5);
                    orders.add(new FoodOrderHistoryVO(rows.getString(1), Money.of(rows.getBigDecimal(2)),
                            rows.getString(3), rows.getString(4), discount == null ? null : Money.of(discount),
                            rows.getString(6)));
                }
            }
        }
        return orders;
    }

    @Override
    public List<UnrefundedOrder> lockUnrefundedOrders(Connection connection, String bookingId) throws SQLException {
        List<UnrefundedOrder> orders = new ArrayList<>();
        try (var statement = connection.prepareStatement("""
                SELECT food_order_id, total_amount, payment_reference
                FROM dbo.food_order_history WITH (UPDLOCK, ROWLOCK)
                WHERE booking_id = ? AND refund_reference IS NULL
                ORDER BY food_order_id
                """)) {
            statement.setString(1, bookingId);
            try (var rows = statement.executeQuery()) {
                while (rows.next()) {
                    orders.add(new UnrefundedOrder(rows.getLong(1), Money.of(rows.getBigDecimal(2)), rows.getString(3)));
                }
            }
        }
        return List.copyOf(orders);
    }

    @Override
    public void markRefunded(Connection connection, long foodOrderId, String refundReference) throws SQLException {
        try (var statement = connection.prepareStatement("""
                UPDATE dbo.food_order_history SET refund_reference = ?
                WHERE food_order_id = ? AND refund_reference IS NULL
                """)) {
            statement.setString(1, refundReference);
            statement.setLong(2, foodOrderId);
            statement.executeUpdate();
        }
    }
}
