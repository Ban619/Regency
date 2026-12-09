import java.awt.Component;
import java.awt.Container;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.Locale;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

public final class TaskCrudUiTest {
    private TaskCrudUiTest() {}

    public static void main(String[] args) throws Exception {
        RbacService access = RbacService.load();
        access.setCurrentRole(Role.MEMBER);
        PortalData data = new PortalData(access);
        check(data.tasks().stream().allMatch(task -> data.barangays().contains(task.barangay())),
            "Every task should reference a Barangay from the directory.");
        DatePickerField dueDate = new DatePickerField(
            DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH));
        dueDate.setDate(LocalDate.of(2026, 12, 15));
        check(dueDate.getDate().equals(LocalDate.of(2026, 12, 15))
                && dueDate.getText().equals("15 Dec 2026"),
            "Task due-date picker should display the selected date in task format.");
        check(!containsTextInput(dueDate) && containsCalendarButton(dueDate),
            "Task due date should be a calendar dropdown, not a text input.");
        dueDate.setDate(null);
        check(dueDate.getText().isEmpty(), "Clearing the date picker should clear its value.");
        check("Assessment must not be blank.".equals(tk_ui.taskInputError(
                "", "Barangay 1", "DSWD", LocalDate.now())),
            "An empty Assessment should be rejected with the requested field name.");
        check("Lead / owner must not be blank.".equals(tk_ui.taskInputError(
                "Flood assessment", "Barangay 1", " ", LocalDate.now())),
            "An empty task lead should be rejected.");
        check("Due date must not be blank.".equals(tk_ui.taskInputError(
                "Flood assessment", "Barangay 1", "DSWD", null)),
            "An empty due date should be rejected.");
        check(tk_ui.taskInputError("Flood assessment", "Barangay 1", "DSWD", LocalDate.now()) == null,
            "Complete task form data should pass validation.");
        AtomicInteger refreshes = new AtomicInteger();
        JPanel[] page = new JPanel[1];
        SwingUtilities.invokeAndWait(() -> {
            page[0] = tk_ui.create(data, access, refreshes::incrementAndGet);
            JTable table = findTable(page[0]);
            check(table.getRowCount() == data.tasks().size(),
                    "Task page does not display all tasks.");
                check("BARANGAY".equals(table.getColumnName(1)),
                    "Task table should show each task's Barangay association.");
            JButton create = findButton(page[0], "+  New task");
            check(create.isVisible(),
                    "Create task control is missing.");
            checkCreationButtonStyle(create);
            JButton edit = findButton(page[0], "Edit selected");
            JButton delete = findButton(page[0], "Delete selected");
            check(!edit.isEnabled() && !delete.isEnabled(),
                    "Edit/delete should require a selected task.");
            table.setRowSelectionInterval(0, 0);
            check(edit.isEnabled() && delete.isEnabled(),
                    "Selecting a task should enable edit and delete controls.");
            check(findButton(page[0], "Mark complete").isEnabled(),
                    "An open task should be markable as complete.");
        });
        System.out.println("PASS: Task page provides read, create, update, and delete controls.");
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
        throw new AssertionError("Task table was not found.");
    }

    private static boolean containsTextInput(Component component) {
        if (component instanceof JTextField) {
            return true;
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                if (containsTextInput(child)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean containsCalendarButton(Component component) {
        if (component instanceof JButton button
                && "Open calendar".equals(button.getToolTipText())) {
            return true;
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                if (containsCalendarButton(child)) {
                    return true;
                }
            }
        }
        return false;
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
        throw new AssertionError("Task action button was not found: " + text);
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

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void checkCreationButtonStyle(JButton button) {
        check(UiTheme.WHITE.equals(button.getBackground()),
                "Create actions should use a white background.");
        check(UiTheme.INK.equals(button.getForeground()),
                "Create actions should use dark text.");
        check(button.isOpaque() && button.isContentAreaFilled() && button.isBorderPainted(),
                "Create actions should render a filled white surface and outline.");
        check(button.getFont().isBold(), "Create actions should use bold text.");
    }
}
