// Member 3
package flightres.data;

import flightres.business.entity.*;
import java.sql.*;
import java.util.*;

public final class AircraftDAO {
    private final Connection connection;

    public AircraftDAO(Connection connection) {
        this.connection = connection;
    }

    public List<Aircraft> findAll() {
        try (Statement statement = connection.createStatement(); ResultSet resultSet = statement.executeQuery("SELECT * FROM aircraft ORDER BY aircraft_id")) {
            List<Aircraft> results = new ArrayList<>();
            while (resultSet.next()) {
                results.add(map(resultSet));
            }
            return results;
        } catch (SQLException exception) {
            throw new PersistenceException("Cannot list aircraft", exception);
        }
    }

    public Aircraft findById(int id) {
        try (PreparedStatement statement = connection.prepareStatement("SELECT * FROM aircraft WHERE aircraft_id=?")) {
            statement.setInt(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? map(resultSet) : null;
            }
        } catch (SQLException exception) {
            throw new PersistenceException("Cannot read aircraft", exception);
        }
    }

    public int insert(Aircraft aircraft) {
        return JdbcSupport.insert(connection, "INSERT INTO aircraft(registration,model,capacity) VALUES(?,?,?)",
            aircraft.registration(), aircraft.model(), aircraft.capacity());
    }

    public void update(Aircraft aircraft) {
        JdbcSupport.update(connection, "UPDATE aircraft SET registration=?,model=?,capacity=? WHERE aircraft_id=?",
            aircraft.registration(), aircraft.model(), aircraft.capacity(), aircraft.aircraftId());
    }

    public void delete(int id) {
        JdbcSupport.update(connection, "DELETE FROM aircraft WHERE aircraft_id=?", id);
    }

    private Aircraft map(ResultSet resultSet) throws SQLException {
        return new Aircraft(resultSet.getInt("aircraft_id"), resultSet.getString("registration"), resultSet.getString("model"),
            resultSet.getInt("capacity"));
    }
}
