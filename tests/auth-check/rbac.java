import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Locale;
public final class AuthRbacIntegrationTest {
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
    private static void denied(Runnable action, String message) {
        try { action.run(); throw new AssertionError(message); } catch (SecurityException expected) { }
    }
    public static void main(String[] args) throws Exception {
        Path accountFile = Path.of(args[0]);
        AccountService accounts = new AccountService(accountFile);
        char[] firstPassword = "SecureAdmin-2026".toCharArray();
        AuthenticatedUser admin = accounts.signUp("First.Admin", firstPassword);
        check(admin.role() == Role.ADMIN && admin.username().equals("first.admin"), "first signup must become Admin");
        check(Arrays.equals(firstPassword, new char[firstPassword.length]), "signup must clear supplied password array");
        String stored = Files.readString(accountFile);
        check(stored.startsWith("v1\tfirst.admin\tADMIN\t") && !stored.contains("SecureAdmin-2026"), "account store contains plaintext or invalid role");
        check(accounts.signIn("FIRST.ADMIN", "SecureAdmin-2026".toCharArray()).role() == Role.ADMIN, "admin login failed");
        check(accounts.signIn("first.admin", "Wrong-Password-2026".toCharArray()) == null, "wrong password accepted");
        AuthenticatedUser member = accounts.signUpApprovedMember("Member_01", "MemberPass-2026".toCharArray());
        check(member.role() == Role.MEMBER, "later signup must default to Member");
        check(new AccountService(accountFile).signIn("member_01", "MemberPass-2026".toCharArray()).role() == Role.MEMBER,
                "persisted member login failed");
        RbacService access = RbacService.load();
        PortalData data = new PortalData(access);
        Appointment appointment = data.appointments().get(0);
        ServiceRequest request = data.serviceRequests().get(0);
        CoordinationTask task = data.tasks().get(0);
        access.setCurrentRole(Role.GUEST);
        check(!access.canAccessPage("Overview") && access.canAccessPage("Reports")
                && !access.canAccessPage("Appointments"), "Guest page access incorrect");
        check(data.overviewTasks().size() <= 3 && data.overviewAuditEvents().size() <= 10, "Guest summary limits incorrect");
        denied(appointment::cancel, "Guest directly cancelled appointment");
        denied(() -> request.setStatus("RESOLVED"), "Guest directly updated service request");
        denied(() -> data.updateServiceRequest(request, "RESOLVED"),
            "Guest updated service request through portal data");
        denied(task::markComplete, "Guest directly completed task");
        denied(data::appointments, "Guest read appointments");
        denied(data::auditEvents, "Guest read full audit log");
        denied(() -> data.createReport("Forbidden", "Source", "Coordination", "LOW", "Summary"), "Guest created report");
        access.setCurrentRole(Role.MEMBER);
        check(access.canAccessPage("Appointments") && !access.canAccessPage("Activity log")
                && !access.canAccessPage("Applications"), "Member access incorrect");
        check(access.hasPermission(Permission.UPDATE_SERVICE_REQUESTS),
            "Member cannot update service-request status");
        data.updateServiceRequest(request, "IN PROGRESS");
        check(request.status().equals("IN PROGRESS"), "Member service-request update failed");
        denied(() -> data.addCitizenRecord("Forbidden", "Birth record"), "Member created citizen record");
        access.setCurrentRole(Role.ADMIN);
        check(!access.canAccessPage("Overview") && access.canAccessPage("Applications")
                && !access.canAccessPage("Membership applications")
                && data.auditEvents().size() > 0, "Admin access incorrect");
        access.setCurrentRole(Role.APPLICANT);
        check(access.canAccessPage("Applications")
                && !access.canAccessPage("Membership applications")
                && !access.canAccessPage("My membership application"),
                "Applicant access to unified Applications page is incorrect");
        access.setCurrentRole(Role.GUEST);
        check(!access.canAccessPage("Applications"), "Guest accessed the Applications page");
        System.out.println("PASS: persistent signup/signin, initial Admin bootstrap, Member assignment, password hashing, and RBAC enforcement.");
    }
}
