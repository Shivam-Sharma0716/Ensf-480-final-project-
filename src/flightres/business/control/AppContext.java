// Members 1, 2, 3 (moved to the control layer and reorganized by Member 4)
package flightres.business.control;

import flightres.business.entity.User;
import flightres.data.AircraftDAO;
import flightres.data.BookingStore;
import flightres.data.DatabaseManager;
import flightres.data.DemoDataSeeder;
import flightres.data.FlightDAO;
import flightres.data.PromotionDAO;
import flightres.data.RouteDAO;
import flightres.data.UserDAO;
import java.sql.Connection;
import java.time.LocalDate;

/**
 * Wires the data layer to the control classes and is the only place views obtain
 * controllers. Views therefore depend on control classes only, never on DAOs.
 */
public final class AppContext {
    private static FlightDAO flightDAO;
    private static UserDAO userDAO;
    private static RouteDAO routeDAO;
    private static AircraftDAO aircraftDAO;
    private static BookingStore bookingStore;
    private static PromotionService promotionService;

    private AppContext() {
    }

    public static synchronized void init() {
        if (flightDAO != null) {
            return;
        }
        DatabaseManager database = DatabaseManager.getInstance();
        Connection connection = database.getConnection();

        flightDAO = new FlightDAO(connection);
        userDAO = new UserDAO(connection);
        routeDAO = new RouteDAO(connection);
        aircraftDAO = new AircraftDAO(connection);
        bookingStore = new BookingStore(connection);

        new DemoDataSeeder(userDAO, routeDAO, aircraftDAO, flightDAO).seedIfEmpty();

        promotionService = new PromotionService(userDAO, new PromotionDAO(connection));
        promotionService.loadSubscribers();
        promotionService.checkMonthlySchedule(LocalDate.now());

        Runtime.getRuntime().addShutdownHook(new Thread(database::close));
    }

    public static LoginController loginController() {
        return new LoginController(userDAO);
    }

    public static SearchController searchController() {
        return new SearchController(flightDAO);
    }

    public static BookingController bookingController(User session) {
        return new BookingController(bookingStore, session, flightDAO, userDAO);
    }

    public static AdminController adminController(User actor) {
        return new AdminController(actor, flightDAO, userDAO, routeDAO, aircraftDAO, promotionService);
    }

    public static PromotionService promotionService() {
        return promotionService;
    }
}
