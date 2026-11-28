// Member 4
package flightres.presentation;

import flightres.business.entity.Flight;
import flightres.business.entity.Reservation;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** Booking confirmation: the generated record of a reservation and its payment. */
public final class BookingConfirmationView extends JFrame {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final Reservation reservation;
    private final String heading;

    public BookingConfirmationView(Reservation reservation, String heading) {
        super("Booking Confirmation");
        this.reservation = reservation;
        this.heading = heading;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(460, 470);
        setLocationRelativeTo(null);
    }

    public void displayConfirmation() {
        Flight flight = reservation.getFlight();
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));

        JLabel title = new JLabel("<html><center>" + heading + "<br><span style='font-size:18px'>"
            + reservation.getConfirmationCode() + "</span></center></html>", SwingConstants.CENTER);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 14f));
        root.add(title, BorderLayout.NORTH);

        JPanel info = new JPanel(new GridLayout(0, 2, 8, 6));
        addRow(info, "Status:", reservation.getStatus().toString());
        addRow(info, "Passenger:", reservation.getCustomerName() + " (" + reservation.getCustomerUsername() + ")");
        addRow(info, "Flight:", flight.getFlightNumber() + " - " + flight.getAirline());
        addRow(info, "Route:", flight.getOrigin() + " to " + flight.getDestination());
        addRow(info, "Departure:", flight.getDepartureTime().format(TIME));
        addRow(info, "Arrival:", flight.getArrivalTime().format(TIME));
        addRow(info, "Booked on:", reservation.getCreatedAt() == null ? "-" : reservation.getCreatedAt().format(TIME));
        addRow(info, "Amount paid:", String.format("$%.2f", reservation.getAmountPaidCents() / 100.0));
        addRow(info, "Payment method:", reservation.getPaymentMethod());
        root.add(info, BorderLayout.CENTER);

        JButton close = new JButton("Close");
        close.addActionListener(event -> dispose());
        JPanel buttons = new JPanel();
        buttons.add(close);
        root.add(buttons, BorderLayout.SOUTH);

        setContentPane(root);
        setVisible(true);
    }

    private void addRow(JPanel panel, String label, String value) {
        JLabel labelComponent = new JLabel(label);
        labelComponent.setFont(labelComponent.getFont().deriveFont(Font.BOLD));
        panel.add(labelComponent);
        panel.add(new JLabel(value));
    }
}
