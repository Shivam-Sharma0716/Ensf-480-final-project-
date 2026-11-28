// Member 4
package flightres.business.control;

import flightres.business.entity.Payment;

/**
 * Shared behaviour of the card-based payment strategies: card-number validation and masking.
 * Subclasses add their own checks (CVV and expiry for credit, PIN for debit).
 * Part of the Strategy pattern: concrete strategies extend this class.
 */
public abstract class CardPayment implements PaymentStrategy {
    private final String cardNumber;

    protected CardPayment(String cardNumber) {
        this.cardNumber = cardNumber == null ? "" : cardNumber.replaceAll("[\\s-]", "");
    }

    @Override
    public final Payment pay(long amountCents) {
        if (amountCents <= 0) {
            throw new IllegalArgumentException("Nothing to pay.");
        }
        if (!cardNumber.matches("\\d{12,19}") || !passesLuhnCheck(cardNumber)) {
            throw new IllegalArgumentException("Enter a valid " + getMethodName().toLowerCase() + " number.");
        }
        validateDetails();
        return Payment.charge(amountCents, getMethodName() + " ****" + cardNumber.substring(cardNumber.length() - 4));
    }

    /** Method-specific checks; throw IllegalArgumentException when invalid. */
    protected abstract void validateDetails();

    /**
     * Luhn (mod 10) check-digit algorithm, H. P. Luhn, U.S. Patent 2,950,048 (1960);
     * the check used for payment card numbers in ISO/IEC 7812-1.
     */
    static boolean passesLuhnCheck(String digits) {
        int sum = 0;
        boolean doubleDigit = false;
        for (int index = digits.length() - 1; index >= 0; index--) {
            int digit = digits.charAt(index) - '0';
            if (doubleDigit) {
                digit *= 2;
                if (digit > 9) {
                    digit -= 9;
                }
            }
            sum += digit;
            doubleDigit = !doubleDigit;
        }
        return sum % 10 == 0;
    }
}
