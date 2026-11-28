// Member 3
package flightres.business.entity;

import java.time.LocalDateTime;

/** Extends M1's Flight without changing its constructor or search API. */
public final class ScheduledFlight extends Flight {
    private final int routeId, aircraftId;
    private final String status;

    public ScheduledFlight(int flightId, String flightNumber, Route route, int aircraftId, String airline,
        LocalDateTime departure, LocalDateTime arrival, double price, int availableSeats, String status) {
        super(flightId, flightNumber, route.origin(), route.destination(), airline, departure, arrival, price,
            availableSeats);
        this.routeId = route.routeId();
        this.aircraftId = aircraftId;
        this.status = status;
        }
    public int getRouteId() {
        return routeId;
    }

    public int getAircraftId() {
        return aircraftId;
    }

    public String getStatus() {
        return status;
    }
}
