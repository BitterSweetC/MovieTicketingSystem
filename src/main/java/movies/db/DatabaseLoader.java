package movies.db;

import movies.exception.DataAccessException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Initializes a new database from the SQL files. An explicit reload drops all tables and data.
 * Files are split into batches at lines that contain only GO, as SQL Server tools do.
 */
public final class DatabaseLoader {

    public static final Path DEFAULT_DIR = Path.of("sql");
    private static final String SCHEMA_FILE = "01_schema.sql";
    private static final String REPEAT_SHOWS_FILE = "02_repeat_showtimes.sql";
    private static final String DATA_DIR = "data";
    private static final String TABLE_COUNT = "SELECT COUNT(*) FROM movie_ticketing.sys.tables WHERE name IN ("
            + "N'movie', N'movie_genre', N'theater', N'screening_area', N'seat', N'parking_space', "
            + "N'theater_seat_price', N'movie_show', N'customer', N'account', N'booking', N'booking_show', "
            + "N'booking_seat', N'booking_parking', N'ticket', N'service', N'service_category', "
            + "N'service_request', N'food_provider', N'theater_food_provider', N'menu_item')";

    private final ConnectionFactory connections;
    private final Path sqlDir;

    public DatabaseLoader(ConnectionFactory connections, Path sqlDir) {
        this.connections = connections;
        this.sqlDir = sqlDir;
    }

    // The schema file followed by the data files in name order.
    public List<Path> scripts() {
        Path schema = sqlDir.resolve(SCHEMA_FILE);
        Path data = sqlDir.resolve(DATA_DIR);
        if (!Files.isRegularFile(schema) || !Files.isDirectory(data)) {
            throw new DataAccessException("SQL files not found in " + sqlDir.toAbsolutePath()
                    + ". Run the program from the project folder.");
        }
        List<Path> files = new ArrayList<>();
        files.add(schema);
        try (Stream<Path> list = Files.list(data)) {
            list.filter(p -> p.getFileName().toString().endsWith(".sql")).sorted().forEach(files::add);
        } catch (IOException e) {
            throw new DataAccessException("Could not list " + data, e);
        }
        return files;
    }

    /** Creates missing sample data or adds new showtimes without replacing customer data. */
    public void initializeIfEmpty() {
        try (Connection conn = connections.getServerConnection(); Statement st = conn.createStatement()) {
            try (ResultSet rs = st.executeQuery("SELECT DB_ID(N'movie_ticketing')")) {
                rs.next();
                if (rs.getObject(1) == null) {
                    reload();
                    return;
                }
            }
            int existingTables;
            try (ResultSet rs = st.executeQuery(TABLE_COUNT)) {
                rs.next();
                existingTables = rs.getInt(1);
            }
            if (existingTables == 0) {
                reload();
            } else if (existingTables != 21) {
                throw new DataAccessException("The database has only " + existingTables
                        + " of 21 application tables. Check the schema before resetting any data.");
            } else {
                addRepeatShowtimes(st);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not check the database: " + e.getMessage(), e);
        }
    }

    // Runs every script on one connection, so the data files share one "now" (seed_now).
    public void reload() {
        List<Path> files = scripts();
        try (Connection conn = connections.getServerConnection(); Statement st = conn.createStatement()) {
            run(st, "DECLARE @now datetime2(0) = SYSDATETIME(); "
                    + "EXEC sys.sp_set_session_context @key = N'seed_now', @value = @now;");
            for (Path file : files) {
                for (String batch : batches(read(file))) {
                    try {
                        run(st, batch);
                    } catch (SQLException e) {
                        throw new DataAccessException("Error in " + file.getFileName() + ": " + e.getMessage(), e);
                    }
                }
            }
            addRepeatShowtimes(st);
        } catch (SQLException e) {
            throw new DataAccessException("Could not load the database: " + e.getMessage(), e);
        }
    }

    // An idempotent data addition: existing bookings and show IDs remain untouched.
    private void addRepeatShowtimes(Statement st) {
        Path script = sqlDir.resolve(REPEAT_SHOWS_FILE);
        try {
            for (String batch : batches(read(script))) {
                run(st, batch);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error in " + script.getFileName() + ": " + e.getMessage(), e);
        }
    }

    static List<String> batches(String script) {
        List<String> batches = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String line : script.split("\\R", -1)) {
            if (line.trim().equalsIgnoreCase("GO")) {
                addIfNotBlank(batches, current);
                current.setLength(0);
            } else {
                current.append(line).append('\n');
            }
        }
        addIfNotBlank(batches, current);
        return batches;
    }

    private static void addIfNotBlank(List<String> batches, StringBuilder sql) {
        if (!sql.toString().isBlank()) {
            batches.add(sql.toString());
        }
    }

    // Executes one batch and reads every result, so an error in any statement is reported.
    private static void run(Statement st, String sql) throws SQLException {
        boolean isResultSet = st.execute(sql);
        while (true) {
            if (isResultSet) {
                st.getResultSet().close();
            } else if (st.getUpdateCount() == -1) {
                return;
            }
            isResultSet = st.getMoreResults();
        }
    }

    private static String read(Path file) {
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new DataAccessException("Could not read " + file, e);
        }
    }
}
