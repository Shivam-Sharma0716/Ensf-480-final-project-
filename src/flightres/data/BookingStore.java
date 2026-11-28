// Member 2 (now returns Reservation/Payment entities instead of display text — Member 4)
package flightres.data;

import flightres.business.entity.Flight;
import flightres.business.entity.Payment;
import flightres.business.entity.Reservation;
import flightres.business.entity.ReservationStatus;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Reservation and payment persistence. Every booking, change and cancellation runs in one
 * SQLite transaction so a seat, a reservation and its payment are saved together or not at all.
 */
public final class BookingStore {
    private final Connection db;

    private static final String SELECT_RESERVATIONS = """
            SELECT r.reservation_id, r.confirmation_code, r.status, r.created_at,
                   u.username, u.first_name || ' ' || u.last_name AS customer_name,
                   f.flight_id, f.flight_number, f.airline, f.departure_time, f.arrival_time,
                   f.price, f.available_seats, route.origin, route.destination
            FROM reservations r
            JOIN users u ON u.user_id = r.customer_id
            JOIN flights f ON f.flight_id = r.flight_id
            JOIN routes route ON route.route_id = f.route_id
            """;

    // Net cents paid: SUCCEEDED rows add, REFUNDED rows subtract.
    private static final String PAID_CENTS = """
            SELECT COALESCE(SUM(
                       CASE p.status
                           WHEN 'SUCCEEDED' THEN CAST(ROUND(p.amount * 100) AS INTEGER)
                           WHEN 'REFUNDED' THEN -CAST(ROUND(p.amount * 100) AS INTEGER)
                           ELSE 0
                       END), 0)
            FROM payments p
            WHERE p.reservation_id = ?
            """;

    public BookingStore(Connection db) {
        this.db = db;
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

    public static long fareCents(Flight flight) throws SQLException {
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
    private void recordPayment(String reference, Payment payment) throws SQLException {
        BigDecimal amount = BigDecimal.valueOf(payment.getAmountCents(), 2);

        int changed = update("""
                INSERT INTO payments (
                    reservation_id, amount, status, method, recorded_at
                )
                SELECT reservation_id, ?, ?, ?, datetime('now', 'localtime')
                FROM reservations
                WHERE confirmation_code = ?
                """, amount, payment.finalStatus().name(), payment.getMethod(), reference);

        if (changed != 1) {
            throw new SQLException("Cannot find the reservation for this payment.");
        }
    }

    /** Takes a seat, saves a CONFIRMED reservation and records the charge in one transaction. */
    public Reservation book(String owner, Flight flight, Payment payment) throws SQLException {
        String reference = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        long cents = fareCents(flight);
        if (payment == null || payment.isRefund() || payment.getAmountCents() != cents) {
            throw new SQLException("Payment does not match the quoted fare.");
        }

        transaction(() -> {
            int customerId = customerId(owner);
            takeSeat(flight);

            update("""
                    INSERT INTO reservations (
                        customer_id, flight_id, status,
                        created_at, confirmation_code
                    )
                    VALUES (?, ?, 'CONFIRMED', datetime('now', 'localtime'), ?)
                    """, customerId, flight.getFlightId(), reference);

            recordPayment(reference, payment);
        });

        return find(owner, reference);
    }

    /** The customer's reservations, newest first, each with its payments. */
    public List<Reservation> history(String owner) throws SQLException {
        return load("WHERE u.username = ? AND u.role = 'CUSTOMER' ORDER BY r.reservation_id DESC", owner);
    }

    public Reservation find(String owner, String reference) throws SQLException {
        List<Reservation> found = load("WHERE u.username = ? AND u.role = 'CUSTOMER' AND r.confirmation_code = ?",
                owner, reference);
        if (found.isEmpty()) {
            throw new SQLException("Reservation not found for this customer.");
        }
        return found.get(0);
    }

    private List<Reservation> load(String where, Object... arguments) throws SQLException {
        Map<Integer, Reservation> byId = new LinkedHashMap<>();
        try (PreparedStatement statement = db.prepareStatement(SELECT_RESERVATIONS + where)) {
            for (int index = 0; index < arguments.length; index++) {
                statement.setObject(index + 1, arguments[index]);
            }
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    Flight flight = new Flight(result.getInt("flight_id"), result.getString("flight_number"),
                            result.getString("origin"), result.getString("destination"), result.getString("airline"),
                            LocalDateTime.parse(result.getString("departure_time")),
                            LocalDateTime.parse(result.getString("arrival_time")),
                            result.getDouble("price"), result.getInt("available_seats"));
                    Reservation reservation = new Reservation(result.getInt("reservation_id"),
                            result.getString("confirmation_code"), result.getString("username"),
                            result.getString("customer_name"), flight,
                            ReservationStatus.valueOf(result.getString("status")),
                            parseTimestamp(result.getString("created_at")));
                    byId.put(reservation.getReservationId(), reservation);
                }
            }
        }
        for (Reservation reservation : byId.values()) {
            loadPayments(reservation);
        }
        return new ArrayList<>(byId.values());
    }

