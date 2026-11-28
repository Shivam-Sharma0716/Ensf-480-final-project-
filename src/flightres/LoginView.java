// Member 1/2
package flightres;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.LocalDate;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

public class LoginView extends JFrame {
    private final JComboBox<String> roleComboBox;
    private final JTextField usernameField = new JTextField(15);
    private final JPasswordField passwordField = new JPasswordField(15);
    private final JLabel errorLabel =
            new JLabel(" ", SwingConstants.CENTER);

    private final LoginController controller;

    public LoginView(LoginController controller) {
        super("Flight Reservation System — Login");

        this.controller = controller;

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(420, 260);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        JLabel title = new JLabel(
                "Flight Reservation System",
                SwingConstants.CENTER
        );

        title.setFont(
                title.getFont().deriveFont(Font.BOLD, 18f)
        );

        title.setBorder(
                javax.swing.BorderFactory.createEmptyBorder(
                        15, 0, 5, 0
                )
        );

        add(title, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());

        GridBagConstraints constraints =
                new GridBagConstraints();

        constraints.insets = new Insets(5, 8, 5, 8);
        constraints.fill = GridBagConstraints.HORIZONTAL;

        constraints.gridx = 0;
        constraints.gridy = 0;
        form.add(new JLabel("Role:"), constraints);

        roleComboBox = new JComboBox<>(
                new String[]{"CUSTOMER", "AGENT", "ADMIN"}
        );

        constraints.gridx = 1;
        form.add(roleComboBox, constraints);

        constraints.gridx = 0;
        constraints.gridy = 1;
        form.add(new JLabel("Username:"), constraints);

        constraints.gridx = 1;
        form.add(usernameField, constraints);

        constraints.gridx = 0;
        constraints.gridy = 2;
        form.add(new JLabel("Password:"), constraints);

        constraints.gridx = 1;
        form.add(passwordField, constraints);

        JButton loginButton = new JButton("Log In");
        JButton exitButton = new JButton("Exit");

        loginButton.addActionListener(event ->
                submitCredentials()
        );

        exitButton.addActionListener(event ->
                System.exit(0)
        );

        JPanel buttons = new JPanel();
        buttons.add(loginButton);
        buttons.add(exitButton);

        constraints.gridx = 0;
        constraints.gridy = 3;
        constraints.gridwidth = 2;
        form.add(buttons, constraints);

        errorLabel.setForeground(Color.RED);

        constraints.gridy = 4;
        form.add(errorLabel, constraints);

        add(form, BorderLayout.CENTER);

        getRootPane().setDefaultButton(loginButton);
    }

    public void displayRoleSelection() {
        setVisible(true);
        usernameField.requestFocusInWindow();
    }

    private void submitCredentials() {
        String role = (String) roleComboBox.getSelectedItem();
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());

        if (username.isBlank() || password.isBlank()) {
            displayLoginError(
                    "Please enter both username and password."
            );
            return;
        }

        User authenticated;

        try {
            authenticated = controller.authenticate(
                    username,
                    password,
                    role
            );
        } catch (RuntimeException exception) {
            displayLoginError(
                    "Login failed: " + exception.getMessage()
            );
            return;
        } finally {
            passwordField.setText("");
        }

        if (authenticated == null) {
            displayLoginError(
                    "Invalid credentials for role " + role + "."
            );
            return;
        }

        errorLabel.setText(" ");

        String dashboard = controller.dashboardFor(authenticated);

        try {
            if ("ADMIN".equals(dashboard)) {
                openAdminDashboard(authenticated);
            } else if ("MAIN".equals(dashboard)) {
                openMainDashboard(authenticated);
            } else {
                displayLoginError("Unknown role.");
            }
        } catch (RuntimeException exception) {
            displayLoginError(
                    "Could not open dashboard: "
                            + exception.getMessage()
            );
        }
    }

    private void openAdminDashboard(User authenticated) {
        AdminDashboardView adminView =
                new AdminDashboardView(
                        AppContext.adminController(authenticated)
                );

        // Return to login when the admin window closes.
        adminView.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent event) {
                new LoginView(controller).displayRoleSelection();
            }
        });

        adminView.displayDashboard();
        dispose();
    }

    private void openMainDashboard(User authenticated) {
        BookingController bookingController =
                AppContext.bookingsFor(
                        authenticated.getUsername(),
                        authenticated.getRole()
                );

        MainDashboardView dashboard = new MainDashboardView(
                authenticated,
                controller,
                AppContext.flightDAO(),
                bookingController
        );

        dashboard.displayDashboard(authenticated.getRole());
        dispose();

        if ("CUSTOMER".equals(authenticated.getRole())) {
            checkPromotionNews(authenticated, dashboard);
        }
    }

    private void checkPromotionNews(
            User authenticated,
            JFrame dashboard) {

        try {
            boolean delivered =
                    AppContext.promotionService()
                            .deliverMonthlyNews(
                                    authenticated,
                                    LocalDate.now()
                            );

            if (delivered) {
                JOptionPane.showMessageDialog(
                        dashboard,
                        "You have new monthly promotion news!"
                );
            }
        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(
                    dashboard,
                    "Could not load promotion news: "
                            + exception.getMessage(),
                    "Promotion Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    public void displayLoginError(String message) {
        errorLabel.setText(message);
    }
}