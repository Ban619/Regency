public final class CoordinationTask {
    private String title;
    private String owner;
    private String due;
    private final RbacService accessControl;
    private String status;

    public CoordinationTask(String title, String owner, String due, String status,
                            RbacService accessControl) {
        this.title = title;
        this.owner = owner;
        this.due = due;
        this.status = status;
        this.accessControl = accessControl;
    }

    public String title() {
        return title;
    }

    public String owner() {
        return owner;
    }

    public String due() {
        return due;
    }

    public String status() {
        return status;
    }

    public void update(String title, String owner, String due, String status) {
        accessControl.requirePermission(Permission.UPDATE_TASKS);
        String updatedTitle = requiredText(title, "Task title");
        String updatedOwner = requiredText(owner, "Task owner");
        String updatedDue = requiredText(due, "Due date");
        String updatedStatus = validStatus(status);
        this.title = updatedTitle;
        this.owner = updatedOwner;
        this.due = updatedDue;
        this.status = updatedStatus;
    }

    public void markComplete() {
        accessControl.requirePermission(Permission.COMPLETE_TASKS);
        status = "COMPLETE";
    }

    public boolean isComplete() {
        return status.equals("COMPLETE");
    }

    private static String requiredText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank.");
        }
        return value.trim();
    }

    static String validStatus(String status) {
        if (!java.util.List.of("OPEN", "IN PROGRESS", "COMPLETE").contains(status)) {
            throw new IllegalArgumentException("Select a supported task status.");
        }
        return status;
    }
}