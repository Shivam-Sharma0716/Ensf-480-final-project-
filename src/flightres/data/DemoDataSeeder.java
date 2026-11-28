// Member 4 (demo accounts moved here from AppContext)
package flightres.data;

import flightres.business.entity.Aircraft;
import flightres.business.entity.Route;
import flightres.business.entity.ScheduledFlight;
import flightres.business.entity.User;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Fills an empty database with demo accounts, routes, aircraft and flights dated relative
 * to today, so search and booking can be shown immediately. Existing data is never changed.
 */
public final class DemoDataSeeder {
    private static final String DEMO_PASSWORD = "demo1234";

    private final UserDAO users;
    private final RouteDAO routes;
    private final AircraftDAO aircraft;
    private final FlightDAO flights;

    public DemoDataSeeder(UserDAO users, RouteDAO routes, AircraftDAO aircraft, FlightDAO flights) {
        this.users = users;
        this.routes = routes;
        this.aircraft = aircraft;
        this.flights = flights;
    }

    public void seedIfEmpty() {
        seedAccounts();
        if (routes.findAll().isEmpty()) {
            seedFlights(LocalDate.now());
        }
    }

    private void seedAccounts() {
        if (users.findByUsernameAndRole("admin", "ADMIN") == null) {
            users.insert(User.createAdmin("Demo", "Admin", "admin@example.com", "", "admin", DEMO_PASSWORD, ""));
        }
        if (users.findByUsernameAndRole("agent", "AGENT") == null) {
            users.insert(User.createAgent("Demo", "Agent", "agent@example.com", "", "agent", DEMO_PASSWORD, ""));
        }
        if (users.findByUsernameAndRole("customer", "CUSTOMER") == null) {
            users.insert(User.createCustomer("Demo", "Customer", "customer@example.com", "403-555-0100",
                "customer", DEMO_PASSWORD, "Calgary, AB"));
        }
        if (users.findByUsernameAndRole("jane", "CUSTOMER") == null) {
            users.insert(User.createCustomer("Jane", "Doe", "jane@example.com", "403-555-0101",
                "jane", DEMO_PASSWORD, "Calgary, AB"));
        }
    }

    // origin, destination, flight minutes, base fare
    private static final Object[][] ROUTES = {
        {"Calgary", "Toronto", 240, 329.0},
        {"Toronto", "Calgary", 270, 329.0},
        {"Calgary", "Vancouver", 90, 159.0},
        {"Vancouver", "Calgary", 85, 159.0},
        {"Toronto", "Montreal", 75, 139.0},
        {"Montreal", "Toronto", 80, 139.0},
    };

    // airline, flight-number prefix, departure time, fare multiplier
    private static final Object[][] AIRLINES = {
        {"Air Canada", "AC", LocalTime.of(7, 30), 1.15},
        {"WestJet", "WS", LocalTime.of(12, 15), 1.00},
        {"Flair Airlines", "F8", LocalTime.of(18, 45), 0.80},
    };

    private void seedFlights(LocalDate today) {
        int[] routeIds = new int[ROUTES.length];
        for (int index = 0; index < ROUTES.length; index++) {
            routeIds[index] = routes.insert(new Route(0, (String) ROUTES[index][0], (String) ROUTES[index][1]));
        }
        int[] aircraftIds = {
            aircraft.insert(new Aircraft(0, "C-FACA", "Airbus A320", 150)),
            aircraft.insert(new Aircraft(0, "C-GWSJ", "Boeing 737-800", 174)),
            aircraft.insert(new Aircraft(0, "C-FLRA", "Boeing 737 MAX 8", 189)),
        };

        for (int day = 1; day <= 14; day++) {
            LocalDate date = today.plusDays(day);
            for (int route = 0; route < ROUTES.length; route++) {
                for (int airline = 0; airline < AIRLINES.length; airline++) {
                    LocalDateTime departure = date.atTime((LocalTime) AIRLINES[airline][2]);
                    LocalDateTime arrival = departure.plusMinutes((Integer) ROUTES[route][2]);
                    double fare = Math.round((Double) ROUTES[route][3] * (Double) AIRLINES[airline][3]
                        * (1 + (day % 4) * 0.05)) - 0.01;
                    int capacity = airline == 0 ? 150 : airline == 1 ? 174 : 189;
                    // Every 7th flight is nearly full so sell-outs can be demonstrated.
                    int seats = (day + route + airline) % 7 == 0 ? 2 : capacity - (day * 3 + route * 5) % 40;
                    String number = AIRLINES[airline][1] + String.valueOf(100 + route * 10 + airline);
                    flights.insert(new ScheduledFlight(0, number, new Route(routeIds[route], "", ""),
                        aircraftIds[airline], (String) AIRLINES[airline][0], departure, arrival, fare, seats,
                        "SCHEDULED"));
                }
            }
        }
    }
}
