// Member 2
package flightres;

import java.sql.SQLException;
import javax.swing.*;

public final class BookingController {
    private final BookingStore store;
    private final String owner;
    private final FlightDAO flights;

    private final String role;
    private final UserDAO users;
    private boolean active=true;

    BookingController(BookingStore store, String owner, String role, FlightDAO flights, UserDAO users) {
        this.store=store; this.owner=owner; this.role=role; this.flights=flights; this.users=users;
    }

    void closeSession() { active=false; }

    private String customer() {
        if (!active) { message("Please sign in again."); return null; }
        if (role.equalsIgnoreCase("CUSTOMER")) return owner;
        if (!role.equalsIgnoreCase("AGENT")) return null;
        String name=JOptionPane.showInputDialog("Customer username:");
        if (name==null) return null;
        name=name.trim();
        if (users.findByUsernameAndRole(name,"CUSTOMER")==null) {
            message("Customer account not found.");
            return null;
        }
        return name;
    }

    public void startBooking(Flight f) {
        String customer=customer();
        if (customer==null) return;
        String method = paymentChoice(String.format("Book %s for $%.2f?", f.getFlightNumber(), f.getPrice()));
        if (method == null) return;
        try {
            message("Booking confirmed. Reference: " + store.book(customer,f,method));
        } catch (SQLException e) { message(e.getMessage()); }
    }

    void history() {
        String customer=customer();
        if (customer!=null) history(customer);
    }

    void history(String customer) {
        if (!active) return;
        try { new BookingHistoryView(this,customer,store.history(customer)).setVisible(true); }
        catch (SQLException e) { message(e.getMessage()); }
    }

    boolean change(String customer, BookingStore.Entry old, boolean cancel) {
        if (!active) { message("Session ended."); return false; }
        try {
            Flight next=null;
            String method="Original simulated payment";
            if (cancel) {
                if (JOptionPane.showConfirmDialog(null,"Cancel and refund "+old.label+"?",
                    "Cancel reservation",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION) return false;
            } else {
                String id=JOptionPane.showInputDialog("Replacement flight ID (shown in search results):");
                if (id==null) return false;
                next=flights.findById(Integer.parseInt(id.trim()));
                if (next==null) { message("No flight found with that ID."); return false; }
                method=paymentChoice(String.format("Move to %s (%s to %s, %s)? Fare difference: $%.2f",
                    next.getFlightNumber(),next.getOrigin(),next.getDestination(),next.getDepartureTime(),next.getPrice()-old.cents/100.0));
                if (method==null) return false;
            }
            store.change(customer,old,next,method);
            message("Reservation updated. Reference: "+old.ref);
            return true;
        } catch (NumberFormatException e) { message("Enter a numeric flight ID."); }
        catch (SQLException e) { message(e.getMessage()); }
        return false;
    }

    private static String paymentChoice(String prompt) {
        return (String) JOptionPane.showInputDialog(null,prompt,"Simulated payment",
            JOptionPane.QUESTION_MESSAGE,null,new String[]{"Simulated credit","Simulated debit"},"Simulated credit");
    }
    static void message(String s) { JOptionPane.showMessageDialog(null,s); }
}
