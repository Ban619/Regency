import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
import javax.swing.ScrollPaneConstants;
import javax.swing.JTable;

public final class DashboardScreen {
    private static final Color BLUE = new Color(75, 132, 196);
    private static final Color ORANGE = new Color(224, 155, 68);

    private DashboardScreen() {}

    public static JPanel create(PortalData data, RbacService accessControl, Consumer<String> onNavigate) {
        JPanel page = new JPanel(new BorderLayout(0, 12));
        page.setBackground(UiTheme.CANVAS);
        page.setBorder(BorderFactory.createEmptyBorder(9, 20, 16, 20));
        page.add(buildWelcome(), BorderLayout.NORTH);

        JPanel columns = new JPanel(new GridBagLayout());
        columns.setOpaque(false);
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridy = 0;
        constraints.fill = GridBagConstraints.BOTH;
        constraints.anchor = GridBagConstraints.NORTH;
        constraints.weighty = 1;

        constraints.gridx = 0;
        constraints.weightx = 0.20;
        constraints.insets = new Insets(0, 0, 0, 10);
        columns.add(buildPartnerColumn(data, onNavigate), constraints);

        constraints.gridx = 1;
        constraints.weightx = 0.58;
        constraints.insets = new Insets(0, 0, 0, 10);
        columns.add(buildReportsColumn(data, onNavigate), constraints);

        constraints.gridx = 2;
        constraints.weightx = 0.22;
        constraints.insets = new Insets(0, 0, 0, 0);
        columns.add(buildTaskColumn(data, accessControl, onNavigate), constraints);
        page.add(columns, BorderLayout.CENTER);
        return page;
    }

