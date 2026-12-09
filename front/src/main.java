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
                Path storageRoot = projectRoot.resolve("back").resolve("storage");
                AdminSettingsService adminSettings = new AdminSettingsService(
                        storageRoot.resolve("admin-settings.properties"), accessControl);
                AuditLogService auditLog = new AuditLogService(
                        storageRoot.resolve("activity-log.db"), accessControl, adminSettings);
                AccountService accounts = new AccountService(
                        storageRoot.resolve("accounts.db"),
                        storageRoot.resolve("admin")
                                .resolve("accounts.db"),
                        storageRoot.resolve("member")
                                .resolve("accounts.db"),
                        storageRoot.resolve("applicant").resolve("accounts.db"),
                        storageRoot.resolve("admin").resolve("account-controls.db"));
                GuestRequestService guestRequests = new GuestRequestService(
                        storageRoot.resolve("guest-requests.db"),
                        accessControl);
                guestRequests.ensureDemoData(100);
                MembershipApplicationService membershipApplications =
                        new MembershipApplicationService(
                                storageRoot.resolve("membership-applications.db"),
                                storageRoot.resolve("membership-applications").resolve("resumes"),
                                accessControl, adminSettings);
                PublicReportService publicReports = new PublicReportService(
                        storageRoot.resolve("public-reports.db"),
                        accessControl);
                publicReports.ensureDemoData(100);
                LocalDocumentService documents = new LocalDocumentService(
                        storageRoot.resolve("documents"),
                        accessControl);
                documents.ensureDemoData(100);
                showAuthentication(accounts, accessControl, guestRequests,
                        membershipApplications, publicReports, documents, adminSettings, auditLog);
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
            PublicReportService publicReports, LocalDocumentService documents,
            AdminSettingsService adminSettings, AuditLogService auditLog) {
        new AuthenticationFrame(accounts,
                user -> openPortal(user, accounts, accessControl, guestRequests,
                        membershipApplications, publicReports, documents, adminSettings, auditLog),
                () -> openPortal(new AuthenticatedUser("Citizen", Role.GUEST), accounts,
                        accessControl, guestRequests, membershipApplications, publicReports, documents,
                        adminSettings, auditLog),
                membershipApplications)
                .setVisible(true);
    }

    private static void openPortal(AuthenticatedUser user, AccountService accounts,
            RbacService accessControl, GuestRequestService guestRequests,
            MembershipApplicationService membershipApplications, PublicReportService publicReports,
            LocalDocumentService documents, AdminSettingsService adminSettings, AuditLogService auditLog) {
        accessControl.setCurrentRole(user.role());
        new PortalFrame(accessControl, user, accounts,
                guestRequests, membershipApplications, publicReports, documents, adminSettings, auditLog,
                () -> showAuthentication(accounts, accessControl, guestRequests,
                        membershipApplications, publicReports, documents, adminSettings, auditLog))
                .setVisible(true);
    }
}
