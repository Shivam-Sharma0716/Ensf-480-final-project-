// Member 3
package flightres.data;

import flightres.business.entity.*;
import java.sql.*;
import java.util.*;

public final class RouteDAO {
    private final Connection connection;

    public RouteDAO(Connection connection) {
        this.connection = connection;
    }

    public List<Route> findAll() {
        try (Statement statement = connection.createStatement(); ResultSet resultSet = statement.executeQuery("SELECT * FROM routes ORDER BY route_id")) {
            List<Route> results = new ArrayList<>();
            while (resultSet.next()) {
                results.add(map(resultSet));
            }
            return results;
        } catch (SQLException exception) {
            throw new PersistenceException("Cannot list routes", exception);
        }
    }

    public Route findById(int id) {
        try (PreparedStatement statement = connection.prepareStatement("SELECT * FROM routes WHERE route_id=?")) {
            statement.setInt(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? map(resultSet) : null;
            }
        } catch (SQLException exception) {
            throw new PersistenceException("Cannot read routes", exception);
        }
    }

    public int insert(Route route) {
        return JdbcSupport.insert(connection, "INSERT INTO routes(origin,destination) VALUES(?,?)", route.origin(),
            route.destination());
    }

    public void update(Route route) {
        JdbcSupport.update(connection, "UPDATE routes SET origin=?,destination=? WHERE route_id=?", route.origin(),
            route.destination(), route.routeId());
    }

    public void delete(int id) {
        JdbcSupport.update(connection, "DELETE FROM routes WHERE route_id=?", id);
    }

    private Route map(ResultSet resultSet) throws SQLException {
        return new Route(resultSet.getInt("route_id"), resultSet.getString("origin"), resultSet.getString("destination"));
    }
}
