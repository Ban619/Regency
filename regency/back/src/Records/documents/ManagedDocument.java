import java.time.Instant;

public record ManagedDocument(
        String id,
        String applicantName,
        String caseReference,
        String documentType,
        String originalFileName,
        String storedFileName,
        String submittedBy,
        Instant submittedAt,
        Status status,
        String reviewNote) {

    public enum Status {
        RECEIVED("Received"),
        UNDER_REVIEW("Under review"),
        NEEDS_INFORMATION("Needs information"),
        COMPLETED("Completed");

        private final String label;

        Status(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    public ManagedDocument withReview(Status nextStatus, String note) {
        return new ManagedDocument(id, applicantName, caseReference, documentType,
                originalFileName, storedFileName, submittedBy, submittedAt, nextStatus, note);
    }
}
