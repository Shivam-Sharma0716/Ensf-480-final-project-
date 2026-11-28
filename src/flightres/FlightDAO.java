package flightres;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;
public final class FlightDAO {
    private final Connection connection;
    private static final String SELECT = "SELECT f.*, r.origin, r.destination FROM flights f JOIN routes r ON f.route_id=r.route_id";
    public FlightDAO(Connection connection) { this.connection=connection; }
    public List<ScheduledFlight> findAll() {
        try (Statement s=connection.createStatement(); ResultSet r=s.executeQuery(SELECT+" ORDER BY f.departure_time")) {
            List<ScheduledFlight> out=new ArrayList<>(); while(r.next()) out.add(map(r)); return out;
        } catch(SQLException e) { throw new PersistenceException("Cannot list flights",e); }
    }
    public Flight findById(int id) {
        try (PreparedStatement s=connection.prepareStatement(SELECT+" WHERE f.flight_id=?")) {
            s.setInt(1,id); try(ResultSet r=s.executeQuery()) { return r.next()?map(r):null; }
        } catch(SQLException e) { throw new PersistenceException("Cannot read flight",e); }
    }
    public List<Flight> findFlights(SearchCriteria c) {
        List<Flight> out=new ArrayList<>();
        for(ScheduledFlight f:findAll()) {
            if(f.getStatus().equals("SCHEDULED") && f.hasAvailableSeats()
                    && f.getDepartureTime().isAfter(LocalDateTime.now()) && (c==null || c.matches(f))) out.add(f);
        }
        return out;
    }
    public List<String> getAirlines() {
        try(Statement s=connection.createStatement(); ResultSet r=s.executeQuery("SELECT DISTINCT airline FROM flights ORDER BY airline")) {
            List<String> out=new ArrayList<>(); while(r.next()) out.add(r.getString(1)); return out;
        } catch(SQLException e) { throw new PersistenceException("Cannot list airlines",e); }
    }
    private Object[] values(ScheduledFlight f) {
        return new Object[]{f.getFlightNumber(), f.getRouteId(), f.getAircraftId(), f.getAirline(),
            f.getDepartureTime().toString(), f.getArrivalTime().toString(), f.getPrice(), f.getAvailableSeats(), f.getStatus()};
    }
    public int insert(ScheduledFlight f) {
        return JdbcSupport.insert(connection,"INSERT INTO flights(flight_number,route_id,aircraft_id,airline,departure_time,arrival_time,price,available_seats,status) VALUES(?,?,?,?,?,?,?,?,?)",values(f));
    }
    public void update(ScheduledFlight f) {
        Object[] v=Arrays.copyOf(values(f),10); v[9]=f.getFlightId();
        JdbcSupport.update(connection,"UPDATE flights SET flight_number=?,route_id=?,aircraft_id=?,airline=?,departure_time=?,arrival_time=?,price=?,available_seats=?,status=? WHERE flight_id=?",v);
    }
    public void delete(int id) { JdbcSupport.update(connection,"DELETE FROM flights WHERE flight_id=?",id); }
    private ScheduledFlight map(ResultSet r) throws SQLException {
        return new ScheduledFlight(r.getInt("flight_id"),r.getString("flight_number"),
            new Route(r.getInt("route_id"),r.getString("origin"),r.getString("destination")), r.getInt("aircraft_id"),
            r.getString("airline"), LocalDateTime.parse(r.getString("departure_time")), LocalDateTime.parse(r.getString("arrival_time")),
            r.getDouble("price"),r.getInt("available_seats"),r.getString("status"));
    }
}
