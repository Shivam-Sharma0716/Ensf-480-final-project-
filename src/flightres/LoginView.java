package flightres;

import javax.swing.*;
import java.awt.*;

public class LoginView extends JFrame {
    private final JComboBox<String> roleComboBox;
    private final JTextField usernameField = new JTextField(15);
    private final JPasswordField passwordField = new JPasswordField(15);
    private final JLabel errorLabel = new JLabel(" ", SwingConstants.CENTER);
    private final LoginController controller;

    public LoginView(LoginController controller) {
        super("Flight Reservation System — Login");
        this.controller = controller;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(420, 260);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        JLabel title = new JLabel("Flight Reservation System", SwingConstants.CENTER);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));
        title.setBorder(BorderFactory.createEmptyBorder(15, 0, 5, 0));
        add(title, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, 8, 5, 8);
        g.fill = GridBagConstraints.HORIZONTAL;

        g.gridx = 0; g.gridy = 0; form.add(new JLabel("Role:"), g);
        roleComboBox = new JComboBox<>(new String[]{"CUSTOMER", "AGENT", "ADMIN"});
        g.gridx = 1; form.add(roleComboBox, g);

        g.gridx = 0; g.gridy = 1; form.add(new JLabel("Username:"), g);
        g.gridx = 1; form.add(usernameField, g);

        g.gridx = 0; g.gridy = 2; form.add(new JLabel("Password:"), g);
        g.gridx = 1; form.add(passwordField, g);

        JButton loginButton = new JButton("Log In");
        JButton exitButton  = new JButton("Exit");
        loginButton.addActionListener(e -> submitCredentials());
        exitButton.addActionListener(e -> System.exit(0));

        JPanel buttons = new JPanel();
        buttons.add(loginButton);
        buttons.add(exitButton);

        g.gridx = 0; g.gridy = 3; g.gridwidth = 2;
        form.add(buttons, g);

        errorLabel.setForeground(Color.RED);
        g.gridy = 4; form.add(errorLabel, g);

        add(form, BorderLayout.CENTER);
        getRootPane().setDefaultButton(loginButton);
    }

    public void displayRoleSelection() {
        setVisible(true);
        usernameField.requestFocusInWindow();
    }

    private void submitCredentials() {
        String role = (String) roleComboBox.getSelectedItem();
        String username = usernameField.getText();
        String password = new String(passwordField.getPassword());

        if (username == null || username.isBlank()
                || password.isBlank()) {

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
        } catch (RuntimeException ex) {
            displayLoginError("Login failed: " + ex.getMessage());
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

        String dashboard = controller.dashboardFor(authenticated);

        if ("ADMIN".equals(dashboard)) {
            AdminDashboardView adminView =
                    new AdminDashboardView(
                            AppContext.adminController(authenticated)
                    );

            // Closing the admin window returns to login.
            adminView.addWindowListener(
                    new java.awt.event.WindowAdapter() {
                        @Override
                        public void windowClosed(
                                java.awt.event.WindowEvent event) {

                            new LoginView(controller)
                                    .displayRoleSelection();
                        }
                    }
            );

            dispose();
            adminView.displayDashboard();

        } else if ("MAIN".equals(dashboard)) {
            dispose();

            new MainDashboardView(authenticated, controller)
                    .displayDashboard(authenticated.getRole());

            if ("CUSTOMER".equals(authenticated.getRole())) {
                try {
                    boolean delivered =
                            AppContext.promotionService()
                                    .deliverMonthlyNews(
                                            authenticated,
                                            java.time.LocalDate.now()
                                    );

                    if (delivered) {
                        JOptionPane.showMessageDialog(
                                null,
                                "You have new monthly promotion news!"
                        );
                    }
                } catch (RuntimeException ex) {
                    JOptionPane.showMessageDialog(
                            null,
                            "Could not load promotion news: "
                                    + ex.getMessage()
                    );
                }
            }

        } else {
            displayLoginError("Unknown role.");
        }
    }

    public void displayLoginError(String message) { errorLabel.setText(message); }
}