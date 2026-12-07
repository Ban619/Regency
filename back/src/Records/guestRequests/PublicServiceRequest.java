import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public final class PublicServiceRequest {
    private static final DateTimeFormatter DISPLAY_DATE =
            DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

    public enum Type {
        BIRTH_CERTIFICATE("Birth certificate"),
        MARRIAGE_CERTIFICATE("Marriage certificate"),
        DEATH_CERTIFICATE("Death certificate"),
        HEARING("Hearing request"),
        RECORD_CHANGE("Civil-record change");

        private final String label;

        Type(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    public enum Status {
        SUBMITTED("Submitted"),
        UNDER_REVIEW("Under review"),
        NEEDS_INFORMATION("More information needed"),
        HEARING_SCHEDULED("Hearing scheduled"),
        APPROVED("Approved"),
        READY_FOR_RELEASE("Ready for release"),
        COMPLETED("Completed"),
        REJECTED("Not approved");

        private final String label;

        Status(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    public record StatusEvent(Status status, String timestamp, String note) {
        public String displayTimestamp() {
            return LocalDateTime.parse(timestamp).format(DISPLAY_DATE);
        }
    }

    private final String reference;
    private final Type type;
    private final String applicantName;
    private final String contact;
    private final String details;
    private final String submittedBy;
    private final List<StatusEvent> history;

    public PublicServiceRequest(String reference, Type type, String applicantName,
                                String contact, String details, String submittedBy,
                                List<StatusEvent> history) {
        this.reference = reference;
        this.type = type;
        this.applicantName = applicantName;
        this.contact = contact;
        this.details = details;
        this.submittedBy = submittedBy;
        this.history = List.copyOf(history);
    }

    public String reference() { return reference; }
    public Type type() { return type; }
    public String applicantName() { return applicantName; }
    public String contact() { return contact; }
    public String details() { return details; }
    public String submittedBy() { return submittedBy; }
    public List<StatusEvent> history() { return history; }
    public Status status() { return history.get(history.size() - 1).status(); }
    public String submittedAt() { return history.get(0).timestamp(); }

    public PublicServiceRequest withStatus(Status nextStatus, String note) {
        List<StatusEvent> updatedHistory = new ArrayList<>(history);
        updatedHistory.add(new StatusEvent(nextStatus, LocalDateTime.now().toString(), note));
        return new PublicServiceRequest(reference, type, applicantName, contact,
                details, submittedBy, updatedHistory);
    }
}