    private void loadPayments(Reservation reservation) throws SQLException {
        try (PreparedStatement statement = db.prepareStatement("""
                SELECT payment_id, CAST(ROUND(amount * 100) AS INTEGER) AS cents, status, method, recorded_at
                FROM payments
                WHERE reservation_id = ?
                ORDER BY payment_id
                """)) {
            statement.setInt(1, reservation.getReservationId());
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    reservation.addPayment(Payment.restore(result.getInt("payment_id"), result.getLong("cents"),
                            result.getString("status"), result.getString("method"),
                            parseTimestamp(result.getString("recorded_at"))));
                }
            }
        }
    }

    private static LocalDateTime parseTimestamp(String value) {
        return value == null ? null : LocalDateTime.parse(value.replace(' ', 'T'));
    }

    private record Snapshot(int reservationId, int flightId, String status, long cents) {
    }

    private Snapshot current(String owner, String reference) throws SQLException {
        try (PreparedStatement statement = db.prepareStatement("""
                SELECT r.reservation_id, r.flight_id, r.status
                FROM reservations r
                JOIN users u ON u.user_id = r.customer_id
                WHERE u.username = ? AND u.role = 'CUSTOMER'
                  AND r.confirmation_code = ?
                """)) {
            statement.setString(1, owner);
            statement.setString(2, reference);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new SQLException("Reservation not found for this customer.");
                }
                int reservationId = result.getInt("reservation_id");
                return new Snapshot(reservationId, result.getInt("flight_id"), result.getString("status"),
                        paidCents(reservationId));
            }
        }
    }

    private long paidCents(int reservationId) throws SQLException {
        try (PreparedStatement statement = db.prepareStatement(PAID_CENTS)) {
            statement.setInt(1, reservationId);
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getLong(1);
            }
        }
    }

    /**
     * Moves the reservation to the replacement flight, or cancels it when replacement is null.
     * The adjustment is the fare-difference charge, the refund, or null when nothing is owed.
     */
    public Reservation change(String owner, Reservation old, Flight replacement, Payment adjustment)
            throws SQLException {
        String reference = old.getConfirmationCode();
        transaction(() -> {
            Snapshot current = current(owner, reference);
            if (!"CONFIRMED".equals(current.status())
                    || current.flightId() != old.getFlight().getFlightId()
                    || current.cents() != old.getAmountPaidCents()) {
                throw new SQLException(
                        "Reservation changed. Reopen booking history."
                );
            }

            boolean cancel = replacement == null;
            if (!cancel && current.flightId() == replacement.getFlightId()) {
                throw new SQLException("Choose a different flight.");
            }

            long newFare = cancel ? 0 : fareCents(replacement);
            long owed = newFare - current.cents();
            long settled = adjustment == null ? 0
                    : adjustment.isRefund() ? -adjustment.getAmountCents() : adjustment.getAmountCents();
            if (owed != settled) {
                throw new SQLException("Fare changed. Reopen booking history.");
            }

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
                    cancel ? current.flightId() : replacement.getFlightId(),
                    reference,
                    current.flightId()
            );

            if (changed != 1) {
                throw new SQLException("Reservation changed. Reopen booking history.");
            }

            releaseSeat(current.flightId());
            if (adjustment != null) {
                recordPayment(reference, adjustment);
            }
        });
        return find(owner, reference);
    }
}
