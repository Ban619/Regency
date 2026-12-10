import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFilePermission;
import java.nio.file.FileSystems;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

public final class MembershipApplicationService {
    private static final String HEADER = "#NICA-MEMBERSHIP-APPLICATIONS-1";
    private static final long MAX_RESUME_BYTES = 5L * 1024 * 1024;
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final SecureRandom RANDOM = new SecureRandom();
    private final Path store;
    private final Path resumeDirectory;
    private final RbacService accessControl;
    private final AdminSettingsService adminSettings;
    private final List<MembershipApplication> applications = new ArrayList<>();

    public MembershipApplicationService(Path store, Path resumeDirectory,
                                        RbacService accessControl) throws IOException {
        this(store, resumeDirectory, accessControl, null);
    }

    public MembershipApplicationService(Path store, Path resumeDirectory,
            RbacService accessControl, AdminSettingsService adminSettings) throws IOException {
        this.store = store.toAbsolutePath().normalize();
        this.resumeDirectory = resumeDirectory.toAbsolutePath().normalize();
        this.accessControl = accessControl;
        this.adminSettings = adminSettings;
        load();
    }

    public synchronized MembershipApplicationSubmission submit(String fullName, String email, String phone,
            String address, String education, String experience, String skills, String statement,
            Path resumeSource, AccountService accounts) throws IOException {
        accessControl.requirePermission(Permission.SUBMIT_MEMBERSHIP_APPLICATION);
        if (accessControl.currentRole() != Role.GUEST) {
            throw new SecurityException("Only a citizen session can submit a membership application.");
        }
        String normalizedEmail = required(email, "Email address", 254).toLowerCase(Locale.ROOT);
        if (!EMAIL.matcher(normalizedEmail).matches()) {
            throw new IllegalArgumentException("Enter a valid email address.");
        }
        String name = required(fullName, "Full name", 120);
        String phoneValue = required(phone, "Phone number", 40);
        String addressValue = required(address, "Home address", 300);
        String educationValue = required(education, "Education", 500);
        String experienceValue = required(experience, "Work or volunteer experience", 1500);
        String skillsValue = required(skills, "Skills", 1000);
        String statementValue = required(statement, "Application statement", 2000);
        if (resumeSource == null || !Files.isRegularFile(resumeSource)) {
            throw new IllegalArgumentException("Choose a resume file to upload.");
        }
        long fileSize = Files.size(resumeSource);
        if (fileSize <= 0 || fileSize > MAX_RESUME_BYTES) {
            throw new IllegalArgumentException("Resume must be larger than 0 bytes and no more than 5 MB.");
        }
        String originalFileName = required(resumeSource.getFileName().toString(), "Resume filename", 200);
        String extension = extension(originalFileName);
        if (!List.of(".pdf", ".doc", ".docx").contains(extension)) {
            throw new IllegalArgumentException("Resume must be a PDF, DOC, or DOCX file.");
        }
        validateResumeSignature(resumeSource, extension);
        if (applications.stream().anyMatch(application ->
                application.email().equalsIgnoreCase(normalizedEmail)
                        && application.status() == MembershipApplication.Status.SUBMITTED)) {
            throw new IllegalArgumentException("An application with this email is already under review.");
        }

        Files.createDirectories(resumeDirectory);
        restrictPermissions(resumeDirectory, true);
        String reference;
        do {
            reference = createReference();
        } while (find(reference) != null);
        String storedFile = UUID.randomUUID() + extension;
        Path target = resumeDirectory.resolve(storedFile);
        try {
            Files.copy(resumeSource, target);
            restrictPermissions(target, false);
        } catch (IOException | RuntimeException exception) {
            Files.deleteIfExists(target);
            throw exception;
        }
        AccountService.ApplicantCredentials credentials;
        try {
            credentials = accounts.createApplicantAccount();
        } catch (IOException | RuntimeException exception) {
            try {
                Files.deleteIfExists(target);
            } catch (IOException cleanupException) {
                exception.addSuppressed(cleanupException);
            }
            throw exception;
        }
        MembershipApplication application = new MembershipApplication(reference, name,
                normalizedEmail, phoneValue, addressValue, educationValue, experienceValue,
                skillsValue, statementValue, originalFileName, storedFile, credentials.username(),
                List.of(new MembershipApplication.Event(MembershipApplication.Status.SUBMITTED,
                        LocalDateTime.now().toString(), "Application received for review.")), "");
        List<MembershipApplication> updated = new ArrayList<>(applications);
        updated.add(application);
        try {
            save(updated);
            applications.add(application);
            return new MembershipApplicationSubmission(
                    application, credentials.username(), credentials.password());
        } catch (IOException | RuntimeException exception) {
            try {
                Files.deleteIfExists(target);
            } catch (IOException cleanupException) {
                exception.addSuppressed(cleanupException);
            }
            try {
                accounts.deleteApplicantAccount(credentials.username());
            } catch (IOException | RuntimeException cleanupException) {
                exception.addSuppressed(cleanupException);
            }
            throw exception;
        }
    }

