package movies.db;

import java.nio.file.Paths;
import movies.exception.DataAccessException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.ResultSet;
import java.util.Collections;
import java.util.ArrayList;
import java.util.List;
import java.nio.file.DirectoryStream;

/**
 * initialize a new database from the SQL files. An explicit reload drops all tables and data.
 * Files are split into batches at lines that contain only GO, as SQL Server tools do.
 */
public final class DatabaseLoader {

    public static final Path DEFAULT_DIR = Paths.get("sql");
    private static final String FOOD_HISTORY_FILE = "02_food_order_history.sql";
    private static final String SCHEMA_FILE = "01_schema.sql";
    private static final String DATA_DIR = "data";

    private final ConnectionFactory connections;
    private final Path sqlDir;

    public DatabaseLoader(ConnectionFactory connections, Path sqlDir) {
        this.connections = connections;
        this.sqlDir = sqlDir;
    }

    // the schema file followed by the data files in name order
    public List<Path> scripts() {
        Path schema = sqlDir.resolve(SCHEMA_FILE);
        Path data = sqlDir.resolve(DATA_DIR);
        if (!Files.isRegularFile(schema) || !Files.isDirectory(data)) {
            throw new DataAccessException("SQL files not found in " + sqlDir.toAbsolutePath() + ". Run the program from the project folder.");
        }
        List<Path> files = new ArrayList<>();
        files.add(schema);
        List<Path> dataFiles = new ArrayList<>();
        try (DirectoryStream<Path> entries = Files.newDirectoryStream(data)) {
            for (Path file : entries) {
                if (file.getFileName().toString().endsWith(".sql")) {
                    dataFiles.add(file);
                }
            }
        } catch (IOException e) {
            throw new DataAccessException("Could not list " + data, e);
        }
        Collections.sort(dataFiles);
        files.addAll(dataFiles);
        return files;
    }

    /**
     * create the sample data for a missing or empty database. An existing one is left as it is,
     * so customer data is never replaced.
     */
    public void initializeIfEmpty() {
        try (Connection conn = connections.getServerConnection(); Statement st = conn.createStatement()) {
            boolean hasTables;
            // NULL when the database does not exist or has no movie table
            try (ResultSet rs = st.executeQuery("SELECT OBJECT_ID(N'movie_ticketing.dbo.movie')")) {
                rs.next();
                hasTables = rs.getObject(1) != null;
            }
            if (!hasTables) {
                reload();
            } else {
                runFoodHistoryMigration(st);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not check the database: " + e.getMessage(), e);
        }
    }

    // run every script on one connection, so the data files share one "now" (seed_now)
    public void reload() {
        List<Path> files = scripts();
        try (Connection conn = connections.getServerConnection(); Statement st = conn.createStatement()) {
            run(st, "DECLARE @now datetime2(0) = SYSDATETIME(); " + "EXEC sys.sp_set_session_context @key = N'seed_now', @value = @now;");
            for (Path file : files) {
                for (String batch : batches(read(file))) {
                    try {
                        run(st, batch);
                    } catch (SQLException e) {
                        throw new DataAccessException("Error in " + file.getFileName() + ": " + e.getMessage(), e);
                    }
                }
            }
            runFoodHistoryMigration(st);
        } catch (SQLException e) {
            throw new DataAccessException("Could not load the database: " + e.getMessage(), e);
        }
    }

    private void runFoodHistoryMigration(Statement statement) throws SQLException {
        for (String batch : batches(read(sqlDir.resolve(FOOD_HISTORY_FILE)))) {
            run(statement, batch);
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
        if (!sql.toString().trim().isEmpty()) {
            batches.add(sql.toString());
        }
    }

    // execute one batch and read every result, so an error in any statement is reported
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
            return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new DataAccessException("Could not read " + file, e);
        }
    }
}
