package movies.dao;

import java.util.Optional;
import movies.entity.vo.CustomerVO;
import java.sql.Connection;
import java.sql.SQLException;

public interface CustomerDao {
    void insert(Connection connection, String customerId, String name, String email) throws SQLException;

    Optional<CustomerVO> findMembership(Connection connection, String customerId, boolean lock) throws SQLException;

    boolean upgradeMembership(Connection connection, String customerId, String paymentReference)
            throws SQLException;
}