    public synchronized MembershipApplication ownApplication(String username) {
        accessControl.requirePermission(Permission.VIEW_OWN_MEMBERSHIP_APPLICATION);
        if (accessControl.currentRole() != Role.APPLICANT) {
            throw new SecurityException("Only a temporary Applicant account can view its application.");
        }
        return applications.stream()
                .filter(application -> application.submittedBy().equals(username))
                .findFirst().orElse(null);
    }

    public synchronized void cancelOwnApplication(String username, AccountService accounts)
            throws IOException {
        accessControl.requirePermission(Permission.CANCEL_OWN_MEMBERSHIP_APPLICATION);
        if (accessControl.currentRole() != Role.APPLICANT) {
            throw new SecurityException("Only a temporary Applicant account can cancel its application.");
        }
        MembershipApplication application = applications.stream()
                .filter(entry -> entry.submittedBy().equals(username))
                .findFirst().orElseThrow(() ->
                        new IllegalArgumentException("No membership application belongs to this account."));
        if (application.status() == MembershipApplication.Status.CLAIMED) {
            throw new IllegalArgumentException("A completed Member account cannot cancel this application.");
        }
        if (adminSettings != null
                && !adminSettings.settingsForWorkflow().allowApplicantCancellation()) {
            throw new IllegalArgumentException("Applicant cancellation is currently disabled by an administrator.");
        }
        Path resume = resumeDirectory.resolve(application.resumeFile()).normalize();
        if (!resume.getParent().equals(resumeDirectory)) {
            throw new IOException("Invalid stored resume path while cancelling application.");
        }
        Path stagedResume = resumeDirectory.resolve(".cancel-" + UUID.randomUUID() + ".tmp");
        boolean staged = false;
        if (Files.exists(resume)) {
            move(resume, stagedResume);
            staged = true;
        }
        List<MembershipApplication> updated = new ArrayList<>(applications);
        updated.remove(application);
        try {
            save(updated);
        } catch (IOException | RuntimeException exception) {
            restoreResume(staged, stagedResume, resume, exception);
            throw exception;
        }
        try {
            accounts.deleteApplicantAccount(username);
        } catch (IOException | RuntimeException exception) {
            try {
                save(applications);
            } catch (IOException rollbackException) {
                exception.addSuppressed(rollbackException);
            }
            restoreResume(staged, stagedResume, resume, exception);
            throw exception;
        }
        applications.remove(application);
        if (staged) {
            Files.deleteIfExists(stagedResume);
        }
    }

    public synchronized List<MembershipApplication> allApplications() {
        accessControl.requirePermission(Permission.REVIEW_MEMBERSHIP_APPLICATIONS);
        return applications.stream()
                .sorted(Comparator.comparing(MembershipApplication::submittedAt).reversed())
                .toList();
    }

