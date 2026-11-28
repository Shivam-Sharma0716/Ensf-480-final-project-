// Member 4
package flightres.business.entity;

/**
 * States of a simulated Payment (see the Payment state transition diagram).
 * A payment starts PENDING once a payment strategy has validated its details.
 * A charge ends SUCCEEDED when the booking transaction commits; a refund ends REFUNDED.
 * Either ends FAILED if the transaction rolls back.
 * The values match the CHECK constraint on payments.status in schema.sql.
 */
public enum PaymentStatus {
    PENDING,
    SUCCEEDED,
    FAILED,
    REFUNDED
}
