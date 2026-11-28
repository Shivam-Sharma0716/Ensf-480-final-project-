package flightres;

import javax.swing.SwingUtilities;
import java.nio.file.Path;
import java.sql.Connection;

public final class AppContext {
    private static DatabaseManager database;
    private static Connection conn;

    private static FlightDAO flightDAO;
    private static UserDAO userDAO;
    private static RouteDAO routeDAO;
    private static AircraftDAO aircraftDAO;

    private static BookingController bookingController;
    private static PromotionService promotionService;

    public static synchronized void init() {
        if (conn != null) {
            return;
        }

        DatabaseManager opened =
                new DatabaseManager("database/flight_res.db");

        try {
            opened.initialize(Path.of("database/schema.sql"));

            Connection connection = opened.connection();

            flightDAO = new FlightDAO(connection);
            userDAO = new UserDAO(connection);
            routeDAO = new RouteDAO(connection);
            aircraftDAO = new AircraftDAO(connection);

            promotionService = new PromotionService(
                    userDAO,
                    new PromotionDAO(connection)
            );

            // Keep Member 2's constructor if it differs.
            bookingController = new BookingController();

            database = opened;
            conn = connection;
        } catch (RuntimeException e) {
            try {
                opened.close();
            } catch (RuntimeException closeError) {
                e.addSuppressed(closeError);
            }
            throw e;
        }

        Runtime.getRuntime().addShutdownHook(
                new Thread(database::close)
        );

        // Development accounts for testing.
        // Remove this call from the final application.
        createDemoAccounts();
    }

    private static void createDemoAccounts() {
        if (userDAO.findByUsernameAndRole("admin", "ADMIN") == null) {
            userDAO.insert(User.createAdmin(
                    "Demo", "Admin",
                    "admin@example.com", "",
                    "admin", "demo1234", ""
            ));
        }

        if (userDAO.findByUsernameAndRole("agent", "AGENT") == null) {
            userDAO.insert(User.createAgent(
                    "Demo", "Agent",
                    "agent@example.com", "",
                    "agent", "demo1234", ""
            ));
        }

        if (userDAO.findByUsernameAndRole(
                "customer", "CUSTOMER") == null) {

            userDAO.insert(User.createCustomer(
                    "Demo", "Customer",
                    "customer@example.com", "",
                    "customer", "demo1234", ""
            ));
        }
    }

    public static AdminController adminController(User actor) {
        return new AdminController(
                actor,
                flightDAO,
                userDAO,
                routeDAO,
                aircraftDAO
        );
    }

    public static FlightDAO flightDAO() {
        return flightDAO;
    }

    public static UserDAO userDAO() {
        return userDAO;
    }

    public static BookingController bookingController() {
        return bookingController;
    }

    public static PromotionService promotionService() {
        return promotionService;
    }

    public static Connection conn() {
        return conn;
    }

    public static void main(String[] args) {
        init();

        LoginController controller =
                new LoginController(userDAO);

        SwingUtilities.invokeLater(() ->
                new LoginView(controller).displayRoleSelection()
        );
    }
}