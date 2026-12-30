package org.disaster;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;
import org.disaster.Model.*;

public final class ResponseService {
    private final FileStore store;
    final State state;
    public ResponseService(FileStore store) throws IOException {
        this.store = store;
        state = store.load();
        if (state.users.isEmpty()) {
            state.users.add(Model.user(state.id(), "Demo Administrator", "admin@demo.local",
                Passwords.hash("AdminDemo2026!"), "112", Role.ADMIN, true));
            state.users.add(Model.user(state.id(), "Demo Resident", "resident@demo.local",
                Passwords.hash("ResidentDemo2026!"), "112", Role.RESIDENT, true));
            for (String[] c : new String[][] {
                {"Police", "100", "Telangana", "Police emergency"},
                {"Fire department", "101", "Telangana", "Fire emergency"},
                {"Ambulance", "108", "Telangana", "Emergency ambulance"},
                {"Disaster control room", "1070", "Telangana", "State control room"},
                {"Emergency response", "112", "Telangana", "Integrated emergency number"}
            }) { long id = state.id(); state.contacts.put(id, new Contact(id,c[0],c[1],c[2],c[3])); }
            long shelter = state.id();
            state.shelters.add(new Shelter(shelter,"Demo Community Shelter","Example address","Hyderabad",100,20,"Not configured"));
            long team = state.id();
            state.teams.put(team,new Team(team,"Demo Rescue Team","Not configured"));
            save();
        }
    }
    private void save() throws IOException { store.save(state); }
    private static String required(String value, String field) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(field + " is required.");
        return value.trim();
    }
    public User login(String email, String password, Role role) {
        return state.users.stream().filter(u -> u.active() && u.role()==role &&
            u.email().equalsIgnoreCase(email.trim()) && Passwords.matches(password,u.passwordHash()))
            .findFirst().orElseThrow(() -> new IllegalArgumentException("Incorrect account details."));
    }
    public void register(String name, String email, String password, String contact) throws IOException {
        email = required(email,"Email");
        if (!email.contains("@")) throw new IllegalArgumentException("Enter a valid email.");
        final String address = email;
        if (state.users.stream().anyMatch(u -> u.email().equalsIgnoreCase(address)))
            throw new IllegalArgumentException("Email already registered.");
        if (password.length()<8) throw new IllegalArgumentException("Use at least 8 password characters.");
        state.users.add(Model.user(state.id(),required(name,"Name"),email,Passwords.hash(password),
            required(contact,"Emergency contact"),Role.RESIDENT,true));
        save();
    }
    private void admin(User actor) {
        if (actor.role()!=Role.ADMIN || state.users.stream().noneMatch(u -> u.id()==actor.id() && u.active()))
            throw new IllegalArgumentException("Administrator access required.");
    }
    private Incident incident(long id) {
        return state.incidents.stream().filter(i -> i.id()==id).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Incident not found."));
    }
    private void event(long id,String text) {
        state.history.add(new History(state.id(),id,text,LocalDateTime.now()));
    }
    private void status(Incident i,ReportStatus status) {
        state.incidents.remove(i);
        state.incidents.add(new Incident(i.id(),i.userId(),i.type(),i.location(),i.description(),i.severity(),status,i.created()));
    }
    public void profile(User u,String name,String contact) throws IOException {
        name=required(name,"Name"); contact=required(contact,"Emergency contact");
        state.users.removeIf(x -> x.id()==u.id());
        state.users.add(Model.user(u.id(),required(name,"Name"),u.email(),u.passwordHash(),
            required(contact,"Emergency contact"),u.role(),u.active()));
        save();
    }
    public void report(User u,DisasterType type,String location,String description,Severity severity) throws IOException {
        long id=state.id();
        state.incidents.add(new Incident(id,u.id(),type,required(location,"Location"),
            required(description,"Description"),severity,ReportStatus.PENDING,LocalDateTime.now()));
        event(id,"Report submitted"); save();
    }
    public void verify(User a,long id,boolean approved) throws IOException {
        admin(a); Incident i=incident(id);
        if(i.status()!=ReportStatus.PENDING) throw new IllegalArgumentException("Only pending reports can be reviewed.");
        status(i,approved?ReportStatus.VERIFIED:ReportStatus.REJECTED);
        event(id,approved?"Report verified":"Report rejected"); save();
    }
    public void broadcast(User a,long id,String instructions) throws IOException {
        admin(a); Incident i=incident(id);
        if(i.status()!=ReportStatus.VERIFIED) throw new IllegalArgumentException("Verify the report first.");
        state.alerts.add(new Alert(state.id(),id,required(instructions,"Safety instructions"),true,LocalDateTime.now()));
        state.notifications.add(id); event(id,"Alert broadcast"); save();
    }
    public void closeAlert(User a,long id) throws IOException {
        admin(a);
        Alert alert=state.alerts.stream().filter(x -> x.id()==id).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Alert not found."));
        state.alerts.remove(alert);
        state.alerts.add(new Alert(id,alert.incidentId(),alert.instructions(),false,alert.created()));
        event(alert.incidentId(),"Alert closed"); save();
    }
    public void updateAlert(User a,long id,String instructions) throws IOException {
        admin(a);
        Alert old=state.alerts.stream().filter(x -> x.id()==id && x.active()).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Active alert not found."));
        String text=required(instructions,"Safety instructions");
        state.alerts.remove(old);
        state.alerts.add(new Alert(id,old.incidentId(),text,true,old.created()));
        state.notifications.add(old.incidentId()); event(old.incidentId(),"Alert updated"); save();
    }
    public void assign(User a,long incidentId,long teamId) throws IOException {
        admin(a);
        if(incident(incidentId).status()!=ReportStatus.VERIFIED) throw new IllegalArgumentException("Verify the report first.");
        if(!state.teams.containsKey(teamId)) throw new IllegalArgumentException("Team not found.");
        if(state.assignments.stream().anyMatch(x -> x.teamId()==teamId && x.progress()!=Progress.COMPLETED))
            throw new IllegalArgumentException("Team is already assigned.");
        state.assignments.add(new Assignment(state.id(),incidentId,teamId,Progress.DISPATCHED));
        event(incidentId,"Team dispatched"); save();
    }
    public void advance(User a,long id) throws IOException {
        admin(a);
        Assignment x=state.assignments.stream().filter(t -> t.id()==id).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Assignment not found."));
        if(x.progress()==Progress.COMPLETED) throw new IllegalArgumentException("Assignment is complete.");
        Progress next=x.progress()==Progress.DISPATCHED?Progress.ON_SITE:Progress.COMPLETED;
        state.assignments.remove(x); state.assignments.add(new Assignment(id,x.incidentId(),x.teamId(),next));
        event(x.incidentId(),"Rescue: "+next);
        if(next==Progress.COMPLETED && state.assignments.stream().filter(t -> t.incidentId()==x.incidentId())
            .allMatch(t -> t.progress()==Progress.COMPLETED)) status(incident(x.incidentId()),ReportStatus.RESOLVED);
        save();
    }
    public void shelter(User a,long id,String name,String address,String area,int capacity,int occupied,String phone) throws IOException {
        admin(a);
        if(capacity<1 || occupied<0 || occupied>capacity) throw new IllegalArgumentException("Invalid capacity or occupancy.");
        Shelter s=new Shelter(id==0?state.id():id,required(name,"Name"),required(address,"Address"),
            required(area,"Area"),capacity,occupied,required(phone,"Phone"));
        if(id!=0 && state.shelters.stream().noneMatch(x -> x.id()==id)) throw new IllegalArgumentException("Shelter not found.");
        state.shelters.removeIf(x -> x.id()==id); state.shelters.add(s); save();
    }
    public void team(User a,long id,String name,String phone) throws IOException {
        admin(a);
        if(id!=0 && !state.teams.containsKey(id)) throw new IllegalArgumentException("Team not found.");
        Team t=new Team(id==0?state.id():id,required(name,"Name"),required(phone,"Phone"));
        state.teams.put(t.id(),t); save();
    }
    public void contact(User a,long id,String service,String phone,String area,String details) throws IOException {
        admin(a);
        if(id!=0 && !state.contacts.containsKey(id)) throw new IllegalArgumentException("Contact not found.");
        Contact c=new Contact(id==0?state.id():id,required(service,"Service"),required(phone,"Phone"),
            required(area,"Area"),required(details,"Details"));
        state.contacts.put(c.id(),c); save();
    }
    public void request(User u,String location,String details) throws IOException {
        state.assistance.add(new Assistance(state.id(),u.id(),required(location,"Location"),
            required(details,"Details"),"PENDING",LocalDateTime.now())); save();
    }
    public void requestStatus(User a,long id,String status) throws IOException {
        admin(a);
        if(!Set.of("PENDING","IN_PROGRESS","COMPLETED").contains(status)) throw new IllegalArgumentException("Invalid status.");
        Assistance r=state.assistance.stream().filter(x -> x.id()==id).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Request not found."));
        state.assistance.remove(r); state.assistance.add(new Assistance(id,r.userId(),r.location(),r.details(),status,r.created())); save();
    }
    public void setActive(User a,long id,boolean active) throws IOException {
        admin(a);
        User u=state.users.stream().filter(x -> x.id()==id).findFirst().orElseThrow(() -> new IllegalArgumentException("User not found."));
        if(u.role()==Role.ADMIN) throw new IllegalArgumentException("Administrator accounts cannot be changed here.");
        state.users.remove(u); state.users.add(Model.user(id,u.name(),u.email(),u.passwordHash(),u.emergencyContact(),u.role(),active)); save();
    }
    public int pollNotifications() throws IOException {
        int count=state.notifications.size();
        if(count>0) { state.notifications.clear(); save(); }
        return count;
    }
}
