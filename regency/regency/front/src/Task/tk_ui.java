import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.util.function.Consumer;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

public final class tk_ui {
    private tk_ui() {}

    public static JPanel create(List<CoordinationTask> tasks, int openCount, boolean canComplete,
                                Consumer<CoordinationTask> onCompleted) {
        JPanel page = UiComponents.pageContainer();
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(UiComponents.sectionHeading("Task register",
                "Shared tasks and follow-up across participating agencies"), BorderLayout.WEST);
        JLabel count = new JLabel(openCount + " open tasks");
        count.setForeground(UiTheme.MUTED);
        count.setFont(UiTheme.BODY);
        top.add(count, BorderLayout.EAST);
        page.add(top, BorderLayout.NORTH);

        JPanel list = new JPanel();
        list.setBackground(UiTheme.CANVAS);
        list.setLayout(new javax.swing.BoxLayout(list, javax.swing.BoxLayout.Y_AXIS));
        for (CoordinationTask task : tasks) {
            list.add(taskCard(task, canComplete, onCompleted));
            list.add(javax.swing.Box.createVerticalStrut(12));
        }
        page.add(new JScrollPane(list), BorderLayout.CENTER);
        return page;
    }

    private static JPanel taskCard(CoordinationTask task, boolean canComplete,
                                   Consumer<CoordinationTask> onCompleted) {
        JPanel card = UiComponents.card(new BorderLayout(14, 0));
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UiTheme.LINE),
                BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        JPanel marker = new JPanel();
        marker.setBackground(task.isComplete() ? UiTheme.TEAL : new Color(224, 155, 68));
        marker.setPreferredSize(new Dimension(4, 48));
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new javax.swing.BoxLayout(text, javax.swing.BoxLayout.Y_AXIS));
        JLabel title = new JLabel(task.title());
        title.setFont(UiTheme.BODY_BOLD);
        title.setForeground(UiTheme.INK);
        JLabel owner = new JLabel("Lead: " + task.owner() + "    |    Due: " + task.due());
        owner.setFont(UiTheme.SMALL);
        owner.setForeground(UiTheme.MUTED);
        text.add(title);
        text.add(javax.swing.Box.createVerticalStrut(6));
        text.add(owner);

        JPanel right = new JPanel();
        right.setOpaque(false);
        right.setLayout(new javax.swing.BoxLayout(right, javax.swing.BoxLayout.Y_AXIS));
        JLabel status = new JLabel(task.status());
        status.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 10));
        status.setForeground(task.isComplete() ? new Color(35, 119, 105) : new Color(174, 114, 37));
        right.add(status);
        if (canComplete) {
            JButton action = UiComponents.secondaryButton(task.isComplete() ? "Completed" : "Mark complete");
            action.setEnabled(!task.isComplete());
            action.addActionListener(event -> onCompleted.accept(task));
            right.add(javax.swing.Box.createVerticalStrut(8));
            right.add(action);
        }
        card.add(marker, BorderLayout.WEST);
        card.add(text, BorderLayout.CENTER);
        card.add(right, BorderLayout.EAST);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 94));
        return card;
    }
}