    public synchronized MembershipApplication application(String reference) {
        accessControl.requirePermission(Permission.REVIEW_MEMBERSHIP_APPLICATIONS);
        return find(reference);
    }

    public Path resumePath(MembershipApplication application) {
        accessControl.requirePermission(Permission.REVIEW_MEMBERSHIP_APPLICATIONS);
        if (!applications.contains(application)) {
            throw new IllegalArgumentException("Application does not belong to this service.");
        }
        Path path = resumeDirectory.resolve(application.resumeFile()).normalize();
        if (!path.getParent().equals(resumeDirectory)) {
            throw new IllegalStateException("Invalid stored resume path.");
        }
        return path;
    }

    public synchronized String approve(String reference) throws IOException {
        return approve(reference, "");
    }

    public synchronized String approve(String reference, String reviewer) throws IOException {
        accessControl.requirePermission(Permission.REVIEW_MEMBERSHIP_APPLICATIONS);
        MembershipApplication application = requirePending(reference);
        String activationCode = createActivationCode();
        String decisionNote = reviewer == null || reviewer.isBlank()
                ? "Application approved. The applicant may activate a Member account."
                : "Approved by " + required(reviewer, "Reviewer", 64)
                        + ". The applicant may activate a Member account.";
        MembershipApplication approved = application.withEvent(
                MembershipApplication.Status.APPROVED, decisionNote, hash(activationCode));
        replaceAndSave(application, approved);
        return activationCode;
    }

    public synchronized void reject(String reference, String reason) throws IOException {
        reject(reference, reason, "");
    }

    public synchronized void reject(String reference, String reason, String reviewer) throws IOException {
        accessControl.requirePermission(Permission.REVIEW_MEMBERSHIP_APPLICATIONS);
        MembershipApplication application = requirePending(reference);
        String note;
        if (reason == null || reason.isBlank()) {
            if (adminSettings == null || adminSettings.settingsForWorkflow().requireRejectionNote()) {
                throw new IllegalArgumentException("Enter a decision note before rejecting the application.");
            }
            note = "No decision note provided.";
        } else {
            note = required(reason, "Decision note", 500);
        }
        if (reviewer != null && !reviewer.isBlank()) {
            note = "Rejected by " + required(reviewer, "Reviewer", 64) + ": " + note;
        }
        MembershipApplication rejected = application.withEvent(
                MembershipApplication.Status.REJECTED, note, "");
        replaceAndSave(application, rejected);
    }

    public synchronized void addReviewerNote(String reference, String reviewer, String note)
            throws IOException {
        accessControl.requirePermission(Permission.REVIEW_MEMBERSHIP_APPLICATIONS);
        MembershipApplication application = find(reference);
        if (application == null) {
            throw new IllegalArgumentException("Membership application was not found.");
        }
        String author = required(reviewer, "Reviewer", 64);
        String reviewNote = required(note, "Reviewer note", 500);
        MembershipApplication updated = application.withEvent(application.status(),
                "Reviewer note by " + author + ": " + reviewNote, application.activationHash());
        replaceAndSave(application, updated);
    }

