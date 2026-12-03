package movies.dao.impl;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;

// Small helpers shared by the JDBC DAOs.
final class JdbcSupport {

    private JdbcSupport() {
    }

    static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    static Timestamp toTimestamp(LocalDateTime t) {
        return t == null ? null : Timestamp.valueOf(t);
    }

    static LocalDateTime getDateTime(ResultSet rs, String column) throws SQLException {
        Timestamp t = rs.getTimestamp(column);
        return t == null ? null : t.toLocalDateTime();
    }

    static LocalDate getDate(ResultSet rs, String column) throws SQLException {
        Date d = rs.getDate(column);
        return d == null ? null : d.toLocalDate();
    }

    // "?, ?, ?" for an IN list; the values are still bound as parameters.
    static String placeholders(int count) {
        return String.join(", ", Collections.nCopies(count, "?"));
    }
}
