// Member 3
package flightres;

import java.util.List;
import java.time.LocalDateTime;

/** Business validation and role checks. Presentation has no SQL. */
public final class AdminController {
    private final User actor;
    private final FlightDAO flights;
    private final UserDAO customers;
    private final RouteDAO routes;
    private final AircraftDAO aircraft;

    public AdminController(User actor, FlightDAO flightDAO, UserDAO userDAO, RouteDAO routeDAO, AircraftDAO aircraftDAO) {
        this.actor = actor;
        flights = flightDAO;
        customers = userDAO;
        routes = routeDAO;
        aircraft = aircraftDAO;
    }

    public boolean canManageFlights() {
        return actor != null && "ADMIN".equals(actor.getRole());
    }

    private void allow(boolean customerTask) {
        if (actor == null || !("ADMIN".equals(actor.getRole()) || customerTask && "AGENT".equals(actor.getRole()))) {
            throw new SecurityException("This role cannot perform that operation");
        }
    }

    private static void required(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " is required");
        }
    }

    public List<ScheduledFlight> listFlights() {
        allow(false);
        return flights.findAll();
    }

    public List<Route> listRoutes() {
        allow(false);
        return routes.findAll();
    }

    public List<Aircraft> listAircraft() {
        allow(false);
        return aircraft.findAll();
    }

    public List<User> listCustomers() {
        allow(true);
        return customers.findCustomers();
    }

    public int saveRoute(Route route) {
        allow(false);
        required(route.origin(), "Origin");
        required(route.destination(), "Destination");
        if (route.origin().equalsIgnoreCase(route.destination())) {
            throw new IllegalArgumentException("Origin and destination must differ");
        }
        if (route.routeId() == 0) {
            return routes.insert(route);
        }
        routes.update(route);
        return route.routeId();
    }

    public int saveAircraft(Aircraft aircraftRecord) {
        allow(false);
        required(aircraftRecord.registration(), "Registration");
        required(aircraftRecord.model(), "Model");
        if (aircraftRecord.capacity() < 1) {
            throw new IllegalArgumentException("Capacity must be positive");
        }
        if (aircraftRecord.aircraftId() == 0) {
            return aircraft.insert(aircraftRecord);
        }
        aircraft.update(aircraftRecord);
        return aircraftRecord.aircraftId();
    }

    public User saveCustomer(User customer) {
        allow(true);
        if (!customer.getRole().equals("CUSTOMER")) {
            throw new IllegalArgumentException("Customer management cannot change staff accounts");
        }
        return customer.getUserId() == null ? customers.insert(customer) : customers.updateCustomer(customer);
    }

    public int saveFlight(ScheduledFlight flight) {
        allow(false);
        required(flight.getFlightNumber(), "Flight number");
        required(flight.getAirline(), "Airline");
        Aircraft aircraftRecord = aircraft.findById(flight.getAircraftId());
        if (routes.findById(flight.getRouteId()) == null || aircraftRecord == null) {
            throw new IllegalArgumentException("Route and aircraft must exist");
        }
        if (flight.getDepartureTime() == null || flight.getArrivalTime() == null || !flight.getArrivalTime().isAfter(flight.getDepartureTime())) {
            throw new IllegalArgumentException("Arrival must follow departure");
        }
        if (flight.getFlightId() == 0 && !flight.getDepartureTime().isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("New flight must depart in the future");
        }
        if (!Double.isFinite(flight.getPrice()) || flight.getPrice() < 0 || flight.getAvailableSeats() < 0 || flight.getAvailableSeats() > aircraftRecord.capacity()) {
            throw new IllegalArgumentException("Check price and aircraft seat capacity");
        }
        if (!List.of("SCHEDULED", "CANCELLED", "DEPARTED", "ARRIVED").contains(flight.getStatus())) {
            throw new IllegalArgumentException("Unknown status");
        }
        if (flight.getFlightId() != 0) {
            Flight existingFlight = flights.findById(flight.getFlightId());
            if (existingFlight == null) {
                throw new IllegalArgumentException("Flight no longer exists");
            }
            String previousStatus = ((ScheduledFlight) existingFlight).getStatus();
            if (!previousStatus.equals(flight.getStatus()) && !(previousStatus.equals("SCHEDULED") && List.of("CANCELLED",
                "DEPARTED").contains(flight.getStatus()))
                && !(previousStatus.equals("DEPARTED") && flight.getStatus().equals("ARRIVED"))) {
                throw new IllegalArgumentException("Invalid flight status transition");
                }
        } else if (!flight.getStatus().equals("SCHEDULED")) {
            throw new IllegalArgumentException("New flight must be SCHEDULED");
        }
        if (flight.getFlightId() == 0) {
            return flights.insert(flight);
        }
        flights.update(flight);
        return flight.getFlightId();
    }

    public void deleteFlight(int id) {
        allow(false);
        flights.delete(id);
    }

    public void deleteCustomer(int id) {
        allow(true);
        customers.deleteCustomer(id);
    }

    public void deleteRoute(int id) {
        allow(false);
        routes.delete(id);
    }

    public void deleteAircraft(int id) {
        allow(false);
        aircraft.delete(id);
    }
}
