package flightres;
import java.sql.*;
import java.util.*;
/** Concrete SQLite DAO: accounts and customer profiles share the users table. */
public final class UserDAO {
    private final Connection connection;
    public UserDAO(Connection connection) { this.connection=connection; }
    public User insert(User draft) {
        if(draft.getUserId()!=null) throw new IllegalArgumentException("Insert requires a new user without an ID");
        int id=JdbcSupport.insert(connection,
            "INSERT INTO users(first_name,last_name,email,phone,username,password_hash,address,role,promotion_subscribed) VALUES(?,?,?,?,?,?,?,?,?)",
            draft.getFirstName(),draft.getLastName(),draft.getEmail(),draft.getPhone(),draft.getUsername(),draft.getPasswordHash(),draft.getAddress(),draft.getRole(),draft.isPromotionSubscribed()?1:0);
        return findById(id);
    }
    public User findById(int id) { return find("SELECT * FROM users WHERE user_id=?",id); }
    public User findByUsernameAndRole(String username,String role) {
        return find("SELECT * FROM users WHERE username=? AND role=?",username,role);
    }
    public List<User> findCustomers() {
        try(PreparedStatement s=connection.prepareStatement("SELECT * FROM users WHERE role='CUSTOMER' ORDER BY user_id");ResultSet r=s.executeQuery()) {
            List<User> out=new ArrayList<>();while(r.next())out.add(map(r));return out;
        } catch(SQLException e) { throw new PersistenceException("Cannot list customers",e); }
    }
    /** SQL predicate protects staff accounts even if a caller supplies a staff ID. */
    public User updateCustomer(User v) {
        if(v.getUserId()==null || !v.getRole().equals("CUSTOMER")) throw new IllegalArgumentException("Expected a saved customer");
        JdbcSupport.update(connection,"UPDATE users SET first_name=?,last_name=?,email=?,phone=?,username=?,address=?,promotion_subscribed=? WHERE user_id=? AND role='CUSTOMER'",
            v.getFirstName(),v.getLastName(),v.getEmail(),v.getPhone(),v.getUsername(),v.getAddress(),v.isPromotionSubscribed()?1:0,v.getUserId());
        return findById(v.getUserId());
    }
    public void deleteCustomer(int id) {
        JdbcSupport.update(connection,"DELETE FROM users WHERE user_id=? AND role='CUSTOMER'",id);
    }
    public User setPromotionSubscription(int id,boolean subscribed) {
        JdbcSupport.update(connection,"UPDATE users SET promotion_subscribed=? WHERE user_id=? AND role='CUSTOMER'",subscribed?1:0,id);
        return findById(id);
    }
    private User find(String sql,Object...values) {
        try(PreparedStatement s=connection.prepareStatement(sql)) {
            JdbcSupport.bind(s,values);try(ResultSet r=s.executeQuery()) {return r.next()?map(r):null;}
        }catch(SQLException e){throw new PersistenceException("Cannot read user",e);}
    }
    private User map(ResultSet r)throws SQLException {
        return User.restore(r.getInt("user_id"),r.getString("first_name"),r.getString("last_name"),r.getString("email"),r.getString("phone"),r.getString("username"),r.getString("password_hash"),r.getString("address"),r.getString("role"),r.getInt("promotion_subscribed")==1);
    }
}
