package flightres;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDateTime;
import java.util.*;
import java.util.List;
/** Simple starter CRUD screens. Use IDs from Routes/Aircraft tabs when editing flights. */
public final class AdminDashboardView extends JFrame {
    private final AdminController controller;
    public AdminDashboardView(AdminController controller) {
        super("Member 3 - Administration"); this.controller=controller;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE); setSize(1100,650); setLocationRelativeTo(null);
        JTabbedPane tabs=new JTabbedPane();
        if(controller.canManageFlights()) {
        tabs.addTab("Routes",panel("Route",new String[]{"ID","Origin","Destination"}));
        tabs.addTab("Aircraft",panel("Aircraft",new String[]{"ID","Registration","Model","Capacity"}));
        tabs.addTab("Flights",panel("Flight",new String[]{"ID","Flight number","Route ID","Aircraft ID","Airline","Departure","Arrival","Price","Seats","Status"}));
        }
        tabs.addTab("Customers",panel("Customer",new String[]{"ID","First name","Last name","Email","Phone","Username","Address","Subscribed"}));
        add(tabs);
    }
    public void displayDashboard() { setVisible(true); }
    private JPanel panel(String type,String[] columns) {
        DefaultTableModel model=new DefaultTableModel(columns,0) {
            public boolean isCellEditable(int r,int c) { return false; }
        };
        JTable table=new JTable(model); table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        Runnable refresh=()-> {
            try {
                model.setRowCount(0);
                switch(type) {
                    case "Route" -> controller.listRoutes().forEach(v->model.addRow(new Object[]{v.routeId(),v.origin(),v.destination()}));
                    case "Aircraft" -> controller.listAircraft().forEach(v->model.addRow(new Object[]{v.aircraftId(),v.registration(),v.model(),v.capacity()}));
                    case "Flight" -> controller.listFlights().forEach(v->model.addRow(new Object[]{v.getFlightId(),v.getFlightNumber(),v.getRouteId(),v.getAircraftId(),v.getAirline(),v.getDepartureTime(),v.getArrivalTime(),v.getPrice(),v.getAvailableSeats(),v.getStatus()}));
                    case "Customer" -> controller.listCustomers().forEach(v->model.addRow(new Object[]{v.getUserId(),v.getFirstName(),v.getLastName(),v.getEmail(),v.getPhone(),v.getUsername(),v.getAddress(),v.isPromotionSubscribed()}));
                }
            } catch(RuntimeException e) { error(e); }
        };
        JPanel root=new JPanel(new BorderLayout(8,8)); root.add(new JScrollPane(table),BorderLayout.CENTER);
        JPanel buttons=new JPanel();
        for(String action:List.of("Refresh","Add","Edit","Delete")) {
            JButton button=new JButton(action); buttons.add(button);
            button.addActionListener(event-> {
                if(action.equals("Refresh")) { refresh.run(); return; }
                int row=table.getSelectedRow();
                if(!action.equals("Add") && row<0) { JOptionPane.showMessageDialog(this,"Select a record first."); return; }
                int id=action.equals("Add")?0:((Number)model.getValueAt(row,0)).intValue();
                try {
                    if(action.equals("Delete")) {
                        if(JOptionPane.showConfirmDialog(this,"Delete "+type+" #"+id+"?","Confirm deletion",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION) return;
                        switch(type) {
                            case "Route" -> controller.deleteRoute(id);
                            case "Aircraft" -> controller.deleteAircraft(id);
                            case "Flight" -> controller.deleteFlight(id);
                            case "Customer" -> controller.deleteCustomer(id);
                        }
                    } else {
                        String[] values=new String[columns.length-1];
                        for(int i=0;i<values.length;i++) values[i]=id==0?"":String.valueOf(model.getValueAt(row,i+1));
                        if(!edit(type,id,Arrays.copyOfRange(columns,1,columns.length),values)) return;
                    }
                    refresh.run();
                } catch(RuntimeException e) { error(e); }
            });
        }
        root.add(buttons,BorderLayout.SOUTH);
        root.add(new JLabel("Refresh after changes on other tabs. Dates: yyyy-MM-ddTHH:mm. Create routes and aircraft before flights."),BorderLayout.NORTH);
        refresh.run(); return root;
    }
    private boolean edit(String type,int id,String[] names,String[] values) {
        JPanel form=new JPanel(new GridLayout(0,2,8,8));
        List<JTextField> fields=new ArrayList<>();
        for(int i=0;i<names.length;i++) {
            form.add(new JLabel(names[i])); JTextField field=new JTextField(values[i],24); fields.add(field); form.add(field);
        }
        if(type.equals("Flight") && id==0) fields.get(8).setText("SCHEDULED");
        if(type.equals("Customer") && id==0) fields.get(6).setText("true");
        JPasswordField password=new JPasswordField();
        if(type.equals("Customer") && id==0) {form.add(new JLabel("Initial password"));form.add(password);}
        while(JOptionPane.showConfirmDialog(this,form,(id==0?"Add ":"Edit ")+type,JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)==JOptionPane.OK_OPTION) {
            try {
                String[] v=fields.stream().map(f->f.getText().trim()).toArray(String[]::new);
                switch(type) {
                    case "Route" -> controller.saveRoute(new Route(id,v[0],v[1]));
                    case "Aircraft" -> controller.saveAircraft(new Aircraft(id,v[0],v[1],Integer.parseInt(v[2])));
                    case "Flight" -> controller.saveFlight(new ScheduledFlight(id,v[0],new Route(Integer.parseInt(v[1]),"",""),Integer.parseInt(v[2]),v[3],LocalDateTime.parse(v[4]),LocalDateTime.parse(v[5]),Double.parseDouble(v[6]),Integer.parseInt(v[7]),v[8]));
                    case "Customer" -> {
                        User draft;
                        if(id==0) draft=User.createCustomer(v[0],v[1],v[2],v[3],v[4],new String(password.getPassword()),v[5]);
                        else draft=controller.listCustomers().stream().filter(c->c.getUserId()==id).findFirst().orElseThrow()
                            .withProfile(v[0],v[1],v[2],v[3],v[4],v[5]);
                        if(!v[6].equalsIgnoreCase("true") && !v[6].equalsIgnoreCase("false")) throw new IllegalArgumentException("Subscribed must be true or false");
                        controller.saveCustomer(draft.withPromotionSubscription(Boolean.parseBoolean(v[6])));
                    }
                }
                return true;
            } catch(RuntimeException e) { error(e); }
        }
        return false;
    }
    private void error(RuntimeException e) {
        JOptionPane.showMessageDialog(this,e.getMessage(),"Change could not be completed",JOptionPane.ERROR_MESSAGE);
    }
}
