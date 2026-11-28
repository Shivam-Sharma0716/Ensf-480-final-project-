// Member 4
package flightres.business.control;

import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/** DESIGN PATTERN: Strategy (role: Concrete Strategy) — simulated credit-card payment. */
public final class CreditCardPayment extends CardPayment {
    private static final DateTimeFormatter EXPIRY = DateTimeFormatter.ofPattern("MM/yy");

    private final String cardholderName;
    private final String expiry;
    private final String cvv;

    public CreditCardPayment(String cardholderName, String cardNumber, String expiry, String cvv) {
        super(cardNumber);
        this.cardholderName = cardholderName == null ? "" : cardholderName.trim();
        this.expiry = expiry == null ? "" : expiry.trim();
        this.cvv = cvv == null ? "" : cvv.trim();
    }

    @Override
    protected void validateDetails() {
        if (cardholderName.isBlank()) {
            throw new IllegalArgumentException("Enter the cardholder name.");
        }
        YearMonth expiresIn;
        try {
            expiresIn = YearMonth.parse(expiry, EXPIRY);
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("Enter the expiry date as MM/YY.");
        }
        if (expiresIn.isBefore(YearMonth.now())) {
            throw new IllegalArgumentException("This credit card has expired.");
        }
        if (!cvv.matches("\\d{3,4}")) {
            throw new IllegalArgumentException("Enter the 3- or 4-digit CVV.");
        }
    }

    @Override
    public String getMethodName() {
        return "Credit card";
    }
}
