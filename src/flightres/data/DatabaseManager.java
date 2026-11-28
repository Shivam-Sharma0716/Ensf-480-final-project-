// Member 3 (Singleton and portable start-up added by Member 4)
package flightres.data;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * DESIGN PATTERN: Singleton (role: Singleton).
 *
 * Owns the application's only database connection. BookingStore relies on SQLite
 * transactions (setAutoCommit/commit/rollback) on one shared connection, so a second
 * connection would break those transactions. The private constructor and getInstance()
 * enforce one instance instead of relying on convention.
 * DAOs close their statements and results, never this connection.
 */
public final class DatabaseManager implements AutoCloseable {
    /** Relative to the working directory; the folder is created if missing. */
    public static final String DATABASE_FILE = "database/flight_res.db";

    private static DatabaseManager instance;

    private final Connection connection;

    private DatabaseManager() {
        try {
            Path file = Path.of(DATABASE_FILE).toAbsolutePath();
            Files.createDirectories(file.getParent());
            connection = DriverManager.getConnection("jdbc:sqlite:" + file);
            try (Statement statement = connection.createStatement()) {
                statement.execute("PRAGMA foreign_keys = ON");
                statement.execute("PRAGMA busy_timeout = 5000");
            }
            initialize();
        } catch (SQLException | IOException exception) {
            throw new PersistenceException("Cannot open database", exception);
        }
    }

    /** Returns the single instance, creating and initializing it on first use. */
    public static synchronized DatabaseManager getInstance() {
        if (instance == null) {
            instance = new DatabaseManager();
        }
        return instance;
    }

    public Connection getConnection() {
        return connection;
    }

    /**
     * Runs schema.sql once on start-up; CREATE IF NOT EXISTS does not erase saved data.
     * Uses the copy packaged in the JAR, or database/schema.sql when run from source.
     */
    private void initialize() {
        try (InputStream input = DatabaseManager.class.getResourceAsStream("/schema.sql")) {
            String script;
            if (input != null) {
                script = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            } else {
                Path schema = Path.of("database/schema.sql");
                if (!Files.exists(schema)) {
                    throw new IllegalStateException("schema.sql not found; run from the project root or use the JAR");
                }
                script = Files.readString(schema);
            }
            initializeSql(script);
        } catch (IOException exception) {
            throw new PersistenceException("Cannot read schema", exception);
        }
    }

    private void initializeSql(String script) {
        try {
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
    private static List<String> splitStatements(String script) {
        List<String> statements = new ArrayList<>();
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

    @Override
    public void close() {
        try {
            connection.close();
        } catch (SQLException exception) {
            throw new PersistenceException("Cannot close database", exception);
        }
    }
}
