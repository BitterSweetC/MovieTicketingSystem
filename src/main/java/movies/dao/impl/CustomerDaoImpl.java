package movies.dao.impl;

import java.util.Optional;
import movies.entity.vo.CustomerVO;
import java.sql.Connection;
import java.sql.SQLException;
import movies.dao.CustomerDao;

public class CustomerDaoImpl implements CustomerDao {
    @Override
    public void insert(Connection connection, String customerId, String name, String email)
            throws SQLException {
        String sql = "INSERT INTO dbo.customer (customer_id, full_name, email) VALUES (?, ?, ?)";
        try (var statement = connection.prepareStatement(sql)) {
            statement.setString(1, customerId);
            statement.setString(2, name);
            statement.setString(3, email);
            statement.executeUpdate();
        }
    }

    @Override
    public Optional<CustomerVO> findMembership(Connection connection, String customerId, boolean lock)
            throws SQLException {
        String sql = "SELECT full_name, member_level FROM dbo.customer"
                + (lock ? " WITH (UPDLOCK, ROWLOCK)" : "") + " WHERE customer_id = ?";
        try (var statement = connection.prepareStatement(sql)) {
            statement.setString(1, customerId);
            try (var rows = statement.executeQuery()) {
                return rows.next()
                        ? Optional.of(new CustomerVO(customerId, rows.getString(1), rows.getInt(2)))
                        : Optional.empty();
            }
        }
    }

    @Override
    public boolean upgradeMembership(Connection connection, String customerId, String paymentReference)
            throws SQLException {
        try (var statement = connection.prepareStatement("""
                UPDATE dbo.customer
                SET member_level = 1, upgraded_at = SYSUTCDATETIME(), upgrade_payment_reference = ?
                WHERE customer_id = ? AND member_level = 0
                """)) {
            statement.setString(1, paymentReference);
            statement.setString(2, customerId);
            return statement.executeUpdate() == 1;
        }
    }
}
