package movies.dao;

import java.sql.Connection;
import java.sql.SQLException;

public interface CustomerDao {
    void insert(Connection connection, String customerId, String name, String email) throws SQLException;
}
