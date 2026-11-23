package service;
import dao.UserDAO;
import model.User;

public class UserService {

   
    private UserDAO userDAO = new UserDAO();

    public boolean registerUser(User user) {

        if (user == null || user.getName() == null ||
            user.getName().isEmpty() || user.getEmail() == null ||
            !user.getEmail().contains("@") || user.getPassword() == null ||
            user.getPassword().isEmpty()) {

            return false;
        }
        if (user.getRole() == null ||
        	    (!"ADMIN".equalsIgnoreCase(user.getRole()) &&
        	     !"ORGANISER".equalsIgnoreCase(user.getRole()) &&
        	     !"PARTICIPANT".equalsIgnoreCase(user.getRole()))) {

        	    return false;
        	}

        return userDAO.registerUser(user);
    }   

    public User login(String email, String password) {
        if (email == null || password == null) {
            return null;
        }

        return userDAO.loginUser(email, password);
    }
 // View user details
    public User viewUser(int userId) {
        return userDAO.viewUser(userId);
    }

 // Update user details
    public boolean updateUser(int userId, String name, String email) {

        if (name == null || name.isEmpty() ||
            email == null || !email.contains("@")) {
            return false;
        }

        return userDAO.updateUser(userId, name, email);
    }

}
