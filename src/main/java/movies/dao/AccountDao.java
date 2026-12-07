package movies.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;
import movies.entity.vo.CustomerVO;

public interface AccountDao {
    record Credentials(CustomerVO customer, String hash, String salt) {}

    Optional<Credentials> findByLogin(Connection connection, String login) throws SQLException;
    void insert(Connection connection, String accountId, String customerId,
                String username, String hash, String salt) throws SQLException;
}
