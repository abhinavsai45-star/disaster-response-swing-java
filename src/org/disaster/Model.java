package org.disaster;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.*;

public final class Model {
    private Model() {}
    public enum DisasterType { FLOOD, EARTHQUAKE, CYCLONE, FIRE, LANDSLIDE }
    public enum Severity { LOW, MEDIUM, HIGH, CRITICAL }
    public enum ReportStatus { PENDING, VERIFIED, REJECTED, RESOLVED }
    public enum Progress { DISPATCHED, ON_SITE, COMPLETED }
    public enum Role { RESIDENT, ADMIN }

    public abstract static class User implements Serializable {
        private final long id;
        private final String name,email,passwordHash,emergencyContact;
        private final boolean active;
        protected User(long id,String name,String email,String passwordHash,String emergencyContact,boolean active) {
            this.id=id; this.name=name; this.email=email; this.passwordHash=passwordHash;
            this.emergencyContact=emergencyContact; this.active=active;
        }
        public long id() { return id; }
        public String name() { return name; }
        public String email() { return email; }
        public String passwordHash() { return passwordHash; }
        public String emergencyContact() { return emergencyContact; }
        public boolean active() { return active; }
        public abstract Role role();
    }
    public static final class Resident extends User {
        public Resident(long id,String n,String e,String p,String c,boolean a) { super(id,n,e,p,c,a); }
        @Override public Role role() { return Role.RESIDENT; }
    }
    public static final class Administrator extends User {
        public Administrator(long id,String n,String e,String p,String c,boolean a) { super(id,n,e,p,c,a); }
        @Override public Role role() { return Role.ADMIN; }
    }
    public static User user(long id,String n,String e,String p,String c,Role role,boolean active) {
        return role==Role.ADMIN ? new Administrator(id,n,e,p,c,active) : new Resident(id,n,e,p,c,active);
    }
    public record Incident(long id, long userId, DisasterType type, String location,
                           String description, Severity severity, ReportStatus status,
                           LocalDateTime created) implements Serializable {}
    public record Alert(long id, long incidentId, String instructions, boolean active,
                        LocalDateTime created) implements Serializable {}
    public record Shelter(long id, String name, String address, String area, int capacity,
                          int occupied, String phone) implements Serializable {
        public int available() { return capacity - occupied; }
    }
    public record Team(long id, String name, String contact) implements Serializable {}
    public record Assignment(long id, long incidentId, long teamId, Progress progress) implements Serializable {}
    public record Contact(long id, String service, String phone, String area, String details) implements Serializable {}
    public record Assistance(long id, long userId, String location, String details,
                             String status, LocalDateTime created) implements Serializable {}
    public record History(long id, long incidentId, String event, LocalDateTime time) implements Serializable {}

    public static final class State implements Serializable {
        private static final long serialVersionUID = 1L;
        long nextId = 1;
        final ArrayList<User> users = new ArrayList<>();
        final ArrayList<Incident> incidents = new ArrayList<>();
        final ArrayList<Alert> alerts = new ArrayList<>();
        final ArrayList<Shelter> shelters = new ArrayList<>();
        final HashMap<Long, Team> teams = new HashMap<>();
        final ArrayList<Assignment> assignments = new ArrayList<>();
        final HashMap<Long, Contact> contacts = new HashMap<>();
        final ArrayList<Assistance> assistance = new ArrayList<>();
        final ArrayList<History> history = new ArrayList<>();
        final Queue<Long> notifications = new ArrayDeque<>();
        long id() { return nextId++; }
    }
}
