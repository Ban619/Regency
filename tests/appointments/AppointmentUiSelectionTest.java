import java.awt.Component;
import java.awt.Container;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;

public final class AppointmentUiSelectionTest {
    private AppointmentUiSelectionTest() {}

    public static void main(String[] args) throws Exception {
        RbacService accessControl = RbacService.load();
        accessControl.setCurrentRole(Role.MEMBER);
        PortalData data = new PortalData(accessControl);
        long cancelledBefore = data.appointments().stream()
                .filter(Appointment::isCancelled)
                .count();
        AtomicInteger refreshCount = new AtomicInteger();

        SwingUtilities.invokeAndWait(() -> {
            JPanel page = ap_ui.create(data, accessControl, refreshCount::incrementAndGet);
            JTable table = findTable(page);
            JButton cancel = findButton(page, "Cancel selected");
            JButton book = findButton(page, "+  Book appointment");
            check(UiTheme.WHITE.equals(book.getBackground())
                            && UiTheme.INK.equals(book.getForeground())
                            && book.isOpaque() && book.isContentAreaFilled()
                            && book.isBorderPainted() && book.getFont().isBold(),
                    "Booking should use the shared outlined create-button style.");

            check(table.getSelectionModel().getSelectionMode()
                            == ListSelectionModel.MULTIPLE_INTERVAL_SELECTION,
                    "Appointments should use standard keyboard-modified multi-selection.");
            check(!cancel.isEnabled(), "Cancel selected should be disabled before selection.");

            int firstBookedRow = findThreeConsecutiveBookedRows(table);
            table.setRowSelectionInterval(firstBookedRow, firstBookedRow + 2);
            check(table.getSelectedRows().length == 3,
                    "Standard range selection should select three appointments.");
            check(cancel.isEnabled(), "Selecting booked appointments should enable cancellation.");
            cancel.doClick();
        });

        long cancelledAfter = data.appointments().stream()
                .filter(Appointment::isCancelled)
                .count();
        check(cancelledAfter - cancelledBefore == 3,
                "Cancel selected should cancel the selected range.");
        check(refreshCount.get() == 1, "The appointment page should refresh once after cancellation.");
        System.out.println("PASS: Shift-key range selection cancels appointments as a group.");
    }

    private static int findThreeConsecutiveBookedRows(JTable table) {
        for (int firstRow = 0; firstRow <= table.getRowCount() - 3; firstRow++) {
            if ("BOOKED".equals(table.getValueAt(firstRow, 5))
                    && "BOOKED".equals(table.getValueAt(firstRow + 1, 5))
                    && "BOOKED".equals(table.getValueAt(firstRow + 2, 5))) {
                return firstRow;
            }
        }
        throw new AssertionError("Could not find three consecutive booked appointments.");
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

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}