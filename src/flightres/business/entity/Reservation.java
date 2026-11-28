// Member 4 (replaces BookingStore.Entry, which held display text only)
package flightres.business.entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A customer's booking on one Flight, identified by its confirmation code.
 * A reservation keeps its code when it moves to another flight, and it stays in the
 * booking history after cancellation. Its payments record every charge and refund.
 */
public final class Reservation {
    private final int reservationId;
    private final String confirmationCode;
    private final String customerUsername;
    private final String customerName;
    private final Flight flight;
    private final ReservationStatus status;
    private final LocalDateTime createdAt;
    private final List<Payment> payments = new ArrayList<>();

    public Reservation(int reservationId, String confirmationCode, String customerUsername, String customerName,
            Flight flight, ReservationStatus status, LocalDateTime createdAt) {
        this.reservationId = reservationId;
        this.confirmationCode = confirmationCode;
        this.customerUsername = customerUsername;
        this.customerName = customerName;
        this.flight = flight;
        this.status = status;
        this.createdAt = createdAt;
    }

    public void addPayment(Payment payment) {
        payments.add(payment);
    }

    /** Net amount the customer has paid: charges minus refunds. */
    public long getAmountPaidCents() {
        long total = 0;
        for (Payment payment : payments) {
            total += payment.getSignedCents();
        }
        return total;
    }

    /** Method of the most recent successful charge, shown on the confirmation. */
    public String getPaymentMethod() {
        for (int index = payments.size() - 1; index >= 0; index--) {
            Payment payment = payments.get(index);
            if (payment.getStatus() == PaymentStatus.SUCCEEDED) {
                return payment.getMethod();
            }
        }
        return "None";
    }

    /** Only a confirmed reservation whose flight has not departed can change or cancel. */
    public boolean isModifiable() {
        return status == ReservationStatus.CONFIRMED && flight.getDepartureTime().isAfter(LocalDateTime.now());
    }

    public void ensureModifiable() {
        if (status != ReservationStatus.CONFIRMED) {
            throw new IllegalStateException("Only confirmed reservations can be changed or cancelled.");
        }
        if (!flight.getDepartureTime().isAfter(LocalDateTime.now())) {
            throw new IllegalStateException("This flight has already departed.");
        }
    }

    public int getReservationId() {
        return reservationId;
    }

    public String getConfirmationCode() {
        return confirmationCode;
    }

    public String getCustomerUsername() {
        return customerUsername;
    }

    public String getCustomerName() {
        return customerName;
    }

    public Flight getFlight() {
        return flight;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public List<Payment> getPayments() {
        return Collections.unmodifiableList(payments);
    }

    @Override
    public String toString() {
        return String.format("%s | %s to %s | %s | %s | $%.2f | %s",
            flight.getFlightNumber(), flight.getOrigin(), flight.getDestination(),
            flight.getDepartureTime().toString().replace('T', ' '), status,
            getAmountPaidCents() / 100.0, confirmationCode);
    }
}
