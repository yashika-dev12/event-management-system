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
 * Manages JDBC connectivity to the MySQL database.
 * Supports configuration via:
 *   1. Local properties file ('db.properties' - excluded from Git)
 *   2. System Environment Variables (DB_URL, DB_USER, DB_PASSWORD)
 *   3. Safe placeholder defaults for repository commits
 */
public class DBConnection {

    private static String dbUrl = "jdbc:mysql://localhost:3306/event_management";
    private static String dbUser = "root";
    private static String dbPassword = "YOUR_MYSQL_PASSWORD";

    static {
        loadConfiguration();
    }

    /**
     * Loads database configuration from local db.properties or environment variables.
     */
    private static void loadConfiguration() {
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
            } catch (IOException ignored) {
                // If read fails, fallback to environment variables or defaults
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
     * Returns a new JDBC Connection to the event_management database.
     *
     * @return Connection object if successful
     * @throws SQLException if the connection fails
     */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(dbUrl, dbUser, dbPassword);
    }
}
