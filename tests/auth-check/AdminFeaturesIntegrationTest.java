import java.awt.Component;
import java.awt.Container;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

public final class AdminFeaturesIntegrationTest {
    private AdminFeaturesIntegrationTest() {}

    public static void main(String[] args) throws Exception {
        Path temporaryDirectory = Files.createTempDirectory("admin-features-");
        try {
            runChecks(temporaryDirectory);
            System.out.println("PASS: Admin account controls, recovery, settings, applications, and dashboard.");
        } finally {
            try (var paths = Files.walk(temporaryDirectory)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(path);
                }
            }
        }
    }

    private static void runChecks(Path temporaryDirectory) throws Exception {
        Path storage = temporaryDirectory.resolve("storage");
        Path adminFile = storage.resolve("admin").resolve("accounts.db");
        Path memberFile = storage.resolve("member").resolve("accounts.db");
        Path applicantFile = storage.resolve("applicant").resolve("accounts.db");
        Path controlsFile = storage.resolve("admin").resolve("account-controls.db");
        AccountService accounts = new AccountService(storage.resolve("accounts.db"), adminFile,
                memberFile, applicantFile, controlsFile);
        accounts.signUp("admin01", "AdminPass-2026".toCharArray());
        accounts.signUpApprovedMember("member01", "MemberPass-2026".toCharArray());

        RbacService access = RbacService.load();
        access.setCurrentRole(Role.ADMIN);
        for (String page : List.of("Dashboard", "Account management",
                "Admin settings", "Applications")) {
            check(access.canAccessPage(page), "Admin cannot access " + page + ".");
        }
        check(!access.canAccessPage("Admin dashboard")
                        && !access.canAccessPage("Backup and restore"),
                "Removed Admin pages remain accessible.");
        check(accounts.accountSummaries(access).size() == 2, "Admin account list is incomplete.");
        accounts.deactivateAccount("member01", "admin01", access);
        check(accounts.signIn("member01", "MemberPass-2026".toCharArray()) == null,
                "Deactivated account was allowed to sign in.");
        accounts = new AccountService(storage.resolve("accounts.db"), adminFile,
                memberFile, applicantFile, controlsFile);
        check(accounts.signIn("member01", "MemberPass-2026".toCharArray()) == null,
                "Account deactivation did not persist.");
        accounts.reactivateAccount("member01", "admin01", access);
        String temporaryPassword = accounts.resetAccountAccess("member01", "admin01", access);
        accounts = new AccountService(storage.resolve("accounts.db"), adminFile,
                memberFile, applicantFile, controlsFile);
        check(accounts.requiresPasswordChange("member01"),
                "Required password change did not persist.");
        check(accounts.signIn("member01", temporaryPassword.toCharArray()).role() == Role.MEMBER,
                "Temporary password could not sign in.");
        accounts.completeRequiredPasswordChange("member01", "NewMemberPass-2026".toCharArray());
        check(!accounts.requiresPasswordChange("member01"), "Password-change requirement was not cleared.");
        check(accounts.signIn("member01", "NewMemberPass-2026".toCharArray()).role() == Role.MEMBER,
                "Updated account password was not usable.");
        char[] customTemporaryPassword = "ChosenTemp-2026".toCharArray();
        accounts.resetAccountAccess("member01", "admin01", access, customTemporaryPassword);
        check(java.util.Arrays.equals(customTemporaryPassword, new char[customTemporaryPassword.length]),
                "The custom temporary password should be cleared after reset.");
        check(accounts.requiresPasswordChange("member01"),
                "A custom temporary password must require a change at sign-in.");
        check(accounts.signIn("member01", "NewMemberPass-2026".toCharArray()) == null,
                "The previous member password remained valid after a custom reset.");
        check(accounts.signIn("member01", "ChosenTemp-2026".toCharArray()).role() == Role.MEMBER,
                "The custom temporary password could not sign in.");
        try {
            accounts.resetAccountAccess("member01", "admin01", access, "x".toCharArray());
            throw new AssertionError("A custom temporary password below minimum length was accepted.");
        } catch (IllegalArgumentException expected) {
            check(accounts.requiresPasswordChange("member01"),
                    "Rejecting an invalid temporary password should not clear the pending reset.");
            check(accounts.signIn("member01", "ChosenTemp-2026".toCharArray()).role() == Role.MEMBER,
                    "Rejecting an invalid temporary password should preserve the current credential.");
        }
        accounts.completeRequiredPasswordChange("member01", "FinalMemberPass-2026".toCharArray());
        check(accounts.signIn("member01", "FinalMemberPass-2026".toCharArray()).role() == Role.MEMBER,
                "Member could not sign in with the password they selected.");
        try {
            accounts.deactivateAccount("admin01", "admin01", access);
            throw new AssertionError("Administrator deactivated their own account.");
        } catch (IllegalArgumentException expected) {
            check(expected.getMessage().contains("using"), "Unexpected self-deactivation error.");
        }
        access.setCurrentRole(Role.MEMBER);
        try {
            accounts.accountSummaries(access);
            throw new AssertionError("Member accessed Admin account management.");
        } catch (SecurityException expected) {
            // Expected permission denial.
        }

        access.setCurrentRole(Role.ADMIN);
        Path settingsFile = storage.resolve("admin-settings.properties");
        AdminSettingsService settings = new AdminSettingsService(settingsFile, access);
        settings.update(new AdminSettingsService.Settings(90, true, false, false));
        settings = new AdminSettingsService(settingsFile, access);
        check(settings.current().auditRetentionDays() == 90
                        && settings.current().requireRejectionNote()
                        && !settings.current().allowApplicantCancellation()
                        && !settings.current().showDecisionNotifications(),
                "Admin settings did not persist.");
        AuditLogService auditLog = new AuditLogService(
                storage.resolve("activity-log.db"), access, settings);
        auditLog.append(new AuditEvent(LocalDateTime.now().format(
                DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", java.util.Locale.ENGLISH)),
                "admin01", "Updated setting", "Test event"));
        auditLog.append(new AuditEvent("01 Jan 2000, 00:00", "admin01", "Old action", "Expired"));
        auditLog = new AuditLogService(storage.resolve("activity-log.db"), access, settings);
        check(auditLog.events().size() == 1
                        && auditLog.events().get(0).action().equals("Updated setting"),
                "Audit history persistence or retention failed.");
        PortalData adminData = new PortalData(access, settings, auditLog, "admin01");
        adminData.recordAdminAction("Disabled account", "member01", "admin01");
        access.setCurrentRole(Role.MEMBER);
        new PortalData(access, settings, auditLog, "member01").createReport(
                "Member report", "member01", "Coordination", "LOW", "Member report summary.");
        access.setCurrentRole(Role.ADMIN);
        auditLog = new AuditLogService(storage.resolve("activity-log.db"), access, settings);
        check(auditLog.events().stream()
                        .anyMatch(event -> event.action().equals("Disabled account")),
                "Admin actions did not persist in the audit history.");
        MembershipApplicationService applications = new MembershipApplicationService(
                storage.resolve("membership-applications.db"),
                storage.resolve("membership-applications").resolve("resumes"), access, settings);
        LocalDocumentService documents = new LocalDocumentService(storage.resolve("documents"), access);
        JPanel dashboard = AdminDashboardScreen.create(applications, accounts, documents,
                adminData, access);
        check(dashboard != null, "Dashboard could not be created.");
        check("1".equals(metricValue(dashboard, "Reports")),
                "Dashboard did not count the report submitted by a Member.");
        check(containsText(dashboard, "Applications Pending")
                        && containsText(dashboard, "Reports")
                        && containsText(dashboard, "Accounts")
                        && containsText(dashboard, "Documents")
                        && !containsText(dashboard, "Applications pending")
                        && !containsText(dashboard, "Reports from Members")
                        && !containsText(dashboard, "Active accounts")
                        && !containsText(dashboard, "Documents under review"),
                "Dashboard metric captions do not match the requested labels.");
        check(!containsText(dashboard, "Admin dashboard")
                        && !containsText(dashboard, "Backup and restore"),
                "Dashboard contains a duplicate heading or removed backup action.");
        check(!containsText(dashboard, "Applications")
                        && !containsText(dashboard, "Account management")
                        && !containsText(dashboard, "Activity log")
                        && !containsText(dashboard, "Admin settings")
                        && !containsText(dashboard, "Agency directory"),
                "Dashboard duplicates links available in the main navigation.");
        JPanel agencyDirectory = AgencyDirectoryScreen.create(adminData.agencies());
        check(containsText(agencyDirectory, "Search agencies"),
                "Admin agency directory search is missing.");
        check(AccountManagementScreen.create(accounts, access, "admin01", adminData,
                        () -> {}) != null,
                "Account-management page could not be created.");
        JPanel adminSettings = AdminSettingsScreen.create(settings, adminData, "admin01", () -> {});
        check(adminSettings != null && containsText(adminSettings, "Save settings"),
                "Admin settings page or its save action could not be created.");
        check(ma_ui.create(applications, settings, "admin01", adminData, () -> {}) != null,
                "Admin application-review page could not be created.");
        JPanel activityLog = al_ui.create(adminData.auditEvents());
        check(activityLog != null,
                "Persistent activity-log page could not be created.");
        check(containsText(activityLog, "User")
                        && containsText(activityLog, "Action or detail")
                                && containsText(activityLog, "From (YYYY-MM-DD)")
                                && containsText(activityLog, "To (YYYY-MM-DD)"),
                "Activity-log filters are missing visible labels.");
        check(countButtonsWithToolTip(activityLog, "Open calendar") == 2,
                "Activity-log date filters are missing calendar controls.");
        check(!containsText(activityLog, "Export filtered CSV"),
                "Activity log still exposes CSV export.");
        for (Role role : List.of(Role.MEMBER, Role.GUEST, Role.APPLICANT)) {
            access.setCurrentRole(role);
            for (String page : List.of("Dashboard", "Account management",
                    "Admin settings")) {
                check(!access.canAccessPage(page), role + " accessed " + page + ".");
            }
        }

        Path resume = temporaryDirectory.resolve("sample.pdf");
        Files.writeString(resume, "%PDF-1.4\nsample resume");
        access.setCurrentRole(Role.GUEST);
        MembershipApplicationSubmission submission = applications.submit(
                "Sample Applicant", "sample@example.test", "555-0101", "Sample address",
                "Education", "Experience", "Skills", "Application statement", resume, accounts);
        access.setCurrentRole(Role.ADMIN);
        applications.addReviewerNote(submission.application().reference(), "admin01", "Reviewed evidence.");
        MembershipApplication reviewed = applications.application(submission.application().reference());
        check(reviewed.history().get(reviewed.history().size() - 1).note()
                        .contains("Reviewed evidence."),
                "Reviewer note was not persisted in the application history.");
        try {
            applications.reject(submission.application().reference(), "", "admin01");
            throw new AssertionError("Rejection succeeded without a required reviewer note.");
        } catch (IllegalArgumentException expected) {
            check(expected.getMessage().contains("decision note"), "Unexpected rejection validation error.");
        }
        access.setCurrentRole(Role.APPLICANT);
        try {
            applications.cancelOwnApplication(submission.username(), accounts);
            throw new AssertionError("Applicant cancellation ignored the Admin setting.");
        } catch (IllegalArgumentException expected) {
            check(expected.getMessage().contains("disabled"), "Unexpected cancellation policy error.");
        }
        access.setCurrentRole(Role.ADMIN);
        String activationCode = applications.approve(
                submission.application().reference(), "admin01");
        char[] wrongCodePassword = "ApplicantMember-2026".toCharArray();
        check(applications.claimApprovedApplication(
                        "not-the-activation-code", "sample.member", wrongCodePassword, accounts) == null
                        && java.util.Arrays.equals(wrongCodePassword,
                                new char[wrongCodePassword.length])
                        && applications.application(submission.application().reference()).status()
                                == MembershipApplication.Status.APPROVED,
                "An invalid activation code consumed credentials or changed the approved application.");
        char[] activatedPassword = "ApplicantMember-2026".toCharArray();
        AuthenticatedUser activated = applications.claimApprovedApplication(
                activationCode, "sample.member", activatedPassword, accounts);
        check(activated != null && activated.role() == Role.MEMBER
                        && activated.username().equals("sample.member"),
                "Approved applicant did not activate as the requested Member account.");
        check(java.util.Arrays.equals(activatedPassword, new char[activatedPassword.length]),
                "Activation did not clear the supplied password array.");
        check(accounts.signIn("sample.member", "ApplicantMember-2026".toCharArray()) != null,
                "Applicant could not sign in with the Member credentials they created.");
        access.setCurrentRole(activated.role());
        check(access.canAccessPage("Overview") && access.canAccessPage("Appointments")
                        && !access.canAccessPage("Account management"),
                "Activated credentials did not receive normal Member workspace access.");
        access.setCurrentRole(Role.ADMIN);
        check(accounts.accountSummaries(access).stream().anyMatch(account ->
                        account.username().equals("sample.member") && account.role() == Role.MEMBER)
                        && accounts.accountSummaries(access).stream().noneMatch(account ->
                                account.username().equals(submission.username())),
                "Admin account management did not reflect the activated Member account.");
        MembershipApplication claimed = applications.application(
                submission.application().reference());
        check(claimed.status() == MembershipApplication.Status.CLAIMED
                        && claimed.history().get(claimed.history().size() - 1).note()
                                .contains("sample.member"),
                "Admin application review did not reflect the activated account username.");

        accounts = new AccountService(storage.resolve("accounts.db"), adminFile,
                memberFile, applicantFile, controlsFile);
        applications = new MembershipApplicationService(
                storage.resolve("membership-applications.db"),
                storage.resolve("membership-applications").resolve("resumes"), access, settings);
        check(accounts.signIn("sample.member", "ApplicantMember-2026".toCharArray()) != null
                        && accounts.accountSummaries(access).stream().anyMatch(account ->
                                account.username().equals("sample.member")
                                        && account.role() == Role.MEMBER)
                        && applications.application(submission.application().reference()).status()
                                == MembershipApplication.Status.CLAIMED,
                "Applicant activation did not persist for Member sign-in and Admin review.");
    }

    private static void check(boolean value, String message) {
        if (!value) {
            throw new AssertionError(message);
        }
    }

    private static boolean containsText(Component component, String text) {
        if (component instanceof JLabel label && text.equals(label.getText())
                || component instanceof JButton button && text.equals(button.getText())) {
            return true;
        }

        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                if (containsText(child, text)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static String metricValue(Component component, String caption) {
        if (component instanceof JLabel label && caption.equals(label.getText())) {
            for (Component sibling : label.getParent().getComponents()) {
                if (sibling instanceof JLabel value && value != label) {
                    return value.getText();
                }
            }
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                String value = metricValue(child, caption);
                if (value != null) {
                    return value;
                }
            }
        }
        return null;
    }

    private static int countButtonsWithToolTip(Component component, String tooltip) {
        int count = component instanceof JButton button
                && tooltip.equals(button.getToolTipText()) ? 1 : 0;
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                count += countButtonsWithToolTip(child, tooltip);
            }
        }
        return count;
    }
}
