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
        check(access.canAccessPage("Barangays") && !access.canAccessPage("Agency directory"),
                "Member Barangays navigation is incorrect.");
        CoordinationTask createdTask = data.createTask(
                "Test task", "Member team", "10 Dec 2026", "OPEN");
        check(data.tasks().contains(createdTask)
                        && createdTask.title().equals("Test task")
                        && createdTask.status().equals("OPEN"),
                "Member could not create and read a task.");
        data.updateTask(createdTask, "Updated test task", "Updated team",
                "11 Dec 2026", "IN PROGRESS");
        check(createdTask.title().equals("Updated test task")
                        && createdTask.owner().equals("Updated team")
                        && createdTask.due().equals("11 Dec 2026")
                        && createdTask.status().equals("IN PROGRESS"),
                "Member could not update a task.");
        try {
            data.updateTask(createdTask, "", "Invalid", "12 Dec 2026", "OPEN");
            throw new AssertionError("Task update accepted an empty title.");
        } catch (IllegalArgumentException expected) {
            check(createdTask.title().equals("Updated test task"),
                    "Invalid task update partially changed the task.");
        }
        data.deleteTask(createdTask);
        check(!data.tasks().contains(createdTask), "Member could not delete a task.");
        try {
            data.createTask("Invalid status", "Member team", "10 Dec 2026", "WAITING");
            throw new AssertionError("Task creation accepted an unsupported status.");
        } catch (IllegalArgumentException expected) {
            // Expected validation failure.
        }
        check(data.barangays().size() == 80, "Cagayan de Oro barangay list is incomplete.");
        check(access.hasPermission(Permission.UPDATE_SERVICE_REQUESTS),
            "Member cannot update service-request status");
        data.updateServiceRequest(request, "IN PROGRESS");
        check(request.status().equals("IN PROGRESS"), "Member service-request update failed");
        denied(() -> data.addCitizenRecord("Forbidden", "Birth record"), "Member created citizen record");
        access.setCurrentRole(Role.ADMIN);
        check(!access.canAccessPage("Overview") && access.canAccessPage("Applications")
                && !access.canAccessPage("Agency directory")
                && access.canAccessPage("Barangays")
                && !access.canAccessPage("Membership applications")
                && data.auditEvents().size() > 0, "Admin access incorrect");
        check(data.barangays().size() == 80,
                "Admin cannot access the Member Barangays directory data.");
        access.setCurrentRole(Role.APPLICANT);
        check(access.canAccessPage("Applications")
                && !access.canAccessPage("Membership applications")
                && !access.canAccessPage("My membership application"),
                "Applicant access to unified Applications page is incorrect");
        access.setCurrentRole(Role.GUEST);
        check(!access.canAccessPage("Applications"), "Guest accessed the Applications page");
        try {
            data.createTask("Guest task", "Guest", "10 Dec 2026", "OPEN");
            throw new AssertionError("Guest created a task without permission.");
        } catch (SecurityException expected) {
            // Expected permission denial.
        }
        System.out.println("PASS: persistent signup/signin, initial Admin bootstrap, Member assignment, password hashing, and RBAC enforcement.");
    }
}
