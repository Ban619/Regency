public final class Appointment {
    private final String reference;
    private final String citizenId;
    private final String service;
    private final String slot;
    private final RbacService accessControl;
    private String status;

    public Appointment(String reference, String citizenId, String service, String slot, String status,
                       RbacService accessControl) {
        this.reference = reference;
        this.citizenId = citizenId;
        this.service = service;
        this.slot = slot;
        this.status = status;
        this.accessControl = accessControl;
    }

    public String reference() { return reference; }
    public String citizenId() { return citizenId; }
    public String service() { return service; }
    public String slot() { return slot; }
    public String status() { return status; }
    public boolean isCancelled() { return status.equals("CANCELLED"); }
    public void cancel() {
        accessControl.requirePermission(Permission.CANCEL_APPOINTMENTS);
        status = "CANCELLED";
    }
}
