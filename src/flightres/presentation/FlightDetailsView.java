// Member 2 (payment form and confirmation screen wired in by Member 4)
package flightres.presentation;

import flightres.business.control.BookingController;
import flightres.business.entity.Flight;
import flightres.business.entity.Reservation;

import javax.swing.*;
import java.awt.*;

public class FlightDetailsView extends JFrame {
    private final Flight selectedFlight;
    private final BookingController bookingController;

    public FlightDetailsView(Flight selectedFlight, BookingController bookingController) {
        super("Flight Details");
        this.selectedFlight = selectedFlight;
        this.bookingController = bookingController;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(460, 380);
        setLocationRelativeTo(null);
    }

    public void displayFlightDetails() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        JPanel info = new JPanel(new GridLayout(0, 2, 8, 8));
        info.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));
        addRow(info, "Flight Number:", selectedFlight.getFlightNumber());
        addRow(info, "Airline:", selectedFlight.getAirline());
        addRow(info, "Origin:", selectedFlight.getOrigin());
        addRow(info, "Destination:", selectedFlight.getDestination());
        addRow(info, "Departure:", selectedFlight.getDepartureTime().toString().replace('T', ' '));
        addRow(info, "Arrival:", selectedFlight.getArrivalTime().toString().replace('T', ' '));
        long minutes = selectedFlight.getDuration().toMinutes();
        addRow(info, "Duration:", String.format("%dh %02dm", minutes / 60, minutes % 60));
        addRow(info, "Price:", "$" + String.format("%.2f", selectedFlight.getPrice()));
        addRow(info, "Seats Available:", String.valueOf(selectedFlight.getAvailableSeats()));
        root.add(info, BorderLayout.CENTER);
        JButton bookBtn = new JButton("Book This Flight");
        JButton closeBtn = new JButton("Back to Results");
        bookBtn.addActionListener(event -> navigateToBooking());
        closeBtn.addActionListener(event -> dispose());
        JPanel buttons = new JPanel();
        buttons.add(bookBtn);
        buttons.add(closeBtn);
        root.add(buttons, BorderLayout.SOUTH);
        if (!selectedFlight.hasAvailableSeats()) {
            bookBtn.setEnabled(false);
            bookBtn.setToolTipText("No seats available.");
        }
        setContentPane(root);
        setVisible(true);
    }

    private void addRow(JPanel panel, String label, String value) {
        JLabel labelComponent = new JLabel(label);
        labelComponent.setFont(labelComponent.getFont().deriveFont(Font.BOLD));
        panel.add(labelComponent);
        panel.add(new JLabel(value));
    }

    /** Agent: choose the customer. Then pay with the chosen strategy and show the confirmation. */
    private void navigateToBooking() {
        String customer = null;
        if (bookingController.requiresCustomerSelection()) {
            customer = JOptionPane.showInputDialog(this, "Book for which customer? (username)",
                "Book Flight", JOptionPane.QUESTION_MESSAGE);
            if (customer == null) {
                return;
            }
            try {
                customer = bookingController.resolveCustomer(customer);
            } catch (RuntimeException exception) {
                JOptionPane.showMessageDialog(this, exception.getMessage());
                return;
            }
        }
        String owner = customer;
        Reservation[] booked = new Reservation[1];
        long cents = Math.round(selectedFlight.getPrice() * 100);
        String summary = "Book " + selectedFlight.getFlightNumber() + ": " + selectedFlight.getOrigin() + " to "
            + selectedFlight.getDestination() + ", " + selectedFlight.getDepartureTime().toString().replace('T', ' ');
        boolean paid = new PaymentView(this, summary, cents, strategy -> {
            bookingController.setPaymentStrategy(strategy);
            booked[0] = bookingController.startBooking(selectedFlight, owner);
        }).displayPaymentForm();
        if (paid) {
            new BookingConfirmationView(booked[0], "Booking confirmed").displayConfirmation();
            dispose();
        }
    }
}
