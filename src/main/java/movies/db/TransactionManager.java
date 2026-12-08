package movies.db;

import movies.exception.DataAccessException;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;

/**
 * Runs one use case in one database transaction: it opens a connection, hands it to the work, and
 * commits if the work finishes or rolls everything back if it throws. The DAOs take that connection
 * as a parameter, so all of a use case's statements (and its locks) share one transaction.
 */
public class TransactionManager {

    // The work to run inside the transaction.
    public interface Work<T> {
        T run(Connection conn);
    }

    private final ConnectionFactory connections;

    public TransactionManager(ConnectionFactory connections) {
        this.connections = Objects.requireNonNull(connections, "connections");
    }

    // Runs the work in a new transaction and returns its result. Any exception rolls the work back.
    public <T> T inTransaction(Work<T> work) {
        try (Connection conn = connections.getConnection()) {
            conn.setAutoCommit(false);
            try {
                T result = work.run(conn);
                conn.commit();
                return result;
            } catch (RuntimeException e) {
                rollback(conn, e);
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database error: " + e.getMessage(), e);
        }
    }

    // Undoes the transaction. If that fails too, the first error is kept and this one is attached to it.
    private static void rollback(Connection conn, RuntimeException cause) {
        try {
            conn.rollback();
        } catch (SQLException e) {
            cause.addSuppressed(e);
        }
    }
}
