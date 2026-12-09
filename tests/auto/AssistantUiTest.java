import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

public final class AssistantUiTest {
    private AssistantUiTest() {}

    public static void main(String[] args) throws Exception {
        RbacService access = RbacService.load();
        access.setCurrentRole(Role.MEMBER);
        PortalData data = new PortalData(access);
        JPanel[] page = new JPanel[1];
        SwingUtilities.invokeAndWait(() -> {
            page[0] = as_ui.create(data);
            JTextField input = findTextField(page[0]);
            input.setText("How many appointments are booked?");
            findButton(page[0], "Send").doClick();

            List<String> messages = new ArrayList<>();
            collectMessages(page[0], messages);
            check(messages.stream().anyMatch(message ->
                            message.contains("How many appointments are booked?")),
                    "Assistant conversation should show the submitted question.");
            check(messages.stream().anyMatch(message ->
                            message.matches("(?s).*\\d+ appointments are currently booked\\..*")),
                    "Assistant should answer using the current appointment data.");
            check(input.getText().isEmpty(), "Assistant should clear the input after sending.");
        });
        System.out.println("PASS: Assistant UI sends a question and displays a data-backed response.");
    }

    private static JTextField findTextField(Component component) {
        if (component instanceof JTextField field) {
            return field;
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                JTextField field = findTextFieldOrNull(child);
                if (field != null) {
                    return field;
                }
            }
        }
        throw new AssertionError("Assistant input field was not found.");
    }

    private static JTextField findTextFieldOrNull(Component component) {
        if (component instanceof JTextField field) {
            return field;
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                JTextField field = findTextFieldOrNull(child);
                if (field != null) {
                    return field;
                }
            }
        }
        return null;
    }

    private static JButton findButton(Component component, String label) {
        if (component instanceof JButton button && label.equals(button.getText())) {
            return button;
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                JButton button = findButtonOrNull(child, label);
                if (button != null) {
                    return button;
                }
            }
        }
        throw new AssertionError("Assistant " + label + " button was not found.");
    }

    private static JButton findButtonOrNull(Component component, String label) {
        if (component instanceof JButton button && label.equals(button.getText())) {
            return button;
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                JButton button = findButtonOrNull(child, label);
                if (button != null) {
                    return button;
                }
            }
        }
        return null;
    }

    private static void collectMessages(Component component, List<String> messages) {
        if (component instanceof JTextArea textArea) {
            messages.add(textArea.getText());
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                collectMessages(child, messages);
            }
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
