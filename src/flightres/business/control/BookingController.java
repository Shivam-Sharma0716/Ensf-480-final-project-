// Member 2 (popups moved to the presentation layer; Strategy context added — Member 4)
package flightres.business.control;

import flightres.business.entity.Flight;
import flightres.business.entity.Payment;
import flightres.business.entity.Reservation;
import flightres.business.entity.SearchCriteria;
import flightres.business.entity.User;
import flightres.data.BookingStore;
import flightres.data.FlightDAO;
import flightres.data.UserDAO;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Make, change and cancel reservations, and simulated payment.
 *
 * DESIGN PATTERN: Strategy (role: Context). Holds a PaymentStrategy set by the view
 * through setPaymentStrategy() and uses it in processPayment() without knowing whether
 * it is a credit or a debit card.
 *
 * A customer books for themselves. An agent books, views, changes and cancels on behalf
 * of a customer, identified by username.
 */
public final class BookingController {
    private final BookingStore store;
    private final User session;
    private final FlightDAO flights;
    private final UserDAO users;
    private PaymentStrategy paymentStrategy;
    private boolean active = true;

    public BookingController(BookingStore store, User session, FlightDAO flights, UserDAO users) {
        this.store = store;
        this.session = session;
        this.flights = flights;
        this.users = users;
    }

    public void closeSession() {
        active = false;
    }

    /** True for agents, who must say which customer they are serving. */
    public boolean requiresCustomerSelection() {
        return "AGENT".equals(session.getRole());
    }

    /** Returns the customer username this session may act for, or throws if not allowed. */
    public String resolveCustomer(String requestedUsername) {
        ensureActive();
        if ("CUSTOMER".equals(session.getRole())) {
            return session.getUsername();
        }
        if (!"AGENT".equals(session.getRole())) {
            throw new SecurityException("Only customers and agents can manage bookings.");
        }
        String name = requestedUsername == null ? "" : requestedUsername.trim();
        if (users.findByUsernameAndRole(name, "CUSTOMER") == null) {
            throw new IllegalArgumentException("Customer account not found: " + name);
        }
        return name;
    }

    // ---- Strategy context ----

    public void setPaymentStrategy(PaymentStrategy strategy) {
        this.paymentStrategy = strategy;
    }

    /** Runs the chosen strategy; the strategy is cleared so card details are not reused. */
    private Payment processPayment(long amountCents) {
        if (paymentStrategy == null) {
            throw new IllegalStateException("Choose a payment method first.");
        }
        try {
            return paymentStrategy.pay(amountCents);
        } finally {
            paymentStrategy = null;
        }
    }

    // ---- Make reservation ----

    /** Charges the fare with the selected payment strategy and saves a confirmed reservation. */
    public Reservation startBooking(Flight flight, String customerUsername) {
        String owner = resolveCustomer(customerUsername);
        if (flight == null) {
            throw new IllegalArgumentException("Select a flight first.");
        }
        Payment payment = processPayment(fareCents(flight));
        try {
            Reservation reservation = store.book(owner, flight, payment);
            payment.complete();
            return reservation;
        } catch (SQLException exception) {
            payment.fail();
            throw new IllegalStateException(exception.getMessage(), exception);
        }
    }

    // ---- Booking history ----

    public List<Reservation> history(String customerUsername) {
        String owner = resolveCustomer(customerUsername);
        try {
            return store.history(owner);
        } catch (SQLException exception) {
            throw new IllegalStateException(exception.getMessage(), exception);
        }
    }

    // ---- Change reservation ----

    /** Upcoming flights on the same route that the reservation can move to. */
    public List<Flight> findAlternativeFlights(Reservation reservation) {
        Flight current = reservation.getFlight();
        List<Flight> alternatives = new ArrayList<>();
        for (Flight flight : flights.findFlights(
            new SearchCriteria(current.getOrigin(), current.getDestination(), null, null))) {
            if (flight.getFlightId() != current.getFlightId()) {
                alternatives.add(flight);
            }
        }
        return alternatives;
    }

    /** Positive: the customer pays the difference. Negative: the difference is refunded. */
    public long fareDifferenceCents(Reservation reservation, Flight replacement) {
        return fareCents(replacement) - reservation.getAmountPaidCents();
    }

    /**
     * Moves the reservation to another flight, keeping its confirmation code.
     * A higher fare is charged with the selected payment strategy; a lower fare is refunded.
     */
    public Reservation changeReservation(String customerUsername, Reservation reservation, Flight replacement) {
        String owner = resolveCustomer(customerUsername);
        reservation.ensureModifiable();
        if (replacement == null) {
            throw new IllegalArgumentException("Choose a replacement flight.");
        }
        long difference = fareDifferenceCents(reservation, replacement);
        Payment adjustment = difference > 0 ? processPayment(difference)
            : difference < 0 ? Payment.refund(-difference, "Refund of fare difference") : null;
        return save(owner, reservation, replacement, adjustment);
    }

    // ---- Cancel reservation ----

    /** Cancels the reservation, returns its seat and refunds everything paid. */
    public Reservation cancelReservation(String customerUsername, Reservation reservation) {
        String owner = resolveCustomer(customerUsername);
        reservation.ensureModifiable();
        long paid = reservation.getAmountPaidCents();
        Payment refund = paid > 0 ? Payment.refund(paid, "Refund to " + reservation.getPaymentMethod()) : null;
        return save(owner, reservation, null, refund);
    }

    private Reservation save(String owner, Reservation reservation, Flight replacement, Payment adjustment) {
        try {
            Reservation updated = store.change(owner, reservation, replacement, adjustment);
            if (adjustment != null) {
                adjustment.complete();
            }
            return updated;
        } catch (SQLException exception) {
            if (adjustment != null) {
                adjustment.fail();
            }
            throw new IllegalStateException(exception.getMessage(), exception);
        }
    }

    private static long fareCents(Flight flight) {
        try {
            return BookingStore.fareCents(flight);
        } catch (SQLException exception) {
            throw new IllegalArgumentException(exception.getMessage(), exception);
        }
    }

    private void ensureActive() {
        if (!active) {
            throw new IllegalStateException("Session ended. Please sign in again.");
        }
    }
}
