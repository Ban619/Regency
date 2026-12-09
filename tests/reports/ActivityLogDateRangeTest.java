import java.awt.Component;
import java.awt.Container;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

public final class ActivityLogDateRangeTest {
    private ActivityLogDateRangeTest() {}

    public static void main(String[] args) throws Exception {
        LocalDate from = LocalDate.now().minusDays(3);
        LocalDate through = from.plusDays(1);
        DateTimeFormatter eventTime = DateTimeFormatter.ofPattern(
            "dd MMM yyyy, HH:mm", Locale.ENGLISH);
        List<AuditEvent> events = List.of(
            new AuditEvent("Today, 09:42", "G. 8", "Viewed report", "TODAY"),
            new AuditEvent("Yesterday, 15:10", "A. Reyes", "Reviewed report", "YESTERDAY"),
            new AuditEvent(from.atTime(10, 0).format(eventTime),
                "G. 8", "Reviewed record", "B-2"),
            new AuditEvent(through.atTime(11, 0).format(eventTime),
                "A. Reyes", "Updated ticket", "C-3"));
        JPanel[] page = new JPanel[1];
        SwingUtilities.invokeAndWait(() -> {
            page[0] = al_ui.create(events);
            try {
                List<Component> datePickers = findDatePickers(page[0]);
                check(datePickers.size() == 2, "Expected separate from and through date pickers.");
                setPickerValue(datePickers.get(0), from);
                setPickerValue(datePickers.get(1), through);
            } catch (ClassCastException exception) {
                throw new AssertionError("Could not set up Activity Log date range test.", exception);
            }
            check(findTable(page[0]).getRowCount() == 2,
                    "Visible Dec 7-8 range should include both dates and exclude Dec 6.");
            check(!containsText(page[0], "From date must be on or before through date."),
                    "A visible ascending date range should not show a validation error.");
                findTextField(page[0], "Filter by user").setText("e");
                JTable userFilteredTable = findTable(page[0]);
                check(userFilteredTable.getRowCount() == 1
                        && "C-3".equals(userFilteredTable.getValueAt(0, 3)),
                    "Typing in the User box should filter the visible date range.");
                findTextField(page[0], "Filter by user").setText("");

                try {
                List<Component> datePickers = findDatePickers(page[0]);
                setPickerValue(datePickers.get(0), through);
                setPickerValue(datePickers.get(1), from);
                } catch (ClassCastException exception) {
                throw new AssertionError("Could not set up invalid date range test.", exception);
                }
                findTextField(page[0], "Filter by user").setText("A. Reyes");
                findTextField(page[0], "Filter by action or detail").setText("ticket");
                JTable filteredTable = findTable(page[0]);
                check(filteredTable.getRowCount() == 1
                        && "C-3".equals(filteredTable.getValueAt(0, 3)),
                    "User and action text filters should remain active when dates are invalid.");
                check(containsText(page[0], "From date must be on or before through date."),
                    "Invalid date range should still show its validation message.");
        });
        System.out.println("PASS: Activity Log filters the dates shown in its range controls.");
    }

    private static void setPickerValue(Component picker, LocalDate date) {
        ((DatePickerField) picker).setDate(date);
    }

    private static List<Component> findDatePickers(Component component) {
        List<Component> matches = new ArrayList<>();
        if (component instanceof DatePickerField) {
            matches.add(component);
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                matches.addAll(findDatePickers(child));
            }
        }
        return matches;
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
        throw new AssertionError("Activity Log table was not found.");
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

    private static JTextField findTextField(Component component, String tooltip) {
        if (component instanceof JTextField field && tooltip.equals(field.getToolTipText())) {
            return field;
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                JTextField field = findTextFieldOrNull(child, tooltip);
                if (field != null) {
                    return field;
                }
            }
        }
        throw new AssertionError("Text filter was not found: " + tooltip);
    }

    private static JTextField findTextFieldOrNull(Component component, String tooltip) {
        if (component instanceof JTextField field && tooltip.equals(field.getToolTipText())) {
            return field;
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                JTextField field = findTextFieldOrNull(child, tooltip);
                if (field != null) {
                    return field;
                }
            }
        }
        return null;
    }

    private static boolean containsText(Component component, String text) {
        if (component instanceof JLabel label && text.equals(label.getText())) {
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