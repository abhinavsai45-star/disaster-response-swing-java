package org.disaster;

import java.io.*;
import java.nio.file.*;
import org.disaster.Model.State;

public final class FileStore {
    private final Path file;
    public FileStore(Path file) { this.file = file.toAbsolutePath(); }
    public State load() throws IOException {
        if (!Files.exists(file)) return new State();
        try (ObjectInputStream in = new ObjectInputStream(Files.newInputStream(file))) {
            Object value = in.readObject();
            if (value instanceof State state) return state;
            throw new IOException("Unexpected data file format.");
        } catch (ClassNotFoundException e) { throw new IOException("Unable to read saved data.", e); }
    }
    public void save(State state) throws IOException {
        Files.createDirectories(file.getParent());
        Path temp = Files.createTempFile(file.getParent(), "disaster-", ".tmp");
        try {
            try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(temp))) {
                out.writeObject(state);
            }
            try { Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
            catch (AtomicMoveNotSupportedException e) { Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING); }
        } finally { Files.deleteIfExists(temp); }
    }
    public Path location() { return file; }
}
