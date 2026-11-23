
package database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * DBConnection.java
 *
 * Manages JDBC connectivity to the MySQL database.
 * Uses DriverManager.getConnection() to return a Connection object.
 */
public class DBConnection {

    // Database configuration
    private static final String DB_URL =
            "jdbc:mysql://localhost:3306/event_management";

    private static final String DB_USER = "root";
    private static final String DB_PASSWORD = "YOUR_MYSQL_PASSWORD";

    /**
     * Returns a new JDBC Connection to the event_management database.
     *
     * @return Connection object if successful
     * @throws SQLException if the connection fails
     */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
    }
}
