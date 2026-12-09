import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;

public final class AdminDashboardScreen {
    private AdminDashboardScreen() {}

    public static JPanel create(MembershipApplicationService applications, AccountService accounts,
            LocalDocumentService documents, PortalData data, RbacService accessControl) {
        List<MembershipApplication> allApplications = applications.allApplications();
        long pendingApplications = allApplications.stream()
                .filter(application -> application.status() == MembershipApplication.Status.SUBMITTED)
                .count();
        List<AccountService.AccountSummary> allAccounts = accounts.accountSummaries(accessControl);
        long activeAccounts = allAccounts.stream().filter(AccountService.AccountSummary::active).count();
        Set<String> memberUsernames = allAccounts.stream()
                .filter(account -> account.role() == Role.MEMBER)
                .map(AccountService.AccountSummary::username)
                .collect(Collectors.toSet());
        List<ManagedDocument> allDocuments = documents.documents();
        long documentsUnderReview = allDocuments.stream()
                .filter(document -> document.status() == ManagedDocument.Status.UNDER_REVIEW).count();
        List<AuditEvent> events = data.auditEvents();
        long memberReports = events.stream()
                .filter(event -> "Added report".equals(event.action()))
                .filter(event -> memberUsernames.contains(event.user()))
                .count();

        JPanel page = UiComponents.pageContainer();
        JPanel metrics = new JPanel(new GridLayout(1, 4, 10, 0));
        metrics.setOpaque(false);
        metrics.add(metric(Long.toString(pendingApplications), "Applications pending", UiTheme.TEAL));
        metrics.add(metric(Long.toString(memberReports), "Reports from Members", UiTheme.INK));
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

        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);
        center.add(metrics, BorderLayout.NORTH);
        center.add(activity, BorderLayout.CENTER);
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

}
