import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import javax.swing.JComboBox;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;

public final class tk_ui {
    private static final String[] STATUSES = {"OPEN", "IN PROGRESS", "COMPLETE"};
    private static final DateTimeFormatter TASK_DATE =
            DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);

    private tk_ui() {}

    public static JPanel create(PortalData data, RbacService accessControl, Runnable onChanged) {
        JPanel page = new JPanel(new BorderLayout(0, 10));
        page.setBackground(UiTheme.CANVAS);
        page.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 24, 14, 24));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new javax.swing.BoxLayout(heading, javax.swing.BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Project Task");
        title.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 30));
        title.setForeground(UiTheme.INK);
        JLabel subtitle = new JLabel("Create, assign, update, and track follow-up tasks.");
        subtitle.setFont(UiTheme.BODY);
        subtitle.setForeground(UiTheme.MUTED);
        heading.add(title);
        heading.add(subtitle);
        top.add(heading, BorderLayout.WEST);
        JLabel count = new JLabel();
        count.setForeground(UiTheme.INK);
        count.setFont(UiTheme.BODY);
        count.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 0, 8));
        top.add(count, BorderLayout.EAST);
        page.add(top, BorderLayout.NORTH);

        List<CoordinationTask> tasks = data.tasks();
        Object[][] rows = tasks.stream().map(task -> new Object[]{
            task.title(), task.barangay(), task.owner(), task.due(), task.status()
        }).toArray(Object[][]::new);
        JTable table = UiComponents.table(
            new String[]{"TASK", "BARANGAY", "LEAD", "DUE DATE", "STATUS"}, rows);
        table.setRowHeight(42);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        page.add(new JScrollPane(table), BorderLayout.CENTER);

        JButton create = UiComponents.creationButton("+  New task");
        create.setEnabled(accessControl.hasPermission(Permission.CREATE_TASKS));
        create.addActionListener(event -> showTaskDialog(page, data, null, onChanged));
        JButton edit = UiComponents.secondaryButton("Edit selected");
        edit.setEnabled(false);
        edit.setVisible(accessControl.hasPermission(Permission.UPDATE_TASKS));
        JButton delete = UiComponents.secondaryButton("Delete selected");
        delete.setEnabled(false);
        delete.setVisible(accessControl.hasPermission(Permission.DELETE_TASKS));
        JButton complete = UiComponents.secondaryButton("Mark complete");
        complete.setEnabled(false);
        complete.setVisible(accessControl.hasPermission(Permission.COMPLETE_TASKS));

        table.getSelectionModel().addListSelectionListener(event -> {
            if (event.getValueIsAdjusting()) {
                return;
            }
            int row = table.getSelectedRow();
            boolean selected = row >= 0;
            edit.setEnabled(selected);
            delete.setEnabled(selected);
            complete.setEnabled(selected
                    && !tasks.get(table.convertRowIndexToModel(row)).isComplete());
        });
        edit.addActionListener(event -> {
            int row = table.getSelectedRow();
            if (row >= 0) {
                showTaskDialog(page, data, tasks.get(table.convertRowIndexToModel(row)), onChanged);
            }
        });
        delete.addActionListener(event -> {
            int row = table.getSelectedRow();
            if (row < 0) {
                return;
            }
            CoordinationTask task = tasks.get(table.convertRowIndexToModel(row));
            int answer = JOptionPane.showConfirmDialog(page,
                    "Delete task \"" + task.title() + "\"?",
                    "Confirm task deletion", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (answer == JOptionPane.YES_OPTION) {
                runTaskAction(page, () -> data.deleteTask(task), onChanged);
            }
        });
        complete.addActionListener(event -> {
            int row = table.getSelectedRow();
            if (row >= 0) {
                CoordinationTask task = tasks.get(table.convertRowIndexToModel(row));
                runTaskAction(page, () -> data.completeTask(task), onChanged);
            }
        });

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        if (accessControl.hasPermission(Permission.CREATE_TASKS)) {
            actions.add(create);
        }
        if (accessControl.hasPermission(Permission.UPDATE_TASKS)) {
            actions.add(edit);
        }
        if (accessControl.hasPermission(Permission.DELETE_TASKS)) {
            actions.add(delete);
        }
        if (accessControl.hasPermission(Permission.COMPLETE_TASKS)) {
            actions.add(complete);
        }
        page.add(actions, BorderLayout.SOUTH);
        count.setText(data.openTaskCount() + " open / " + tasks.size() + " total tasks");
        return page;
    }

    private static void showTaskDialog(JPanel parent, PortalData data, CoordinationTask existing,
            Runnable onChanged) {
        boolean creating = existing == null;
        JTextField title = new JTextField(creating ? "" : existing.title());
        JComboBox<String> barangay = new JComboBox<>(data.barangays().toArray(String[]::new));
        if (!creating) {
            barangay.setSelectedItem(existing.barangay());
        }
        JTextField owner = new JTextField(creating ? "" : existing.owner());
        DatePickerField due = new DatePickerField(TASK_DATE);
        due.setPreferredSize(new Dimension(260, 40));
        if (!creating) {
            due.setDate(taskDueDate(existing.due()));
        }
        JComboBox<String> status = new JComboBox<>(STATUSES);
        status.setSelectedItem(creating ? "OPEN" : existing.status());
        JLabel validationMessage = new JLabel(" ");
        validationMessage.setForeground(new java.awt.Color(175, 58, 58));
        validationMessage.setFont(UiTheme.SMALL);

        JPanel form = new JPanel(new GridLayout(0, 2, 10, 10));
        form.add(UiComponents.fieldLabel("Assessment"));
        form.add(title);
        form.add(UiComponents.fieldLabel("Barangay"));
        form.add(barangay);
        form.add(UiComponents.fieldLabel("Lead / owner"));
        form.add(owner);
        form.add(UiComponents.fieldLabel("Due date"));
        form.add(due);
        form.add(UiComponents.fieldLabel("Status"));
        form.add(status);
        form.add(new JLabel(" "));
        form.add(validationMessage);

        while (true) {
            int answer = JOptionPane.showConfirmDialog(parent, form,
                    creating ? "Create task" : "Edit task",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (answer != JOptionPane.OK_OPTION) {
                return;
            }
            String error = taskInputError(title.getText(), (String) barangay.getSelectedItem(),
                    owner.getText(), due.getDate());
            if (error != null) {
                validationMessage.setText(error);
                continue;
            }
            try {
                if (creating) {
                    data.createTask(title.getText(), (String) barangay.getSelectedItem(),
                            owner.getText(), formatTaskDate(due.getDate()),
                            (String) status.getSelectedItem());
                } else {
                    data.updateTask(existing, title.getText(), (String) barangay.getSelectedItem(),
                            owner.getText(), formatTaskDate(due.getDate()),
                            (String) status.getSelectedItem());
                }
                onChanged.run();
                return;
            } catch (IllegalArgumentException | SecurityException exception) {
                validationMessage.setText(exception.getMessage());
            }
        }
    }

    static String taskInputError(String assessment, String barangay, String owner, LocalDate due) {
        if (assessment == null || assessment.isBlank()) {
            return "Assessment must not be blank.";
        }
        if (barangay == null || barangay.isBlank()) {
            return "Barangay must not be blank.";
        }
        if (owner == null || owner.isBlank()) {
            return "Lead / owner must not be blank.";
        }
        if (due == null) {
            return "Due date must not be blank.";
        }
        return null;
    }

    private static LocalDate taskDueDate(String due) {
        if (due.startsWith("Today")) {
            return LocalDate.now();
        }
        if (due.startsWith("Yesterday")) {
            return LocalDate.now().minusDays(1);
        }
        try {
            return LocalDate.parse(due, TASK_DATE);
        } catch (java.time.format.DateTimeParseException exception) {
            return LocalDate.now();
        }
    }

    private static String formatTaskDate(LocalDate date) {
        return date == null ? "" : date.format(TASK_DATE);
    }

    private static void runTaskAction(JPanel parent, Runnable action, Runnable onChanged) {
        try {
            action.run();
            onChanged.run();
        } catch (IllegalArgumentException | SecurityException exception) {
            JOptionPane.showMessageDialog(parent, exception.getMessage(),
                    "Task not saved", JOptionPane.ERROR_MESSAGE);
        }
    }
}
