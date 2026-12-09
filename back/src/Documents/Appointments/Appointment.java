public final class Appointment {
    private final String reference;
    private final String citizenId;
    private final String applicantName;
    private final String requestReference;
    private String service;
    private String slot;
    private final RbacService accessControl;
    private String status;

    public Appointment(String reference, String citizenId, String service, String slot, String status,
                       RbacService accessControl) {
        this(reference, citizenId, citizenId, "", service, slot, status, accessControl);
    }

    public Appointment(String reference, String citizenId, String applicantName,
                       String requestReference, String service, String slot, String status,
                       RbacService accessControl) {
        this.reference = reference;
        this.citizenId = citizenId;
        this.applicantName = applicantName;
        this.requestReference = requestReference;
        this.service = service;
        this.slot = slot;
        this.status = status;
        this.accessControl = accessControl;
    }

    public String reference() { return reference; }
    public String citizenId() { return citizenId; }
    public String applicantName() { return applicantName; }
    public String requestReference() { return requestReference; }
    public String service() { return service; }
    public String slot() { return slot; }
    public String status() { return status; }
    public boolean isCancelled() { return status.equals("CANCELLED"); }
    public void update(String service, String slot) {
        accessControl.requirePermission(Permission.UPDATE_APPOINTMENTS);
        this.service = service;
        this.slot = slot;
    }
    public void cancel() {
        accessControl.requirePermission(Permission.CANCEL_APPOINTMENTS);
        status = "CANCELLED";
    }
}
