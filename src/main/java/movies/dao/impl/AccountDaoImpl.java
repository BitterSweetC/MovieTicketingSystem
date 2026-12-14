package movies.dao.impl;

import java.sql.ResultSet;
import java.sql.PreparedStatement;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.ArrayList;
import java.util.List;
import movies.entity.vo.AccountProfile;
import movies.dao.AccountDao;
import movies.entity.vo.CustomerVO;

public class AccountDaoImpl implements AccountDao {
    private static final DateTimeFormatter HISTORY_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // Times are written in the program's local time, like every other time the program saves.
    private final Clock clock;

    public AccountDaoImpl() {
        this(Clock.systemDefaultZone());
    }

    public AccountDaoImpl(Clock clock) {
        this.clock = clock;
    }

    @Override
    public Optional<Credentials> findByLogin(Connection connection, String login) throws SQLException {
        String column = login.contains("@") ? "c.email" : "a.user_name";
        String sql = "SELECT c.customer_id, c.full_name, c.member_level, a.password_hash, a.password_salt "
                + "FROM dbo.account a JOIN dbo.customer c ON c.customer_id = a.customer_id "
                + "WHERE LOWER(" + column + ") = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, login);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    return Optional.empty();
                }
                CustomerVO customer = new CustomerVO(rows.getString(1), rows.getString(2), rows.getInt(3));
                return Optional.of(new Credentials(customer, rows.getString(4), rows.getString(5)));
            }
        }
    }

    @Override
    public Optional<Credentials> findCredentials(Connection connection, String customerId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT c.customer_id, c.full_name, c.member_level, a.password_hash, a.password_salt\n"
                + "FROM dbo.account a JOIN dbo.customer c ON c.customer_id = a.customer_id\n"
                + "WHERE c.customer_id = ?\n")) {
            statement.setString(1, customerId);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    return Optional.empty();
                }
                CustomerVO customer = new CustomerVO(rows.getString(1), rows.getString(2), rows.getInt(3));
                return Optional.of(new Credentials(customer, rows.getString(4), rows.getString(5)));
            }
        }
    }

    @Override
    public void insert(Connection connection, String accountId, String customerId, String username, String hash, String salt) throws SQLException {
        String sql =
                "INSERT INTO dbo.account\n"
                + "    (account_id, customer_id, user_name, password_hash, password_salt, created_at)\n"
                + "VALUES (?, ?, ?, ?, ?, ?)\n";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, accountId);
            statement.setString(2, customerId);
            statement.setString(3, username);
            statement.setString(4, hash);
            statement.setString(5, salt);
            statement.setTimestamp(6, Timestamp.valueOf(LocalDateTime.now(clock)));
            statement.executeUpdate();
        }
    }

    @Override
    public void updatePassword(Connection connection, String customerId, String hash, String salt) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE dbo.account SET password_hash = ?, password_salt = ?\n"
                + "WHERE customer_id = ?\n")) {
            statement.setString(1, hash);
            statement.setString(2, salt);
            statement.setString(3, customerId);
            statement.executeUpdate();
        }
    }

    @Override
    public AccountProfile findProfile(Connection connection, String customerId) throws SQLException {
        CustomerVO customer;
        String email;
        String username;
        LocalDateTime joinedAt;
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT c.full_name, c.email, c.member_level, a.user_name, a.created_at\n"
                + "FROM dbo.account a JOIN dbo.customer c ON c.customer_id = a.customer_id\n"
                + "WHERE c.customer_id = ?\n")) {
            statement.setString(1, customerId);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    throw new IllegalArgumentException("Account not found.");
                }
                customer = new CustomerVO(customerId, rows.getString(1), rows.getInt(3));
                email = rows.getString(2);
                username = rows.getString(4);
                joinedAt = rows.getTimestamp(5).toLocalDateTime();
            }
        }
        return new AccountProfile(customer, email, username, joinedAt, findHistory(connection, customerId));
    }

    private List<String> findHistory(Connection connection, String customerId) throws SQLException {
        List<String> history = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT changed_at, action_description FROM dbo.account_history\n"
                + "WHERE customer_id = ? ORDER BY history_id DESC\n")) {
            statement.setString(1, customerId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    history.add(rows.getTimestamp(1).toLocalDateTime().format(HISTORY_TIME) + "  |  " + rows.getString(2));
                }
            }
        }
        return history;
    }

    @Override
    public void updateProfile(Connection connection, String customerId, String name, String email) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE c SET full_name = ?, email = ?\n"
                + "OUTPUT deleted.full_name, deleted.email\n"
                + "FROM dbo.customer c JOIN dbo.account a ON a.customer_id = c.customer_id\n"
                + "WHERE c.customer_id = ?\n")) {
            statement.setString(1, name);
            statement.setString(2, email);
            statement.setString(3, customerId);
            String previousName;
            String previousEmail;
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    throw new IllegalArgumentException("Account not found.");
                }
                previousName = rows.getString(1);
                previousEmail = rows.getString(2);
            }
            if (!name.equals(previousName)) {
                addHistory(connection, customerId, "Name updated");
            }
            if (!email.equals(previousEmail)) {
                addHistory(connection, customerId, "Email updated");
            }
        }
    }

    @Override
    public boolean cancelMembership(Connection connection, String customerId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE c SET member_level = 0, upgraded_at = NULL, upgrade_payment_reference = ''\n"
                + "FROM dbo.customer c JOIN dbo.account a ON a.customer_id = c.customer_id\n"
                + "WHERE c.customer_id = ? AND c.member_level = 1\n")) {
            statement.setString(1, customerId);
            return statement.executeUpdate() == 1;
        }
    }

    @Override
    public void addHistory(Connection connection, String customerId, String description) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO dbo.account_history (customer_id, action_description, changed_at) VALUES (?, ?, ?)\n")) {
            statement.setString(1, customerId);
            statement.setString(2, description);
            statement.setTimestamp(3, Timestamp.valueOf(LocalDateTime.now(clock)));
            statement.executeUpdate();
        }
    }
}
