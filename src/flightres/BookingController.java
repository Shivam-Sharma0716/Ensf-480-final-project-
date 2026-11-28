package flightres;

import javax.swing.JOptionPane;

public class BookingController {

    public void startBooking(Flight flight) {
        JOptionPane.showMessageDialog(
                null,
                "Selected flight: " + flight.getFlightNumber()
                        + "\nBooking is not implemented yet."
        );
    }
}
// MEMBER 2 REPLACE THIS FILE
