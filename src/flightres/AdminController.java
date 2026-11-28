package flightres;
import java.util.List;
import java.time.LocalDateTime;
/** Business validation and role checks. Presentation has no SQL. */
public final class AdminController {
    private final User actor;
    private final FlightDAO flights; private final UserDAO customers;
    private final RouteDAO routes; private final AircraftDAO aircraft;
    public AdminController(User actor, FlightDAO f, UserDAO c, RouteDAO r, AircraftDAO a) {
        this.actor=actor; flights=f; customers=c; routes=r; aircraft=a;
    }
    public boolean canManageFlights() { return actor!=null && "ADMIN".equals(actor.getRole()); }
    private void allow(boolean customerTask) {
        if(actor==null || !("ADMIN".equals(actor.getRole()) || customerTask && "AGENT".equals(actor.getRole())))
            throw new SecurityException("This role cannot perform that operation");
    }
    private static void required(String value,String name) {
        if(value==null || value.isBlank()) throw new IllegalArgumentException(name+" is required");
    }
    public List<ScheduledFlight> listFlights() { allow(false); return flights.findAll(); }
    public List<Route> listRoutes() { allow(false); return routes.findAll(); }
    public List<Aircraft> listAircraft() { allow(false); return aircraft.findAll(); }
    public List<User> listCustomers() { allow(true); return customers.findCustomers(); }
    public int saveRoute(Route v) {
        allow(false); required(v.origin(),"Origin"); required(v.destination(),"Destination");
        if(v.origin().equalsIgnoreCase(v.destination())) throw new IllegalArgumentException("Origin and destination must differ");
        if(v.routeId()==0) return routes.insert(v); routes.update(v); return v.routeId();
    }
    public int saveAircraft(Aircraft v) {
        allow(false); required(v.registration(),"Registration"); required(v.model(),"Model");
        if(v.capacity()<1) throw new IllegalArgumentException("Capacity must be positive");
        if(v.aircraftId()==0) return aircraft.insert(v); aircraft.update(v); return v.aircraftId();
    }
    public User saveCustomer(User v) {
        allow(true);
        if(!v.getRole().equals("CUSTOMER")) throw new IllegalArgumentException("Customer management cannot change staff accounts");
        return v.getUserId()==null?customers.insert(v):customers.updateCustomer(v);
    }
    public int saveFlight(ScheduledFlight v) {
        allow(false); required(v.getFlightNumber(),"Flight number"); required(v.getAirline(),"Airline");
        Aircraft a=aircraft.findById(v.getAircraftId());
        if(routes.findById(v.getRouteId())==null || a==null) throw new IllegalArgumentException("Route and aircraft must exist");
        if(v.getDepartureTime()==null || v.getArrivalTime()==null || !v.getArrivalTime().isAfter(v.getDepartureTime()))
            throw new IllegalArgumentException("Arrival must follow departure");
        if(v.getFlightId()==0 && !v.getDepartureTime().isAfter(LocalDateTime.now())) throw new IllegalArgumentException("New flight must depart in the future");
        if(!Double.isFinite(v.getPrice()) || v.getPrice()<0 || v.getAvailableSeats()<0 || v.getAvailableSeats()>a.capacity())
            throw new IllegalArgumentException("Check price and aircraft seat capacity");
        if(!List.of("SCHEDULED","CANCELLED","DEPARTED","ARRIVED").contains(v.getStatus())) throw new IllegalArgumentException("Unknown status");
        if(v.getFlightId()!=0) {
            Flight old=flights.findById(v.getFlightId());
            if(old==null) throw new IllegalArgumentException("Flight no longer exists");
            String before=((ScheduledFlight)old).getStatus();
            if(!before.equals(v.getStatus()) && !(before.equals("SCHEDULED") && List.of("CANCELLED","DEPARTED").contains(v.getStatus()))
                    && !(before.equals("DEPARTED") && v.getStatus().equals("ARRIVED")))
                throw new IllegalArgumentException("Invalid flight status transition");
        } else if(!v.getStatus().equals("SCHEDULED")) throw new IllegalArgumentException("New flight must be SCHEDULED");
        if(v.getFlightId()==0) return flights.insert(v); flights.update(v); return v.getFlightId();
    }
    public void deleteFlight(int id) { allow(false); flights.delete(id); }
    public void deleteCustomer(int id) { allow(true); customers.deleteCustomer(id); }
    public void deleteRoute(int id) { allow(false); routes.delete(id); }
    public void deleteAircraft(int id) { allow(false); aircraft.delete(id); }
}
