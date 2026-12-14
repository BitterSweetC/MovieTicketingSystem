package movies.db;

import java.nio.file.Paths;
import movies.exception.DataAccessException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Objects;
import java.util.Properties;

/**
 * open JDBC connections to SQL Server using db.properties (url, user, password).
 * The file is read from the classpath first,
 * then from src/main/resources/db.properties under the working directory.
 * db.properties is never committed; copy db.properties.example and fill in the password.
 */
public class ConnectionFactory {

    public static final String RESOURCE = "db.properties";
    private static final Path FALLBACK = Paths.get("src", "main", "resources", RESOURCE);

    private final String url;
    private final String user;
    private final String password;

    public ConnectionFactory(Properties properties) {
        Objects.requireNonNull(properties, "properties");
        this.url = properties.getProperty("db.url", "");
        this.user = properties.getProperty("db.user", "");
        this.password = properties.getProperty("db.password", "");
    }

    // read db.properties; throw DataAccessException with a clear message if it is missing
    public static ConnectionFactory fromProperties() {
        return new ConnectionFactory(loadProperties());
    }

    // true if db.properties can be found
    public static boolean isConfigured() {
        try {
            return !loadProperties().getProperty("db.url", "").trim().isEmpty();
        } catch (DataAccessException e) {
            return false;
        }
    }

    static Properties loadProperties() {
        Properties props = new Properties();
        try (InputStream in = ConnectionFactory.class.getClassLoader().getResourceAsStream(RESOURCE)) {
            if (in != null) {
                props.load(in);
                return props;
            }
        } catch (IOException e) {
            throw new DataAccessException("Could not read " + RESOURCE, e);
        }
        if (Files.isRegularFile(FALLBACK)) {
            try (InputStream in = Files.newInputStream(FALLBACK)) {
                props.load(in);
                return props;
            } catch (IOException e) {
                throw new DataAccessException("Could not read " + FALLBACK, e);
            }
        }
        throw new DataAccessException(RESOURCE + " not found. Copy src/main/resources/db.properties.example " + "to db.properties and fill in the database password.");
    }

    // a new connection; the caller closes it
    public Connection getConnection() {
        if (url == null || url.trim().isEmpty()) {
            throw new DataAccessException("db.url is empty in " + RESOURCE);
        }
        try {
            return DriverManager.getConnection(url, user, password);
        } catch (SQLException e) {
            throw new DataAccessException("Could not connect to the database: " + e.getMessage(), e);
        }
    }

    /** open the server's master database so first-time setup can create the application database */
    public Connection getServerConnection() {
        if (url == null || url.trim().isEmpty()) {
            throw new DataAccessException("db.url is empty in " + RESOURCE);
        }
        String serverUrl = url.replaceAll("(?i)(;databaseName=)[^;]*", "$1master");
        if (serverUrl.equals(url)) {
            serverUrl += ";databaseName=master";
        }
        try {
            return DriverManager.getConnection(serverUrl, user, password);
        } catch (SQLException e) {
            throw new DataAccessException("Could not connect to SQL Server: " + e.getMessage(), e);
        }
    }
}
