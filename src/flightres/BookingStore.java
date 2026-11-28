// Member 2 
package flightres;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

final class BookingStore {
    private final Connection db;

    private static final String SELECT_ENTRIES = """
            SELECT r.confirmation_code AS reference,
                   r.flight_id,
                   r.status,
                   f.flight_number || ' | ' || route.origin || ' to ' ||
                   route.destination || ' | ' || f.departure_time AS flight_label,
                   COALESCE((
                       SELECT SUM(
                           CASE p.status
                               WHEN 'SUCCEEDED' THEN CAST(ROUND(p.amount * 100) AS INTEGER)
                               WHEN 'REFUNDED' THEN -CAST(ROUND(p.amount * 100) AS INTEGER)
                               ELSE 0
                           END
                       )
                       FROM payments p
                       WHERE p.reservation_id = r.reservation_id
                   ), 0) AS fare_cents
            FROM reservations r
            JOIN users u ON u.user_id = r.customer_id
            JOIN flights f ON f.flight_id = r.flight_id
            JOIN routes route ON route.route_id = f.route_id
            """;

    BookingStore(Connection db) {
        this.db = db;
    }

    // DatabaseManager initializes schema.sql first. Do not create competing tables.
    void initialize() throws SQLException {
        if (!db.getAutoCommit()) {
            throw new SQLException("Initialize the booking store outside a transaction.");
        }

        try (Statement statement = db.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
        }

        // Validate the shared columns before a customer attempts a booking.
        try (PreparedStatement statement = db.prepareStatement("""
                SELECT r.reservation_id, r.customer_id, r.flight_id, r.status,
                       r.created_at, r.confirmation_code,
                       p.payment_id, p.amount, p.status, p.method, p.recorded_at
                FROM reservations r
                LEFT JOIN payments p ON p.reservation_id = r.reservation_id
                WHERE 1 = 0
                """);
             ResultSet ignored = statement.executeQuery()) {
            // Successful execution confirms that the shared tables are present.
        }
    }

    private int update(String sql, Object... arguments) throws SQLException {
        try (PreparedStatement statement = db.prepareStatement(sql)) {
            for (int index = 0; index < arguments.length; index++) {
                statement.setObject(index + 1, arguments[index]);
            }
            return statement.executeUpdate();
        }
    }

    private interface Work {
        void run() throws SQLException;
    }

    private void transaction(Work work) throws SQLException {
        if (!db.getAutoCommit()) {
            throw new SQLException("Another transaction is active.");
        }

        db.setAutoCommit(false);
        try {
            work.run();
            db.commit();
        } catch (SQLException | RuntimeException exception) {
            try {
                db.rollback();
            } catch (SQLException rollbackError) {
                exception.addSuppressed(rollbackError);
            }
            throw exception;
        } finally {
            db.setAutoCommit(true);
        }
    }

