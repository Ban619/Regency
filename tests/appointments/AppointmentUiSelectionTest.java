import java.awt.Component;
import java.awt.Container;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.JButton;
import javax.swing.JComboBox;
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
                JButton edit = findButton(page, "Edit selected");
                JButton delete = findButton(page, "Delete selected");
            JButton book = findButton(page, "+  Book appointment");
                check("All Status".equals(findComboBox(page).getItemAt(0)),
                    "Appointment status option should read All Status.");
                for (int row = 0; row < table.getModel().getRowCount(); row++) {
                check(!table.getModel().getValueAt(row, 1).toString().startsWith("SAMPLE-"),
                    "Appointment table should display a surname, not a sample record ID.");
                }
            check(UiTheme.WHITE.equals(book.getBackground())
                            && UiTheme.INK.equals(book.getForeground())
                            && book.isOpaque() && book.isContentAreaFilled()
                            && book.isBorderPainted() && book.getFont().isBold(),
                    "Booking should use the shared outlined create-button style.");

            check(table.getSelectionModel().getSelectionMode()
                            == ListSelectionModel.MULTIPLE_INTERVAL_SELECTION,
                    "Appointments should use standard keyboard-modified multi-selection.");
            check(!cancel.isEnabled(), "Cancel selected should be disabled before selection.");
                check(!edit.isEnabled() && !delete.isEnabled(),
                    "Edit/delete actions should be disabled before selection.");

            int firstBookedRow = findThreeConsecutiveBookedRows(table);
            table.setRowSelectionInterval(firstBookedRow, firstBookedRow + 2);
            check(table.getSelectedRows().length == 3,
                    "Standard range selection should select three appointments.");
            check(cancel.isEnabled(), "Selecting booked appointments should enable cancellation.");
                check(!edit.isEnabled() && delete.isEnabled(),
                    "Multiple selection should allow delete but not single-row editing.");
            cancel.doClick();
        });

        long cancelledAfter = data.appointments().stream()
                .filter(Appointment::isCancelled)
                .count();
        check(cancelledAfter - cancelledBefore == 3,
                "Cancel selected should cancel the selected range.");
        check(refreshCount.get() == 1, "The appointment page should refresh once after cancellation.");
        Appointment created = data.bookAppointment("SAMPLE-1001", "Birth record inquiry",
            "31 Dec 2099, 09:00");
        check(!created.applicantName().startsWith("SAMPLE-"),
            "New appointments should store a sample surname for display.");
        data.updateAppointment(created, "Certified copy request", "31 Dec 2099, 10:00");
        check(created.service().equals("Certified copy request")
                && created.slot().equals("31 Dec 2099, 10:00"),
            "Appointment update did not persist its changed fields.");
        data.deleteAppointment(created);
        check(!data.appointments().contains(created), "Appointment deletion did not remove the record.");
        System.out.println("PASS: Appointment search labels, range cancel, and CRUD data operations.");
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

    private static JComboBox<?> findComboBox(Component component) {
        if (component instanceof JComboBox<?> comboBox) {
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
        throw new AssertionError("Appointment status filter was not found.");
    }

    private static JComboBox<?> findComboBoxOrNull(Component component) {
        if (component instanceof JComboBox<?> comboBox) {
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