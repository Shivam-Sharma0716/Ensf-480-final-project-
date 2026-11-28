// Member 3
package flightres.data;

import java.sql.*;

/** Shared prepared-statement plumbing; SQL identifiers are fixed by each DAO. */
final class JdbcSupport {
    private JdbcSupport() {
    }

    static void bind(PreparedStatement statement, Object... values) throws SQLException {
        for (int index = 0; index < values.length; index++) {
            statement.setObject(index + 1, values[index]);
        }
    }

    static int insert(Connection connection, String sql, Object... values) {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, values);
            statement.executeUpdate();
            try (Statement query = connection.createStatement(); ResultSet resultSet = query.executeQuery("SELECT last_insert_rowid()")) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        } catch (SQLException exception) {
            throw new PersistenceException("Insert failed: " + exception.getMessage(), exception);
        }
    }

    static void update(Connection connection, String sql, Object... values) {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, values);
            if (statement.executeUpdate() != 1) {
                throw new IllegalArgumentException("Record no longer exists");
            }
        } catch (SQLException exception) {
            throw new PersistenceException("Change rejected: " + exception.getMessage(), exception);
        }
    }
}
