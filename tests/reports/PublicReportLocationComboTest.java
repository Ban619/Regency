import java.awt.Component;
import java.awt.Container;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

public final class PublicReportLocationComboTest {
    private PublicReportLocationComboTest() {}

    public static void main(String[] args) throws Exception {
        Path temporaryDirectory = Files.createTempDirectory("public-report-location-combo-");
        try {
            RbacService access = RbacService.load();
            access.setCurrentRole(Role.GUEST);
            PublicReportService reports = new PublicReportService(
                    temporaryDirectory.resolve("public-reports.db"), access);
            JComboBox<?>[] location = new JComboBox<?>[1];
            JTextField[] editor = new JTextField[1];

            SwingUtilities.invokeAndWait(() -> {
                JPanel page = grs_ui.create(reports, "citizen01", () -> {});
                location[0] = findComboBox(page);
                editor[0] = (JTextField) location[0].getEditor().getEditorComponent();
                editor[0].setText("Barangay 10");
            });
            SwingUtilities.invokeAndWait(() -> {
                check("Barangay 10".equals(editor[0].getText()),
                        "Filtering must preserve the typed barangay text.");
                check(location[0].getItemCount() == 1
                                && "Barangay 10".equals(location[0].getItemAt(0)),
                        "Typing a barangay should filter the suggestions.");

                editor[0].setText("Barangay 1");
                editor[0].setCaretPosition(4);
            });
            SwingUtilities.invokeAndWait(() -> {
                check("Barangay 1".equals(editor[0].getText()),
                        "Editing a filtered value must preserve the input.");
                check(editor[0].getCaretPosition() == 4,
                        "Filtering must not move the text caret.");

                editor[0].setText("North entrance");
            });
            SwingUtilities.invokeAndWait(() -> {
                check("North entrance".equals(editor[0].getText()),
                        "Free-text locations must remain available.");
                check(location[0].getItemCount() == 0,
                        "Unlisted free-text locations should not show unrelated suggestions.");
            });
        } finally {
            try (var paths = Files.walk(temporaryDirectory)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(path);
                }
            }
        }
        System.out.println("PASS: Report location suggestions filter without disrupting input.");
    }

    private static JComboBox<?> findComboBox(Component component) {
        if (component instanceof JComboBox<?> comboBox && comboBox.isEditable()) {
            return comboBox;
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                JComboBox<?> comboBox = findComboBoxOrNull(child);
                if (comboBox != null) {
                    return comboBox;
                }
            }
        }
        throw new AssertionError("Report location combo box was not found.");
    }

    private static JComboBox<?> findComboBoxOrNull(Component component) {
        if (component instanceof JComboBox<?> comboBox && comboBox.isEditable()) {
            return comboBox;
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                JComboBox<?> comboBox = findComboBoxOrNull(child);
                if (comboBox != null) {
                    return comboBox;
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
