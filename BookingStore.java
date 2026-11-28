package flightres;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

final class BookingStore {
    private final Connection db;

    BookingStore(Connection db) { this.db = db; }

    void initialize() throws SQLException {
        try (Statement s = db.createStatement()) {
            s.executeUpdate("CREATE TABLE IF NOT EXISTS reservations (reference TEXT PRIMARY KEY, owner TEXT NOT NULL, flight_id INTEGER NOT NULL, flight_label TEXT NOT NULL, fare_cents INTEGER NOT NULL, status TEXT NOT NULL)");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS booking_payments (id INTEGER PRIMARY KEY, reference TEXT NOT NULL REFERENCES reservations(reference), cents INTEGER NOT NULL, method TEXT NOT NULL, kind TEXT NOT NULL, created TEXT DEFAULT CURRENT_TIMESTAMP)");
        }
    }

    private int update(String sql, Object... args) throws SQLException {
        try (PreparedStatement p = db.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) p.setObject(i + 1, args[i]);
            return p.executeUpdate();
        }
    }

    private interface Work { void run() throws SQLException; }

    private void transaction(Work work) throws SQLException {
        if (!db.getAutoCommit()) throw new SQLException("Another transaction is active.");
        db.setAutoCommit(false);
        try {
            work.run();
            db.commit();
        } catch (SQLException | RuntimeException ex) {
            db.rollback();
            throw ex;
        } finally {
            db.setAutoCommit(true);
        }
    }

    private void takeSeat(Flight flight) throws SQLException {
        int count = update("UPDATE flights SET available_seats=available_seats-1 WHERE flight_id=? AND available_seats>0 AND ROUND(price*100)=?",
                flight.getFlightId(), Math.round(flight.getPrice()*100));
        if (count != 1) throw new SQLException("Flight unavailable or fare changed. Search again.");
    }

    private void releaseSeat(int id) throws SQLException {
        if (update("UPDATE flights SET available_seats=available_seats+1 WHERE flight_id=?", id) != 1)
            throw new SQLException("Original flight missing. Check the flight schedule.");
    }

    private static String label(Flight f) {
        return f.getFlightNumber()+" | "+f.getOrigin()+" to "+f.getDestination()+" | "+f.getDepartureTime();
    }

    private void payment(String ref, long cents, String method, String kind) throws SQLException {
        update("INSERT INTO booking_payments(reference,cents,method,kind) VALUES(?,?,?,?)", ref,cents,method,kind);
    }

    String book(String owner, Flight f, String method) throws SQLException {
        String ref = UUID.randomUUID().toString();
        long cents = Math.round(f.getPrice()*100);
        transaction(() -> {
            takeSeat(f);
            update("INSERT INTO reservations VALUES(?,?,?,?,?,'CONFIRMED')",ref,owner,f.getFlightId(),label(f),cents);
            payment(ref,cents,method,"SALE");
        });
        return ref;
    }

    static final class Entry {
        final String ref, label, status;
        final int flightId;
        final long cents;
        Entry(ResultSet r) throws SQLException {
            ref=r.getString("reference"); label=r.getString("flight_label");
            status=r.getString("status"); flightId=r.getInt("flight_id"); cents=r.getLong("fare_cents");
        }
        public String toString() {
            return String.format("%s | %s | $%.2f | %s",label,status,cents/100.0,ref);
        }
    }

    List<Entry> history(String owner) throws SQLException {
        List<Entry> result = new ArrayList<>();
        try (PreparedStatement p = db.prepareStatement("SELECT * FROM reservations WHERE owner=? ORDER BY rowid DESC")) {
            p.setString(1,owner);
            try (ResultSet r=p.executeQuery()) { while(r.next()) result.add(new Entry(r)); }
        }
        return result;
    }

    void change(String owner, Entry old, Flight replacement, String method) throws SQLException {
        transaction(() -> {
            boolean cancel = replacement == null;
            if (!cancel && old.flightId == replacement.getFlightId()) throw new SQLException("Choose a different flight.");
            long newFare = cancel ? 0 : Math.round(replacement.getPrice()*100);
            int changed = update("UPDATE reservations SET status=?, flight_id=?, flight_label=?, fare_cents=? WHERE reference=? AND owner=? AND status='CONFIRMED' AND flight_id=? AND fare_cents=?",
                cancel ? "CANCELLED" : "CONFIRMED", cancel ? old.flightId : replacement.getFlightId(),
                cancel ? old.label : label(replacement),cancel ? old.cents : newFare,old.ref,owner,old.flightId,old.cents);
            if (changed != 1) throw new SQLException("Reservation changed. Reopen booking history.");
            if (!cancel) takeSeat(replacement);
            releaseSeat(old.flightId);
            payment(old.ref,newFare-old.cents,method,cancel ? "REFUND" : "FARE ADJUSTMENT");
        });
    }
}
