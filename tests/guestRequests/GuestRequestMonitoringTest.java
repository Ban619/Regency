import java.awt.Component;
import java.awt.Container;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

public final class GuestRequestMonitoringTest {
    private GuestRequestMonitoringTest() {}

    public static void main(String[] args) throws Exception {
        Path temporaryDirectory = Files.createTempDirectory("guest-request-monitor-");
        try {
            RbacService access = RbacService.load();
            access.setCurrentRole(Role.GUEST);
            Path store = temporaryDirectory.resolve("requests.db");
            GuestRequestService requests = new GuestRequestService(store, access);
            PublicServiceRequest submitted = requests.submit(
                    PublicServiceRequest.Type.BIRTH_CERTIFICATE,
                    "Jordan Example", "555-0101", "Please issue a birth certificate.", "Citizen");
            GuestRequestService reloaded = new GuestRequestService(store, access);

            JPanel[] monitorPage = new JPanel[1];
            SwingUtilities.invokeAndWait(() -> {
                monitorPage[0] = gm_ui.create(reloaded, submitted.reference());
                check(submitted.reference().equals(findTextField(monitorPage[0]).getText()),
                        "Monitor Requests did not receive the submitted tracking code.");
                check(findLabelContaining(monitorPage[0], submitted.reference()) != null,
                        "Monitor Requests did not show the submitted request status.");
                String progress = findTextArea(monitorPage[0]).getText();
                check(progress.contains("Applicant: Jordan Example")
                                && progress.contains("Please issue a birth certificate.")
                                && progress.contains("Submitted"),
                        "Monitor Requests did not display the persisted request details.");
            });
            System.out.println("PASS: submitted requests load in Monitor Requests by tracking code.");
        } finally {
            try (var paths = Files.walk(temporaryDirectory)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(path);
                }
            }
        }
    }

    private static JTextField findTextField(Component component) {
        if (component instanceof JTextField field) {
            return field;
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                JTextField field = findTextFieldOrNull(child);
                if (field != null) {
                    return field;
                }
            }
        }
        throw new AssertionError("Tracking-code field was not found.");
    }

    private static JTextField findTextFieldOrNull(Component component) {
        if (component instanceof JTextField field) {
            return field;
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                JTextField field = findTextFieldOrNull(child);
                if (field != null) {
                    return field;
                }
            }
        }
        return null;
    }

    private static JTextArea findTextArea(Component component) {
        if (component instanceof JTextArea area) {
            return area;
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                JTextArea area = findTextAreaOrNull(child);
                if (area != null) {
                    return area;
                }
            }
        }
        throw new AssertionError("Request progress details were not found.");
    }

    private static JTextArea findTextAreaOrNull(Component component) {
        if (component instanceof JTextArea area) {
            return area;
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                JTextArea area = findTextAreaOrNull(child);
                if (area != null) {
                    return area;
                }
            }
        }
        return null;
    }

    private static JLabel findLabelContaining(Component component, String text) {
        if (component instanceof JLabel label && label.getText().contains(text)) {
            return label;
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                JLabel label = findLabelContainingOrNull(child, text);
                if (label != null) {
                    return label;
                }
            }
        }
        return null;
    }

    private static JLabel findLabelContainingOrNull(Component component, String text) {
        if (component instanceof JLabel label && label.getText().contains(text)) {
            return label;
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                JLabel label = findLabelContainingOrNull(child, text);
                if (label != null) {
                    return label;
                }
            }
        }
        return null;
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
