package movies.dao.impl;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.PreparedStatement;
import movies.entity.vo.FoodOrderHistoryVO;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import movies.dao.FoodProviderDao;
import movies.entity.Money;
import movies.entity.vo.FoodProviderVO;
import movies.entity.vo.MenuItemVO;

public final class FoodProviderDaoImpl implements FoodProviderDao {
    @Override
    public List<FoodProviderVO> findByTheater(Connection connection, String theaterId) throws SQLException {
        String sql =
                "SELECT p.provider_id, p.display_name, p.fulfillment_type, p.location\n"
                + "FROM dbo.food_provider p\n"
                + "JOIN dbo.theater_food_provider link ON link.provider_id = p.provider_id\n"
                + "JOIN dbo.theater theater ON theater.theater_id = link.theater_id\n"
                + "WHERE link.theater_id = ?\n"
                + "  AND (theater.venue_type <> 'OUTDOOR' OR p.fulfillment_type = 'DELIVERY')\n"
                + "ORDER BY p.display_name\n";
        List<FoodProviderVO> providers = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, theaterId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    providers.add(new FoodProviderVO(rows.getString(1), rows.getString(2), rows.getString(3), rows.getString(4)));
                }
            }
        }
        return Collections.unmodifiableList(providers);
    }

    @Override
    public List<MenuItemVO> findMenu(Connection connection, String providerId) throws SQLException {
        List<MenuItemVO> menu = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT item_name, price FROM dbo.menu_item\n"
                + "WHERE provider_id = ? ORDER BY item_name\n")) {
            statement.setString(1, providerId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    menu.add(new MenuItemVO(rows.getString(1), Money.of(rows.getBigDecimal(2))));
                }
            }
        }
        return Collections.unmodifiableList(menu);
    }

    @Override
    public void insertOrder(Connection connection, String bookingId, FoodOrderHistoryVO order) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO dbo.food_order_history (booking_id, items, total_amount, fulfillment, payment_reference, preferred_discount)\n"
                + "VALUES (?, ?, ?, ?, ?, ?)\n")) {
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
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT f.items, f.total_amount, f.fulfillment, f.payment_reference, f.preferred_discount, f.refund_reference\n"
                + "FROM dbo.food_order_history f JOIN dbo.booking b ON b.booking_id = f.booking_id\n"
                + "WHERE b.customer_id = ? AND b.booking_id = ?\n"
                + "ORDER BY f.food_order_id DESC\n")) {
            statement.setString(1, customerId);
            statement.setString(2, bookingId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    BigDecimal discount = rows.getBigDecimal(5);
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
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT food_order_id, total_amount, payment_reference\n"
                + "FROM dbo.food_order_history WITH (UPDLOCK, ROWLOCK)\n"
                + "WHERE booking_id = ? AND refund_reference IS NULL\n"
                + "ORDER BY food_order_id\n")) {
            statement.setString(1, bookingId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    orders.add(new UnrefundedOrder(rows.getLong(1), Money.of(rows.getBigDecimal(2)), rows.getString(3)));
                }
            }
        }
        return Collections.unmodifiableList(orders);
    }

    @Override
    public void markRefunded(Connection connection, long foodOrderId, String refundReference) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE dbo.food_order_history SET refund_reference = ?\n"
                + "WHERE food_order_id = ? AND refund_reference IS NULL\n")) {
            statement.setString(1, refundReference);
            statement.setLong(2, foodOrderId);
            statement.executeUpdate();
        }
    }
}
