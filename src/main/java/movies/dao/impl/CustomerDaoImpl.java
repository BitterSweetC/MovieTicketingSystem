package movies.dao.impl;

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
}
