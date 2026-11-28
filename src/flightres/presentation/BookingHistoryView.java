// Member 2 (now lists Reservation entities; prompts moved here from BookingController — Member 4)
package flightres.presentation;

import flightres.business.control.BookingController;
import flightres.business.entity.Flight;
import flightres.business.entity.Reservation;
import java.awt.BorderLayout;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;

/** A customer's reservations, newest first, with change, cancel and confirmation actions. */
public final class BookingHistoryView extends JFrame {
    private final BookingController controller;
    private final String customer;
    private final DefaultListModel<Reservation> model = new DefaultListModel<>();
    private final JList<Reservation> list = new JList<>(model);
    private final JLabel heading = new JLabel(" ");
    private final JButton viewButton = new JButton("View Confirmation");
    private final JButton changeButton = new JButton("Change Flight");
    private final JButton cancelButton = new JButton("Cancel Reservation");

    public BookingHistoryView(BookingController controller, String customer) {
        super("Booking History - " + customer);
        this.controller = controller;
        this.customer = customer;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(860, 360);
        setLocationRelativeTo(null);
    }

    public void displayHistory() {
        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        root.add(heading, BorderLayout.NORTH);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.addListSelectionListener(event -> updateButtons());
        root.add(new JScrollPane(list), BorderLayout.CENTER);

        JButton closeButton = new JButton("Close");
        viewButton.addActionListener(event -> viewConfirmation());
        changeButton.addActionListener(event -> changeFlight());
        cancelButton.addActionListener(event -> cancelReservation());
        closeButton.addActionListener(event -> dispose());
        JPanel actions = new JPanel();
        actions.add(viewButton);
        actions.add(changeButton);
        actions.add(cancelButton);
        actions.add(closeButton);
        root.add(actions, BorderLayout.SOUTH);

        setContentPane(root);
        refresh();
        setVisible(true);
    }

    private void refresh() {
        model.clear();
        try {
            for (Reservation reservation : controller.history(customer)) {
                model.addElement(reservation);
            }
        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage());
        }
        heading.setText(model.isEmpty() ? "No reservations yet."
            : "Select a reservation. Only confirmed reservations for future flights can be changed or cancelled.");
        updateButtons();
    }

    private void updateButtons() {
        Reservation selected = list.getSelectedValue();
        viewButton.setEnabled(selected != null);
        changeButton.setEnabled(selected != null && selected.isModifiable());
        cancelButton.setEnabled(selected != null && selected.isModifiable());
    }

    private void viewConfirmation() {
        Reservation selected = list.getSelectedValue();
        if (selected != null) {
            new BookingConfirmationView(selected, "Reservation").displayConfirmation();
        }
    }

    private void changeFlight() {
        Reservation selected = list.getSelectedValue();
        if (selected == null) {
            return;
        }
        List<Flight> alternatives;
        try {
            alternatives = controller.findAlternativeFlights(selected);
        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage());
            return;
        }
        if (alternatives.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No other available flights on this route.");
            return;
        }
        String[] labels = new String[alternatives.size()];
        for (int index = 0; index < labels.length; index++) {
            Flight flight = alternatives.get(index);
            labels[index] = String.format("%s  %s  %s  $%.2f  (%d seats)", flight.getFlightNumber(), flight.getAirline(),
                flight.getDepartureTime().toString().replace('T', ' '), flight.getPrice(), flight.getAvailableSeats());
        }
        JComboBox<String> choice = new JComboBox<>(labels);
        if (JOptionPane.showConfirmDialog(this, new Object[] {"Move " + selected.getConfirmationCode() + " to:", choice},
            "Change Flight", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        Flight replacement = alternatives.get(choice.getSelectedIndex());
        long difference = controller.fareDifferenceCents(selected, replacement);
        Reservation[] updated = new Reservation[1];

        if (difference > 0) {
            boolean paid = new PaymentView(this, "Fare difference to move to " + replacement.getFlightNumber(),
                difference, strategy -> {
                    controller.setPaymentStrategy(strategy);
                    updated[0] = controller.changeReservation(customer, selected, replacement);
                }).displayPaymentForm();
            if (!paid) {
                return;
            }
        } else {
            String money = difference < 0
                ? String.format("You will be refunded $%.2f.", -difference / 100.0) : "The fare is the same.";
            if (JOptionPane.showConfirmDialog(this, "Move to " + replacement.getFlightNumber() + "? " + money,
                "Change Flight", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
                return;
            }
            try {
                updated[0] = controller.changeReservation(customer, selected, replacement);
            } catch (RuntimeException exception) {
                JOptionPane.showMessageDialog(this, exception.getMessage());
                refresh();
                return;
            }
        }
        refresh();
        new BookingConfirmationView(updated[0], "Reservation changed").displayConfirmation();
    }

    private void cancelReservation() {
        Reservation selected = list.getSelectedValue();
        if (selected == null) {
            return;
        }
        String prompt = String.format("Cancel %s (%s to %s) and refund $%.2f?", selected.getConfirmationCode(),
            selected.getFlight().getOrigin(), selected.getFlight().getDestination(),
            selected.getAmountPaidCents() / 100.0);
        if (JOptionPane.showConfirmDialog(this, prompt, "Cancel Reservation",
            JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            Reservation cancelled = controller.cancelReservation(customer, selected);
            JOptionPane.showMessageDialog(this, "Reservation " + cancelled.getConfirmationCode()
                + " cancelled. The seat was released and the refund recorded.");
        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage());
        }
        refresh();
    }
}
