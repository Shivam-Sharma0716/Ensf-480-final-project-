// Member 1
package flightres.business.control;

import flightres.business.entity.User;
import flightres.data.UserDAO;

public class LoginController {
    private final UserDAO userDAO;

    public LoginController(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    public User authenticate(String username, String password, String role) {
        if (username == null || password == null || role == null) {
            return null;
        }
        User user = userDAO.findByUsernameAndRole(username.trim(), role);
        if (user == null) {
            return null;
        }
        return user.verifyPassword(password) ? user : null;
    }

    public String dashboardFor(User user) {
        if (user == null) {
            return null;
        }
        switch (user.getRole().toUpperCase()) {
            case "CUSTOMER":
            case "AGENT":
                return "MAIN";
            case "ADMIN":
                return "ADMIN";
            default:
                return null;
        }
    }

    public boolean hasPermission(User user, String action) {
        if (user == null || action == null) {
            return false;
        }
        String role = user.getRole().toUpperCase();
        switch (action) {
            case "SEARCH":
                return role.equals("CUSTOMER") || role.equals("AGENT");
            case "BOOK":
                return role.equals("CUSTOMER") || role.equals("AGENT");
            case "MANAGE_FLIGHTS":
                return role.equals("ADMIN");
            case "MANAGE_CUSTOMERS":
                return role.equals("AGENT") || role.equals("ADMIN");
            case "VIEW_SCHEDULE":
                return role.equals("CUSTOMER") || role.equals("AGENT");
            case "PROMOTIONS":
                return role.equals("CUSTOMER");
            default:
                return false;
        }
    }
}
