package flightres;
import java.sql.*;
import java.util.*;
public final class RouteDAO {
    private final Connection connection;
    public RouteDAO(Connection connection) { this.connection=connection; }
    public List<Route> findAll() {
        try (Statement s=connection.createStatement(); ResultSet r=s.executeQuery("SELECT * FROM routes ORDER BY route_id")) {
            List<Route> out=new ArrayList<>(); while(r.next()) out.add(map(r)); return out;
        } catch(SQLException e) { throw new PersistenceException("Cannot list routes",e); }
    }
    public Route findById(int id) {
        try (PreparedStatement s=connection.prepareStatement("SELECT * FROM routes WHERE route_id=?")) {
            s.setInt(1,id); try(ResultSet r=s.executeQuery()) { return r.next()?map(r):null; }
        } catch(SQLException e) { throw new PersistenceException("Cannot read routes",e); }
    }
    public int insert(Route v) { return JdbcSupport.insert(connection,"INSERT INTO routes(origin,destination) VALUES(?,?)",v.origin(), v.destination()); }
    public void update(Route v) { JdbcSupport.update(connection,"UPDATE routes SET origin=?,destination=? WHERE route_id=?",v.origin(), v.destination(),v.routeId()); }
    public void delete(int id) { JdbcSupport.update(connection,"DELETE FROM routes WHERE route_id=?",id); }
    private Route map(ResultSet r) throws SQLException { return new Route(r.getInt("route_id"), r.getString("origin"), r.getString("destination")); }
}
