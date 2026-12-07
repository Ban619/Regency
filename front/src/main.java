import java.io.IOException;
import java.nio.file.Path;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.JOptionPane;

public final class main {
    private main() {}
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception exception) {
                System.err.println("Could not load the system look and feel: " + exception.getMessage());
            }
            Path projectRoot = Path.of(System.getProperty("nica.portal.projectRoot", "."))
                    .toAbsolutePath().normalize();
            try {
                RbacService accessControl = RbacService.load();
                AccountService accounts = new AccountService(
                        projectRoot.resolve("back").resolve("storage").resolve("accounts.db"),
                        projectRoot.resolve("back").resolve("storage").resolve("admin")
                                .resolve("accounts.db"),
                        projectRoot.resolve("back").resolve("storage").resolve("member")
                                .resolve("accounts.db"),
                        projectRoot.resolve("back").resolve("storage").resolve("applicant")
                                .resolve("accounts.db"));
                GuestRequestService guestRequests = new GuestRequestService(
                        projectRoot.resolve("back").resolve("storage").resolve("guest-requests.db"),
                        accessControl);
                MembershipApplicationService membershipApplications =
                        new MembershipApplicationService(
                                projectRoot.resolve("back").resolve("storage")
                                        .resolve("membership-applications.db"),
                                projectRoot.resolve("back").resolve("storage")
                                        .resolve("membership-applications").resolve("resumes"),
                                accessControl);
                PublicReportService publicReports = new PublicReportService(
                        projectRoot.resolve("back").resolve("storage").resolve("public-reports.db"),
                        accessControl);
                LocalDocumentService documents = new LocalDocumentService(
                        projectRoot.resolve("back").resolve("storage").resolve("documents"),
                        accessControl);
                showAuthentication(accounts, accessControl, guestRequests,
                        membershipApplications, publicReports, documents);
            } catch (IOException | IllegalArgumentException exception) {
                JOptionPane.showMessageDialog(null,
                        "Could not initialize application storage or permissions: "
                                + exception.getMessage(),
                        "Startup error", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
        });
    }

    private static void showAuthentication(AccountService accounts, RbacService accessControl,
            GuestRequestService guestRequests, MembershipApplicationService membershipApplications,
            PublicReportService publicReports, LocalDocumentService documents) {
        new AuthenticationFrame(accounts,
                user -> openPortal(user, accounts, accessControl, guestRequests,
                        membershipApplications, publicReports, documents),
                () -> openPortal(new AuthenticatedUser("Guest", Role.GUEST), accounts,
                        accessControl, guestRequests, membershipApplications, publicReports, documents),
                membershipApplications)
                .setVisible(true);
    }

    private static void openPortal(AuthenticatedUser user, AccountService accounts,
            RbacService accessControl, GuestRequestService guestRequests,
            MembershipApplicationService membershipApplications, PublicReportService publicReports,
            LocalDocumentService documents) {
        accessControl.setCurrentRole(user.role());
        new PortalFrame(accessControl, user, accounts,
                guestRequests, membershipApplications, publicReports, documents,
                () -> showAuthentication(accounts, accessControl, guestRequests,
                        membershipApplications, publicReports, documents))
                .setVisible(true);
    }
}