    public synchronized AuthenticatedUser claimApprovedApplication(String activationCode,
            String username, char[] password, AccountService accounts)
            throws IOException {
        MembershipApplication application = null;
        if (activationCode != null && !activationCode.isBlank()
                && activationCode.trim().length() <= 100) {
            byte[] candidateHash = hash(activationCode.trim())
                    .getBytes(StandardCharsets.US_ASCII);
            try {
                for (MembershipApplication entry : applications) {
                    if (entry.status() == MembershipApplication.Status.APPROVED
                            && MessageDigest.isEqual(
                                    entry.activationHash().getBytes(StandardCharsets.US_ASCII),
                                    candidateHash)) {
                        application = entry;
                        break;
                    }
                }
            } finally {
                Arrays.fill(candidateHash, (byte) 0);
            }
        }
        if (application == null) {
            if (password != null) {
                Arrays.fill(password, '\0');
            }
            return null;
        }
        String requestedUsername = username == null ? "" : username.trim();
        MembershipApplication claimed = application.withEvent(
                MembershipApplication.Status.CLAIMED,
                "Approved application activated as account " + requestedUsername + ".", "");
        List<MembershipApplication> updated = new ArrayList<>(applications);
        int index = updated.indexOf(application);
        updated.set(index, claimed);
        save(updated);
        try {
            AuthenticatedUser user = accounts.hasApplicantAccount(application.submittedBy())
                    ? accounts.activateApplicantAccount(application.submittedBy(), username, password)
                    : accounts.signUpApprovedMember(username, password);
            applications.set(index, claimed);
            return user;
        } catch (IOException | RuntimeException exception) {
            try {
                save(applications);
            } catch (IOException rollbackException) {
                exception.addSuppressed(rollbackException);
            }
            throw exception;
        }
    }

    private MembershipApplication requirePending(String reference) {
        MembershipApplication application = find(reference);
        if (application == null) {
            throw new IllegalArgumentException("Membership application was not found.");
        }
        if (application.status() != MembershipApplication.Status.SUBMITTED) {
            throw new IllegalArgumentException("This application has already received a decision.");
        }
        return application;
    }

    private MembershipApplication find(String reference) {
        String normalized = reference == null ? "" : reference.trim().toUpperCase(Locale.ROOT);
        return applications.stream().filter(application -> application.reference().equals(normalized))
                .findFirst().orElse(null);
    }

    private void replaceAndSave(MembershipApplication oldApplication,
                                 MembershipApplication updatedApplication) throws IOException {
        int index = applications.indexOf(oldApplication);
        List<MembershipApplication> updated = new ArrayList<>(applications);
        updated.set(index, updatedApplication);
        save(updated);
        applications.set(index, updatedApplication);
    }

