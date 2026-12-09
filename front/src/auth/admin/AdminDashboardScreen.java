import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;

public final class AdminDashboardScreen {
    private AdminDashboardScreen() {}

    public static JPanel create(MembershipApplicationService applications, AccountService accounts,
            LocalDocumentService documents, PortalData data, RbacService accessControl,
            Consumer<String> onNavigate) {
        List<MembershipApplication> allApplications = applications.allApplications();
        long pendingApplications = allApplications.stream()
                .filter(application -> application.status() == MembershipApplication.Status.SUBMITTED)
                .count();
        List<AccountService.AccountSummary> allAccounts = accounts.accountSummaries(accessControl);
        long activeAccounts = allAccounts.stream().filter(AccountService.AccountSummary::active).count();
        List<ManagedDocument> allDocuments = documents.documents();
        long documentsUnderReview = allDocuments.stream()
                .filter(document -> document.status() == ManagedDocument.Status.UNDER_REVIEW).count();
        List<AuditEvent> events = data.auditEvents();

        JPanel page = UiComponents.pageContainer();
        JPanel metrics = new JPanel(new GridLayout(1, 4, 10, 0));
        metrics.setOpaque(false);
        metrics.add(metric(Long.toString(pendingApplications), "Applications pending", UiTheme.TEAL));
        metrics.add(metric(Integer.toString(allApplications.size()), "Total applications", UiTheme.INK));
        metrics.add(metric(activeAccounts + " / " + allAccounts.size(), "Active accounts", UiTheme.TEAL));
        metrics.add(metric(Long.toString(documentsUnderReview), "Documents under review",
                new Color(177, 91, 73)));

        Object[][] recentRows = events.stream().limit(10)
                .map(item -> new Object[]{item.time(), item.user(), item.action(), item.detail()})
                .toArray(Object[][]::new);
        JTable recent = UiComponents.table(
                new String[]{"TIME", "USER", "ACTION", "DETAIL"}, recentRows);
        recent.setRowHeight(34);
        JPanel activity = UiComponents.card(new BorderLayout(0, 8));
        activity.add(UiComponents.sectionHeading("Recent activity",
                "Latest retained portal events."), BorderLayout.NORTH);
        activity.add(new JScrollPane(recent), BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        addNavigationButton(actions, "Applications", onNavigate);
        addNavigationButton(actions, "Account management", onNavigate);
        addNavigationButton(actions, "Documents", onNavigate);
        addNavigationButton(actions, "Activity log", onNavigate);
        addNavigationButton(actions, "Admin settings", onNavigate);
        addNavigationButton(actions, "Agency directory", onNavigate);

        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);
        center.add(metrics, BorderLayout.NORTH);
        center.add(activity, BorderLayout.CENTER);
        center.add(actions, BorderLayout.SOUTH);
        page.add(center, BorderLayout.CENTER);
        return page;
    }

    private static JPanel metric(String value, String label, Color accent) {
        JPanel card = UiComponents.card(new BorderLayout(0, 6));
        JLabel count = new JLabel(value);
        count.setFont(UiTheme.TITLE);
        count.setForeground(accent);
        JLabel caption = new JLabel(label);
        caption.setFont(UiTheme.SMALL);
        caption.setForeground(UiTheme.MUTED);
        card.add(count, BorderLayout.CENTER);
        card.add(caption, BorderLayout.SOUTH);
        return card;
    }

    private static void addNavigationButton(JPanel parent, String page,
            Consumer<String> onNavigate) {
        JButton button = UiComponents.secondaryButton(page);
        button.addActionListener(event -> onNavigate.accept(page));
        parent.add(button);
    }
}