    private int customerId(String username) throws SQLException {
        try (PreparedStatement statement = db.prepareStatement("""
                SELECT user_id
                FROM users
                WHERE username = ? AND role = 'CUSTOMER'
                """)) {
            statement.setString(1, username);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new SQLException("Choose an existing customer account.");
                }
                return result.getInt("user_id");
            }
        }
    }

    private long fareCents(Flight flight) throws SQLException {
        if (flight == null || !Double.isFinite(flight.getPrice())
                || flight.getPrice() < 0) {
            throw new SQLException("The flight has an invalid fare.");
        }
        return Math.round(flight.getPrice() * 100);
    }

    private void takeSeat(Flight flight) throws SQLException {
        int changed = update("""
                UPDATE flights
                SET available_seats = available_seats - 1
                WHERE flight_id = ?
                  AND available_seats > 0
                  AND status = 'SCHEDULED'
                  AND datetime(departure_time) > datetime('now', 'localtime')
                  AND ROUND(price * 100) = ?
                """, flight.getFlightId(), fareCents(flight));

        if (changed != 1) {
            throw new SQLException(
                    "Flight unavailable or fare changed. Search again."
            );
        }
    }

    private void releaseSeat(int flightId) throws SQLException {
        int changed = update("""
                UPDATE flights
                SET available_seats = available_seats + 1
                WHERE flight_id = ?
                """, flightId);

        if (changed != 1) {
            throw new SQLException("Original flight missing. Check the schedule.");
        }
    }

    // Each refund is a new positive-amount REFUNDED row, not an edit of the sale.
    private void recordPayment(String reference, long signedCents, String method)
            throws SQLException {
        BigDecimal amount = BigDecimal.valueOf(signedCents, 2).abs();
        String status = signedCents < 0 ? "REFUNDED" : "SUCCEEDED";

        int changed = update("""
                INSERT INTO payments (
                    reservation_id, amount, status, method, recorded_at
                )
                SELECT reservation_id, ?, ?, ?, CURRENT_TIMESTAMP
                FROM reservations
                WHERE confirmation_code = ?
                """, amount, status, method, reference);

        if (changed != 1) {
            throw new SQLException("Cannot find the reservation for this payment.");
        }
    }

    String book(String owner, Flight flight, String method) throws SQLException {
        String reference = UUID.randomUUID().toString();
        long cents = fareCents(flight);

        transaction(() -> {
            int customerId = customerId(owner);
            takeSeat(flight);

            update("""
                    INSERT INTO reservations (
                        customer_id, flight_id, status,
                        created_at, confirmation_code
                    )
                    VALUES (?, ?, 'CONFIRMED', CURRENT_TIMESTAMP, ?)
                    """, customerId, flight.getFlightId(), reference);

            recordPayment(reference, cents, method);
        });

        return reference;
    }

    static final class Entry {
        final String ref;
        final String label;
        final String status;
        final int flightId;
        final long cents;

        Entry(ResultSet result) throws SQLException {
            ref = result.getString("reference");
            label = result.getString("flight_label");
            status = result.getString("status");
            flightId = result.getInt("flight_id");
            cents = result.getLong("fare_cents");
        }

        @Override
        public String toString() {
            return String.format(
                    "%s | %s | $%.2f | %s",
                    label, status, cents / 100.0, ref
            );
        }
    }

    List<Entry> history(String owner) throws SQLException {
        List<Entry> entries = new ArrayList<>();
        String sql = SELECT_ENTRIES + """
                WHERE u.username = ? AND u.role = 'CUSTOMER'
                ORDER BY r.reservation_id DESC
                """;

        try (PreparedStatement statement = db.prepareStatement(sql)) {
            statement.setString(1, owner);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    entries.add(new Entry(result));
                }
            }
        }

        return entries;
    }

    private Entry currentEntry(String owner, String reference)
            throws SQLException {
        String sql = SELECT_ENTRIES + """
                WHERE u.username = ? AND u.role = 'CUSTOMER'
                  AND r.confirmation_code = ?
                """;

        try (PreparedStatement statement = db.prepareStatement(sql)) {
            statement.setString(1, owner);
            statement.setString(2, reference);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new SQLException("Reservation not found for this customer.");
                }
                return new Entry(result);
            }
        }
    }

    void change(String owner, Entry old, Flight replacement, String method)
            throws SQLException {
        transaction(() -> {
            Entry current = currentEntry(owner, old.ref);
            if (!"CONFIRMED".equals(current.status)
                    || current.flightId != old.flightId
                    || current.cents != old.cents) {
                throw new SQLException(
                        "Reservation changed. Reopen booking history."
                );
            }

            boolean cancel = replacement == null;
            if (!cancel && current.flightId == replacement.getFlightId()) {
                throw new SQLException("Choose a different flight.");
            }

            long newFare = cancel ? 0 : fareCents(replacement);
            if (!cancel) {
                takeSeat(replacement);
            }

            int changed = update("""
                    UPDATE reservations
                    SET status = ?, flight_id = ?
                    WHERE confirmation_code = ?
                      AND status = 'CONFIRMED'
                      AND flight_id = ?
                    """,
                    cancel ? "CANCELLED" : "CONFIRMED",
                    cancel ? current.flightId : replacement.getFlightId(),
                    current.ref,
                    current.flightId
            );

            if (changed != 1) {
                throw new SQLException("Reservation changed. Reopen booking history.");
            }

            releaseSeat(current.flightId);
            recordPayment(current.ref, newFare - current.cents, method);
        });
    }
}
