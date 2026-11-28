// Member 3
package flightres.data;

import flightres.business.entity.*;
import java.sql.*;
import java.util.*;

/** Concrete SQLite DAO: accounts and customer profiles share the users table. */
public final class UserDAO {
    private final Connection connection;

    public UserDAO(Connection connection) {
        this.connection = connection;
    }

    public User insert(User draft) {
        if (draft.getUserId() != null) {
            throw new IllegalArgumentException("Insert requires a new user without an ID");
        }
        int id = JdbcSupport.insert(connection,
            "INSERT INTO users(first_name,last_name,email,phone,username," +
                "password_hash,address,role,promotion_subscribed) " +
            "VALUES(?,?,?,?,?,?,?,?,?)",
            draft.getFirstName(), draft.getLastName(), draft.getEmail(), draft.getPhone(), draft.getUsername(),
            draft.getPasswordHash(), draft.getAddress(), draft.getRole(), draft.isPromotionSubscribed() ? 1 : 0);
        return findById(id);
    }

    public User findById(int id) {
        return find("SELECT * FROM users WHERE user_id=?", id);
    }

    public User findByUsernameAndRole(String username, String role) {
        return find("SELECT * FROM users WHERE username=? AND role=?", username, role);
    }

    public List<User> findCustomers() {
        try (PreparedStatement statement = connection.prepareStatement("SELECT * FROM users WHERE role='CUSTOMER' ORDER BY user_id"); ResultSet resultSet = statement.executeQuery()) {
            List<User> results = new ArrayList<>();
            while (resultSet.next()) {
                results.add(map(resultSet));
            }
            return results;
        } catch (SQLException exception) {
            throw new PersistenceException("Cannot list customers", exception);
        }
    }
    /** SQL predicate protects staff accounts even if a caller supplies a staff ID. */
    public User updateCustomer(User customer) {
        if (customer.getUserId() == null || !customer.getRole().equals("CUSTOMER")) {
            throw new IllegalArgumentException("Expected a saved customer");
        }
        JdbcSupport.update(connection, "UPDATE users " +
            "SET first_name=?,last_name=?,email=?,phone=?,username=?," +
                "address=?,promotion_subscribed=? " +
            "WHERE user_id=? " +
            "AND role='CUSTOMER'",
            customer.getFirstName(), customer.getLastName(), customer.getEmail(), customer.getPhone(), customer.getUsername(),
            customer.getAddress(), customer.isPromotionSubscribed() ? 1 : 0, customer.getUserId());
        return findById(customer.getUserId());
    }

    public void deleteCustomer(int id) {
        JdbcSupport.update(connection, "DELETE FROM users WHERE user_id=? AND role='CUSTOMER'", id);
    }

    public User setPromotionSubscription(int id, boolean subscribed) {
        JdbcSupport.update(connection, "UPDATE users " +
            "SET promotion_subscribed=? " +
            "WHERE user_id=? " +
            "AND role='CUSTOMER'", subscribed ? 1 : 0, id);
        return findById(id);
    }

    private User find(String sql, Object...values) {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            JdbcSupport.bind(statement, values);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? map(resultSet) : null;
            }
        } catch (SQLException exception) {
            throw new PersistenceException("Cannot read user", exception);
        }
    }

    private User map(ResultSet resultSet) throws SQLException {
        return User.restore(resultSet.getInt("user_id"), resultSet.getString("first_name"), resultSet.getString("last_name"),
            resultSet.getString("email"), resultSet.getString("phone"), resultSet.getString("username"), resultSet.getString("password_hash"),
            resultSet.getString("address"), resultSet.getString("role"), resultSet.getInt("promotion_subscribed") == 1);
    }
}
