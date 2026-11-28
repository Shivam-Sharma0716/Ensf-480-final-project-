// Member 4
package flightres.business.control;

/** DESIGN PATTERN: Strategy (role: Concrete Strategy) — simulated debit-card payment. */
public final class DebitCardPayment extends CardPayment {
    private final String pin;

    public DebitCardPayment(String cardNumber, String pin) {
        super(cardNumber);
        this.pin = pin == null ? "" : pin.trim();
    }

    @Override
    protected void validateDetails() {
        if (!pin.matches("\\d{4}")) {
            throw new IllegalArgumentException("Enter your 4-digit PIN.");
        }
    }

    @Override
    public String getMethodName() {
        return "Debit card";
    }
}
