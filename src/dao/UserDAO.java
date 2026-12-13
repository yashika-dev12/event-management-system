package dao;

import database.DBConnection;
import model.User;
import security.PasswordHasher;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * JDBC access for the users table.
 * SQL errors are propagated to the service layer, which translates them into
 * friendly messages (they are no longer printed here).
 */
public class UserDAO {

    public boolean registerUser(User user) throws SQLException {
        String query = "INSERT INTO users (name, email, password, role) VALUES (?, ?, ?, ?)";

        try (Connection con = DBConnection.getInstance().openConnection();
             PreparedStatement ps = con.prepareStatement(query)) {

            ps.setString(1, user.getName());
            ps.setString(2, user.getEmail());
            ps.setString(3, user.getPassword());
            ps.setString(4, user.getRole());

            return ps.executeUpdate() > 0;
        }
    }

    public User loginUser(String email, String password) throws SQLException {
        String query = "SELECT * FROM users WHERE email = ?";

        try (Connection con = DBConnection.getInstance().openConnection();
             PreparedStatement ps = con.prepareStatement(query)) {

            ps.setString(1, email);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    User user = extractUserFromResultSet(rs);
                    String stored = user.getPassword();
                    if (!PasswordHasher.verify(password, stored)) {
                        return null;
                    }
                    if (!PasswordHasher.isHashed(stored)) {
                        String upgraded = PasswordHasher.hash(password);
                        upgradePasswordHash(con, user.getUserId(), upgraded);
                        user.setPassword(upgraded);
                    }
                    return user;
                }
            }
        }
        return null;
    }

    private void upgradePasswordHash(Connection con, int userId, String hashedPassword) throws SQLException {
        String update = "UPDATE users SET password = ? WHERE user_id = ?";
        try (PreparedStatement ps = con.prepareStatement(update)) {
            ps.setString(1, hashedPassword);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    public User viewUser(int userId) throws SQLException {
        String query = "SELECT * FROM users WHERE user_id = ?";

        try (Connection con = DBConnection.getInstance().openConnection();
             PreparedStatement ps = con.prepareStatement(query)) {

            ps.setInt(1, userId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return extractUserFromResultSet(rs);
                }
            }
        }
        return null;
    }

    public boolean updateUser(int userId, String name, String email) throws SQLException {
        String query = "UPDATE users SET name = ?, email = ? WHERE user_id = ?";

        try (Connection con = DBConnection.getInstance().openConnection();
             PreparedStatement ps = con.prepareStatement(query)) {

            ps.setString(1, name);
            ps.setString(2, email);
            ps.setInt(3, userId);

            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Checks whether an email is already used by a user other than excludeUserId
     * (pass 0 when registering a new user).
     */
    public boolean emailExists(String email, int excludeUserId) throws SQLException {
        String query = "SELECT 1 FROM users WHERE email = ? AND user_id <> ?";

        try (Connection con = DBConnection.getInstance().openConnection();
             PreparedStatement ps = con.prepareStatement(query)) {

            ps.setString(1, email);
            ps.setInt(2, excludeUserId);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private User extractUserFromResultSet(ResultSet rs) throws SQLException {
        return new User(
                rs.getInt("user_id"),
                rs.getString("name"),
                rs.getString("email"),
                rs.getString("password"),
                rs.getString("role")
        );
    }
}
