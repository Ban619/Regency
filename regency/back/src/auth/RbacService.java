import java.util.Collections;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public final class RbacService {
    private static final Set<String> MEMBER_WORKSPACE_PAGES = Set.of(
            "Overview", "Appointments", "Request review", "Request monitoring",
            "Task", "Agency directory", "Civil registry", "Service requests",
            "Document review");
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
        if (MEMBER_WORKSPACE_PAGES.contains(page) && currentRole != Role.MEMBER) {
            return false;
        }
        if (page.equals("Reports") && currentRole == Role.ADMIN) {
            return false;
        }
        if ((page.equals("Submit request") || page.equals("Monitor requests"))
                && currentRole != Role.GUEST) {
            return false;
        }
        if (page.equals("Request review") && currentRole != Role.MEMBER) {
            return false;
        }
        Permission permission = switch (page) {
            case "Overview" -> Permission.VIEW_OVERVIEW;
            case "Appointments" -> Permission.VIEW_APPOINTMENTS;
            case "Reports" -> Permission.VIEW_REPORTS;
            case "Task" -> Permission.VIEW_TASKS;
            case "Agency directory" -> Permission.VIEW_AGENCIES;
            case "Civil registry" -> Permission.VIEW_CITIZENS;
            case "Service requests" -> Permission.VIEW_SERVICE_REQUESTS;
            case "Document review" -> Permission.VIEW_DOCUMENT_REVIEW;
            case "Activity log" -> Permission.VIEW_ACTIVITY_LOG;
            case "Submit request" -> Permission.ACCESS_GUEST_REQUESTS;
            case "Monitor requests" -> Permission.ACCESS_GUEST_MONITORING;
            case "Request review" -> Permission.VIEW_GUEST_REQUEST_QUEUE;
            case "Request monitoring" -> Permission.VIEW_GUEST_REQUEST_QUEUE;
            case "Membership applications" -> Permission.REVIEW_MEMBERSHIP_APPLICATIONS;
            case "My membership application" -> Permission.VIEW_OWN_MEMBERSHIP_APPLICATION;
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
