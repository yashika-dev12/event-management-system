package dao;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.DriverManager;
import model.User;
import java.sql.ResultSet;
public class UserDAO {
	public boolean registerUser(User user) {

	    String query = "INSERT INTO users (name, email, password, role) VALUES (?, ?, ?, ?)";

	    try {
	        Connection con = DriverManager.getConnection(
	            "jdbc:mysql://localhost:3306/event_management",
	            "root",
	            "YOUR_PASSWORD"
	        );

	        PreparedStatement ps = con.prepareStatement(query);

	        ps.setString(1, user.getName());
	        ps.setString(2, user.getEmail());
	        ps.setString(3, user.getPassword());
	        ps.setString(4, user.getRole());

	        int rows = ps.executeUpdate();

	        con.close();

	        return rows > 0;

	    } catch (SQLException e) {
	        System.out.println(e.getMessage());
	        return false;
	    }
	}
	public User loginUser(String email, String password) {

	    String query = "SELECT * FROM users WHERE email = ? AND password = ?";

	    try {
	        Connection con = DriverManager.getConnection(
	            "jdbc:mysql://localhost:3306/event_management",
	            "root",
	            "YOUR_PASSWORD"
	        );

	        PreparedStatement ps = con.prepareStatement(query);

	        ps.setString(1, email);
	        ps.setString(2, password);

	        ResultSet rs = ps.executeQuery();

	        if (rs.next()) {

	            User user = new User(
	                rs.getInt("user_id"),
	                rs.getString("name"),
	                rs.getString("email"),
	                rs.getString("password"),
	                rs.getString("role")
	            );

	            con.close();
	            return user;
	        }

	        con.close();

	    } catch (SQLException e) {
	        System.out.println(e.getMessage());
	    }

	    return null;
	}
	public User viewUser(int userId) {

	    String query = "SELECT * FROM users WHERE user_id = ?";

	    try {
	        Connection con = DriverManager.getConnection(
	            "jdbc:mysql://localhost:3306/event_management",
	            "root",
	            "YOUR_PASSWORD"
	        );

	        PreparedStatement ps = con.prepareStatement(query);
	        ps.setInt(1, userId);

	        ResultSet rs = ps.executeQuery();

	        if (rs.next()) {
	            User user = new User(
	                rs.getInt("user_id"),
	                rs.getString("name"),
	                rs.getString("email"),
	                rs.getString("password"),
	                rs.getString("role")
	            );

	            con.close();
	            return user;
	        }

	        con.close();

	    } catch (SQLException e) {
	        System.out.println(e.getMessage());
	    }

	    return null;
	}
	public boolean updateUser(int userId, String name, String email) {

	    String query = "UPDATE users SET name = ?, email = ? WHERE user_id = ?";

	    try {
	        Connection con = DriverManager.getConnection(
	            "jdbc:mysql://localhost:3306/event_management",
	            "root",
	            "YOUR_PASSWORD"
	        );

	        PreparedStatement ps = con.prepareStatement(query);

	        ps.setString(1, name);
	        ps.setString(2, email);
	        ps.setInt(3, userId);

	        int rows = ps.executeUpdate();

	        con.close();

	        return rows > 0;

	    } catch (SQLException e) {
	        System.out.println(e.getMessage());
	        return false;
	    }
	}

}
