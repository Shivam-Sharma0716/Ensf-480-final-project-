// Member 4
package flightres.presentation;

import flightres.business.control.SearchController;
import flightres.business.entity.ScheduledFlight;
import java.awt.BorderLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

/** Flight schedule from today onward, all statuses; columns sort when clicked. */
public final class FlightScheduleView extends JFrame {
    private final SearchController controller;
    private final DefaultTableModel model;

    public FlightScheduleView(SearchController controller) {
        super("Flight Schedule");
        this.controller = controller;
        model = new DefaultTableModel(new String[] {
            "Flight #", "Airline", "Origin", "Destination", "Departure", "Arrival", "Price", "Seats", "Status"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            // Numeric columns sort by value, not as text.
            @Override
            public Class<?> getColumnClass(int column) {
                return column == 6 ? Double.class : column == 7 ? Integer.class : String.class;
            }
        };
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(1080, 520);
        setLocationRelativeTo(null);
    }

    public void displaySchedule() {
        JTable table = new JTable(model);
        table.setAutoCreateRowSorter(true);
        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        root.add(new JLabel("All flights from today onward. Click a column header to sort."), BorderLayout.NORTH);
        root.add(new JScrollPane(table), BorderLayout.CENTER);
        JButton refresh = new JButton("Refresh");
        JButton close = new JButton("Close");
        refresh.addActionListener(event -> loadSchedule());
        close.addActionListener(event -> dispose());
        JPanel buttons = new JPanel();
        buttons.add(refresh);
        buttons.add(close);
        root.add(buttons, BorderLayout.SOUTH);
        setContentPane(root);
        loadSchedule();
        setVisible(true);
    }

    private void loadSchedule() {
        model.setRowCount(0);
        for (ScheduledFlight flight : controller.getFlightSchedule()) {
            model.addRow(new Object[] {
                flight.getFlightNumber(), flight.getAirline(), flight.getOrigin(), flight.getDestination(),
                flight.getDepartureTime().toString().replace('T', ' '), flight.getArrivalTime().toString().replace('T', ' '),
                flight.getPrice(), flight.getAvailableSeats(), flight.getStatus()
            });
        }
    }
}
