import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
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
        JPanel page = new JPanel(new BorderLayout(0, 10));
        page.setBackground(UiTheme.CANVAS);
        page.setBorder(BorderFactory.createEmptyBorder(12, 24, 14, 24));
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new javax.swing.BoxLayout(heading, javax.swing.BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Project Task");
        title.setFont(new Font("Segoe UI", Font.BOLD, 30));
        title.setForeground(Color.BLACK);
        JLabel subtitle = new JLabel("Follow-up tasks across participating agencies");
        subtitle.setFont(UiTheme.BODY);
        subtitle.setForeground(Color.BLACK);
        heading.add(title);
        heading.add(subtitle);
        top.add(heading, BorderLayout.WEST);
        JLabel count = new JLabel(openCount + " open tasks");
        count.setForeground(Color.BLACK);
        count.setFont(UiTheme.BODY);
        count.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 8));
        top.add(count, BorderLayout.EAST);
        page.add(top, BorderLayout.NORTH);

        JPanel list = new JPanel();
        list.setBackground(Color.WHITE);
        list.setLayout(new javax.swing.BoxLayout(list, javax.swing.BoxLayout.Y_AXIS));
        for (CoordinationTask task : tasks) {
            list.add(taskCard(task, canComplete, onCompleted));
            list.add(javax.swing.Box.createVerticalStrut(8));
        }
        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(BorderFactory.createLineBorder(UiTheme.LINE));
        scroll.getViewport().setBackground(Color.WHITE);
        page.add(scroll, BorderLayout.CENTER);
        return page;
    }

    private static JPanel taskCard(CoordinationTask task, boolean canComplete,
                                   Consumer<CoordinationTask> onCompleted) {
        JPanel card = UiComponents.card(new BorderLayout(14, 0));
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UiTheme.LINE),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        JPanel marker = new JPanel();
        marker.setBackground(task.isComplete() ? UiTheme.TEAL : new Color(224, 155, 68));
        marker.setPreferredSize(new Dimension(3, 36));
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
        text.add(javax.swing.Box.createVerticalStrut(3));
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
            right.add(javax.swing.Box.createVerticalStrut(4));
            right.add(action);
        }
        card.add(marker, BorderLayout.WEST);
        card.add(text, BorderLayout.CENTER);
        card.add(right, BorderLayout.EAST);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 68));
        return card;
    }
}
