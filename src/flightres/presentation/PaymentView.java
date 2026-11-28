// Member 4
package flightres.presentation;

import flightres.business.control.CreditCardPayment;
import flightres.business.control.DebitCardPayment;
import flightres.business.control.PaymentStrategy;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Window;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JRadioButton;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

/**
 * Simulated payment form. The customer chooses credit or debit and enters that method's
 * details; the form turns them into the matching PaymentStrategy and hands it to the
 * booking action. No real payment is processed.
 */
public final class PaymentView extends JDialog {
    /** What to do with the chosen strategy, e.g. book a flight or pay a fare difference. */
    public interface PaymentAction {
        void submit(PaymentStrategy strategy);
    }

    private static final String CREDIT = "credit";
    private static final String DEBIT = "debit";

    private final PaymentAction action;
    private final JRadioButton creditButton = new JRadioButton("Credit card", true);
    private final JRadioButton debitButton = new JRadioButton("Debit card");
    private final JTextField cardholderField = new JTextField(18);
    private final JTextField creditNumberField = new JTextField(18);
    private final JTextField expiryField = new JTextField(5);
    private final JPasswordField cvvField = new JPasswordField(4);
    private final JTextField debitNumberField = new JTextField(18);
    private final JPasswordField pinField = new JPasswordField(4);
    private final JLabel errorLabel = new JLabel(" ", SwingConstants.CENTER);
    private boolean completed;

    public PaymentView(Window owner, String summary, long amountCents, PaymentAction action) {
        super(owner, "Simulated Payment", ModalityType.APPLICATION_MODAL);
        this.action = action;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));

        JLabel heading = new JLabel("<html><b>" + summary + "</b><br>Amount due: $"
            + String.format("%.2f", amountCents / 100.0) + "</html>");
        heading.setFont(heading.getFont().deriveFont(Font.PLAIN, 14f));
        root.add(heading, BorderLayout.NORTH);

        CardLayout cards = new CardLayout();
        JPanel details = new JPanel(cards);
        details.add(creditPanel(), CREDIT);
        details.add(debitPanel(), DEBIT);

        ButtonGroup methods = new ButtonGroup();
        methods.add(creditButton);
        methods.add(debitButton);
        creditButton.addActionListener(event -> cards.show(details, CREDIT));
        debitButton.addActionListener(event -> cards.show(details, DEBIT));
        JPanel methodRow = new JPanel();
        methodRow.add(new JLabel("Pay with:"));
        methodRow.add(creditButton);
        methodRow.add(debitButton);

        JPanel center = new JPanel(new BorderLayout(5, 5));
        center.add(methodRow, BorderLayout.NORTH);
        center.add(details, BorderLayout.CENTER);
        root.add(center, BorderLayout.CENTER);

        JButton payButton = new JButton("Pay $" + String.format("%.2f", amountCents / 100.0));
        JButton cancelButton = new JButton("Cancel");
        payButton.addActionListener(event -> submitPayment());
        cancelButton.addActionListener(event -> dispose());
        errorLabel.setForeground(Color.RED);
        JPanel south = new JPanel(new BorderLayout());
        south.add(errorLabel, BorderLayout.NORTH);
        JPanel buttons = new JPanel();
        buttons.add(payButton);
        buttons.add(cancelButton);
        south.add(buttons, BorderLayout.CENTER);
        JLabel note = new JLabel("Simulation only - test credit 4111 1111 1111 1111, test debit 4000 0000 0000 0002",
            SwingConstants.CENTER);
        note.setFont(note.getFont().deriveFont(Font.PLAIN, 10f));
        south.add(note, BorderLayout.SOUTH);
        root.add(south, BorderLayout.SOUTH);

        setContentPane(root);
        getRootPane().setDefaultButton(payButton);
        pack();
        setLocationRelativeTo(owner);
    }

    private JPanel creditPanel() {
        JPanel panel = new JPanel(new GridLayout(0, 2, 8, 8));
        panel.add(new JLabel("Cardholder name:"));
        panel.add(cardholderField);
        panel.add(new JLabel("Card number:"));
        panel.add(creditNumberField);
        panel.add(new JLabel("Expiry (MM/YY):"));
        panel.add(expiryField);
        panel.add(new JLabel("CVV:"));
        panel.add(cvvField);
        return panel;
    }

    private JPanel debitPanel() {
        JPanel panel = new JPanel(new GridLayout(0, 2, 8, 8));
        panel.add(new JLabel("Card number:"));
        panel.add(debitNumberField);
        panel.add(new JLabel("PIN:"));
        panel.add(pinField);
        panel.add(new JLabel(" "));
        panel.add(new JLabel(" "));
        panel.add(new JLabel(" "));
        panel.add(new JLabel(" "));
        return panel;
    }

    /** Builds the strategy for the selected method; returns true only if the action succeeded. */
    public boolean displayPaymentForm() {
        setVisible(true);
        return completed;
    }

    private void submitPayment() {
        PaymentStrategy strategy = creditButton.isSelected()
            ? new CreditCardPayment(cardholderField.getText(), creditNumberField.getText(), expiryField.getText(),
                new String(cvvField.getPassword()))
            : new DebitCardPayment(debitNumberField.getText(), new String(pinField.getPassword()));
        try {
            action.submit(strategy);
            completed = true;
            dispose();
        } catch (IllegalArgumentException exception) {
            // Invalid details: keep the form open so the user can correct them.
            errorLabel.setText(exception.getMessage());
        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(), "Payment not completed",
                JOptionPane.ERROR_MESSAGE);
            dispose();
        }
    }
}
