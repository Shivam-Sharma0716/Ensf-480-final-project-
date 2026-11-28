package flightres;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.util.List;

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
                AppContext.bookingController()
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
            JButton searchBtn = new JButton("Search Flights");
            searchBtn.addActionListener(e -> navigateToSearch());
            buttons.add(searchBtn);
        }

        JButton historyBtn = new JButton("View My Bookings");
        historyBtn.addActionListener(e -> navigateToBookingHistory());
        buttons.add(historyBtn);

        if (loginController.hasPermission(
                currentUser, "MANAGE_CUSTOMERS")) {

            JButton customersBtn =
                    new JButton("Manage Customers");

            customersBtn.addActionListener(e ->
                    new AdminDashboardView(
                            AppContext.adminController(currentUser)
                    ).displayDashboard()
            );

            buttons.add(customersBtn);
        }

        if ("CUSTOMER".equals(currentUser.getRole())) {
            JButton promotionsBtn =
                    new JButton("View Promotion News");

            promotionsBtn.addActionListener(e -> showPromotionNews());
            buttons.add(promotionsBtn);

            JButton subscriptionBtn =
                    new JButton("Promotion Subscription");

            subscriptionBtn.addActionListener(e ->
                    managePromotionSubscription()
            );
            buttons.add(subscriptionBtn);
        }

        JButton logoutBtn = new JButton("Log Out");
        logoutBtn.addActionListener(e -> logout());
        buttons.add(logoutBtn);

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
        JOptionPane.showMessageDialog(
                this,
                "Booking history screen is owned by Member 2"
                        + " — plug in BookingHistoryView here."
        );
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

            for (int i = 0; i < inbox.size(); i++) {
                PromotionNews news = inbox.get(i);

                options[i] = (i + 1) + ". "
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

            for (int i = 0; i < options.length; i++) {
                if (options[i].equals(selected)) {
                    PromotionNews news = inbox.get(i);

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
        } catch (RuntimeException ex) {
            showError("Could not load promotions", ex);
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
        } catch (RuntimeException ex) {
            showError("Could not update subscription", ex);
        }
    }

    private void showError(String message, RuntimeException ex) {
        JOptionPane.showMessageDialog(
                this,
                message + ": " + ex.getMessage(),
                "Error",
                JOptionPane.ERROR_MESSAGE
        );
    }

    private void logout() {
        dispose();
        new LoginView(loginController).displayRoleSelection();
    }
}