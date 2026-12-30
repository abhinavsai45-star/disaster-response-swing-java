package org.disaster;

import javax.swing.*;
import java.nio.file.Path;

public final class Main {
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            ResponseService service=new ResponseService(new FileStore(Path.of("data","disaster.dat")));
            SwingUtilities.invokeLater(() -> new Dashboard(service).show());
        } catch(Exception e) {
            System.err.println("Unable to start the application: "+e.getMessage());
            JOptionPane.showMessageDialog(null,"Unable to start: "+e.getMessage(),"Startup error",JOptionPane.ERROR_MESSAGE);
        }
    }
}
