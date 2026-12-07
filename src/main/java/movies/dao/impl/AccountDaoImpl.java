package movies.dao.impl;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;
import movies.dao.AccountDao;
import movies.entity.vo.CustomerVO;

public class AccountDaoImpl implements AccountDao {
    @Override
    public Optional<Credentials> findByLogin(Connection connection, String login) throws SQLException {
        String column = login.contains("@") ? "c.email" : "a.user_name";
        String sql = """
                SELECT c.customer_id, c.full_name, c.member_level, a.password_hash, a.password_salt
                FROM dbo.account a JOIN dbo.customer c ON c.customer_id = a.customer_id
                WHERE LOWER(%s) = ?
                """.formatted(column);
        try (var statement = connection.prepareStatement(sql)) {
            statement.setString(1, login);
            try (var rows = statement.executeQuery()) {
                if (!rows.next()) {
                    return Optional.empty();
                }
                CustomerVO customer = new CustomerVO(rows.getString(1), rows.getString(2), rows.getInt(3));
                return Optional.of(new Credentials(customer, rows.getString(4), rows.getString(5)));
            }
        }
    }

    @Override
    public void insert(Connection connection, String accountId, String customerId,
                       String username, String hash, String salt) throws SQLException {
        String sql = """
                INSERT INTO dbo.account
                    (account_id, customer_id, user_name, password_hash, password_salt, created_at)
                VALUES (?, ?, ?, ?, ?, SYSUTCDATETIME())
                """;
        try (var statement = connection.prepareStatement(sql)) {
            statement.setString(1, accountId);
            statement.setString(2, customerId);
            statement.setString(3, username);
            statement.setString(4, hash);
            statement.setString(5, salt);
            statement.executeUpdate();
        }
    }
}