    private static void move(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException exception) {
            Files.move(source, target);
        }
    }

    private static void restoreResume(boolean staged, Path stagedResume, Path resume,
            Throwable failure) {
        if (!staged) {
            return;
        }
        try {
            move(stagedResume, resume);
        } catch (IOException rollbackException) {
            failure.addSuppressed(rollbackException);
        }
    }

    private void load() throws IOException {
        if (!Files.exists(store)) {
            return;
        }
        List<String> lines = Files.readAllLines(store, StandardCharsets.UTF_8);
        if (lines.isEmpty() || !HEADER.equals(lines.get(0))) {
            throw new IOException("Membership application store has an unsupported format.");
        }
        try {
            for (int index = 1; index < lines.size(); index++) {
                if (!lines.get(index).isBlank()) {
                    applications.add(decode(lines.get(index)));
                }
            }
        } catch (IllegalArgumentException exception) {
            throw new IOException("Membership application store contains invalid data.", exception);
        }
    }

    private void save(List<MembershipApplication> entries) throws IOException {
        Files.createDirectories(store.getParent());
        Path temporary = Files.createTempFile(store.getParent(), "membership-", ".tmp");
        try {
            restrictPermissions(temporary, false);
            List<String> lines = new ArrayList<>();
            lines.add(HEADER);
            entries.forEach(application -> lines.add(encode(application)));
            Files.write(temporary, lines, StandardCharsets.UTF_8);
            try {
                Files.move(temporary, store, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, store, StandardCopyOption.REPLACE_EXISTING);
            }
            restrictPermissions(store, false);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static String encode(MembershipApplication application) {
        List<String> fields = new ArrayList<>(List.of(application.reference(),
                application.fullName(), application.email(), application.phone(),
                application.address(), application.education(), application.experience(),
                application.skills(), application.statement(), application.resumeName(),
                application.resumeFile(), application.submittedBy(), application.activationHash()));
        fields.add(application.history().stream().map(event -> String.join(".",
                encodeValue(event.status().name()), encodeValue(event.timestamp()),
                encodeValue(event.note()))).reduce((first, second) -> first + "~" + second).orElseThrow());
        return fields.stream().map(MembershipApplicationService::encodeValue)
                .reduce((first, second) -> first + "\t" + second).orElseThrow();
    }

    private static MembershipApplication decode(String line) {
        String[] fields = line.split("\t", -1);
        if (fields.length != 14) {
            throw new IllegalArgumentException("Invalid membership application record.");
        }
        List<MembershipApplication.Event> history = new ArrayList<>();
        for (String eventValue : decodeValue(fields[13]).split("~", -1)) {
            String[] eventFields = eventValue.split("\\.", -1);
            if (eventFields.length != 3) {
                throw new IllegalArgumentException("Invalid membership application history.");
            }
            history.add(new MembershipApplication.Event(
                    MembershipApplication.Status.valueOf(decodeValue(eventFields[0])),
                    decodeValue(eventFields[1]), decodeValue(eventFields[2])));
        }
        if (history.isEmpty()) {
            throw new IllegalArgumentException("Membership application history is empty.");
        }
        return new MembershipApplication(decodeValue(fields[0]), decodeValue(fields[1]),
                decodeValue(fields[2]), decodeValue(fields[3]), decodeValue(fields[4]),
                decodeValue(fields[5]), decodeValue(fields[6]), decodeValue(fields[7]),
                decodeValue(fields[8]), decodeValue(fields[9]), decodeValue(fields[10]),
                decodeValue(fields[11]), history, decodeValue(fields[12]));
    }

    private static String createReference() {
        byte[] bytes = new byte[8];
        RANDOM.nextBytes(bytes);
        StringBuilder value = new StringBuilder("MA-");
        for (byte item : bytes) {
            value.append(String.format("%02X", item));
        }
        return value.toString();
    }

    private static String createActivationCode() {
        byte[] bytes = new byte[18];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String hash(String value) {
        try {
            return Base64.getUrlEncoder().withoutPadding().encodeToString(
                    MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable.", exception);
        }
    }

    private static String encodeValue(String value) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String decodeValue(String value) {
        return new String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8);
    }

    private static String extension(String name) {
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot).toLowerCase(Locale.ROOT);
    }

    private static void validateResumeSignature(Path file, String extension) throws IOException {
        byte[] signature = new byte[8];
        int count;
        try (java.io.InputStream input = Files.newInputStream(file)) {
            count = input.read(signature);
        }
        boolean valid = switch (extension) {
            case ".pdf" -> count >= 5 && signature[0] == '%'
                    && signature[1] == 'P' && signature[2] == 'D'
                    && signature[3] == 'F' && signature[4] == '-';
            case ".doc" -> count == 8 && (signature[0] & 0xFF) == 0xD0
                    && (signature[1] & 0xFF) == 0xCF && (signature[2] & 0xFF) == 0x11
                    && (signature[3] & 0xFF) == 0xE0;
            case ".docx" -> count >= 4 && signature[0] == 'P'
                    && signature[1] == 'K' && signature[2] == 3 && signature[3] == 4;
            default -> false;
        };
        Arrays.fill(signature, (byte) 0);
        if (!valid) {
            throw new IllegalArgumentException("The selected resume file does not match its file type.");
        }
    }

    private static void restrictPermissions(Path path, boolean directory) throws IOException {
        if (FileSystems.getDefault().supportedFileAttributeViews().contains("posix")) {
            Files.setPosixFilePermissions(path, directory
                    ? Set.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE,
                            PosixFilePermission.OWNER_EXECUTE)
                    : Set.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE));
        }
    }

    private static String required(String value, String field, int maximum) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required.");
        }
        String normalized = value.trim();
        if (normalized.length() > maximum) {
            throw new IllegalArgumentException(field + " must be " + maximum + " characters or fewer.");
        }
        return normalized;
    }
}
