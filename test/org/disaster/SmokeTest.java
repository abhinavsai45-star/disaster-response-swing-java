package org.disaster;

import java.nio.file.*;
import org.disaster.Model.*;

public final class SmokeTest {
    public static void main(String[] args) throws Exception {
        Path directory=Files.createTempDirectory("disaster-test-");
        Path file=directory.resolve("test.dat");
        try {
            ResponseService s=new ResponseService(new FileStore(file));
            User admin=s.login("admin@demo.local","AdminDemo2026!",Role.ADMIN);
            s.register("Test Resident","test@example.com","TestPassword123","112");
            User resident=s.login("test@example.com","TestPassword123",Role.RESIDENT);
            s.report(resident,DisasterType.FLOOD,"Hyderabad","Test incident",Severity.HIGH);
            long report=s.state.incidents.get(0).id();
            s.verify(admin,report,true);
            s.broadcast(admin,report,"Move to a safe location.");
            long team=s.state.teams.keySet().iterator().next();
            s.assign(admin,report,team);
            long assignment=s.state.assignments.get(0).id();
            s.advance(admin,assignment); s.advance(admin,assignment);
            s.request(resident,"Hyderabad","Test assistance request");
            ResponseService restored=new ResponseService(new FileStore(file));
            if(restored.state.incidents.get(0).status()!=ReportStatus.RESOLVED ||
               restored.state.alerts.size()!=1 || restored.state.assistance.size()!=1 ||
               restored.state.history.size()<5) throw new AssertionError("Persistence or workflow failed");
            System.out.println("Smoke test passed.");
        } finally {
            Files.deleteIfExists(file); Files.deleteIfExists(directory);
        }
    }
}
