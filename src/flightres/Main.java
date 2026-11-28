// Member 4
package flightres;

import flightres.business.control.AppContext;
import flightres.presentation.LoginView;
import java.time.LocalDate;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/** Application entry point (JAR Main-Class). */
public final class Main {
    private static final int ONE_HOUR_MS = 60 * 60 * 1000;

    private Main() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                AppContext.init();
            } catch (RuntimeException exception) {
                JOptionPane.showMessageDialog(null, "Cannot start: " + exception.getMessage(),
                    "Flight Reservation System", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
            // Monthly Promotion News: re-check the first-day-of-month rule hourly while open.
            // A Swing timer runs on the event thread, the same thread as every database call.
            new Timer(ONE_HOUR_MS, event ->
                AppContext.promotionService().checkMonthlySchedule(LocalDate.now())).start();

            new LoginView(AppContext.loginController()).displayRoleSelection();
        });
    }
}
