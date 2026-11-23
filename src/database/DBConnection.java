package database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * DBConnection.java
 *
 * Manages JDBC connectivity to the MySQL database.
 * Uses DriverManager.getConnection() to return a Connection object.
 *
 * HOW TO CONFIGURE:
 *   Change DB_USER and DB_PASSWORD below to match your MySQL credentials.
 *   Do NOT commit your real password to GitHub — use a placeholder there.
 */
public class DBConnection {

    // ---------------------------------------------------------------
    // DATABASE CONFIGURATION — edit these values to match your setup
    // ---------------------------------------------------------------
    private static final String DB_URL      = "jdbc:mysql://localhost:3306/event_management";
    private static final String DB_USER     = "root";
    private static final String DB_PASSWORD = "Yashika@2007"; // <-- replace with your MySQL password
    // ---------------------------------------------------------------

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
