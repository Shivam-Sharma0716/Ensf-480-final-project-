// Member 4
package flightres.business.control;

import flightres.business.entity.Payment;

/**
 * DESIGN PATTERN: Strategy (role: Strategy interface).
 *
 * A family of interchangeable simulated payment methods. BookingController (the Context)
 * holds a PaymentStrategy, receives it through setPaymentStrategy(), and calls pay()
 * without knowing which method the customer chose. A new method (e.g. gift card) is a new
 * class implementing this interface; BookingController does not change.
 */
public interface PaymentStrategy {
    /**
     * Validates this method's details and returns a PENDING charge for the amount.
     * @throws IllegalArgumentException if the details are invalid
     */
    Payment pay(long amountCents);

    /** Short label shown to the user, e.g. "Credit card". */
    String getMethodName();
}
