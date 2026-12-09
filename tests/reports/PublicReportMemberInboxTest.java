import java.awt.Component;
import java.awt.Container;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingUtilities;

public final class PublicReportMemberInboxTest {
    private PublicReportMemberInboxTest() {}

    public static void main(String[] args) throws Exception {
        Path temporaryDirectory = Files.createTempDirectory("public-report-member-inbox-");
        try {
            Path store = temporaryDirectory.resolve("public-reports.db");
            RbacService access = RbacService.load();
            access.setCurrentRole(Role.GUEST);
            PublicReportService citizenReports = new PublicReportService(store, access);
            PublicReport submitted = citizenReports.submit("Road flooding near school",
                    "Public safety", "Barangay 12", "Water is blocking the school access road.",
                    "555-0101", "citizen01");

            access.setCurrentRole(Role.MEMBER);
            PublicReportService memberReports = new PublicReportService(store, access);
            JPanel[] page = new JPanel[1];
            SwingUtilities.invokeAndWait(() -> {
                page[0] = pr_ui.create(memberReports, () -> {});
                JTable table = findTable(page[0]);
                check(table.getRowCount() == 1,
                        "Member Reports should contain the Citizen-submitted report.");
                check(submitted.reference().equals(table.getValueAt(0, 0))
                                && "Road flooding near school".equals(table.getValueAt(0, 1))
                                && "Submitted".equals(table.getValueAt(0, 4)),
                        "The Member Reports table should display the submitted report details.");
            });
        } finally {
            try (var paths = Files.walk(temporaryDirectory)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(path);
                }
            }
        }
        System.out.println("PASS: Citizen-submitted reports are persisted and visible to Members.");
    }

    private static JTable findTable(Component component) {
        if (component instanceof JTable table) {
            return table;
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                JTable table = findTableOrNull(child);
                if (table != null) {
                    return table;
                }
            }
        }
        throw new AssertionError("Member Reports table was not found.");
    }

    private static JTable findTableOrNull(Component component) {
        if (component instanceof JTable table) {
            return table;
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                JTable table = findTableOrNull(child);
                if (table != null) {
                    return table;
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