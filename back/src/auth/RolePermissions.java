import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public final class RolePermissions {
    private static final Map<Role, Set<Permission>> PERMISSIONS = createPermissions();

    private RolePermissions() {}

    public static Map<Role, Set<Permission>> all() {
        return PERMISSIONS;
    }

    private static Map<Role, Set<Permission>> createPermissions() {
        EnumMap<Role, Set<Permission>> permissions = new EnumMap<>(Role.class);
        permissions.put(Role.ADMIN, EnumSet.allOf(Permission.class));
        permissions.put(Role.MEMBER, EnumSet.of(
                Permission.VIEW_OVERVIEW,
                Permission.VIEW_APPOINTMENTS,
                Permission.BOOK_APPOINTMENTS,
                Permission.UPDATE_APPOINTMENTS,
                Permission.DELETE_APPOINTMENTS,
                Permission.CANCEL_APPOINTMENTS,
                Permission.VIEW_REPORTS,
                Permission.CREATE_REPORTS,
                Permission.VIEW_TASKS,
                Permission.VIEW_TASK_SUMMARY,
                Permission.CREATE_TASKS,
                Permission.UPDATE_TASKS,
                Permission.DELETE_TASKS,
                Permission.COMPLETE_TASKS,
                Permission.VIEW_AGENCIES,
                Permission.VIEW_BARANGAYS,
                Permission.VIEW_CITIZENS,
                Permission.VIEW_SERVICE_REQUESTS,
                Permission.CREATE_SERVICE_REQUESTS,
                Permission.UPDATE_SERVICE_REQUESTS,
                Permission.VIEW_DOCUMENT_REVIEW,
                Permission.MANAGE_DOCUMENTS,
                Permission.VIEW_ACTIVITY_PREVIEW,
                Permission.USE_ASSISTANT,
                Permission.VIEW_GUEST_REQUEST_QUEUE,
                Permission.PROCESS_GUEST_REQUESTS,
                Permission.REVIEW_PUBLIC_REPORTS));
        permissions.put(Role.GUEST, EnumSet.of(
                Permission.VIEW_REPORTS,
                Permission.VIEW_TASK_SUMMARY,
                Permission.VIEW_ACTIVITY_PREVIEW,
                Permission.ACCESS_GUEST_REQUESTS,
                Permission.SUBMIT_GUEST_REQUEST,
                Permission.ACCESS_GUEST_MONITORING,
                Permission.SUBMIT_MEMBERSHIP_APPLICATION,
                Permission.SUBMIT_PUBLIC_REPORT));
        permissions.put(Role.APPLICANT, EnumSet.of(
                Permission.VIEW_OWN_MEMBERSHIP_APPLICATION,
                Permission.CANCEL_OWN_MEMBERSHIP_APPLICATION));

        EnumMap<Role, Set<Permission>> immutable = new EnumMap<>(Role.class);
        permissions.forEach((role, grants) -> immutable.put(
                role, Collections.unmodifiableSet(EnumSet.copyOf(grants))));
        return Collections.unmodifiableMap(immutable);
    }
}
