// Member 3
package flightres.data;

import flightres.business.entity.*;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

public final class FlightDAO {
    private final Connection connection;
    private static final String SELECT = "SELECT f.*, r.origin, r.destination " +
        "FROM flights f " +
        "JOIN routes r ON f.route_id=r.route_id";
    public FlightDAO(Connection connection) {
        this.connection = connection;
    }

    public List<ScheduledFlight> findAll() {
        try (Statement statement = connection.createStatement(); ResultSet resultSet = statement.executeQuery(SELECT + " ORDER BY f.departure_time")) {
            List<ScheduledFlight> results = new ArrayList<>();
            while (resultSet.next()) {
                results.add(map(resultSet));
            }
            return results;
        } catch (SQLException exception) {
            throw new PersistenceException("Cannot list flights", exception);
        }
    }

    public Flight findById(int id) {
        try (PreparedStatement statement = connection.prepareStatement(SELECT + " WHERE f.flight_id=?")) {
            statement.setInt(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? map(resultSet) : null;
            }
        } catch (SQLException exception) {
            throw new PersistenceException("Cannot read flight", exception);
        }
    }

    public List<Flight> findFlights(SearchCriteria criteria) {
        List<Flight> results = new ArrayList<>();
        for (ScheduledFlight flight : findAll()) {
            if (flight.getStatus().equals("SCHEDULED") && flight.hasAvailableSeats()
                && flight.getDepartureTime().isAfter(LocalDateTime.now()) && (criteria == null || criteria.matches(flight))) {
                results.add(flight);
                }
        }
        return results;
    }

    public List<String> getAirlines() {
        try (Statement statement = connection.createStatement(); ResultSet resultSet = statement.executeQuery("SELECT DISTINCT airline FROM flights ORDER BY airline")) {
            List<String> results = new ArrayList<>();
            while (resultSet.next()) {
                results.add(resultSet.getString(1));
            }
            return results;
        } catch (SQLException exception) {
            throw new PersistenceException("Cannot list airlines", exception);
        }
    }

    private Object[] values(ScheduledFlight flight) {
        return new Object[] {
            flight.getFlightNumber(), flight.getRouteId(), flight.getAircraftId(), flight.getAirline(),
            flight.getDepartureTime().toString(), flight.getArrivalTime().toString(), flight.getPrice(), flight.getAvailableSeats(),
            flight.getStatus()
        };
    }

    public int insert(ScheduledFlight flight) {
        return JdbcSupport.insert(connection, "INSERT INTO flights(flight_number,route_id,aircraft_id," +
            "airline,departure_time,arrival_time,price,available_seats,status) " +
            "VALUES(?,?,?,?,?,?,?,?,?)", values(flight));
    }

    public void update(ScheduledFlight flight) {
        Object[] parameters = Arrays.copyOf(values(flight), 10);
        parameters[9] = flight.getFlightId();
        JdbcSupport.update(connection, "UPDATE flights " +
            "SET flight_number=?,route_id=?,aircraft_id=?,airline=?," +
                "departure_time=?,arrival_time=?,price=?,available_seats=?,status=? " +
            "WHERE flight_id=?", parameters);
    }

    public void delete(int id) {
        JdbcSupport.update(connection, "DELETE FROM flights WHERE flight_id=?", id);
    }

    /** Removes flights that arrived before the cutoff and have no reservation history. Member 4. */
    public int deleteOutdated(LocalDateTime cutoff) {
        try (PreparedStatement statement = connection.prepareStatement("DELETE FROM flights " +
            "WHERE arrival_time < ? " +
            "AND NOT EXISTS (SELECT 1 FROM reservations r WHERE r.flight_id = flights.flight_id)")) {
            statement.setString(1, cutoff.toString());
            return statement.executeUpdate();
        } catch (SQLException exception) {
            throw new PersistenceException("Cannot remove outdated flights", exception);
        }
    }

    private ScheduledFlight map(ResultSet resultSet) throws SQLException {
        return new ScheduledFlight(resultSet.getInt("flight_id"), resultSet.getString("flight_number"),
            new Route(resultSet.getInt("route_id"), resultSet.getString("origin"), resultSet.getString("destination")),
            resultSet.getInt("aircraft_id"),
            resultSet.getString("airline"), LocalDateTime.parse(resultSet.getString("departure_time")), LocalDateTime.parse(resultSet.getString("arrival_time")),
            resultSet.getDouble("price"), resultSet.getInt("available_seats"), resultSet.getString("status"));
    }
}
