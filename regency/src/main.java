import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public final class main {
    private main() {}
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception exception) {
                System.err.println("Could not load the system look and feel: " + exception.getMessage());
            }
            new PortalFrame().setVisible(true);
        });
    }
}


