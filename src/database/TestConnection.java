package database;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * TestConnection.java
 *
 * TEMPORARY TEST FILE — used only to verify JDBC connectivity.
 * Delete this file after connectivity is confirmed working.
 *
 * Run with:
 *   javac -cp ".;lib/mysql-connector-j-26.10.0.jar" src/database/DBConnection.java src/database/TestConnection.java -d out
 *   java  -cp "out;lib/mysql-connector-j-26.10.0.jar" database.TestConnection
 */
public class TestConnection {

    public static void main(String[] args) {

        System.out.println("Testing JDBC connection to event_management database...");
        System.out.println("----------------------------------------------------------");

        try (Connection connection = DBConnection.getInstance().openConnection()) {

            if (connection != null && !connection.isClosed()) {
                System.out.println("SUCCESS: Connected to MySQL database!");
                System.out.println("Database: " + connection.getCatalog());
                System.out.println("JDBC Driver: " + connection.getMetaData().getDriverName());
                System.out.println("MySQL Version: " + connection.getMetaData().getDatabaseProductVersion());
            }

        } catch (SQLException e) {
            System.out.println("FAILED: Could not connect to the database.");
            System.out.println("Error Code   : " + e.getErrorCode());
            System.out.println("SQL State    : " + e.getSQLState());
            System.out.println("Message      : " + e.getMessage());
            System.out.println();
            System.out.println("HINT — Check the following:");
            System.out.println("  1. Is MySQL Server running?");
            System.out.println("  2. Is the database 'event_management' created?");
            System.out.println("  3. Is DB_PASSWORD correct in DBConnection.java?");
            System.out.println("  4. Is the mysql-connector JAR in the lib/ folder?");
        }
    }
}
