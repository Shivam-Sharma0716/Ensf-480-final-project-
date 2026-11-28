// Member 2
package flightres;

import java.awt.BorderLayout;
import java.util.List;
import javax.swing.*;

final class BookingHistoryView extends JFrame {
    BookingHistoryView(BookingController controller, String customer, List<BookingStore.Entry> entries) {
        super("Booking history");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JList<BookingStore.Entry> list = new JList<>(entries.toArray(new BookingStore.Entry[0]));
        add(new JLabel(entries.isEmpty() ? "No reservations yet." : "Select a confirmed reservation."),BorderLayout.NORTH);
        add(new JScrollPane(list));
        JPanel actions = new JPanel();
        for (String label : new String[]{"Change flight","Cancel reservation"}) {
            JButton b = new JButton(label);
            b.setEnabled(false);
            list.addListSelectionListener(e -> b.setEnabled(list.getSelectedValue()!=null &&
                "CONFIRMED".equals(list.getSelectedValue().status)));
            b.addActionListener(e -> {
                if (controller.change(customer,list.getSelectedValue(),label.equals("Cancel reservation"))) {
                    dispose();
                    controller.history(customer);
                }
            });
            actions.add(b);
        }
        add(actions,BorderLayout.SOUTH);
        setSize(850,320);
        setLocationRelativeTo(null);
    }
}
