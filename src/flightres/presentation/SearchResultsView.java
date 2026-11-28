// Member 1/2
package flightres.presentation;

import flightres.business.control.BookingController;
import flightres.business.control.SearchController;
import flightres.business.entity.Flight;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class SearchResultsView extends JFrame {
    private final List<Flight> flights;
    private final SearchController controller;
    private final BookingController bookingController;
    private final JTable table;
    private final DefaultTableModel model;

    public SearchResultsView(List<Flight> flights, SearchController controller,
        BookingController bookingController) {
        super("Search Results");
        this.flights = flights;
        this.controller = controller;
        this.bookingController = bookingController;
        String[] cols = {
            "ID", "Flight #", "Airline", "Origin", "Destination",
            "Departure", "Arrival", "Duration", "Price", "Seats"
        };
        model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int rowIndex, int columnIndex) {
                return false;
            }
        };
        table = new JTable(model);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(1000, 420);
        setLocationRelativeTo(null);
        }
    public void displayResults(List<Flight> flights) {
        model.setRowCount(0);
        if (flights == null || flights.isEmpty()) {
            showNoResultsMessage();
            return;
        }
        for (Flight flight : flights) {
            renderFlightRow(flight);
        }
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.add(new JScrollPane(table), BorderLayout.CENTER);
        JButton backBtn = new JButton("Back to Search");
        backBtn.addActionListener(event -> dispose());
        JButton detailsBtn = new JButton("View Details");
        detailsBtn.addActionListener(event -> handleFlightSelection());
        JPanel buttons = new JPanel();
        buttons.add(detailsBtn);
        buttons.add(backBtn);
        root.add(buttons, BorderLayout.SOUTH);
        setContentPane(root);
        setVisible(true);
    }

    private void renderFlightRow(Flight flight) {
        long minutes = flight.getDuration().toMinutes();
        String duration = String.format("%dh %02dm", minutes / 60, minutes % 60);
        model.addRow(new Object[] {
            flight.getFlightId(),
            flight.getFlightNumber(),
            flight.getAirline(),
            flight.getOrigin(),
            flight.getDestination(),
            flight.getDepartureTime().toString().replace('T', ' '),
            flight.getArrivalTime().toString().replace('T', ' '),
            duration,
            String.format("%.2f", flight.getPrice()),
            flight.getAvailableSeats()
        });
    }

    private void handleFlightSelection() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a flight first.");
            return;
        }
        Flight flight = flights.get(row);
        Flight fullFlight = controller.getFlightDetails(flight.getFlightId());
        new FlightDetailsView(fullFlight != null ? fullFlight : flight, bookingController).displayFlightDetails();
    }

    public void showNoResultsMessage() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        JLabel msg = new JLabel("No flights found. Try different criteria.", SwingConstants.CENTER);
        msg.setFont(msg.getFont().deriveFont(Font.BOLD, 14f));
        root.add(msg, BorderLayout.CENTER);
        JButton backBtn = new JButton("Back to Search");
        backBtn.addActionListener(event -> dispose());
        JPanel buttonPanel = new JPanel();
        buttonPanel.add(backBtn);
        root.add(buttonPanel, BorderLayout.SOUTH);
        setContentPane(root);
        setVisible(true);
    }
}
