// Member 3
package flightres;

import java.sql.*;
import java.nio.file.*;

/** Owns one local connection. DAOs close statements/results, never this connection. */
public final class DatabaseManager implements AutoCloseable {
    private final Connection connection;

    public DatabaseManager(String path) {
        try {
            connection = DriverManager.getConnection("jdbc:sqlite:" + path);
            try (Statement statement = connection.createStatement()) {
                statement.execute("PRAGMA foreign_keys = ON");
                statement.execute("PRAGMA busy_timeout = 5000");
            }
        } catch (SQLException exception) {
            throw new PersistenceException("Cannot open database", exception);
        }
    }

    public Connection connection() {
        return connection;
    }
    /** Run once on startup; CREATE IF NOT EXISTS does not erase saved data. */
    public void initialize() {
        try (java.io.InputStream input = DatabaseManager.class.getResourceAsStream("/schema.sql")) {
            if (input == null) {
                throw new IllegalStateException("Missing schema.sql resource; rebuild the JAR");
            }
            initializeSql(new String(input.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
        } catch (java.io.IOException exception) {
            throw new PersistenceException("Cannot read schema", exception);
        }
    }

    public void initialize(Path schema) {
        try {
            initializeSql(Files.readString(schema));
        } catch (java.io.IOException exception) {
            throw new PersistenceException("Cannot read schema", exception);
        }
    }

    private void initializeSql(String script) {
        try {
            if (!connection.getAutoCommit()) {
                throw new IllegalStateException("Schema init needs an idle connection");
            }
            connection.setAutoCommit(false);
            try (Statement statement = connection.createStatement()) {
                for (String sql : splitStatements(script)) {
                    if (!sql.isBlank()) {
                        statement.execute(sql);
                    }
                }
                connection.commit();
            } catch (Exception exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (Exception exception) {
            throw new PersistenceException("Cannot initialize schema", exception);
        }
    }
    // Schema is trusted project SQL. Preserve trigger BEGIN...END blocks.
    private static java.util.List<String> splitStatements(String script) {
        java.util.List<String> statements = new java.util.ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean trigger = false;
        for (String line : script.split("\\R")) {
            if (line.stripLeading().toUpperCase().startsWith("CREATE TRIGGER")) {
                trigger = true;
            }
            current.append(line).append('\n');
            if (line.stripTrailing().endsWith(";") && (!trigger || line.stripTrailing().endsWith("END;"))) {
                statements.add(current.toString());
                current.setLength(0);
                trigger = false;
            }
        }
        if (!current.toString().isBlank()) {
            statements.add(current.toString());
        }
        return statements;
    }

    @Override public void close() {
        try {
            connection.close();
        } catch (SQLException exception) {
            throw new PersistenceException("Cannot close database", exception);
        }
    }
}
