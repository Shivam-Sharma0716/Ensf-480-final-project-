package flightres;
import java.sql.*;
/** Shared prepared-statement plumbing; SQL identifiers are fixed by each DAO. */
final class JdbcSupport {
    private JdbcSupport() {}
    static void bind(PreparedStatement s, Object... values) throws SQLException {
        for (int i=0; i<values.length; i++) s.setObject(i+1, values[i]);
    }
    static int insert(Connection c, String sql, Object... values) {
        try (PreparedStatement s=c.prepareStatement(sql)) {
            bind(s, values); s.executeUpdate();
            try (Statement q=c.createStatement(); ResultSet r=q.executeQuery("SELECT last_insert_rowid()")) {
                r.next(); return r.getInt(1);
            }
        } catch(SQLException e) { throw new PersistenceException("Insert failed: " + e.getMessage(), e); }
    }
    static void update(Connection c, String sql, Object... values) {
        try (PreparedStatement s=c.prepareStatement(sql)) {
            bind(s,values);
            if(s.executeUpdate()!=1) throw new IllegalArgumentException("Record no longer exists");
        } catch(SQLException e) { throw new PersistenceException("Change rejected: " + e.getMessage(), e); }
    }
}
