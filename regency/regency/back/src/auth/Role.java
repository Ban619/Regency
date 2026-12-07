public enum Role {
    ADMIN("Admin"),
    MEMBER("Member"),
    APPLICANT("Applicant"),
    GUEST("Guest");

    private final String displayName;

    Role(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
