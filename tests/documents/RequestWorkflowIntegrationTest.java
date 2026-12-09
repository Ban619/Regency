import java.awt.Component;
import java.awt.Container;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingUtilities;

public final class RequestWorkflowIntegrationTest {
    private RequestWorkflowIntegrationTest() {}

    public static void main(String[] args) throws Exception {
        Path temporaryDirectory = Files.createTempDirectory("request-workflow-integration-");
        try {
            RbacService accessControl = RbacService.load();
            GuestRequestService requests = new GuestRequestService(
                    temporaryDirectory.resolve("requests.db"), accessControl);
            accessControl.setCurrentRole(Role.GUEST);
            PublicServiceRequest request = requests.submit(PublicServiceRequest.Type.HEARING,
                    "Taylor Citizen", "555-0101", "Requests a hearing appointment.", "Citizen");

            accessControl.setCurrentRole(Role.MEMBER);
            PortalData data = new PortalData(accessControl);
            LocalDocumentService documents = new LocalDocumentService(
                    temporaryDirectory.resolve("documents"), accessControl);
            Path attachment = temporaryDirectory.resolve("supporting-document.pdf");
            Files.writeString(attachment, "sample document");

            ManagedDocument document = documents.addDocument(request.applicantName(),
                    request.reference(), "Other supporting document", attachment, "member01");

            check(document.caseReference().equals(request.reference()),
                    "Uploaded document should retain the source request tracking code.");
            check(document.applicantName().equals(request.applicantName()),
                    "Uploaded document should retain the request applicant.");

            AtomicReference<PublicServiceRequest> appointmentAction = new AtomicReference<>();
            AtomicReference<PublicServiceRequest> documentAction = new AtomicReference<>();
            SwingUtilities.invokeAndWait(() -> {
                JPanel review = gr_ui.create(requests, true, () -> {}, ignored -> true,
                        appointmentAction::set, documentAction::set);
                findTable(review).setRowSelectionInterval(0, 0);
                findButton(review, "Schedule appointment").doClick();
                JButton upload = findButton(review, "+  Upload supporting document");
                check(UiTheme.WHITE.equals(upload.getBackground())
                                && UiTheme.INK.equals(upload.getForeground())
                                && upload.isOpaque() && upload.isContentAreaFilled()
                                && upload.isBorderPainted() && upload.getFont().isBold(),
                        "Document upload should use the shared outlined create-button style.");
                upload.doClick();
                check(appointmentAction.get() == request,
                        "Schedule action should receive the selected request.");
                check(documentAction.get() == request,
                        "Document action should receive the selected request.");
            });

            Appointment appointment = data.bookAppointmentForRequest(request.reference(),
                    request.applicantName(), "Appointment assistance", "31 Dec 2099, 23:59");
            check(appointment.requestReference().equals(request.reference()),
                    "Appointment should retain the source request tracking code.");
            check(appointment.applicantName().equals(request.applicantName()),
                    "Appointment should retain the request applicant.");
            try {
                data.bookAppointmentForRequest(request.reference(), request.applicantName(),
                        "Appointment assistance", "30 Dec 2099, 23:59");
                throw new AssertionError("A request should not receive duplicate active appointments.");
            } catch (IllegalArgumentException expected) {
                check(expected.getMessage().contains("already has an active appointment"),
                        "Duplicate appointment rejection should explain the existing booking.");
            }

            SwingUtilities.invokeAndWait(() -> {
                JPanel review = gr_ui.create(requests, true, () -> {},
                        candidate -> data.appointments().stream().noneMatch(existing ->
                                candidate.reference().equals(existing.requestReference())
                                        && !existing.isCancelled()),
                        ignored -> {}, ignored -> {});
                findTable(review).setRowSelectionInterval(0, 0);
                check(!findButton(review, "Schedule appointment").isEnabled(),
                        "The review queue should disable scheduling after an active booking.");
                JTable appointmentTable = findTable(ap_ui.create(data, accessControl, () -> {}));
                check(appointmentTable.getModel().getValueAt(0, 1).equals(request.applicantName()),
                        "Linked appointment should display its applicant.");
                check(appointmentTable.getModel().getValueAt(0, 2).equals(request.reference()),
                        "Linked appointment should display its request code.");
            });

            data.cancelAppointment(appointment);
            Appointment rescheduled = data.bookAppointmentForRequest(request.reference(),
                    request.applicantName(), "Appointment assistance", "29 Dec 2099, 23:59");
            check(!rescheduled.isCancelled(),
                    "A cancelled request appointment should allow rescheduling.");
            System.out.println("PASS: reviewed requests flow into linked appointments and documents.");
        } finally {
            try (var paths = Files.walk(temporaryDirectory)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(path);
                }
            }
        }
    }

    private static JButton findButton(Component component, String text) {
        if (component instanceof JButton button && button.getText().equals(text)) {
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
        throw new AssertionError("Button not found: " + text);
    }

    private static JButton findButtonOrNull(Component component, String text) {
        if (component instanceof JButton button && button.getText().equals(text)) {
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

    private static JTable findTable(Component component) {
        JTable table = findTableOrNull(component);
        if (table == null) {
            throw new AssertionError("Appointment table not found.");
        }
        return table;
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