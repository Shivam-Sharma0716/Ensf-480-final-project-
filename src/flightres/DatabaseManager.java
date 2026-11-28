package flightres;
import java.sql.*;
import java.nio.file.*;
/** Owns one local connection. DAOs close statements/results, never this connection. */
public final class DatabaseManager implements AutoCloseable {
    private final Connection connection;
    public DatabaseManager(String path) {
        try {
            connection = DriverManager.getConnection("jdbc:sqlite:" + path);
            try (Statement s = connection.createStatement()) {
                s.execute("PRAGMA foreign_keys = ON");
                s.execute("PRAGMA busy_timeout = 5000");
            }
        } catch (SQLException e) { throw new PersistenceException("Cannot open database", e); }
    }
    public Connection connection() { return connection; }
    /** Run once on startup; CREATE IF NOT EXISTS does not erase saved data. */
    public void initialize() {
        try (java.io.InputStream in=DatabaseManager.class.getResourceAsStream("/schema.sql")) {
            if(in==null) throw new IllegalStateException("Missing schema.sql resource; rebuild the JAR");
            initializeSql(new String(in.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8));
        } catch(java.io.IOException e) { throw new PersistenceException("Cannot read schema",e); }
    }
    public void initialize(Path schema) {
        try { initializeSql(Files.readString(schema)); }
        catch(java.io.IOException e) { throw new PersistenceException("Cannot read schema",e); }
    }
    private void initializeSql(String script) {
        try {
            if (!connection.getAutoCommit()) throw new IllegalStateException("Schema init needs an idle connection");
            connection.setAutoCommit(false);
            try (Statement s = connection.createStatement()) {
                for (String sql : splitStatements(script)) {
                    if (!sql.isBlank()) s.execute(sql);
                }
                connection.commit();
            } catch (Exception e) { connection.rollback(); throw e; }
            finally { connection.setAutoCommit(true); }
        } catch (Exception e) { throw new PersistenceException("Cannot initialize schema", e); }
    }
    // Schema is trusted project SQL. Preserve trigger BEGIN...END blocks.
    private static java.util.List<String> splitStatements(String script) {
        java.util.List<String> out = new java.util.ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean trigger = false;
        for (String line : script.split("\\R")) {
            if (line.stripLeading().toUpperCase().startsWith("CREATE TRIGGER")) trigger = true;
            current.append(line).append('\n');
            if (line.stripTrailing().endsWith(";") && (!trigger || line.stripTrailing().endsWith("END;"))) {
                out.add(current.toString()); current.setLength(0); trigger = false;
            }
        }
        if (!current.toString().isBlank()) out.add(current.toString());
        return out;
    }
    @Override public void close() {
        try { connection.close(); } catch (SQLException e) { throw new PersistenceException("Cannot close database", e); }
    }
}
