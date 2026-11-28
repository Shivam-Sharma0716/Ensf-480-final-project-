// Members 1/2/3
package flightres;

import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

public class MainDashboardView extends JFrame {
    private final User currentUser;
    private final LoginController loginController;
    private final FlightDAO flightDAO;
    private final BookingController bookingController;

    public MainDashboardView(
            User currentUser,
            LoginController loginController) {

        this(
                currentUser,
                loginController,
                AppContext.flightDAO(),
                AppContext.bookingsFor(
                        currentUser.getUsername(),
                        currentUser.getRole()
                )
        );
    }

    public MainDashboardView(
            User currentUser,
            LoginController loginController,
            FlightDAO flightDAO,
            BookingController bookingController) {

        super("Flight Reservation System — Dashboard");

        this.currentUser = currentUser;
        this.loginController = loginController;
        this.flightDAO = flightDAO;
        this.bookingController = bookingController;

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(560, 440);
        setLocationRelativeTo(null);
    }

    public void displayDashboard(String role) {
        JPanel panel = new JPanel(new BorderLayout(10, 10));

        JLabel welcome = new JLabel(
                "Welcome, " + currentUser.getFullName()
                        + " (" + role + ")",
                SwingConstants.CENTER
        );

        welcome.setFont(
                welcome.getFont().deriveFont(Font.BOLD, 16f)
        );

        welcome.setBorder(
                BorderFactory.createEmptyBorder(15, 0, 10, 0)
        );

        panel.add(welcome, BorderLayout.NORTH);

        JPanel buttons = new JPanel(
                new GridLayout(0, 1, 10, 10)
        );

        buttons.setBorder(
                BorderFactory.createEmptyBorder(10, 60, 10, 60)
        );

        if (loginController.hasPermission(currentUser, "SEARCH")) {
            JButton searchButton = new JButton("Search Flights");
            searchButton.addActionListener(event -> navigateToSearch());
            buttons.add(searchButton);
        }

        JButton historyButton = new JButton("View My Bookings");
        historyButton.addActionListener(event -> navigateToBookingHistory());
        buttons.add(historyButton);

        if (loginController.hasPermission(
                currentUser, "MANAGE_CUSTOMERS")) {

            JButton customersButton =
                    new JButton("Manage Customers");

            customersButton.addActionListener(event ->
                    new AdminDashboardView(
                            AppContext.adminController(currentUser)
                    ).displayDashboard()
            );

            buttons.add(customersButton);
        }

        if ("CUSTOMER".equals(currentUser.getRole())) {
            JButton promotionsButton =
                    new JButton("View Promotion News");

            promotionsButton.addActionListener(event ->
                    showPromotionNews()
            );

            buttons.add(promotionsButton);

            JButton subscriptionButton =
                    new JButton("Promotion Subscription");

            subscriptionButton.addActionListener(event ->
                    managePromotionSubscription()
            );

            buttons.add(subscriptionButton);
        }

        JButton logoutButton = new JButton("Log Out");
        logoutButton.addActionListener(event -> logout());
        buttons.add(logoutButton);

        panel.add(buttons, BorderLayout.CENTER);

        setContentPane(panel);
        setVisible(true);
    }

    private void navigateToSearch() {
        if (!loginController.hasPermission(currentUser, "SEARCH")) {
            JOptionPane.showMessageDialog(
                    this,
                    "Your role is not allowed to search."
            );
            return;
        }

        SearchController controller =
                new SearchController(flightDAO);

        new SearchView(
                controller,
                flightDAO,
                bookingController
        ).displaySearchForm();
    }

    private void navigateToBookingHistory() {
        bookingController.history();
    }

    private void showPromotionNews() {
        try {
            PromotionService service =
                    AppContext.promotionService();

            service.deliverMonthlyNews(
                    currentUser,
                    LocalDate.now()
            );

            List<PromotionNews> inbox =
                    service.getInbox(currentUser);

            if (inbox.isEmpty()) {
                JOptionPane.showMessageDialog(
                        this,
                        "No promotion news yet."
                );
                return;
            }

            String[] options = new String[inbox.size()];

            for (int index = 0; index < inbox.size(); index++) {
                PromotionNews news = inbox.get(index);

                options[index] = (index + 1) + ". "
                        + (news.read() ? "[Read] " : "[New] ")
                        + news.title();
            }

            String selected = (String) JOptionPane.showInputDialog(
                    this,
                    "Choose a promotion:",
                    "Promotion News",
                    JOptionPane.PLAIN_MESSAGE,
                    null,
                    options,
                    options[0]
            );

            if (selected == null) {
                return;
            }

            for (int index = 0; index < options.length; index++) {
                if (options[index].equals(selected)) {
                    PromotionNews news = inbox.get(index);

                    JOptionPane.showMessageDialog(
                            this,
                            news.message(),
                            news.title(),
                            JOptionPane.INFORMATION_MESSAGE
                    );

                    service.markRead(
                            currentUser,
                            news.promotionId()
                    );

                    break;
                }
            }
        } catch (RuntimeException exception) {
            showError("Could not load promotions", exception);
        }
    }

    private void managePromotionSubscription() {
        try {
            User savedUser = AppContext.userDAO()
                    .findById(currentUser.getUserId());

            if (savedUser == null
                    || !"CUSTOMER".equals(savedUser.getRole())) {

                JOptionPane.showMessageDialog(
                        this,
                        "A customer account is required."
                );
                return;
            }

            boolean subscribed = savedUser.isPromotionSubscribed();

            String message = subscribed
                    ? "You currently receive monthly promotions."
                            + "\nWould you like to unsubscribe?"
                    : "You currently do not receive monthly promotions."
                            + "\nWould you like to subscribe?";

            int choice = JOptionPane.showConfirmDialog(
                    this,
                    message,
                    "Promotion Subscription",
                    JOptionPane.YES_NO_OPTION
            );

            if (choice != JOptionPane.YES_OPTION) {
                return;
            }

            AppContext.promotionService().setSubscription(
                    currentUser,
                    !subscribed
            );

            JOptionPane.showMessageDialog(
                    this,
                    subscribed
                            ? "You have unsubscribed from monthly promotions."
                            : "You have subscribed to monthly promotions."
            );
        } catch (RuntimeException exception) {
            showError("Could not update subscription", exception);
        }
    }

    private void showError(
            String message,
            RuntimeException exception) {

        JOptionPane.showMessageDialog(
                this,
                message + ": " + exception.getMessage(),
                "Error",
                JOptionPane.ERROR_MESSAGE
        );
    }

    private void logout() {
        bookingController.closeSession();
        dispose();

        new LoginView(loginController)
                .displayRoleSelection();
    }
}