package movies.dao.impl;

import java.sql.ResultSet;
import java.sql.PreparedStatement;
import java.util.Optional;
import movies.entity.vo.CustomerVO;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.LocalDateTime;
import movies.dao.CustomerDao;

public class CustomerDaoImpl implements CustomerDao {
    // Times are written in the program's local time, like every other time the program saves.
    private final Clock clock;

    public CustomerDaoImpl() {
        this(Clock.systemDefaultZone());
    }

    public CustomerDaoImpl(Clock clock) {
        this.clock = clock;
    }

    @Override
    public void insert(Connection connection, String customerId, String name, String email) throws SQLException {
        String sql = "INSERT INTO dbo.customer (customer_id, full_name, email) VALUES (?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, customerId);
            statement.setString(2, name);
            statement.setString(3, email);
            statement.executeUpdate();
        }
    }

    @Override
    public Optional<CustomerVO> findMembership(Connection connection, String customerId, boolean lock) throws SQLException {
        String sql = "SELECT full_name, member_level FROM dbo.customer"
                + (lock ? " WITH (UPDLOCK, ROWLOCK)" : "") + " WHERE customer_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, customerId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(new CustomerVO(customerId, rows.getString(1), rows.getInt(2))) : Optional.empty();
            }
        }
    }

    @Override
    public boolean upgradeMembership(Connection connection, String customerId, String paymentReference) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE dbo.customer\n"
                + "SET member_level = 1, upgraded_at = ?, upgrade_payment_reference = ?\n"
                + "WHERE customer_id = ? AND member_level = 0\n")) {
            statement.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now(clock)));
            statement.setString(2, paymentReference);
            statement.setString(3, customerId);
            return statement.executeUpdate() == 1;
        }
    }
}
