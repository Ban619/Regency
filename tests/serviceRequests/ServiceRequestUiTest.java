import java.awt.Component;
import java.awt.Container;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;

public final class ServiceRequestUiTest {
    private ServiceRequestUiTest() {}

    public static void main(String[] args) throws Exception {
        RbacService access = RbacService.load();
        access.setCurrentRole(Role.MEMBER);
        PortalData data = new PortalData(access);
        JPanel[] page = new JPanel[1];
        SwingUtilities.invokeAndWait(() -> {
            page[0] = sq_ui.create(data, access, () -> {});
            check(!containsText(page[0], "Service request queue")
                            && containsText(page[0], "+  New request"),
                    "The queue repeats its page heading or lost its create action.");
            JTable table = findTable(page[0]);
            check("CITIZEN".equals(table.getColumnName(1)),
                    "The citizen column should not include the sample marker.");
            check("Example".equals(citizenFor(table, "SR-2001"))
                            && "Sample".equals(citizenFor(table, "SR-2002"))
                            && "Citizen".equals(citizenFor(table, "SR-2010")),
                    "Service requests should display only the citizen surname.");
            for (int row = 0; row < table.getRowCount(); row++) {
                check(!table.getValueAt(row, 1).toString().startsWith("SAMPLE-"),
                        "A service request exposes the internal sample record ID.");
            }
        });
        verifyLinkedWorkflow(access, data);
        verifyCitizenInbox(access, data);
        System.out.println("PASS: Service request queue displays citizen surnames.");
    }

