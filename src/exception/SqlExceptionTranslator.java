package exception;

import java.sql.SQLException;

/**
 * Converts raw SQLExceptions into user-friendly application exceptions.
 * The original exception is always logged and kept as the cause.
 */
public final class SqlExceptionTranslator {

    public static final String CONNECTION_MESSAGE = "Unable to connect to the database. Please try again.";
    public static final String GENERIC_MESSAGE = "A database error occurred. Please try again.";

    private SqlExceptionTranslator() {
    }

    public static boolean isConnectionFailure(SQLException e) {
        String state = e.getSQLState();
        if (state != null && (state.startsWith("08") || state.startsWith("28"))) {
            return true; // connection exception / invalid authorization
        }
        int code = e.getErrorCode();
        return code == 1049 || code == 1045 || code == 1044; // unknown database / access denied
    }

    public static boolean isDuplicateKey(SQLException e) {
        return e.getErrorCode() == 1062 || "23505".equals(e.getSQLState());
    }

    public static boolean isForeignKeyParentMissing(SQLException e) {
        return e.getErrorCode() == 1452;
    }

    public static boolean isForeignKeyChildExists(SQLException e) {
        return e.getErrorCode() == 1451;
    }

    /**
     * Logs the SQLException and returns a friendly exception for it.
     *
     * @param context short description of the operation, used in the log only
     */
    public static EmsException translate(SQLException e, String context) {
        ErrorLogger.log(context, e);
        if (isConnectionFailure(e)) {
            return new DatabaseException(CONNECTION_MESSAGE, e);
        }
        if (isForeignKeyParentMissing(e)) {
            return new ResourceNotFoundException("A referenced user, event or category does not exist.", e);
        }
        if (isForeignKeyChildExists(e)) {
            return new DatabaseException("This record cannot be removed because other records depend on it.", e);
        }
        if (isDuplicateKey(e)) {
            return new ValidationException("A record with the same unique value already exists.", e);
        }
        if (e.getErrorCode() == 3819 || e.getErrorCode() == 4025) {
            return new ValidationException("The data entered is not allowed by the database rules.", e);
        }
        return new DatabaseException(GENERIC_MESSAGE, e);
    }
}
