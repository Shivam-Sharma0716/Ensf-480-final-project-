// Member 4
package flightres.business.entity;

/**
 * States of a Reservation object (see the Reservation state transition diagram).
 * CONFIRMED is entered when a booking commits; a confirmed reservation may change
 * flight (staying CONFIRMED) or be cancelled. CANCELLED is final.
 */
public enum ReservationStatus {
    CONFIRMED,
    CANCELLED
}
