package movies.service.impl;

import java.sql.SQLException;
import movies.db.ConnectionFactory;
import movies.entity.Money;
import movies.entity.dto.PaymentDTO;
import movies.entity.vo.CustomerVO;
import movies.exception.BookingException;
import movies.exception.DataAccessException;
import movies.service.PaymentService;

public final class MemberServices {
    public static final Money UPGRADE_FEE = Money.of("40.00");

    private final ConnectionFactory connections;
    private final PaymentService payments;

    public MemberServices(ConnectionFactory connections, PaymentService payments) {
        this.connections = connections;
        this.payments = payments;
    }

    public CustomerVO purchaseUpgrade(String customerId, PaymentDTO payment) {
        String select = """
                SELECT full_name, member_level FROM dbo.customer WITH (UPDLOCK, ROWLOCK)
                WHERE customer_id = ?
                """;
        String update = """
                UPDATE dbo.customer
                SET member_level = 1, upgraded_at = SYSUTCDATETIME(), upgrade_payment_reference = ?
                WHERE customer_id = ? AND member_level = 0
                """;
        try (var connection = connections.getConnection()) {
            connection.setAutoCommit(false);
            try {
                String name;
                try (var statement = connection.prepareStatement(select)) {
                    statement.setString(1, customerId);
                    try (var rows = statement.executeQuery()) {
                        if (!rows.next()) {
                            throw new BookingException("Customer not found.");
                        }
                        if (rows.getInt("member_level") == 1) {
                            throw new BookingException("You are already a Preferred member.");
                        }
                        name = rows.getString("full_name");
                    }
                }
                String reference = payments.pay(UPGRADE_FEE, payment.getPaymentMethod());
                try (var statement = connection.prepareStatement(update)) {
                    statement.setString(1, reference);
                    statement.setString(2, customerId);
                    if (statement.executeUpdate() != 1) {
                        throw new BookingException("The membership could not be updated.");
                    }
                }
                connection.commit();
                return new CustomerVO(customerId, name, 1);
            } catch (SQLException | RuntimeException error) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    error.addSuppressed(rollbackError);
                }
                throw error;
            }
        } catch (SQLException error) {
            throw new DataAccessException("Could not save the membership upgrade.", error);
        }
    }
}
