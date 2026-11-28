// Member 1
package flightres.business.entity;

import java.time.LocalDate;

public class SearchCriteria {
    private String origin, destination, airline;
    private LocalDate departureDate;
    private double maxPrice;

    public SearchCriteria(String origin, String destination,
        LocalDate departureDate, String airline) {
        this.origin = origin;
        this.destination = destination;
        this.departureDate = departureDate;
        this.airline = airline;
        this.maxPrice = Double.MAX_VALUE;
        }
    public boolean matches(Flight flight) {
        if (flight == null) {
            return false;
        }
        boolean matches = true;
        if (origin != null && !origin.isBlank()) {
            matches &= flight.getOrigin().equalsIgnoreCase(origin);
        }
        if (destination != null && !destination.isBlank()) {
            matches &= flight.getDestination().equalsIgnoreCase(destination);
        }
        if (departureDate != null) {
            matches &= flight.getDepartureTime().toLocalDate().equals(departureDate);
        }
        if (airline != null && !airline.isBlank() && !airline.equalsIgnoreCase("Any")) {
            matches &= flight.getAirline().equalsIgnoreCase(airline);
        }
        if (flight.getPrice() > maxPrice) {
            matches = false;
        }
        return matches;
    }

    public boolean isValid() {
        return origin != null && !origin.isBlank()
        && destination != null && !destination.isBlank()
        && departureDate != null
        && !departureDate.isBefore(LocalDate.now());
    }

    public String getOrigin() {
        return origin;
    }

    public String getDestination() {
        return destination;
    }

    public String getAirline() {
        return airline;
    }

    public LocalDate getDepartureDate() {
        return departureDate;
    }

    public double getMaxPrice() {
        return maxPrice;
    }

    public void setMaxPrice(double price) {
        this.maxPrice = price;
    }
}
