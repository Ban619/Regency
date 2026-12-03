public final class ServiceRequest {
    private final String ticket;
    private final String citizenId;
    private final String service;
    private final String description;
    private final String priority;
    private final RbacService accessControl;
    private String status;

    public ServiceRequest(String ticket, String citizenId, String service,
                          String description, String priority, String status,
                          RbacService accessControl) {
        this.ticket = ticket;
        this.citizenId = citizenId;
        this.service = service;
        this.description = description;
        this.priority = priority;
        this.status = status;
        this.accessControl = accessControl;
    }

    public String ticket() { return ticket; }
    public String citizenId() { return citizenId; }
    public String service() { return service; }
    public String description() { return description; }
    public String priority() { return priority; }
    public String status() { return status; }
    public void setStatus(String status) {
        accessControl.requirePermission(Permission.UPDATE_SERVICE_REQUESTS);
        this.status = status;
    }
}
