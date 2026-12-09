import java.util.Collections;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public final class RbacService {
    private static final Set<String> MEMBER_WORKSPACE_PAGES = Set.of(
            "Overview", "Appointments", "Request review",
            "Task", "Barangays", "Civil registry", "Service requests");
    private static final Set<String> ADMIN_PAGES = Set.of(
            "Dashboard", "Account management", "Admin settings");
    private final Map<Role, Set<Permission>> permissionsByRole;
    private Role currentRole = Role.MEMBER;

    private RbacService(Map<Role, Set<Permission>> permissionsByRole) {
        this.permissionsByRole = Collections.unmodifiableMap(permissionsByRole);
    }

    public static RbacService load() {
        Map<Role, Set<Permission>> grants = RolePermissions.all();
        if (!grants.keySet().containsAll(EnumSet.allOf(Role.class))) {
            throw new IllegalStateException("Java role-permission configuration is incomplete.");
        }
        if (!grants.get(Role.ADMIN).containsAll(EnumSet.allOf(Permission.class))) {
            throw new IllegalStateException("The ADMIN role must include every permission.");
        }
        return new RbacService(grants);
    }

    public Role currentRole() {
        return currentRole;
    }

    public void setCurrentRole(Role role) {
        if (role == null || !permissionsByRole.containsKey(role)) {
            throw new IllegalArgumentException("Role is not configured: " + role);
        }
        currentRole = role;
    }

    public boolean hasPermission(Permission permission) {
        return permissionsByRole.get(currentRole).contains(permission);
    }

    public boolean canAccessPage(String page) {
        if (MEMBER_WORKSPACE_PAGES.contains(page) && currentRole != Role.MEMBER
                && !(page.equals("Barangays") && currentRole == Role.ADMIN)) {
            return false;
        }
        if (page.equals("Agency directory")) {
            return false;
        }
        if ((page.equals("Submit request") || page.equals("Monitor requests"))
                && currentRole != Role.GUEST) {
            return false;
        }
        if (page.equals("Request review")
                && currentRole != Role.MEMBER && currentRole != Role.ADMIN) {
            return false;
        }
        if (ADMIN_PAGES.contains(page) && currentRole != Role.ADMIN) {
            return false;
        }
        Permission permission = switch (page) {
            case "Overview" -> Permission.VIEW_OVERVIEW;
            case "Appointments" -> Permission.VIEW_APPOINTMENTS;
            case "Reports" -> Permission.VIEW_REPORTS;
            case "Task" -> Permission.VIEW_TASKS;
            case "Barangays" -> Permission.VIEW_BARANGAYS;
            case "Agency directory" -> Permission.VIEW_AGENCIES;
            case "Civil registry" -> Permission.VIEW_CITIZENS;
            case "Service requests" -> Permission.VIEW_SERVICE_REQUESTS;
            case "Documents" -> Permission.VIEW_DOCUMENT_REVIEW;
            case "Activity log" -> Permission.VIEW_ACTIVITY_LOG;
            case "Submit request" -> Permission.ACCESS_GUEST_REQUESTS;
            case "Monitor requests" -> Permission.ACCESS_GUEST_MONITORING;
            case "Request review" -> Permission.VIEW_GUEST_REQUEST_QUEUE;
            case "Applications" -> hasPermission(Permission.REVIEW_MEMBERSHIP_APPLICATIONS)
                    ? Permission.REVIEW_MEMBERSHIP_APPLICATIONS
                    : Permission.VIEW_OWN_MEMBERSHIP_APPLICATION;
            case "Dashboard" -> Permission.VIEW_DASHBOARD;
            case "Account management" -> Permission.MANAGE_ACCOUNTS;
            case "Admin settings" -> Permission.MANAGE_ADMIN_SETTINGS;
            default -> null;
        };
        return permission != null && hasPermission(permission);
    }

    public void requirePermission(Permission permission) {
        if (!hasPermission(permission)) {
            throw new SecurityException("Role " + currentRole.displayName()
                    + " is not authorized to perform " + permission + ".");
        }
    }
}
