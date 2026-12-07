package movies.service.impl;

import java.sql.SQLException;
import java.util.Locale;
import java.util.UUID;
import movies.dao.AccountDao;
import movies.dao.CustomerDao;
import movies.db.ConnectionFactory;
import movies.entity.dto.CustomerRegistrationDTO;
import movies.entity.dto.LoginDTO;
import movies.entity.vo.CustomerVO;
import movies.exception.DataAccessException;
import movies.service.AccountService;

public class AccountServiceImpl implements AccountService {
    private final ConnectionFactory connections;
    private final AccountDao accounts;
    private final CustomerDao customers;
    private final PasswordHasher hasher = new PasswordHasher();

    public AccountServiceImpl(ConnectionFactory connections, AccountDao accounts, CustomerDao customers) {
        this.connections = connections;
        this.accounts = accounts;
        this.customers = customers;
    }

    @Override
    public CustomerVO login(LoginDTO request) {
        String login = request.usernameOrEmail().strip().toLowerCase(Locale.ROOT);
        try (var connection = connections.getConnection()) {
            AccountDao.Credentials account = accounts.findByLogin(connection, login).orElse(null);
            if (account == null || !hasher.matches(request.password(), account.salt(), account.hash())) {
                throw new IllegalArgumentException("Invalid email, username, or password.");
            }
            return account.customer();
        } catch (SQLException error) {
            throw new DataAccessException("Could not load the account.", error);
        }
    }

    @Override
    public CustomerVO register(CustomerRegistrationDTO request) {
        String name = request.name().strip();
        String email = request.email().strip().toLowerCase(Locale.ROOT);
        String username = request.username().strip().toLowerCase(Locale.ROOT);
        if (name.isEmpty() || name.length() > 100 || email.length() > 200
                || !email.matches("[^\\s@]+@[^\\s@]+") || username.isEmpty()
                || username.length() > 50 || username.contains("@") || request.password().length == 0) {
            throw new IllegalArgumentException("Enter a valid name, email, username without @, and password.");
        }

        String customerId = UUID.randomUUID().toString();
        String salt = hasher.newSalt();
        String hash = hasher.hash(request.password(), salt);
        try (var connection = connections.getConnection()) {
            connection.setAutoCommit(false);
            try {
                customers.insert(connection, customerId, name, email);
                accounts.insert(connection, UUID.randomUUID().toString(), customerId, username, hash, salt);
                connection.commit();
            } catch (SQLException error) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    error.addSuppressed(rollbackError);
                }
                throw error;
            }
        } catch (SQLException error) {
            if (error.getErrorCode() == 2601 || error.getErrorCode() == 2627) {
                throw new IllegalArgumentException("That email or username is already in use.");
            }
            throw new DataAccessException("Could not create the account.", error);
        }
        return new CustomerVO(customerId, name, 0);
    }
}