    private static void verifyCitizenInbox(RbacService access, PortalData data) throws Exception {
        Path storage = Files.createTempDirectory("citizen-service-request-inbox-");
        try {
            GuestRequestService citizenRequests = new GuestRequestService(
                    storage.resolve("citizen-requests.db"), access);
            access.setCurrentRole(Role.GUEST);
            PublicServiceRequest submitted = citizenRequests.submit(
                    PublicServiceRequest.Type.BIRTH_CERTIFICATE, "Avery Citizen",
                    "555-0101", "Requests a certified birth record.", "citizen01");
            access.setCurrentRole(Role.MEMBER);
            LocalDocumentService documents = new LocalDocumentService(
                    storage.resolve("documents"), access);

            JPanel[] page = new JPanel[1];
            SwingUtilities.invokeAndWait(() -> {
                page[0] = sq_ui.create(data, documents, "member01", citizenRequests,
                        access, ignored -> {});
                JTabbedPane tabs = findTabbedPane(page[0]);
                check(tabs.getTabCount() == 2
                                && "Citizen submissions".equals(tabs.getTitleAt(1)),
                        "Member Service Requests should include a Citizen submissions tab.");
                JPanel citizenTab = (JPanel) tabs.getComponentAt(1);
                JTable table = findTable(citizenTab);
                check(table.getRowCount() == 1
                                && submitted.reference().equals(table.getValueAt(0, 0))
                                && "Avery Citizen".equals(table.getValueAt(0, 2)),
                        "Citizen-submitted request is missing from the member inbox.");
                table.setRowSelectionInterval(0, 0);
                check(findButton(citizenTab, "Schedule appointment").isEnabled()
                                && findButton(citizenTab, "+  Upload supporting document").isEnabled(),
                        "Member review actions should be available on the citizen request.");
            });
        } finally {
            try (var paths = Files.walk(storage)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(path);
                }
            }
        }
    }

    private static JTabbedPane findTabbedPane(Component component) {
        if (component instanceof JTabbedPane tabs) {
            return tabs;
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                JTabbedPane tabs = findTabbedPaneOrNull(child);
                if (tabs != null) {
                    return tabs;
                }
            }
        }
        throw new AssertionError("Service request tabs were not found.");
    }

    private static JTabbedPane findTabbedPaneOrNull(Component component) {
        if (component instanceof JTabbedPane tabs) {
            return tabs;
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                JTabbedPane tabs = findTabbedPaneOrNull(child);
                if (tabs != null) {
                    return tabs;
                }
            }
        }
        return null;
    }

    private static void verifyLinkedWorkflow(RbacService access, PortalData data) throws Exception {
        Path storage = Files.createTempDirectory("service-request-linked-workflow-");
        try {
            LocalDocumentService documents = new LocalDocumentService(storage, access);
            ServiceRequest request = data.serviceRequests().get(0);
            String applicant = data.citizenRecords().stream()
                    .filter(citizen -> citizen.recordId().equals(request.citizenId()))
                    .findFirst().orElseThrow().fullName();
            JPanel[] queue = new JPanel[1];
            SwingUtilities.invokeAndWait(() -> {
                queue[0] = sq_ui.create(data, documents, "member01", access, page -> {});
                JTable table = findTable(queue[0]);
                selectTicket(table, request.ticket());
                check(findButton(queue[0], "Upload requirements").isEnabled(),
                        "Selected citizen request should allow document upload.");
                check(!findButton(queue[0], "Schedule collection").isEnabled(),
                        "Collection scheduling should wait until a document is linked.");
            });

            Path attachment = storage.resolve("registry-copy.pdf");
            Files.writeString(attachment, "sample registry document");
            documents.addDocument(applicant, request.ticket(), "Birth record copy",
                    attachment, "member01");

            SwingUtilities.invokeAndWait(() -> {
                queue[0] = sq_ui.create(data, documents, "member01", access, page -> {});
                selectTicket(findTable(queue[0]), request.ticket());
                check(findButton(queue[0], "Schedule collection").isEnabled(),
                        "Linked document should enable collection scheduling.");

                JPanel documentPage = dc_ui.create(documents, access, "member01", () -> {});
                JTable documentTable = findTable(documentPage);
                check(hasTableValue(documentTable, 0, request.ticket()),
                        "Uploaded requirement should appear under its service-request ticket.");
            });

            Appointment appointment = data.bookAppointmentForRequest(request.ticket(), applicant,
                    request.service(), "31 Dec 2099, 23:59");
            JPanel appointmentPage = ap_ui.create(data, access, () -> {});
            JTable appointmentTable = findTable(appointmentPage);
            check(hasTableValue(appointmentTable, 2, request.ticket()),
                    "Collection appointment should retain its service-request ticket.");
            check(hasTableValue(appointmentTable, 1, applicant),
                    "Collection appointment should retain the requesting citizen.");
            check(appointment.requestReference().equals(request.ticket()),
                    "Appointment record is not linked to the citizen request.");
        } finally {
            try (var paths = Files.walk(storage)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(path);
                }
            }
        }
    }

    private static void selectTicket(JTable table, String ticket) {
        for (int row = 0; row < table.getRowCount(); row++) {
            if (ticket.equals(table.getValueAt(row, 0))) {
                table.setRowSelectionInterval(row, row);
                return;
            }
        }
        throw new AssertionError("Service request not found: " + ticket);
    }

    private static boolean hasTableValue(JTable table, int column, String value) {
        for (int row = 0; row < table.getRowCount(); row++) {
            if (value.equals(table.getValueAt(row, column))) {
                return true;
            }
        }
        return false;
    }

    private static JButton findButton(Component component, String text) {
        if (component instanceof JButton button && text.equals(button.getText())) {
            return button;
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                JButton button = findButtonOrNull(child, text);
                if (button != null) {
                    return button;
                }
            }
        }
        throw new AssertionError("Button was not found: " + text);
    }

    private static JButton findButtonOrNull(Component component, String text) {
        if (component instanceof JButton button && text.equals(button.getText())) {
            return button;
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                JButton button = findButtonOrNull(child, text);
                if (button != null) {
                    return button;
                }
            }
        }
        return null;
    }

    private static String citizenFor(JTable table, String ticket) {
        for (int row = 0; row < table.getRowCount(); row++) {
            if (ticket.equals(table.getValueAt(row, 0))) {
                return table.getValueAt(row, 1).toString();
            }
        }
        throw new AssertionError("Service request not found: " + ticket);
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
        throw new AssertionError("Service request table was not found.");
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

    private static boolean containsText(Component component, String text) {
        if (component instanceof JLabel label && text.equals(label.getText())
                || component instanceof JButton button && text.equals(button.getText())) {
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
