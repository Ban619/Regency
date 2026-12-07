import java.time.LocalDateTime;
import java.util.List;

public final class MembershipApplication {
    public enum Status {
        SUBMITTED("Submitted"),
        APPROVED("Approved"),
        REJECTED("Not approved"),
        CLAIMED("Account created");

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
    private final String fullName;
    private final String email;
    private final String phone;
    private final String address;
    private final String education;
    private final String experience;
    private final String skills;
    private final String statement;
    private final String resumeName;
    private final String resumeFile;
    private final String submittedBy;
    private final List<Event> history;
    private final String activationHash;

    public MembershipApplication(String reference, String fullName, String email, String phone,
                                 String address, String education, String experience, String skills,
                                 String statement, String resumeName, String resumeFile,
                                 String submittedBy, List<Event> history, String activationHash) {
        this.reference = reference;
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.address = address;
        this.education = education;
        this.experience = experience;
        this.skills = skills;
        this.statement = statement;
        this.resumeName = resumeName;
        this.resumeFile = resumeFile;
        this.submittedBy = submittedBy;
        this.history = List.copyOf(history);
        this.activationHash = activationHash;
    }

    public String reference() { return reference; }
    public String fullName() { return fullName; }
    public String email() { return email; }
    public String phone() { return phone; }
    public String address() { return address; }
    public String education() { return education; }
    public String experience() { return experience; }
    public String skills() { return skills; }
    public String statement() { return statement; }
    public String resumeName() { return resumeName; }
    public String resumeFile() { return resumeFile; }
    public String submittedBy() { return submittedBy; }
    public List<Event> history() { return history; }
    public Status status() { return history.get(history.size() - 1).status(); }
    public String submittedAt() { return history.get(0).timestamp(); }
    public String activationHash() { return activationHash; }

    public MembershipApplication withEvent(Status status, String note, String activationHash) {
        java.util.ArrayList<Event> updated = new java.util.ArrayList<>(history);
        updated.add(new Event(status, LocalDateTime.now().toString(), note));
        return new MembershipApplication(reference, fullName, email, phone, address,
                education, experience, skills, statement, resumeName, resumeFile,
                submittedBy, updated, activationHash);
    }
}
