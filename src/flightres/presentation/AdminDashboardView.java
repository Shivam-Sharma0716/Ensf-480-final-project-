// Member 3 (Promotions tab and outdated-flight removal added by Member 4)
package flightres.presentation;

import flightres.business.control.AdminController;
import flightres.business.entity.Aircraft;
import flightres.business.entity.PromotionNews;
import flightres.business.entity.Route;
import flightres.business.entity.ScheduledFlight;
import flightres.business.entity.User;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDateTime;
import java.util.*;
import java.util.List;

/** Simple starter CRUD screens. Use IDs from Routes/Aircraft tabs when editing flights. */
public final class AdminDashboardView extends JFrame {
    private final AdminController controller;

    public AdminDashboardView(AdminController controller) {
        super(controller.canManageFlights() ? "Administration" : "Customer Management");
        this.controller = controller;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(1100, 650);
        setLocationRelativeTo(null);
        JTabbedPane tabs = new JTabbedPane();
        if (controller.canManageFlights()) {
            tabs.addTab("Routes", panel("Route", new String[] {
                "ID", "Origin", "Destination"
            }));
            tabs.addTab("Aircraft", panel("Aircraft", new String[] {
                "ID", "Registration", "Model", "Capacity"
            }));
            tabs.addTab("Flights", panel("Flight", new String[] {
                "ID", "Flight number", "Route ID", "Aircraft ID", "Airline", "Departure", "Arrival", "Price", "Seats",
                "Status"
            }));
        }
        tabs.addTab("Customers", panel("Customer", new String[] {
            "ID", "First name", "Last name", "Email", "Phone", "Username", "Address", "Subscribed"
        }));
        if (controller.canManagePromotions()) {
            tabs.addTab("Promotions", promotionPanel());
        }
        add(tabs);
    }

    public void displayDashboard() {
        setVisible(true);
    }

