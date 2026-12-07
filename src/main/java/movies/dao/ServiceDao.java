package movies.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import movies.entity.vo.BookingExtraVO;
import movies.entity.vo.ServiceVO;

public interface ServiceDao {
    List<BookingExtraVO> findTickets(Connection connection, String customerId, String ticketId)
            throws SQLException;
    List<ServiceVO> findSeatServices(Connection connection, String category, String ticketId)
            throws SQLException;
    List<ServiceVO> findMembershipServices(Connection connection) throws SQLException;
    String insertRequest(Connection connection, String customerId, String serviceId, String ticketId)
            throws SQLException;
}
