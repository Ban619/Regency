import java.util.List;

public final class PublicReport {
    public enum Status {
        SUBMITTED("Submitted"),
        UNDER_REVIEW("Under review"),
        RESOLVED("Resolved"),
        CLOSED("Closed");

        private final String label;

        Status(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    public record Event(Status status, String timestamp, String note) {}

    private final String reference;
    private final String title;
    private final String category;
    private final String location;
    private final String details;
    private final String contact;
    private final String submittedBy;
    private final List<Event> history;

    public PublicReport(String reference, String title, String category, String location,
                        String details, String contact, String submittedBy, List<Event> history) {
        this.reference = reference;
        this.title = title;
        this.category = category;
        this.location = location;
        this.details = details;
        this.contact = contact;
        this.submittedBy = submittedBy;
        this.history = List.copyOf(history);
    }

    public String reference() { return reference; }
    public String title() { return title; }
    public String category() { return category; }
    public String location() { return location; }
    public String details() { return details; }
    public String contact() { return contact; }
    public String submittedBy() { return submittedBy; }
    public List<Event> history() { return history; }
    public Status status() { return history.get(history.size() - 1).status(); }
}
