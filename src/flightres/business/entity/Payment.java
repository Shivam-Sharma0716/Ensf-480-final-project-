// Member 4 (replaces the payment rows that previously existed only in SQL)
package flightres.business.entity;

import java.time.LocalDateTime;

/**
 * A simulated payment or refund attached to a Reservation.
 * Charges are created by a PaymentStrategy; refunds are created by the BookingController.
 * Amounts are stored in cents to avoid floating-point rounding.
 */
public final class Payment {
    private Integer paymentId;
    private final long amountCents;
    private final String method;
    private final boolean refund;
    private PaymentStatus status;
    private LocalDateTime recordedAt;

    private Payment(Integer paymentId, long amountCents, String method, boolean refund,
            PaymentStatus status, LocalDateTime recordedAt) {
        if (amountCents < 0) {
            throw new IllegalArgumentException("Payment amount cannot be negative");
        }
        if (method == null || method.isBlank()) {
            throw new IllegalArgumentException("Payment method is required");
        }
        this.paymentId = paymentId;
        this.amountCents = amountCents;
        this.method = method;
        this.refund = refund;
        this.status = status;
        this.recordedAt = recordedAt;
    }

    /** A new charge awaiting the booking transaction (state PENDING). */
    public static Payment charge(long amountCents, String method) {
        return new Payment(null, amountCents, method, false, PaymentStatus.PENDING, null);
    }

    /** A new refund awaiting the booking transaction (state PENDING). */
    public static Payment refund(long amountCents, String method) {
        return new Payment(null, amountCents, method, true, PaymentStatus.PENDING, null);
    }

    /** Data-layer reconstruction of a saved payment row (used by BookingStore). */
    public static Payment restore(int paymentId, long amountCents, String status, String method,
            LocalDateTime recordedAt) {
        PaymentStatus saved = PaymentStatus.valueOf(status);
        return new Payment(paymentId, amountCents, method, saved == PaymentStatus.REFUNDED, saved, recordedAt);
    }

    /** PENDING -> SUCCEEDED (charge) or REFUNDED (refund), after the transaction commits. */
    public void complete() {
        requirePending();
        status = finalStatus();
        recordedAt = LocalDateTime.now();
    }

    /** PENDING -> FAILED, after the transaction rolls back. */
    public void fail() {
        requirePending();
        status = PaymentStatus.FAILED;
    }

    /** The status this payment is saved with when its transaction commits. */
    public PaymentStatus finalStatus() {
        return refund ? PaymentStatus.REFUNDED : PaymentStatus.SUCCEEDED;
    }

    /** Positive for money received, negative for money returned, zero unless completed. */
    public long getSignedCents() {
        return switch (status) {
            case SUCCEEDED -> amountCents;
            case REFUNDED -> -amountCents;
            default -> 0;
        };
    }

    private void requirePending() {
        if (status != PaymentStatus.PENDING) {
            throw new IllegalStateException("Payment is already " + status);
        }
    }

    public Integer getPaymentId() {
        return paymentId;
    }

    public long getAmountCents() {
        return amountCents;
    }

    public String getMethod() {
        return method;
    }

    public boolean isRefund() {
        return refund;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public LocalDateTime getRecordedAt() {
        return recordedAt;
    }

    @Override
    public String toString() {
        return String.format("%s $%.2f %s (%s)", refund ? "Refund" : "Charge", amountCents / 100.0, method, status);
    }
}
