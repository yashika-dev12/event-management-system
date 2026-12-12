package database;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;

/**
 * DatabaseSetup.java
 *
 * Verifies database connectivity and confirms that all 5 required tables
 * exist in the MySQL database before the application launches.
 * Uses Connection.getMetaData().getTables() to inspect table metadata safely
 * without modifying or dropping any database tables or existing data.
 *
 * Required tables:
 *   - users         (Module 1: User Management)
 *   - Categories    (Module 2: Event Management)
 *   - Events        (Module 2: Event Management)
 *   - Registrations (Module 3: Registration & Attendance)
 *   - Attendance    (Module 3: Registration & Attendance)
 */
public class DatabaseSetup {

    // The exact 5 required tables across the three integrated modules
    private static final List<String> REQUIRED_TABLES = Arrays.asList(
            "users",
            "Categories",
            "Events",
            "Registrations",
            "Attendance"
    );

    /**
     * Verifies that the database is reachable and all 5 required tables exist
     * using JDBC DatabaseMetaData.getTables().
     * Safe operation: Does NOT create, alter, drop, or delete any tables or records.
     *
     * @return true if all 5 tables are verified, false otherwise
     */
    public static boolean verifyDatabase() {
        System.out.println("==================================================");
        System.out.println("       DATABASE INTEGRATION VERIFICATION          ");
        System.out.println("==================================================");

        try (Connection conn = DBConnection.getInstance().openConnection()) {
            if (conn == null || conn.isClosed()) {
                System.out.println("[ERROR] Failed to establish database connection.");
                return false;
            }

            String catalog = conn.getCatalog();
            System.out.println("[INFO] Connected to database: " + catalog);
            System.out.println("[INFO] Verifying required tables using DatabaseMetaData...\n");

            DatabaseMetaData metaData = conn.getMetaData();
            boolean allTablesExist = true;

            for (String tableName : REQUIRED_TABLES) {
                boolean exists = false;

                // Check exact table name via getTables()
                try (ResultSet rs = metaData.getTables(catalog, null, tableName, new String[]{"TABLE"})) {
                    if (rs.next()) {
                        exists = true;
                    }
                }

                // If not found, check case-insensitively (for MySQL lower_case_table_names setting on Windows)
                if (!exists) {
                    try (ResultSet rs = metaData.getTables(catalog, null, tableName.toLowerCase(), new String[]{"TABLE"})) {
                        if (rs.next()) {
                            exists = true;
                        }
                    }
                }

                if (exists) {
                    System.out.printf("  [OK] Table '%-14s' exists.%n", tableName);
                } else {
                    allTablesExist = false;
                    System.out.printf("  [MISSING] Table '%-14s' was not found!%n", tableName);
                }
            }

            System.out.println();
            if (allTablesExist) {
                System.out.println("==================================================");
                System.out.println(" SUCCESS: All 5 required tables verified!");
                System.out.println(" The database is fully initialized and ready.");
                System.out.println("==================================================");
                return true;
            } else {
                System.out.println("==================================================");
                System.out.println(" [ERROR] One or more required tables are missing!");
                System.out.println(" Please execute 'schema.sql' in MySQL Workbench");
                System.out.println(" to initialize the missing tables.");
                System.out.println("==================================================");
                return false;
            }

        } catch (SQLException e) {
            exception.ErrorLogger.log("Database startup verification", e);
            System.out.println("[ERROR] " + exception.SqlExceptionTranslator.CONNECTION_MESSAGE);
            System.out.println("        (Technical details were written to logs/ems-errors.log)");
            System.out.println();
            System.out.println("HINT: Please check the following:");
            System.out.println("  1. Is MySQL Server running?");
            System.out.println("  2. Does the 'event_management' database exist?");
            System.out.println("  3. Are credentials in DBConnection.java correct?");
            return false;
        }
    }

    /**
     * Standalone main method so team members can run this file directly
     * to test and verify the database at any time.
     */
    public static void main(String[] args) {
        verifyDatabase();
    }
}
