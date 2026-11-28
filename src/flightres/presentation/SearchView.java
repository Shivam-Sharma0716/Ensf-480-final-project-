// Member 1
package flightres.presentation;

import flightres.business.control.BookingController;
import flightres.business.control.SearchController;
import flightres.business.entity.Flight;
import flightres.business.entity.SearchCriteria;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;

public class SearchView extends JFrame {
    private final SearchController controller;
    private final BookingController bookingController;

    private final JTextField originField = new JTextField(15);

    private final JTextField destinationField = new JTextField(15);
    private final JSpinner dateSpinner;

    private final JComboBox<String> airlineCombo = new JComboBox<>();

    private final JLabel errorLabel = new JLabel(" ", SwingConstants.LEFT);

    public SearchView(SearchController controller, BookingController bookingController) {
        super("Search Flights");
        this.controller = controller;
        this.bookingController = bookingController;
        SpinnerDateModel model = new SpinnerDateModel(new Date(), null, null, java.util.Calendar.DAY_OF_MONTH);
        dateSpinner = new JSpinner(model);
        dateSpinner.setEditor(new JSpinner.DateEditor(dateSpinner, "yyyy-MM-dd"));
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(520, 320);
        setLocationRelativeTo(null);
        }
    public void displaySearchForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(5, 5, 5, 5);
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.gridx = 0;
        constraints.gridy = 0;
        form.add(new JLabel("Origin:"), constraints);
        constraints.gridx = 1;
        form.add(originField, constraints);
        constraints.gridx = 0;
        constraints.gridy = 1;
        form.add(new JLabel("Destination:"), constraints);
        constraints.gridx = 1;
        form.add(destinationField, constraints);
        constraints.gridx = 0;
        constraints.gridy = 2;
        form.add(new JLabel("Date:"), constraints);
        constraints.gridx = 1;
        form.add(dateSpinner, constraints);
        constraints.gridx = 0;
        constraints.gridy = 3;
        form.add(new JLabel("Airline:"), constraints);
        airlineCombo.addItem("Any");
        try {
            List<String> airlines = controller.getAirlines();
            if (airlines != null) {
                for (String airline : airlines) {
                    airlineCombo.addItem(airline);
                }
            }
        } catch (Exception exception) {
            System.err.println("Airline load failed: " + exception.getMessage());
        }
        constraints.gridx = 1;
        form.add(airlineCombo, constraints);
        JButton searchButton = new JButton("Search");
        JButton clearButton = new JButton("Clear");
        searchButton.addActionListener(event -> submitSearch());
        clearButton.addActionListener(event -> {
            originField.setText("");
            destinationField.setText("");
            airlineCombo.setSelectedIndex(0);
            errorLabel.setText(" ");
        });
        JPanel buttons = new JPanel();
        buttons.add(searchButton);
        buttons.add(clearButton);
        constraints.gridx = 0;
        constraints.gridy = 4;
        constraints.gridwidth = 2;
        form.add(buttons, constraints);
        errorLabel.setForeground(Color.RED);
        constraints.gridy = 5;
        form.add(errorLabel, constraints);
        setContentPane(form);
        setVisible(true);
        originField.requestFocusInWindow();
    }

    private boolean validateInput() {
        if (originField.getText().isBlank()) {
            displayError("Origin is required.");
            return false;
        }
        if (destinationField.getText().isBlank()) {
            displayError("Destination is required.");
            return false;
        }
        if (originField.getText().trim().equalsIgnoreCase(destinationField.getText().trim())) {
            displayError("Origin and destination must differ.");
            return false;
        }
        if (getSelectedDate().isBefore(LocalDate.now())) {
            displayError("Date cannot be in the past.");
            return false;
        }
        return true;
    }

    private LocalDate getSelectedDate() {
        Date selectedDate = (Date) dateSpinner.getValue();
        return selectedDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    private void submitSearch() {
        if (!validateInput()) {
            return;
        }
        String airline = (String) airlineCombo.getSelectedItem();
        SearchCriteria criteria = new SearchCriteria(
            originField.getText().trim(),
            destinationField.getText().trim(),
            getSelectedDate(),
            "Any".equals(airline) ? null : airline);
        List<Flight> results;
        try {
            results = controller.searchFlights(criteria);
        } catch (Exception exception) {
            displayError("Database error: " + exception.getMessage());
            return;
        }
        errorLabel.setText(" ");
        new SearchResultsView(results, controller, bookingController).displayResults(results);
    }

    public void displayError(String message) {
        errorLabel.setText(message);
    }
}
