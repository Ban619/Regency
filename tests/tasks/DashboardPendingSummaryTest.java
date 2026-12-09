import java.awt.Component;
import java.awt.Container;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Locale;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

public final class DashboardPendingSummaryTest {
    private DashboardPendingSummaryTest() {}

    public static void main(String[] args) throws Exception {
        RbacService access = RbacService.load();
        access.setCurrentRole(Role.MEMBER);
        PortalData data = new PortalData(access);
        Path storage = Files.createTempDirectory("dashboard-pending-documents");
        try {
            LocalDocumentService documents = new LocalDocumentService(storage, access);
            Path upload = storage.resolve("pending-sample.pdf");
            Files.writeString(upload, "sample document");
            documents.addDocument("Dashboard Sample", "CASE-1", "Birth certificate",
                    upload, "member01");

            long pendingRegistry = data.citizenRecords().stream()
                    .filter(record -> {
                        String status = record.status().toUpperCase(Locale.ROOT);
                        return status.startsWith("NEW") || status.startsWith("UNDER REVIEW");
                    }).count();
            long pendingRequests = data.serviceRequests().stream()
                    .filter(request -> !request.status().equalsIgnoreCase("RESOLVED")).count();
            int expectedCount = data.openTaskCount() + (int) pendingRegistry
                    + (int) pendingRequests + 1;

            JPanel[] dashboard = new JPanel[1];
            SwingUtilities.invokeAndWait(() -> dashboard[0] = DashboardScreen.create(
                    data, documents, access, page -> {}));
            check(containsText(dashboard[0], "Open Actions: " + expectedCount),
                    "Task Pulse does not show the combined pending count.");
            check(containsText(dashboard[0], "Task ·")
                            && containsText(dashboard[0], "Civil Registry ·")
                            && containsText(dashboard[0], "Service Requests ·")
                            && containsText(dashboard[0], "Documents ·"),
                    "Pending preview does not include each available source.");
        } finally {
            try (var paths = Files.walk(storage)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(path);
                }
            }
        }
        System.out.println("PASS: Task Pulse combines pending items across all operational sources.");
    }

    private static boolean containsText(Component component, String text) {
        if (component instanceof JLabel label && label.getText().contains(text)) {
            return true;
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                if (containsText(child, text)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}