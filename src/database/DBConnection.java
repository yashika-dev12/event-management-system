package database;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * DBConnection.java
 *
 * Thread-safe Singleton database connection manager using the
 * Initialization-on-Demand Holder (Bill Pugh) idiom.
 *
 * Manages JDBC connectivity to the MySQL database and loads configuration from:
 *   1. Local properties file ('db.properties' - excluded from Git)
 *   2. System Environment Variables (DB_URL, DB_USER, DB_PASSWORD)
 *   3. Safe placeholder defaults for repository commits
 *
 * Follows proper JDBC connection lifecycle practices: a single shared
 * DBConnection manager holds the configuration, while each database operation
 * opens and closes its own short-lived JDBC Connection via try-with-resources.
 */
public class DBConnection {

    private static final String DEFAULT_URL = "jdbc:mysql://localhost:3306/event_management";
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASSWORD = "YOUR_MYSQL_PASSWORD";

    private String dbUrl = DEFAULT_URL;
    private String dbUser = DEFAULT_USER;
    private String dbPassword = DEFAULT_PASSWORD;

    /**
     * Private constructor prevents external instantiation and loads configuration once.
     */
    private DBConnection() {
        loadConfiguration();
    }

    /**
     * Initialization-on-Demand Holder class.
     * Loaded lazily and thread-safely by the JVM only when getInstance() is called.
     */
    private static class Holder {
        private static final DBConnection INSTANCE = new DBConnection();
    }

    /**
     * Returns the single shared instance of DBConnection.
     *
     * @return The Singleton DBConnection instance
     */
    public static DBConnection getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * Loads database configuration from local db.properties or environment variables.
     */
    private void loadConfiguration() {
        // 1. Check for local db.properties in working directory or parent directory
        File propFile = new File("db.properties");
        if (!propFile.exists()) {
            propFile = new File("../db.properties");
        }

        if (propFile.exists()) {
            Properties props = new Properties();
            try (InputStream in = new FileInputStream(propFile)) {
                props.load(in);
                if (props.getProperty("db.url") != null && !props.getProperty("db.url").trim().isEmpty()) {
                    dbUrl = props.getProperty("db.url").trim();
                }
                if (props.getProperty("db.user") != null && !props.getProperty("db.user").trim().isEmpty()) {
                    dbUser = props.getProperty("db.user").trim();
                }
                if (props.getProperty("db.password") != null) {
                    dbPassword = props.getProperty("db.password").trim();
                }
            } catch (IOException e) {
                // If read fails, fall back to environment variables or defaults, but record the problem
                exception.ErrorLogger.log("Reading db.properties", e);
                System.out.println("[WARN] Could not read db.properties. Using environment variables or defaults.");
            }
        }

        // 2. Override with system environment variables if set
        String envUrl = System.getenv("DB_URL");
        String envUser = System.getenv("DB_USER");
        String envPassword = System.getenv("DB_PASSWORD");

        if (envUrl != null && !envUrl.trim().isEmpty()) {
            dbUrl = envUrl.trim();
        }
        if (envUser != null && !envUser.trim().isEmpty()) {
            dbUser = envUser.trim();
        }
        if (envPassword != null) {
            dbPassword = envPassword;
        }
    }

    /**
     * Opens a new JDBC Connection to the configured MySQL database.
     *
     * @return Connection object if successful
     * @throws SQLException if configuration is invalid or the connection fails
     */
    public Connection openConnection() throws SQLException {
        if (dbUrl == null || dbUrl.trim().isEmpty()) {
            throw new SQLException("Database URL is not configured.");
        }
        return DriverManager.getConnection(dbUrl, dbUser, dbPassword);
    }

    /**
     * Backward-compatible static helper that delegates to the Singleton instance.
     *
     * @return Connection object if successful
     * @throws SQLException if the connection fails
     */
    public static Connection getConnection() throws SQLException {
        return getInstance().openConnection();
    }
}
