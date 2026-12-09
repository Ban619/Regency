import java.awt.Component;
import java.awt.Container;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JButton;
import javax.swing.JLabel;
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
        System.out.println("PASS: Service request queue displays citizen surnames.");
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