    private static JPanel buildWelcome() {
        JPanel welcome = new JPanel(new BorderLayout(12, 0));
        welcome.setOpaque(false);
        JPanel copy = new JPanel();
        copy.setOpaque(false);
        copy.setLayout(new BoxLayout(copy, BoxLayout.Y_AXIS));
        JLabel eyebrow = new JLabel("OVERVIEW");
        eyebrow.setFont(new Font("Segoe UI", Font.BOLD, 9));
        eyebrow.setForeground(UiTheme.MUTED);
        JLabel title = new JLabel("Good morning, G. 8");
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        title.setForeground(UiTheme.INK);
        JLabel subtitle = new JLabel("Inter-agency Coordination Center  ·  Active Status: Normal Ops  ·  Last sync: just now");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 9));
        subtitle.setForeground(UiTheme.MUTED);
        copy.add(eyebrow);
        copy.add(Box.createVerticalStrut(2));
        copy.add(title);
        copy.add(subtitle);
        welcome.add(copy, BorderLayout.CENTER);

        return welcome;
    }

    private static JPanel buildPartnerColumn(PortalData data, Consumer<String> onNavigate) {
        JPanel column = new JPanel();
        column.setOpaque(false);
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
        column.add(partnerStatus(data, onNavigate));
        column.add(Box.createVerticalStrut(10));
        column.add(activityLogs(data));
        return column;
    }

    private static JPanel partnerStatus(PortalData data, Consumer<String> onNavigate) {
        JPanel card = UiComponents.card(new BorderLayout(0, 8));
        card.setBorder(cardBorder(10, 10, 10, 10));
        card.add(smallHeading("PARTNER STATUS"), BorderLayout.NORTH);

        JPanel metrics = new JPanel();
        metrics.setOpaque(false);
        metrics.setLayout(new BoxLayout(metrics, BoxLayout.Y_AXIS));
        int agencyCount = data.agencies().size();
        int connectedCount = data.connectedAgencyCount();
        metrics.add(partnerMetric(String.valueOf(agencyCount), "Active Partners",
                "Response partners in directory", UiTheme.TEAL));
        metrics.add(Box.createVerticalStrut(7));
        metrics.add(partnerMetric(connectedCount + " / " + agencyCount, "Connected",
                "Connection health rating: " + (agencyCount == 0 ? 0 : connectedCount * 100 / agencyCount) + "%",
                BLUE));
        card.add(metrics, BorderLayout.CENTER);
        return card;
    }

    private static JPanel partnerMetric(String value, String label, String note, Color accent) {
        JPanel metric = new JPanel(new BorderLayout(8, 0));
        metric.setBackground(UiTheme.WHITE);
        metric.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.LINE),
                BorderFactory.createEmptyBorder(8, 8, 7, 8)));
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel number = new JLabel(value);
        number.setFont(new Font("Segoe UI", Font.BOLD, 18));
        number.setForeground(UiTheme.INK);
        JLabel description = new JLabel(label);
        description.setFont(new Font("Segoe UI", Font.PLAIN, 9));
        description.setForeground(UiTheme.MUTED);
        JLabel footnote = new JLabel(note);
        footnote.setFont(new Font("Segoe UI", Font.PLAIN, 8));
        footnote.setForeground(accent);
        text.add(number);
        text.add(description);
        text.add(Box.createVerticalStrut(3));
        text.add(footnote);
        metric.add(text, BorderLayout.CENTER);
        if (label.equals("Connected")) metric.add(new ConnectionRing(accent), BorderLayout.EAST);
        return metric;
    }

    private static JPanel activityLogs(PortalData data) {
        JPanel card = UiComponents.card(new BorderLayout(0, 8));
        card.setBorder(cardBorder(10, 10, 10, 10));
        card.add(smallHeading("ACTIVITY LOGS"), BorderLayout.NORTH);
        Object[][] rows = data.overviewAuditEvents().stream()
                .limit(10)
                .map(event -> new Object[]{event.time(), event.action()})
                .toArray(Object[][]::new);
        JTable table = UiComponents.table(new String[]{"TIME", "ACTION"}, rows);
        table.setRowHeight(29);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 8));
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 8));
        table.setPreferredScrollableViewportSize(new Dimension(0, table.getRowHeight() * 5));
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(UiTheme.LINE));
        card.add(scroll, BorderLayout.CENTER);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, card.getPreferredSize().height));
        return card;
    }

    private static JPanel buildReportsColumn(PortalData data, Consumer<String> onNavigate) {
        JPanel panel = UiComponents.card(new BorderLayout(0, 7));
        panel.setBorder(cardBorder(11, 11, 10, 11));
        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        heading.add(smallHeading("Recent Reports & Submissions"), BorderLayout.WEST);
        heading.add(new JLabel(data.reports().size() + " submissions"), BorderLayout.EAST);

        JPanel reportList = new ReportListPanel();
        boolean[] highPriorityOnly = {false};
        Runnable refreshReports = () -> {
            reportList.removeAll();
            List<Report> reports = data.reports().stream()
                    .filter(report -> !highPriorityOnly[0] || report.priority().equals("HIGH"))
                    .toList();
            for (Report report : reports) {
                reportList.add(reportCard(report));
                reportList.add(Box.createVerticalStrut(7));
            }
            if (reports.isEmpty()) {
                reportList.add(new JLabel("No reports match this filter."));
            }
            reportList.revalidate();
            reportList.repaint();
        };
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        filters.setOpaque(false);
        JButton allReports = filterButton("All Submissions (" + data.reports().size() + ")", true);
        JButton highReports = filterButton("High Priority (" + countPriority(data, "HIGH") + ")", false);
        allReports.addActionListener(event -> {
            highPriorityOnly[0] = false;
            setFilterSelected(allReports, true);
            setFilterSelected(highReports, false);
            refreshReports.run();
        });
        highReports.addActionListener(event -> {
            highPriorityOnly[0] = true;
            setFilterSelected(allReports, false);
            setFilterSelected(highReports, true);
            refreshReports.run();
        });
        filters.add(allReports);
        filters.add(highReports);
        JPanel north = new JPanel();
        north.setOpaque(false);
        north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));
        north.add(heading);
        north.add(Box.createVerticalStrut(6));
        north.add(filters);
        panel.add(north, BorderLayout.NORTH);
        refreshReports.run();
        JScrollPane scroll = new JScrollPane(
                reportList,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(UiTheme.WHITE);
        scroll.getVerticalScrollBar().setUnitIncrement(12);
        scroll.setPreferredSize(new Dimension(0, 360));
        scroll.setMinimumSize(new Dimension(0, 0));
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private static long countPriority(PortalData data, String priority) {
        return data.reports().stream().filter(report -> report.priority().equals(priority)).count();
    }

    private static JPanel reportCard(Report report) {
        JPanel card = new JPanel(new BorderLayout(8, 4));
        card.setBackground(UiTheme.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.LINE),
                BorderFactory.createEmptyBorder(8, 8, 7, 8)));
        JLabel icon = new JLabel("●", JLabel.CENTER);
        icon.setOpaque(true);
        icon.setBackground(new Color(232, 241, 247));
        icon.setForeground(BLUE);
        icon.setPreferredSize(new Dimension(25, 25));
        card.add(icon, BorderLayout.WEST);

        JPanel details = new JPanel();
        details.setOpaque(false);
        details.setLayout(new BoxLayout(details, BoxLayout.Y_AXIS));
        JLabel title = new JLabel(report.title());
        title.setFont(new Font("Segoe UI", Font.BOLD, 9));
        title.setForeground(UiTheme.INK);
        JLabel source = new JLabel(report.source() + "  ·  " + report.category());
        source.setFont(new Font("Segoe UI", Font.PLAIN, 7));
        source.setForeground(UiTheme.MUTED);
        JLabel summary = new JLabel("<html><div style='width:270px'>"
                + escapeHtml(report.summary()) + "</div></html>");
        summary.setFont(new Font("Segoe UI", Font.PLAIN, 8));
        summary.setForeground(UiTheme.INK);
        details.add(title);
        details.add(source);
        details.add(Box.createVerticalStrut(3));
        details.add(summary);
        card.add(details, BorderLayout.CENTER);

        JLabel priority = new JLabel(report.priority());
        priority.setOpaque(true);
        priority.setForeground(UiTheme.WHITE);
        priority.setFont(new Font("Segoe UI", Font.BOLD, 7));
        priority.setBorder(BorderFactory.createEmptyBorder(3, 5, 3, 5));
        priority.setBackground(priorityColor(report.priority()));
        card.add(priority, BorderLayout.EAST);
        card.setAlignmentX(JPanel.LEFT_ALIGNMENT);
        return card;
    }

    private static final class ReportListPanel extends JPanel implements Scrollable {
        private ReportListPanel() {
            setOpaque(false);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 24;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return Math.max(24, visibleRect.height - 24);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    private static JPanel buildTaskColumn(PortalData data, RbacService accessControl,
                                          Consumer<String> onNavigate) {
        JPanel panel = UiComponents.card(new BorderLayout(0, 8));
        panel.setBorder(cardBorder(10, 10, 10, 10));
        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        heading.add(smallHeading("⌁  TASK PULSE"));
        JPanel countRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 3, 3));
        countRow.setOpaque(false);
        JLabel open = new JLabel("Open Actions: " + data.openTaskCount());
        open.setFont(new Font("Segoe UI", Font.BOLD, 10));
        open.setForeground(UiTheme.INK);
        JLabel note = new JLabel("Requires Follow-up");
        note.setFont(new Font("Segoe UI", Font.PLAIN, 8));
        note.setForeground(UiTheme.MUTED);
        countRow.add(open);
        countRow.add(note);
        heading.add(countRow);
        panel.add(heading, BorderLayout.NORTH);

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.add(new TrendChart());
        content.add(Box.createVerticalStrut(7));
        content.add(connectedSummary(data, onNavigate));
        content.add(Box.createVerticalStrut(8));
        content.add(pendingTasks(data, accessControl, onNavigate));
        panel.add(content, BorderLayout.CENTER);
        return panel;
    }

    private static JPanel connectedSummary(PortalData data, Consumer<String> onNavigate) {
        JPanel summary = new JPanel(new BorderLayout(7, 0));
        summary.setBackground(new Color(247, 250, 252));
        summary.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.LINE),
                BorderFactory.createEmptyBorder(6, 7, 6, 7)));
        JLabel icon = new JLabel("●");
        icon.setForeground(UiTheme.TEAL);
        JLabel text = new JLabel("<html><b>" + data.connectedAgencyCount() + " Agencies Active</b><br>"
                + "<small>Requires response from partner teams</small></html>");
        text.setFont(new Font("Segoe UI", Font.PLAIN, 8));
        text.setForeground(UiTheme.INK);
        JButton openDirectory = UiComponents.textButton("↗");
        openDirectory.addActionListener(event -> onNavigate.accept("Agency directory"));
        summary.add(icon, BorderLayout.WEST);
        summary.add(text, BorderLayout.CENTER);
        summary.add(openDirectory, BorderLayout.EAST);
        return summary;
    }

    private static JPanel pendingTasks(PortalData data, RbacService accessControl,
                                       Consumer<String> onNavigate) {
        JPanel pending = UiComponents.card(new BorderLayout(0, 6));
        pending.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.LINE),
                BorderFactory.createEmptyBorder(7, 7, 7, 7)));
        JPanel title = new JPanel(new BorderLayout());
        title.setOpaque(false);
        title.add(smallHeading("PENDING TASKS & FOLLOW-UPS"), BorderLayout.WEST);
        if (accessControl.hasPermission(Permission.VIEW_TASKS)) {
            JButton viewAll = UiComponents.textButton("All");
            viewAll.addActionListener(event -> onNavigate.accept("Task"));
            title.add(viewAll, BorderLayout.EAST);
        }
        pending.add(title, BorderLayout.NORTH);

        JPanel tasks = new JPanel();
        tasks.setOpaque(false);
        tasks.setLayout(new BoxLayout(tasks, BoxLayout.Y_AXIS));
        List<CoordinationTask> openTasks = data.overviewTasks();
        for (CoordinationTask task : openTasks) {
            tasks.add(taskRow(task));
        }
        pending.add(tasks, BorderLayout.CENTER);
        return pending;
    }

    private static JPanel taskRow(CoordinationTask task) {
        JPanel row = new JPanel(new BorderLayout(4, 0));
        row.setOpaque(false);
        JLabel dot = new JLabel("●");
        dot.setForeground(task.status().equals("IN PROGRESS") ? ORANGE : UiTheme.TEAL);
        JLabel title = new JLabel("<html><b>" + escapeHtml(task.title()) + "</b><br><small>"
                + escapeHtml(task.owner()) + "</small></html>");
        title.setFont(new Font("Segoe UI", Font.PLAIN, 8));
        title.setForeground(UiTheme.INK);
        JLabel due = new JLabel("Due: " + friendlyDue(task.due()));
        due.setFont(new Font("Segoe UI", Font.PLAIN, 7));
        due.setForeground(UiTheme.MUTED);
        row.add(dot, BorderLayout.WEST);
        row.add(title, BorderLayout.CENTER);
        row.add(due, BorderLayout.EAST);
        row.setBorder(BorderFactory.createEmptyBorder(3, 0, 3, 0));
        return row;
    }

    private static String friendlyDue(String due) {
        if (due.startsWith("Today")) {
            return "Today";
        }
        return due;
    }

    private static JButton filterButton(String text, boolean selected) {
        JButton button = new JButton(text);
        button.setFont(new Font("Segoe UI", Font.PLAIN, 8));
        button.setForeground(selected ? UiTheme.INK : UiTheme.MUTED);
        button.setBackground(selected ? new Color(235, 240, 244) : UiTheme.WHITE);
        button.setBorder(BorderFactory.createEmptyBorder(5, 7, 5, 7));
        button.setFocusPainted(false);
        button.setOpaque(true);
        return button;
    }

    private static void setFilterSelected(JButton button, boolean selected) {
        button.setSelected(selected);
    }

    private static JLabel smallHeading(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", Font.BOLD, 9));
        label.setForeground(UiTheme.INK);
        return label;
    }

    private static javax.swing.border.Border cardBorder(
            int top, int left, int bottom, int right) {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.LINE),
                BorderFactory.createEmptyBorder(top, left, bottom, right));
    }

    private static Color priorityColor(String priority) {
        return switch (priority) {
            case "HIGH" -> new Color(225, 77, 77);
            case "MEDIUM" -> ORANGE;
            default -> BLUE;
        };
    }

    private static String escapeHtml(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static final class ConnectionRing extends JPanel {
        private final Color accent;

        private ConnectionRing(Color accent) {
            this.accent = accent;
            setOpaque(false);
            setPreferredSize(new Dimension(31, 31));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setStroke(new BasicStroke(3));
            g.setColor(UiTheme.LINE);
            g.drawArc(4, 4, 23, 23, 0, 360);
            g.setColor(accent);
            g.drawArc(4, 4, 23, 23, 90, -240);
            g.dispose();
        }
    }

    private static final class TrendChart extends JPanel {
        private final int[] values = {3, 5, 4, 7, 6, 9, 8};
        private final String[] days = {"05", "06", "07", "08", "09", "10", "11"};

        private TrendChart() {
            setOpaque(false);
            setPreferredSize(new Dimension(250, 104));
            setMinimumSize(new Dimension(120, 94));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int left = 14;
            int right = Math.max(left + 10, getWidth() - 10);
            int top = 14;
            int bottom = getHeight() - 20;
            g.setColor(new Color(236, 241, 245));
            for (int i = 0; i < 4; i++) {
                int y = top + i * (bottom - top) / 3;
                g.drawLine(left, y, right, y);
            }

            int[] x = new int[values.length];
            int[] y = new int[values.length];
            for (int i = 0; i < values.length; i++) {
                x[i] = left + i * (right - left) / (values.length - 1);
                y[i] = bottom - values[i] * (bottom - top) / 10;
            }
            Polygon area = new Polygon(x, y, x.length);
            area.addPoint(right, bottom);
            area.addPoint(left, bottom);
            g.setColor(new Color(31, 168, 155, 35));
            g.fillPolygon(area);
            g.setColor(UiTheme.TEAL);
            g.setStroke(new BasicStroke(2));
            for (int i = 0; i < x.length - 1; i++) {
                g.drawLine(x[i], y[i], x[i + 1], y[i + 1]);
            }
            g.setFont(new Font("Segoe UI", Font.PLAIN, 7));
            for (int i = 0; i < x.length; i++) {
                g.fillOval(x[i] - 3, y[i] - 3, 6, 6);
                g.setColor(UiTheme.MUTED);
                int labelWidth = g.getFontMetrics().stringWidth(days[i]);
                g.drawString(days[i], x[i] - labelWidth / 2, getHeight() - 4);
                g.setColor(UiTheme.TEAL);
            }
            g.dispose();
        }
    }
}
