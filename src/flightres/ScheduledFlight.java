package flightres;
import java.time.LocalDateTime;
/** Extends M1's Flight without changing its constructor or search API. */
public final class ScheduledFlight extends Flight {
    private final int routeId, aircraftId;
    private final String status;
    public ScheduledFlight(int id, String number, Route route, int aircraftId, String airline,
            LocalDateTime departure, LocalDateTime arrival, double price, int seats, String status) {
        super(id, number, route.origin(), route.destination(), airline, departure, arrival, price, seats);
        this.routeId = route.routeId(); this.aircraftId = aircraftId; this.status = status;
    }
    public int getRouteId() { return routeId; }
    public int getAircraftId() { return aircraftId; }
    public String getStatus() { return status; }
}
