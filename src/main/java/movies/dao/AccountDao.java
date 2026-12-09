package movies.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;
import movies.entity.vo.CustomerVO;
import movies.entity.vo.AccountProfile;

public interface AccountDao {
    final class Credentials {
        private final CustomerVO customer;
        private final String hash;
        private final String salt;

        public Credentials(CustomerVO customer, String hash, String salt) {
            this.customer = customer;
            this.hash = hash;
            this.salt = salt;
        }

        public CustomerVO customer() {
            return customer;
        }

        public String hash() {
            return hash;
        }

        public String salt() {
            return salt;
        }
    }

    Optional<Credentials> findByLogin(Connection connection, String login) throws SQLException;
    Optional<Credentials> findCredentials(Connection connection, String customerId) throws SQLException;
    void insert(Connection connection, String accountId, String customerId, String username, String hash, String salt) throws SQLException;
    void updatePassword(Connection connection, String customerId, String hash, String salt) throws SQLException;

    AccountProfile findProfile(Connection connection, String customerId) throws SQLException;
    void updateProfile(Connection connection, String customerId, String name, String email) throws SQLException;
    boolean cancelMembership(Connection connection, String customerId) throws SQLException;
    void addHistory(Connection connection, String customerId, String description) throws SQLException;
}