    private JPanel panel(String type, String[] columns) {
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return false;
            }
        };
        JTable table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        Runnable refresh = () -> {
            try {
                model.setRowCount(0);
                switch (type) {
                    case "Route" -> controller.listRoutes().forEach(record -> model.addRow(new Object[] {
                        record.routeId(), record.origin(), record.destination()
                    }));
                    case "Aircraft" -> controller.listAircraft().forEach(record -> model.addRow(new Object[] {
                        record.aircraftId(), record.registration(), record.model(), record.capacity()
                    }));
                    case "Flight" -> controller.listFlights().forEach(record -> model.addRow(new Object[] {
                        record.getFlightId(), record.getFlightNumber(), record.getRouteId(), record.getAircraftId(), record.getAirline(),
                        record.getDepartureTime(), record.getArrivalTime(), record.getPrice(), record.getAvailableSeats(),
                        record.getStatus()
                    }));
                    case "Customer" -> controller.listCustomers().forEach(record -> model.addRow(new Object[] {
                        record.getUserId(), record.getFirstName(), record.getLastName(), record.getEmail(), record.getPhone(),
                        record.getUsername(), record.getAddress(), record.isPromotionSubscribed()
                    }));
                }
            } catch (RuntimeException exception) {
                error(exception);
            }
        };
        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel buttons = new JPanel();
        for (String action : List.of("Refresh", "Add", "Edit", "Delete")) {
            JButton button = new JButton(action);
            buttons.add(button);
            button.addActionListener(event -> {
                if (action.equals("Refresh")) {
                    refresh.run();
                    return;
                }
                int row = table.getSelectedRow();
                if (!action.equals("Add") && row < 0) {
                    JOptionPane.showMessageDialog(this, "Select a record first.");
                    return;
                }
                int id = action.equals("Add") ? 0 : ((Number) model.getValueAt(row, 0)).intValue();
                try {
                    if (action.equals("Delete")) {
                        if (JOptionPane.showConfirmDialog(this, "Delete " + type + " #" + id + "?", "Confirm deletion", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
                            return;
                        }
                        switch (type) {
                            case "Route" -> controller.deleteRoute(id);
                            case "Aircraft" -> controller.deleteAircraft(id);
                            case "Flight" -> controller.deleteFlight(id);
                            case "Customer" -> controller.deleteCustomer(id);
                        }
                    } else {
                        String[] values = new String[columns.length - 1];
                        for (int index = 0; index < values.length; index++) {
                            values[index] = id == 0 ? "" : String.valueOf(model.getValueAt(row, index + 1));
                        }
                        if (!edit(type, id, Arrays.copyOfRange(columns, 1, columns.length), values)) {
                            return;
                        }
                    }
                    refresh.run();
                } catch (RuntimeException exception) {
                    error(exception);
                }
            });
        }
        if (type.equals("Flight")) {
            JButton outdated = new JButton("Remove Outdated");
            outdated.setToolTipText("Delete flights that have already arrived and were never booked");
            outdated.addActionListener(event -> {
                try {
                    int removed = controller.removeOutdatedFlights();
                    JOptionPane.showMessageDialog(this, removed + " outdated flight(s) removed.");
                    refresh.run();
                } catch (RuntimeException exception) {
                    error(exception);
                }
            });
            buttons.add(outdated);
        }
        root.add(buttons, BorderLayout.SOUTH);
        root.add(new JLabel("Refresh after changes on other tabs. Dates: yyyy-MM-ddTHH:mm. Create routes and aircraft before flights."),
            BorderLayout.NORTH);
        refresh.run();
        return root;
    }

    private boolean edit(String type, int id, String[] names, String[] values) {
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        List<JTextField> fields = new ArrayList<>();
        for (int index = 0; index < names.length; index++) {
            form.add(new JLabel(names[index]));
            JTextField field = new JTextField(values[index], 24);
            fields.add(field);
            form.add(field);
        }
        if (type.equals("Flight") && id == 0) {
            fields.get(8).setText("SCHEDULED");
        }
        if (type.equals("Customer") && id == 0) {
            fields.get(6).setText("true");
        }
        JPasswordField password = new JPasswordField();
        if (type.equals("Customer") && id == 0) {
            form.add(new JLabel("Initial password"));
            form.add(password);
        }
        while (JOptionPane.showConfirmDialog(this, form,(id == 0 ? "Add " : "Edit ") + type, JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                String[] formValues = fields.stream().map(field -> field.getText().trim()).toArray(String[]::new);
                switch (type) {
                    case "Route" -> controller.saveRoute(new Route(id, formValues[0], formValues[1]));
                    case "Aircraft" -> controller.saveAircraft(new Aircraft(id, formValues[0], formValues[1], Integer.parseInt(formValues[2])));
                    case "Flight" -> controller.saveFlight(new ScheduledFlight(id, formValues[0], new Route(Integer.parseInt(formValues[1]),
                        "", ""), Integer.parseInt(formValues[2]), formValues[3], LocalDateTime.parse(formValues[4]), LocalDateTime.parse(formValues[5]),
                        Double.parseDouble(formValues[6]), Integer.parseInt(formValues[7]), formValues[8]));
                    case "Customer" -> {
                        User draft;
                        if (id == 0) {
                            draft = User.createCustomer(formValues[0], formValues[1], formValues[2], formValues[3], formValues[4],
                                new String(password.getPassword()), formValues[5]);
                        } else {
                            draft = controller.listCustomers().stream().filter(customer -> customer.getUserId() == id).findFirst().orElseThrow()
                            .withProfile(formValues[0], formValues[1], formValues[2], formValues[3], formValues[4], formValues[5]);
                        }
                        if (!formValues[6].equalsIgnoreCase("true") && !formValues[6].equalsIgnoreCase("false")) {
                            throw new IllegalArgumentException("Subscribed must be true or false");
                        }
                        controller.saveCustomer(draft.withPromotionSubscription(Boolean.parseBoolean(formValues[6])));
                    }
                }
                return true;
            } catch (RuntimeException exception) {
                error(exception);
            }
            }
        return false;
    }

    /** Monthly Promotion News: list, publish, and simulate the first day of next month. Member 4. */
    private JPanel promotionPanel() {
        DefaultTableModel model = new DefaultTableModel(new String[] {"Month", "Title", "Message", "Recipients"}, 0) {
            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return false;
            }
        };
        JTable table = new JTable(model);
        Runnable refresh = () -> {
            try {
                model.setRowCount(0);
                for (PromotionNews news : controller.listPromotions()) {
                    model.addRow(new Object[] {
                        news.month(), news.title(), news.message(), controller.countPromotionRecipients(news)
                    });
                }
            } catch (RuntimeException exception) {
                error(exception);
            }
        };

        JButton refreshButton = new JButton("Refresh");
        JButton publishButton = new JButton("Publish Promotion");
        JButton simulateButton = new JButton("Simulate 1st of Next Month");
        simulateButton.setToolTipText("Runs the first-day-of-month rule as if next month had started");
        refreshButton.addActionListener(event -> refresh.run());
        publishButton.addActionListener(event -> {
            if (publishPromotion()) {
                refresh.run();
            }
        });
        simulateButton.addActionListener(event -> {
            try {
                boolean published = controller.simulateFirstOfNextMonth();
                JOptionPane.showMessageDialog(this, published
                    ? "Next month's promotion was published and delivered to all subscribed customers."
                    : "Next month's promotion has already been published.");
                refresh.run();
            } catch (RuntimeException exception) {
                error(exception);
            }
        });

        JPanel buttons = new JPanel();
        buttons.add(refreshButton);
        buttons.add(publishButton);
        buttons.add(simulateButton);
        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.add(new JLabel("Subscribed customers receive each month's news. It is published automatically on the "
            + "first day of the month, or here."), BorderLayout.NORTH);
        root.add(new JScrollPane(table), BorderLayout.CENTER);
        root.add(buttons, BorderLayout.SOUTH);
        refresh.run();
        return root;
    }

    private boolean publishPromotion() {
        JTextField monthField = new JTextField(YearMonth.now().toString(), 10);
        JTextField titleField = new JTextField(30);
        JTextArea messageArea = new JTextArea(5, 30);
        messageArea.setLineWrap(true);
        messageArea.setWrapStyleWord(true);
        JPanel form = new JPanel(new BorderLayout(6, 6));
        JPanel fields = new JPanel(new GridLayout(0, 2, 8, 8));
        fields.add(new JLabel("Month (yyyy-MM)"));
        fields.add(monthField);
        fields.add(new JLabel("Title"));
        fields.add(titleField);
        form.add(fields, BorderLayout.NORTH);
        form.add(new JScrollPane(messageArea), BorderLayout.CENTER);
        while (JOptionPane.showConfirmDialog(this, form, "Publish Promotion", JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                YearMonth month = YearMonth.parse(monthField.getText().trim());
                controller.publishPromotion(month, titleField.getText(), messageArea.getText());
                JOptionPane.showMessageDialog(this, "Published and delivered to all subscribed customers.");
                return true;
            } catch (DateTimeParseException exception) {
                JOptionPane.showMessageDialog(this, "Enter the month as yyyy-MM, e.g. 2026-12.");
            } catch (RuntimeException exception) {
                error(exception);
            }
        }
        return false;
    }

    private void error(RuntimeException exception) {
        JOptionPane.showMessageDialog(this, exception.getMessage(), "Change could not be completed", JOptionPane.ERROR_MESSAGE);
    }
}
