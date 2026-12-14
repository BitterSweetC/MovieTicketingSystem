package movies.service.impl;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Locale;
import java.util.UUID;
import movies.dao.AccountDao;
import movies.dao.CustomerDao;
import movies.db.ConnectionFactory;
import movies.db.TransactionManager;
import movies.entity.vo.AccountProfile;
import movies.entity.dto.CustomerRegistrationDTO;
import movies.entity.dto.LoginDTO;
import movies.entity.vo.CustomerVO;
import movies.exception.DataAccessException;
import movies.service.AccountService;

public class AccountServiceImpl implements AccountService {
    private static final int MAX_NAME_LENGTH = 50;
    private static final int MAX_EMAIL_LENGTH = 50;
    private static final int MIN_USERNAME_LENGTH = 3;
    private static final int MAX_USERNAME_LENGTH = 20;
    private static final int MIN_PASSWORD_LENGTH = 8;

    private final ConnectionFactory connections;
    private final AccountDao accounts;
    private final TransactionManager transactions;
    private final CustomerDao customers;
    private final PasswordHasher hasher = new PasswordHasher();

    public AccountServiceImpl(ConnectionFactory connections, AccountDao accounts, CustomerDao customers) {
        this.connections = connections;
        this.accounts = accounts;
        this.transactions = new TransactionManager(connections);
        this.customers = customers;
    }

    @Override
    public CustomerVO login(LoginDTO request) {
        String login = request.usernameOrEmail().trim().toLowerCase(Locale.ENGLISH);
        try (Connection connection = connections.getConnection()) {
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
        String name = request.name().trim();
        String email = request.email().trim().toLowerCase(Locale.ENGLISH);
        String username = request.username().trim();
        validateNameAndEmail(name, email);
        if (username.length() < MIN_USERNAME_LENGTH || username.length() > MAX_USERNAME_LENGTH
                || !username.matches("[A-Za-z0-9_]+")) {
            throw new IllegalArgumentException("Username must be " + MIN_USERNAME_LENGTH + " to "
                    + MAX_USERNAME_LENGTH + " characters. Use only letters, numbers, and underscores.");
        }
        if (request.password().length < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("Password must be at least " + MIN_PASSWORD_LENGTH + " characters.");
        }
        username = username.toLowerCase(Locale.ENGLISH);

        String customerId = UUID.randomUUID().toString();
        String salt = hasher.newSalt();
        String hash = hasher.hash(request.password(), salt);
        try (Connection connection = connections.getConnection()) {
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

    @Override
    public AccountProfile getProfile(String customerId) {
        try (Connection connection = connections.getConnection()) {
            return accounts.findProfile(connection, customerId);
        } catch (SQLException error) {
            throw new DataAccessException("Could not load the account profile.", error);
        }
    }

    @Override
    public AccountProfile updateProfile(String customerId, String name, String email) {
        String cleanedName = name.trim();
        String cleanedEmail = email.trim().toLowerCase(Locale.ENGLISH);
        validateNameAndEmail(cleanedName, cleanedEmail);
        return transactions.inTransaction(connection -> {
            try {
                accounts.updateProfile(connection, customerId, cleanedName, cleanedEmail);
                return accounts.findProfile(connection, customerId);
            } catch (SQLException error) {
                if (error.getErrorCode() == 2601 || error.getErrorCode() == 2627) {
                    throw new IllegalArgumentException("That email is already in use.");
                }
                throw new DataAccessException("Could not update the account profile.", error);
            }
        });
    }

    private static void validateNameAndEmail(String name, String email) {
        if (name.isEmpty() || name.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException("Enter a name with 1 to " + MAX_NAME_LENGTH + " characters.");
        }
        if (email.length() > MAX_EMAIL_LENGTH) {
            throw new IllegalArgumentException("Email can have at most " + MAX_EMAIL_LENGTH + " characters.");
        }
        if (!email.matches("[^\\s@]+@[^\\s@]+")) {
            throw new IllegalArgumentException("Enter a valid email address.");
        }
    }

    @Override
    public AccountProfile changePassword(String customerId, char[] currentPassword, char[] newPassword, char[] confirmPassword) {
        return transactions.inTransaction(connection -> {
            try {
                AccountDao.Credentials account = accounts.findCredentials(connection, customerId).orElse(null);
                if (account == null || !hasher.matches(currentPassword, account.salt(), account.hash())) {
                    throw new IllegalArgumentException("Current password is incorrect.");
                }
                if (!Arrays.equals(newPassword, confirmPassword)) {
                    throw new IllegalArgumentException("The new passwords do not match.");
                }
                if (newPassword.length < MIN_PASSWORD_LENGTH) {
                    throw new IllegalArgumentException("Password must be at least " + MIN_PASSWORD_LENGTH + " characters.");
                }
                String salt = hasher.newSalt();
                String hash = hasher.hash(newPassword, salt);
                accounts.updatePassword(connection, customerId, hash, salt);
                accounts.addHistory(connection, customerId, "Password changed");
                return accounts.findProfile(connection, customerId);
            } catch (SQLException error) {
                throw new DataAccessException("Could not change the password.", error);
            }
        });
    }

    @Override
    public AccountProfile cancelMembership(String customerId) {
        return transactions.inTransaction(connection -> {
            try {
                if (accounts.cancelMembership(connection, customerId)) {
                    accounts.addHistory(connection, customerId, "Preferred membership cancelled");
                }
                return accounts.findProfile(connection, customerId);
            } catch (SQLException error) {
                throw new DataAccessException("Could not cancel the Preferred membership.", error);
            }
        });
    }
}
