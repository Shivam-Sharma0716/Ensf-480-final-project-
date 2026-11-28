// Members 1/2/3 (promotion observer and schedule added by Member 4)
package flightres.presentation;

import flightres.business.control.AppContext;
import flightres.business.control.BookingController;
import flightres.business.control.LoginController;
import flightres.business.control.PromotionObserver;
import flightres.business.control.PromotionService;
import flightres.business.entity.PromotionNews;
import flightres.business.entity.User;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 * Dashboard for customers and flight agents.
 *
 * DESIGN PATTERN: Observer (role: Concrete Observer). A customer's dashboard registers
 * with PromotionService and shows newly published monthly news while the customer is
 * logged in; it removes itself on logout.
 */
public class MainDashboardView extends JFrame implements PromotionObserver {
    private final User currentUser;
    private final LoginController loginController;
    private final BookingController bookingController;
    private final PromotionService promotionService;

    public MainDashboardView(User currentUser, LoginController loginController) {
        super("Flight Reservation System - Dashboard");
        this.currentUser = currentUser;
        this.loginController = loginController;
        this.bookingController = AppContext.bookingController(currentUser);
        this.promotionService = AppContext.promotionService();

        // Closing with the window button exits, as before; Log Out disposes and returns to the start screen.
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(560, 480);
        setLocationRelativeTo(null);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent event) {
                promotionService.remove(MainDashboardView.this);
            }
        });
    }

    public void displayDashboard(String role) {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        String roleName = "AGENT".equals(role) ? "Flight Agent" : "Customer";
        JLabel welcome = new JLabel("Welcome, " + currentUser.getFullName() + " (" + roleName + ")",
            SwingConstants.CENTER);
        welcome.setFont(welcome.getFont().deriveFont(Font.BOLD, 16f));
        welcome.setBorder(BorderFactory.createEmptyBorder(15, 0, 10, 0));
        panel.add(welcome, BorderLayout.NORTH);

        JPanel buttons = new JPanel(new GridLayout(0, 1, 10, 10));
        buttons.setBorder(BorderFactory.createEmptyBorder(10, 60, 20, 60));

        if (loginController.hasPermission(currentUser, "SEARCH")) {
            addButton(buttons, "Search Flights", this::navigateToSearch);
        }
        if (loginController.hasPermission(currentUser, "VIEW_SCHEDULE")) {
            addButton(buttons, "View Flight Schedule", this::navigateToSchedule);
        }
        addButton(buttons, bookingController.requiresCustomerSelection() ? "Customer Bookings" : "View My Bookings",
            this::navigateToBookingHistory);
        if (loginController.hasPermission(currentUser, "MANAGE_CUSTOMERS")) {
            addButton(buttons, "Manage Customers",
                () -> new AdminDashboardView(AppContext.adminController(currentUser)).displayDashboard());
        }
        if (loginController.hasPermission(currentUser, "PROMOTIONS")) {
            addButton(buttons, "View Promotion News", this::showPromotionNews);
            addButton(buttons, "Promotion Subscription", this::managePromotionSubscription);
        }
        addButton(buttons, "Log Out", this::logout);
        panel.add(buttons, BorderLayout.CENTER);

        setContentPane(panel);
        setVisible(true);

        if ("CUSTOMER".equals(currentUser.getRole())) {
            promotionService.register(this);
            announceUnreadPromotions();
        }
    }

    private void addButton(JPanel buttons, String label, Runnable action) {
        JButton button = new JButton(label);
        button.addActionListener(event -> action.run());
        buttons.add(button);
    }

    /** Observer callback: news published while this customer is logged in. */
    @Override
    public void update(PromotionNews news) {
        try {
            if (promotionService.isSubscribed(currentUser)) {
                JOptionPane.showMessageDialog(this, "New monthly promotion: " + news.title()
                    + "\nOpen \"View Promotion News\" to read it.", "Promotion News", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (RuntimeException exception) {
            // The account may have been removed; nothing to show.
        }
    }

    private void announceUnreadPromotions() {
        try {
            long unread = promotionService.countUnread(currentUser);
            if (unread > 0) {
                JOptionPane.showMessageDialog(this, "You have " + unread + " unread monthly promotion"
                    + (unread == 1 ? "" : "s") + ".", "Promotion News", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (RuntimeException exception) {
            showError("Could not load promotion news", exception);
        }
    }

    private void navigateToSearch() {
        new SearchView(AppContext.searchController(), bookingController).displaySearchForm();
    }

    private void navigateToSchedule() {
        new FlightScheduleView(AppContext.searchController()).displaySchedule();
    }

    private void navigateToBookingHistory() {
        String customer = currentUser.getUsername();
        if (bookingController.requiresCustomerSelection()) {
            customer = JOptionPane.showInputDialog(this, "Customer username:", "Customer Bookings",
                JOptionPane.QUESTION_MESSAGE);
            if (customer == null) {
                return;
            }
        }
        try {
            String owner = bookingController.resolveCustomer(customer);
            new BookingHistoryView(bookingController, owner).displayHistory();
        } catch (RuntimeException exception) {
            showError("Cannot open bookings", exception);
        }
    }

    private void showPromotionNews() {
        try {
            List<PromotionNews> inbox = promotionService.getInbox(currentUser);
            if (inbox.isEmpty()) {
                JOptionPane.showMessageDialog(this, promotionService.isSubscribed(currentUser)
                    ? "No promotion news yet." : "No promotion news. Subscribe to receive monthly promotions.");
                return;
            }
            String[] options = new String[inbox.size()];
            for (int index = 0; index < inbox.size(); index++) {
                PromotionNews news = inbox.get(index);
                options[index] = (index + 1) + ". " + (news.read() ? "[Read] " : "[New] ") + news.title();
            }
            String selected = (String) JOptionPane.showInputDialog(this, "Choose a promotion:", "Promotion News",
                JOptionPane.PLAIN_MESSAGE, null, options, options[0]);
            if (selected == null) {
                return;
            }
            for (int index = 0; index < options.length; index++) {
                if (options[index].equals(selected)) {
                    PromotionNews news = inbox.get(index);
                    JOptionPane.showMessageDialog(this, news.message(), news.title(),
                        JOptionPane.INFORMATION_MESSAGE);
                    promotionService.markRead(currentUser, news.promotionId());
                    break;
                }
            }
        } catch (RuntimeException exception) {
            showError("Could not load promotions", exception);
        }
    }

    private void managePromotionSubscription() {
        try {
            boolean subscribed = promotionService.isSubscribed(currentUser);
            String message = subscribed
                ? "You currently receive monthly promotions.\nWould you like to unsubscribe?"
                : "You currently do not receive monthly promotions.\nWould you like to subscribe?";
            if (JOptionPane.showConfirmDialog(this, message, "Promotion Subscription",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
                return;
            }
            if (subscribed) {
                promotionService.unsubscribe(currentUser);
            } else {
                promotionService.subscribe(currentUser);
            }
            JOptionPane.showMessageDialog(this, subscribed
                ? "You have unsubscribed from monthly promotions."
                : "You have subscribed to monthly promotions.");
        } catch (RuntimeException exception) {
            showError("Could not update subscription", exception);
        }
    }

    private void showError(String message, RuntimeException exception) {
        JOptionPane.showMessageDialog(this, message + ": " + exception.getMessage(), "Error",
            JOptionPane.ERROR_MESSAGE);
    }

    private void logout() {
        bookingController.closeSession();
        dispose();
        new LoginView(loginController).displayRoleSelection();
    }
}
