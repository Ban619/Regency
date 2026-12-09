import java.awt.Component;
import java.awt.Container;
import java.awt.event.InputEvent;
import java.awt.event.MouseEvent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingUtilities;

public final class DocumentReviewToggleTest {
    private DocumentReviewToggleTest() {}

    public static void main(String[] args) throws Exception {
        Path temporaryDirectory = Files.createTempDirectory("document-review-toggle-");
        try {
            RbacService accessControl = RbacService.load();
            accessControl.setCurrentRole(Role.MEMBER);
            LocalDocumentService documents = new LocalDocumentService(
                    temporaryDirectory.resolve("documents"), accessControl);
            Path attachment = temporaryDirectory.resolve("sample.pdf");
            Files.writeString(attachment, "sample attachment");
            documents.addDocument("Sample Applicant", "CASE-1", "Birth record copy",
                    attachment, "member01");

            SwingUtilities.invokeAndWait(() -> {
                JPanel page = dc_ui.create(documents, accessControl, "member01", () -> {});
                JTable table = findTable(page);
                JLabel selectedTitle = findLabel(page, "Select a document to review");
                JPanel reviewPanel = (JPanel) selectedTitle.getParent().getParent();

                check(!reviewPanel.isVisible(), "Review panel should start hidden.");
                table.setRowSelectionInterval(0, 0);
                check(reviewPanel.isVisible(), "Selecting a document should show its review panel.");

                int x = 5;
                int y = table.getRowHeight() / 2;
                long now = System.currentTimeMillis();
                table.dispatchEvent(new MouseEvent(table, MouseEvent.MOUSE_PRESSED, now,
                        InputEvent.BUTTON1_DOWN_MASK, x, y, 1, false, MouseEvent.BUTTON1));
                table.dispatchEvent(new MouseEvent(table, MouseEvent.MOUSE_RELEASED, now + 1,
                        0, x, y, 1, false, MouseEvent.BUTTON1));
                table.dispatchEvent(new MouseEvent(table, MouseEvent.MOUSE_CLICKED, now + 2,
                        0, x, y, 1, false, MouseEvent.BUTTON1));

                check(table.getSelectedRowCount() == 0,
                        "Clicking the selected document again should deselect it.");
                check(!reviewPanel.isVisible(), "Deselecting should close the review panel.");
            });
            System.out.println("PASS: document review opens on selection and closes on repeat click.");
        } finally {
            try (var paths = Files.walk(temporaryDirectory)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(path);
                }
            }
        }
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
        throw new AssertionError("Document table not found.");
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

    private static JLabel findLabel(Component component, String text) {
        if (component instanceof JLabel label && label.getText().equals(text)) {
            return label;
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                JLabel label = findLabelOrNull(child, text);
                if (label != null) {
                    return label;
                }
            }
        }
        throw new AssertionError("Review title not found.");
    }

    private static JLabel findLabelOrNull(Component component, String text) {
        if (component instanceof JLabel label && label.getText().equals(text)) {
            return label;
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                JLabel label = findLabelOrNull(child, text);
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