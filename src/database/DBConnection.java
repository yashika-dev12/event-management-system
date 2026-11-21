package database;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Temporary placeholder for DBConnection.
 * Member 4 will replace this file with the actual MySQL JDBC connection implementation.
 * 
 * This file allows Module 2 to compile and run in mock-testing mode without needing MySQL running.
 */
public class DBConnection {

    public static Connection getConnection() throws SQLException {
        throw new SQLException("MySQL is not connected yet. Use MockTestRunner for standalone testing.");
    }
}
