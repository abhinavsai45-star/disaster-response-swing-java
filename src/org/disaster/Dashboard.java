package org.disaster;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.*;
import java.nio.file.Files;
import java.util.*;
import java.util.List;
import org.disaster.Model.*;

public final class Dashboard {
    private final ResponseService service;
    private final JFrame frame=new JFrame("Disaster Alert & Emergency Response System");
    private final JPanel root=new JPanel(new BorderLayout());
    private final JLabel status=new JLabel(" Ready");
    private final Color ink=new Color(20,35,42), teal=new Color(207,235,228), canvas=new Color(239,245,245);
    private User current;
    private String page="Overview";
    private JTable table;
    private int lastAlerts;
    private final javax.swing.Timer timer;
    @FunctionalInterface private interface Job { void run() throws Exception; }
    @FunctionalInterface private interface Action { void run() throws Exception; }
    private record Field(String label,String initial,Object[] choices,boolean password) {}
    private Field field(String label,String value) { return new Field(label,value,null,false); }
    private Field choice(String label,Object[] values) { return new Field(label,"",values,false); }
    private Field password() { return new Field("Password","",null,true); }

    public Dashboard(ResponseService service) {
        this.service=service;
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setMinimumSize(new Dimension(850,580));
        frame.setSize(1120,740); frame.setLocationRelativeTo(null);
        frame.setContentPane(root);
        timer=new javax.swing.Timer(10000,e -> tick());
        timer.start();
    }
    public void show() { loginPage(); frame.setVisible(true); }
    private void run(Job job) {
        try { job.run(); }
        catch(Exception e) { JOptionPane.showMessageDialog(frame,e.getMessage(),"Unable to complete",JOptionPane.ERROR_MESSAGE); }
    }
    private String[] ask(String title,Field... fields) {
        JPanel panel=new JPanel(new GridLayout(0,1,4,5));
        JComponent[] inputs=new JComponent[fields.length];
        for(int i=0;i<fields.length;i++) {
            Field f=fields[i]; panel.add(new JLabel(f.label()));
            if(f.choices()!=null) inputs[i]=new JComboBox<>(f.choices());
            else if(f.password()) inputs[i]=new JPasswordField(f.initial(),24);
            else inputs[i]=new JTextField(f.initial(),24);
            panel.add(inputs[i]);
        }
        if(JOptionPane.showConfirmDialog(frame,panel,title,JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)!=JOptionPane.OK_OPTION) return null;
        String[] result=new String[fields.length];
        for(int i=0;i<fields.length;i++) {
            JComponent c=inputs[i];
            result[i]=c instanceof JPasswordField p ? new String(p.getPassword()) :
                c instanceof JTextField t ? t.getText().trim() : Objects.toString(((JComboBox<?>)c).getSelectedItem(),"");
        }
        return result;
    }
    private JButton button(String label,Action action) {
        JButton b=new JButton(label); b.setBackground(teal); b.setForeground(ink);
        b.addActionListener(e -> run(action::run)); return b;
    }
    private JPanel base(String title) {
        root.removeAll(); root.setBackground(canvas);
        JLabel header=new JLabel("  ◈   RESPONSE CENTER   |   "+title);
        header.setOpaque(true); header.setBackground(teal); header.setForeground(ink);
        header.setFont(header.getFont().deriveFont(Font.BOLD,19f)); header.setBorder(BorderFactory.createEmptyBorder(16,10,16,10));
        root.add(header,BorderLayout.NORTH);
        status.setOpaque(true); status.setBackground(teal); status.setForeground(ink);
        root.add(status,BorderLayout.SOUTH);
        JPanel content=new JPanel(new BorderLayout(12,12)); content.setBackground(canvas);
        content.setBorder(BorderFactory.createEmptyBorder(20,20,20,20)); root.add(content,BorderLayout.CENTER);
        return content;
    }
    private void loginPage() {
        current=null; table=null; status.setText(" Simulation only. For immediate danger contact local emergency services.");
        JPanel content=base("Disaster Alert & Emergency Response");
        JPanel center=new JPanel(); center.setLayout(new BoxLayout(center,BoxLayout.Y_AXIS)); center.setOpaque(false);
        JLabel title=new JLabel("Disaster Alert & Emergency Response");
        title.setFont(title.getFont().deriveFont(Font.BOLD,28f)); title.setForeground(ink); center.add(title);
        center.add(Box.createVerticalStrut(12));
        center.add(new JLabel("Report incidents, view alerts and coordinate local response."));
        center.add(Box.createVerticalStrut(20));
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.LEFT)); actions.setOpaque(false);
        actions.add(button("Sign in",() -> {
            String[] v=ask("Sign in",choice("Account type",Role.values()),field("Email",""),password());
            if(v==null) return;
            current=service.login(v[1],v[2],Role.valueOf(v[0])); page="Overview"; lastAlerts=service.state.alerts.size(); dashboard();
        }));
        actions.add(button("Register resident",() -> {
            String[] v=ask("Register resident",field("Name",""),field("Email",""),password(),field("Emergency contact",""));
            if(v!=null) { service.register(v[0],v[1],v[2],v[3]); JOptionPane.showMessageDialog(frame,"Account created. Please sign in."); }
        }));
        center.add(actions);
        content.add(center,BorderLayout.NORTH); refresh();
    }
    private String[] pages() {
        return current.role()==Role.ADMIN
            ? new String[]{"Overview","Reports","Alerts","Shelters","Teams","Assignments","Assistance","Directory","Users","History","Analytics","Profile"}
            : new String[]{"Overview","My reports","Alerts","Shelters","Teams","My assignments","Assistance","Directory","Profile"};
    }
    private void dashboard() {
        JPanel content=base(current.role()+" DASHBOARD");
        JPanel nav=new JPanel(); nav.setLayout(new BoxLayout(nav,BoxLayout.Y_AXIS)); nav.setBackground(teal);
        nav.setBorder(BorderFactory.createEmptyBorder(10,8,10,8));
        for(String p:pages()) {
            JButton b=button(p,() -> {page=p; dashboard();});
            b.setHorizontalAlignment(SwingConstants.LEFT); b.setMaximumSize(new Dimension(180,34));
            if(p.equals(page)) b.setBackground(Color.WHITE);
            nav.add(b);
        }
        nav.add(Box.createVerticalStrut(12));
        nav.add(button("Sign out",this::loginPage));
        content.add(new JScrollPane(nav),BorderLayout.WEST);
        JPanel body=new JPanel(new BorderLayout(8,12)); body.setOpaque(false);
        JLabel heading=new JLabel(page); heading.setFont(heading.getFont().deriveFont(Font.BOLD,26f));
        heading.setForeground(ink); body.add(heading,BorderLayout.NORTH);
        table=new JTable(); table.setFillsViewportHeight(true); table.setRowHeight(28);
        table.setAutoCreateRowSorter(true); table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        body.add(new JScrollPane(table),BorderLayout.CENTER);
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.LEFT)); actions.setOpaque(false);
        addActions(actions); actions.add(button("Refresh",this::fill));
        body.add(actions,BorderLayout.SOUTH); content.add(body,BorderLayout.CENTER);
        status.setText(" "+current.name()+"  •  "+current.role()+"  •  Local simulation");
        fill(); refresh();
    }
    private void refresh() { root.revalidate(); root.repaint(); }
    private void rows(String[] columns,List<Object[]> rows) {
        DefaultTableModel model=new DefaultTableModel(columns,0) {
            public boolean isCellEditable(int row,int col) { return false; }
        };
        for(Object[] r:rows) model.addRow(r);
        table.setModel(model);
    }
    private boolean own(long incidentId) {
        return service.state.incidents.stream().anyMatch(i -> i.id()==incidentId && i.userId()==current.id());
    }
    private void fill() {
        if(table==null || current==null) return;
        State s=service.state; List<Object[]> r=new ArrayList<>();
        switch(page) {
            case "Overview", "Analytics" -> {
                r.add(new Object[]{"Reports",s.incidents.stream().filter(i -> current.role()==Role.ADMIN || i.userId()==current.id()).count()});
                r.add(new Object[]{"Active alerts",s.alerts.stream().filter(Alert::active).count()});
                r.add(new Object[]{"Shelters",s.shelters.size()});
                r.add(new Object[]{"Open assignments",s.assignments.stream().filter(a -> a.progress()!=Progress.COMPLETED &&
                    (current.role()==Role.ADMIN || own(a.incidentId()))).count()});
                if(page.equals("Analytics")) for(DisasterType t:DisasterType.values())
                    r.add(new Object[]{t+" reports",s.incidents.stream().filter(i -> i.type()==t).count()});
                rows(new String[]{"Metric","Total"},r);
            }
            case "Reports", "My reports" -> {
                for(Incident i:s.incidents) if(current.role()==Role.ADMIN || i.userId()==current.id())
                    r.add(new Object[]{i.id(),i.type(),i.location(),i.severity(),i.status(),i.description(),i.created()});
                rows(new String[]{"ID","Type","Location","Severity","Status","Description","Created"},r);
            }
            case "Alerts" -> {
                for(Alert a:s.alerts) if(a.active()) {
                    Incident i=s.incidents.stream().filter(x -> x.id()==a.incidentId()).findFirst().orElse(null);
                    if(i!=null) r.add(new Object[]{a.id(),i.type(),i.location(),i.severity(),a.instructions(),a.created()});
                }
                rows(new String[]{"ID","Type","Location","Severity","Safety instructions","Created"},r);
            }
            case "Shelters" -> {
                for(Shelter x:s.shelters) r.add(new Object[]{x.id(),x.name(),x.address(),x.area(),x.capacity(),x.occupied(),x.available(),x.phone()});
                rows(new String[]{"ID","Name","Address","Area","Capacity","Occupied","Available","Phone"},r);
            }
            case "Teams" -> {
                for(Team x:s.teams.values()) r.add(new Object[]{x.id(),x.name(),x.contact(),
                    s.assignments.stream().anyMatch(a -> a.teamId()==x.id() && a.progress()!=Progress.COMPLETED)?"Assigned":"Available"});
                rows(new String[]{"ID","Team","Contact","Status"},r);
            }
            case "Assignments", "My assignments" -> {
                for(Assignment x:s.assignments) if(current.role()==Role.ADMIN || own(x.incidentId()))
                    r.add(new Object[]{x.id(),x.incidentId(),s.teams.get(x.teamId()).name(),x.progress()});
                rows(new String[]{"ID","Report ID","Team","Progress"},r);
            }
            case "Assistance" -> {
                for(Assistance x:s.assistance) if(current.role()==Role.ADMIN || x.userId()==current.id())
                    r.add(new Object[]{x.id(),x.location(),x.details(),x.status(),x.created()});
                rows(new String[]{"ID","Location","Details","Status","Created"},r);
            }
            case "Directory" -> {
                for(Contact x:s.contacts.values()) r.add(new Object[]{x.id(),x.service(),x.phone(),x.area(),x.details()});
                rows(new String[]{"ID","Service","Phone","Area","Details"},r);
            }
            case "Users" -> {
                for(User x:s.users) r.add(new Object[]{x.id(),x.name(),x.email(),x.role(),x.active()});
                rows(new String[]{"ID","Name","Email","Role","Active"},r);
            }
            case "History" -> {
                for(History x:s.history) r.add(new Object[]{x.id(),x.incidentId(),x.event(),x.time()});
                rows(new String[]{"ID","Report ID","Event","Time"},r);
            }
            case "Profile" -> {
                User u=s.users.stream().filter(x -> x.id()==current.id()).findFirst().orElse(current);
                r.add(new Object[]{u.id(),u.name(),u.email(),u.emergencyContact(),u.role()});
                rows(new String[]{"ID","Name","Email","Emergency contact","Role"},r);
            }
        }
    }
    private long selected() {
        int row=table.getSelectedRow();
        if(row<0) throw new IllegalArgumentException("Select a row first.");
        return ((Number)table.getValueAt(row,0)).longValue();
    }
    private void add(JPanel p,String name,Action action) {
        p.add(button(name,() -> {action.run(); if(current!=null) fill();}));
    }
    private void addActions(JPanel p) {
        boolean a=current.role()==Role.ADMIN;
        switch(page) {
            case "My reports" -> add(p,"Report disaster",() -> {
                String[] v=ask("Report disaster",choice("Type",DisasterType.values()),field("Location",""),field("Description",""),choice("Severity",Severity.values()));
                if(v!=null) service.report(current,DisasterType.valueOf(v[0]),v[1],v[2],Severity.valueOf(v[3]));
            });
            case "Reports" -> {
                add(p,"Verify",() -> service.verify(current,selected(),true));
                add(p,"Reject",() -> service.verify(current,selected(),false));
            }
            case "Alerts" -> {
                if(a) {
                    add(p,"Broadcast",() -> {
                        String[] v=ask("Broadcast alert",field("Verified report ID",""),field("Safety instructions",""));
                        if(v!=null) service.broadcast(current,Long.parseLong(v[0]),v[1]);
                    });
                    add(p,"Close alert",() -> service.closeAlert(current,selected()));
                    add(p,"Edit alert",() -> {
                        long id=selected();
                        Alert old=service.state.alerts.stream().filter(x -> x.id()==id).findFirst().orElseThrow();
                        String[] v=ask("Edit alert",field("Safety instructions",old.instructions()));
                        if(v!=null) service.updateAlert(current,id,v[0]);
                    });
                }
            }
            case "Shelters" -> {
                add(p,"Find area",() -> {
                    String[] v=ask("Find shelters",field("Area or address",""));
                    if(v!=null) {
                        DefaultTableModel m=(DefaultTableModel)table.getModel();
                        String q=v[0].toLowerCase(Locale.ROOT);
                        for(int i=m.getRowCount()-1;i>=0;i--)
                            if(!(Objects.toString(m.getValueAt(i,2))+" "+m.getValueAt(i,3)).toLowerCase(Locale.ROOT).contains(q)) m.removeRow(i);
                    }
                });
                if(a) { add(p,"Add shelter",() -> shelter(0)); add(p,"Edit shelter",() -> shelter(selected())); }
            }
            case "Teams" -> { if(a) { add(p,"Add team",() -> team(0)); add(p,"Edit team",() -> team(selected())); } }
            case "Assignments" -> {
                add(p,"Assign team",() -> {
                    String[] v=ask("Assign rescue team",field("Verified report ID",""),field("Team ID",""));
                    if(v!=null) service.assign(current,Long.parseLong(v[0]),Long.parseLong(v[1]));
                });
                add(p,"Advance progress",() -> service.advance(current,selected()));
            }
            case "Assistance" -> {
                if(a) add(p,"Update status",() -> {
                    long id=selected(); String[] v=ask("Request status",choice("Status",new String[]{"PENDING","IN_PROGRESS","COMPLETED"}));
                    if(v!=null) service.requestStatus(current,id,v[0]);
                });
                else add(p,"Request help",() -> {
                    String[] v=ask("Assistance request",field("Location",""),field("Details",""));
                    if(v!=null) service.request(current,v[0],v[1]);
                });
            }
            case "Directory" -> {
                if(a) { add(p,"Add contact",() -> contact(0)); add(p,"Edit contact",() -> contact(selected())); }
            }
            case "Users" -> {
                add(p,"Activate",() -> service.setActive(current,selected(),true));
                add(p,"Deactivate",() -> service.setActive(current,selected(),false));
            }
            case "Analytics" -> add(p,"Export report",this::export);
            case "Profile" -> add(p,"Edit profile",() -> {
                String[] v=ask("Edit profile",field("Name",current.name()),field("Emergency contact",current.emergencyContact()));
                if(v!=null) {service.profile(current,v[0],v[1]); current=service.state.users.stream().filter(u -> u.id()==current.id()).findFirst().orElseThrow();}
            });
        }
    }
    private void shelter(long id) throws Exception {
        Shelter x=id==0?null:service.state.shelters.stream().filter(s -> s.id()==id).findFirst().orElseThrow();
        String[] v=ask("Shelter",field("Name",x==null?"":x.name()),field("Address",x==null?"":x.address()),
            field("Area",x==null?"":x.area()),field("Capacity",x==null?"100":""+x.capacity()),
            field("Occupied",x==null?"0":""+x.occupied()),field("Phone",x==null?"":x.phone()));
        if(v!=null) service.shelter(current,id,v[0],v[1],v[2],Integer.parseInt(v[3]),Integer.parseInt(v[4]),v[5]);
    }
    private void team(long id) throws Exception {
        Team x=id==0?null:service.state.teams.get(id);
        String[] v=ask("Rescue team",field("Team name",x==null?"":x.name()),field("Contact",x==null?"":x.contact()));
        if(v!=null) service.team(current,id,v[0],v[1]);
    }
    private void contact(long id) throws Exception {
        Contact x=id==0?null:service.state.contacts.get(id);
        String[] v=ask("Emergency directory",field("Service",x==null?"":x.service()),field("Phone",x==null?"":x.phone()),
            field("Area",x==null?"":x.area()),field("Details",x==null?"":x.details()));
        if(v!=null) service.contact(current,id,v[0],v[1],v[2],v[3]);
    }
    private void export() throws Exception {
        JFileChooser chooser=new JFileChooser(); chooser.setSelectedFile(new File("disaster-analytics.txt"));
        if(chooser.showSaveDialog(frame)!=JFileChooser.APPROVE_OPTION) return;
        if(chooser.getSelectedFile().exists() && JOptionPane.showConfirmDialog(frame,"Replace existing report?","Confirm",
            JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION) return;
        StringBuilder report=new StringBuilder("Disaster Response Analytics\n");
        for(DisasterType t:DisasterType.values()) report.append(t).append(": ")
            .append(service.state.incidents.stream().filter(i -> i.type()==t).count()).append('\n');
        for(ReportStatus s:ReportStatus.values()) report.append(s).append(": ")
            .append(service.state.incidents.stream().filter(i -> i.status()==s).count()).append('\n');
        Files.writeString(chooser.getSelectedFile().toPath(),report.toString());
        JOptionPane.showMessageDialog(frame,"Report saved.");
    }
    private void tick() {
        if(current==null) return;
        try {
            int count=service.pollNotifications();
            if(count>0) {
                status.setText(" New alerts received: "+count+"  •  Open Alerts to view.");
                fill();
            }
        } catch(IOException e) { status.setText(" Unable to save notification state: "+e.getMessage()); }
    }
}
