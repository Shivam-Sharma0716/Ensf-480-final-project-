package flightres;
import java.sql.*;
import java.util.*;
public final class AircraftDAO {
    private final Connection connection;
    public AircraftDAO(Connection connection) { this.connection=connection; }
    public List<Aircraft> findAll() {
        try (Statement s=connection.createStatement(); ResultSet r=s.executeQuery("SELECT * FROM aircraft ORDER BY aircraft_id")) {
            List<Aircraft> out=new ArrayList<>(); while(r.next()) out.add(map(r)); return out;
        } catch(SQLException e) { throw new PersistenceException("Cannot list aircraft",e); }
    }
    public Aircraft findById(int id) {
        try (PreparedStatement s=connection.prepareStatement("SELECT * FROM aircraft WHERE aircraft_id=?")) {
            s.setInt(1,id); try(ResultSet r=s.executeQuery()) { return r.next()?map(r):null; }
        } catch(SQLException e) { throw new PersistenceException("Cannot read aircraft",e); }
    }
    public int insert(Aircraft v) { return JdbcSupport.insert(connection,"INSERT INTO aircraft(registration,model,capacity) VALUES(?,?,?)",v.registration(), v.model(), v.capacity()); }
    public void update(Aircraft v) { JdbcSupport.update(connection,"UPDATE aircraft SET registration=?,model=?,capacity=? WHERE aircraft_id=?",v.registration(), v.model(), v.capacity(),v.aircraftId()); }
    public void delete(int id) { JdbcSupport.update(connection,"DELETE FROM aircraft WHERE aircraft_id=?",id); }
    private Aircraft map(ResultSet r) throws SQLException { return new Aircraft(r.getInt("aircraft_id"), r.getString("registration"), r.getString("model"), r.getInt("capacity")); }
}
