// Member 1/2 (role-selection start screen added by Member 4)
package flightres.presentation;

import flightres.business.control.AppContext;
import flightres.business.control.LoginController;
import flightres.business.entity.User;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

/**
 * Start screen. The user first chooses to run the program as a Customer, Flight Agent
 * or System Administrator, then signs in with that role's credentials.
 */
public class LoginView extends JFrame {
    private static final String ROLES = "roles";
    private static final String CREDENTIALS = "credentials";

    private final LoginController controller;
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final JLabel roleLabel = new JLabel(" ", SwingConstants.CENTER);
    private final JTextField usernameField = new JTextField(15);
    private final JPasswordField passwordField = new JPasswordField(15);
    private final JLabel errorLabel = new JLabel(" ", SwingConstants.CENTER);
    private String selectedRole;

    public LoginView(LoginController controller) {
        super("Flight Reservation System");
        this.controller = controller;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(440, 340);
        setLocationRelativeTo(null);

        content.add(buildRolePanel(), ROLES);
        content.add(buildCredentialPanel(), CREDENTIALS);
        add(content);
    }

    private JPanel buildRolePanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 40, 25, 40));
        JLabel title = new JLabel("Flight Reservation System", SwingConstants.CENTER);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));
        JLabel prompt = new JLabel("Run the program as:", SwingConstants.CENTER);
        JPanel heading = new JPanel(new GridLayout(2, 1, 0, 6));
        heading.add(title);
        heading.add(prompt);
        panel.add(heading, BorderLayout.NORTH);

        JPanel buttons = new JPanel(new GridLayout(0, 1, 10, 10));
        addRoleButton(buttons, "Customer", "CUSTOMER");
        addRoleButton(buttons, "Flight Agent", "AGENT");
        addRoleButton(buttons, "System Administrator", "ADMIN");
        JButton exit = new JButton("Exit");
        exit.addActionListener(event -> System.exit(0));
        buttons.add(exit);
        panel.add(buttons, BorderLayout.CENTER);
        return panel;
    }

    private void addRoleButton(JPanel buttons, String label, String role) {
        JButton button = new JButton(label);
        button.setPreferredSize(new Dimension(220, 38));
        button.addActionListener(event -> selectRole(label, role));
        buttons.add(button);
    }

    private JPanel buildCredentialPanel() {
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(6, 8, 6, 8);
        constraints.fill = GridBagConstraints.HORIZONTAL;

        roleLabel.setFont(roleLabel.getFont().deriveFont(Font.BOLD, 16f));
        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.gridwidth = 2;
        form.add(roleLabel, constraints);

        constraints.gridwidth = 1;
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
        JButton backButton = new JButton("Back");
        loginButton.addActionListener(event -> submitCredentials());
        backButton.addActionListener(event -> displayRoleSelection());
        JPanel buttons = new JPanel();
        buttons.add(loginButton);
        buttons.add(backButton);
        constraints.gridx = 0;
        constraints.gridy = 3;
        constraints.gridwidth = 2;
        form.add(buttons, constraints);

        errorLabel.setForeground(Color.RED);
        constraints.gridy = 4;
        form.add(errorLabel, constraints);

        JLabel hint = new JLabel("Demo password for all demo accounts: demo1234", SwingConstants.CENTER);
        hint.setFont(hint.getFont().deriveFont(Font.PLAIN, 11f));
        constraints.gridy = 5;
        form.add(hint, constraints);

        getRootPane().setDefaultButton(loginButton);
        return form;
    }

    /** Shows the Customer / Flight Agent / System Administrator choice. */
    public void displayRoleSelection() {
        selectedRole = null;
        passwordField.setText("");
        errorLabel.setText(" ");
        cards.show(content, ROLES);
        setVisible(true);
    }

    private void selectRole(String label, String role) {
        selectedRole = role;
        roleLabel.setText("Log in as " + label);
        usernameField.setText("");
        passwordField.setText("");
        errorLabel.setText(" ");
        cards.show(content, CREDENTIALS);
        usernameField.requestFocusInWindow();
    }

    private void submitCredentials() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());
        if (username.isBlank() || password.isBlank()) {
            displayLoginError("Please enter both username and password.");
            return;
        }

        User authenticated;
        try {
            authenticated = controller.authenticate(username, password, selectedRole);
        } catch (RuntimeException exception) {
            displayLoginError("Login failed: " + exception.getMessage());
            return;
        } finally {
            passwordField.setText("");
        }
        if (authenticated == null) {
            displayLoginError("Invalid username or password for this role.");
            return;
        }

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
            displayLoginError("Could not open dashboard: " + exception.getMessage());
        }
    }

    private void openAdminDashboard(User authenticated) {
        AdminDashboardView adminView = new AdminDashboardView(AppContext.adminController(authenticated));
        // Return to the start screen when the admin window closes.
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
        MainDashboardView dashboard = new MainDashboardView(authenticated, controller);
        dashboard.displayDashboard(authenticated.getRole());
        dispose();
    }

    public void displayLoginError(String message) {
        errorLabel.setText(message);
    }
}
