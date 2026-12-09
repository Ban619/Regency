import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

public final class GuestRequestService {
    private static final String FILE_HEADER = "#NICA-GUEST-REQUESTS-1";
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Set<PublicServiceRequest.Status> TERMINAL =
            EnumSet.of(PublicServiceRequest.Status.COMPLETED, PublicServiceRequest.Status.REJECTED);
    private final Path storageFile;
    private final RbacService accessControl;
    private final List<PublicServiceRequest> requests = new ArrayList<>();

    public GuestRequestService(Path storageFile, RbacService accessControl) throws IOException {
        this.storageFile = storageFile;
        this.accessControl = accessControl;
        load();
    }

    public PublicServiceRequest submit(PublicServiceRequest.Type type, String applicantName,
                                       String contact, String details, String submittedBy)
            throws IOException {
        accessControl.requirePermission(Permission.SUBMIT_GUEST_REQUEST);
        if (accessControl.currentRole() != Role.GUEST) {
            throw new SecurityException("Only a Citizen can submit a public-service request.");
        }
        if (type == null) {
            throw new IllegalArgumentException("Select a request type.");
        }
        String name = requiredText(applicantName, "Applicant name", 120);
        String contactValue = requiredText(contact, "Contact information", 160);
        String requestDetails = requiredText(details, "Request details", 2000);
        String submitter = requiredText(submittedBy, "Account name", 64);
        String reference;
        do {
            reference = createReference();
        } while (findByReference(reference) != null);

        PublicServiceRequest request = new PublicServiceRequest(reference, type, name,
                contactValue, requestDetails, submitter, List.of(
                new PublicServiceRequest.StatusEvent(PublicServiceRequest.Status.SUBMITTED,
                        LocalDateTime.now().toString(), "Request received and tracking code issued.")));
        List<PublicServiceRequest> updatedRequests = new ArrayList<>(requests);
        updatedRequests.add(request);
        save(updatedRequests);
        requests.add(request);
        return request;
    }

    public synchronized void ensureDemoData(int minimumCount) throws IOException {
        if (minimumCount < 1) {
            throw new IllegalArgumentException("The generated request count must be positive.");
        }
        List<PublicServiceRequest> updated = requests.stream()
                .filter(request -> !isGeneratedRequest(request))
                .collect(ArrayList::new, ArrayList::add, ArrayList::addAll);
        int demoCount = Math.max(0, minimumCount - updated.size());
        String[] givenNames = {"Alex", "Jordan", "Taylor", "Casey", "Ari", "Sam",
                "Jamie", "Morgan", "Lee", "Robin"};
        String[] locations = {"Patag", "Carmen", "Macasandig", "Lapasan", "Kauswagan",
                "Balulang", "Iponan", "Gusa", "Nazareth", "Canitoan"};
        for (int index = 0; index < demoCount; index++) {
            String reference;
            do {
                reference = createReference();
            } while (containsReference(updated, reference));
            ThreadLocalRandom random = ThreadLocalRandom.current();
            PublicServiceRequest.Type type = PublicServiceRequest.Type.values()[
                    random.nextInt(PublicServiceRequest.Type.values().length)];
            String applicant = givenNames[random.nextInt(givenNames.length)] + " Sample "
                    + String.format("%02d", index + 1);
            String location = locations[random.nextInt(locations.length)];
            updated.add(new PublicServiceRequest(reference, type,
                    applicant,
                    "SYNTHETIC-" + random.nextInt(100000, 1000000),
                    "Synthetic " + type.label().toLowerCase() + " request for " + location
                            + "; case " + random.nextInt(1000, 10000)
                            + ". No real citizen information.",
                    "SYNTHETIC", List.of(new PublicServiceRequest.StatusEvent(
                            PublicServiceRequest.Status.SUBMITTED,
                            LocalDateTime.now().minusHours(random.nextInt(24 * 30)).toString(),
                            "Synthetic request."))));
        }
        save(updated);
        requests.clear();
        requests.addAll(updated);
    }

    private static boolean isGeneratedRequest(PublicServiceRequest request) {
        return request.submittedBy().equals("SYNTHETIC")
                || request.submittedBy().equals("DEMO");
    }

    private static boolean containsReference(List<PublicServiceRequest> entries, String reference) {
        return entries.stream().anyMatch(request -> request.reference().equals(reference));
    }

    public PublicServiceRequest findByReference(String reference) {
        accessControl.requirePermission(Permission.ACCESS_GUEST_MONITORING);
        if (accessControl.currentRole() != Role.GUEST) {
            throw new SecurityException("Only a Citizen can monitor a public-service request by tracking code.");
        }
        String normalized = reference == null ? "" : reference.trim().toUpperCase();
        return requests.stream()
                .filter(request -> request.reference().equals(normalized))
                .findFirst()
                .orElse(null);
    }

    public List<PublicServiceRequest> allRequests() {
        accessControl.requirePermission(Permission.VIEW_GUEST_REQUEST_QUEUE);
        if (accessControl.currentRole() != Role.MEMBER) {
            throw new SecurityException("Only a Member can access the public-service request inbox.");
        }
        return requests.stream()
                .sorted(Comparator.comparing(PublicServiceRequest::submittedAt).reversed())
                .toList();
    }

    public PublicServiceRequest updateStatus(String reference, PublicServiceRequest.Status status,
                                             String note) throws IOException {
        accessControl.requirePermission(Permission.PROCESS_GUEST_REQUESTS);
        if (accessControl.currentRole() != Role.MEMBER) {
            throw new SecurityException("Only a Member can process public-service requests.");
        }
        if (status == null) {
            throw new IllegalArgumentException("Select a request status.");
        }
        PublicServiceRequest existing = requests.stream()
                .filter(request -> request.reference().equals(reference))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Request was not found."));
        if (TERMINAL.contains(existing.status())) {
            throw new IllegalArgumentException("This request is already closed.");
        }
        if (!allowedNextStatuses(existing).contains(status)) {
            throw new IllegalArgumentException("That status change is not part of this request's workflow.");
        }
        String updateNote = requiredText(note, "Status update", 500);
        PublicServiceRequest updated = existing.withStatus(status, updateNote);
        List<PublicServiceRequest> updatedRequests = new ArrayList<>(requests);
        updatedRequests.set(updatedRequests.indexOf(existing), updated);
        save(updatedRequests);
        requests.set(requests.indexOf(existing), updated);
        return updated;
    }

    public static List<PublicServiceRequest.Status> allowedNextStatuses(
            PublicServiceRequest request) {
        return switch (request.status()) {
            case SUBMITTED -> List.of(PublicServiceRequest.Status.UNDER_REVIEW);
            case UNDER_REVIEW -> request.type() == PublicServiceRequest.Type.HEARING
                    ? List.of(PublicServiceRequest.Status.NEEDS_INFORMATION,
                            PublicServiceRequest.Status.HEARING_SCHEDULED,
                            PublicServiceRequest.Status.APPROVED, PublicServiceRequest.Status.REJECTED)
                    : List.of(PublicServiceRequest.Status.NEEDS_INFORMATION,
                            PublicServiceRequest.Status.APPROVED, PublicServiceRequest.Status.REJECTED);
            case NEEDS_INFORMATION -> List.of(PublicServiceRequest.Status.UNDER_REVIEW,
                    PublicServiceRequest.Status.REJECTED);
            case HEARING_SCHEDULED -> List.of(PublicServiceRequest.Status.APPROVED,
                    PublicServiceRequest.Status.REJECTED);
            case APPROVED -> request.type() == PublicServiceRequest.Type.BIRTH_CERTIFICATE
                    || request.type() == PublicServiceRequest.Type.MARRIAGE_CERTIFICATE
                    || request.type() == PublicServiceRequest.Type.DEATH_CERTIFICATE
                    ? List.of(PublicServiceRequest.Status.READY_FOR_RELEASE,
                            PublicServiceRequest.Status.COMPLETED)
                    : List.of(PublicServiceRequest.Status.COMPLETED);
            case READY_FOR_RELEASE -> List.of(PublicServiceRequest.Status.COMPLETED);
            case COMPLETED, REJECTED -> List.of();
        };
    }

    private void load() throws IOException {
        if (!Files.exists(storageFile)) {
            return;
        }
        List<String> lines = Files.readAllLines(storageFile, StandardCharsets.UTF_8);
        if (lines.isEmpty() || !FILE_HEADER.equals(lines.get(0))) {
            throw new IOException("Citizen request storage has an unsupported format: " + storageFile);
        }
        try {
            for (int lineNumber = 1; lineNumber < lines.size(); lineNumber++) {
                if (!lines.get(lineNumber).isBlank()) {
                    requests.add(decodeRequest(lines.get(lineNumber)));
                }
            }
        } catch (IllegalArgumentException exception) {
            throw new IOException("Citizen request storage contains invalid data at "
                    + storageFile + ".", exception);
        }
    }

    private void save(List<PublicServiceRequest> requestsToSave) throws IOException {
        Path parent = storageFile.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path temporaryFile = storageFile.resolveSibling(storageFile.getFileName() + ".tmp");
        List<String> lines = new ArrayList<>();
        lines.add(FILE_HEADER);
        for (PublicServiceRequest request : requestsToSave) {
            lines.add(encodeRequest(request));
        }
        Files.write(temporaryFile, lines, StandardCharsets.UTF_8);
        try {
            Files.move(temporaryFile, storageFile, StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException exception) {
            Files.move(temporaryFile, storageFile, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static String encodeRequest(PublicServiceRequest request) {
        List<String> fields = new ArrayList<>(List.of(request.reference(), request.type().name(),
                request.applicantName(), request.contact(), request.details(), request.submittedBy()));
        String history = request.history().stream()
                .map(event -> encode(event.status().name()) + "." + encode(event.timestamp())
                        + "." + encode(event.note()))
                .reduce((first, second) -> first + "~" + second)
                .orElseThrow();
        fields.add(history);
        return fields.stream().map(GuestRequestService::encode)
                .reduce((first, second) -> first + "\t" + second)
                .orElseThrow();
    }

    private static PublicServiceRequest decodeRequest(String line) {
        String[] fields = line.split("\t", -1);
        if (fields.length != 7) {
            throw new IllegalArgumentException("Invalid citizen request record.");
        }
        List<PublicServiceRequest.StatusEvent> history = new ArrayList<>();
        for (String encodedEvent : decode(fields[6]).split("~", -1)) {
            String[] eventFields = encodedEvent.split("\\.", -1);
            if (eventFields.length != 3) {
                throw new IllegalArgumentException("Invalid request history record.");
            }
            history.add(new PublicServiceRequest.StatusEvent(
                    PublicServiceRequest.Status.valueOf(decode(eventFields[0])),
                    decode(eventFields[1]), decode(eventFields[2])));
        }
        if (history.isEmpty()) {
            throw new IllegalArgumentException("Request history is empty.");
        }
        return new PublicServiceRequest(decode(fields[0]),
                PublicServiceRequest.Type.valueOf(decode(fields[1])), decode(fields[2]),
                decode(fields[3]), decode(fields[4]), decode(fields[5]), history);
    }

    private static String createReference() {
        byte[] bytes = new byte[8];
        RANDOM.nextBytes(bytes);
        StringBuilder reference = new StringBuilder("GA-");
        for (byte value : bytes) {
            reference.append(String.format("%02X", value));
        }
        return reference.toString();
    }

    private static String encode(String value) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String decode(String value) {
        return new String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8);
    }

    private static String requiredText(String value, String fieldName, int maximumLength) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
        String normalized = value.trim();
        if (normalized.length() > maximumLength) {
            throw new IllegalArgumentException(fieldName + " must be " + maximumLength
                    + " characters or fewer.");
        }
        return normalized;
    }
}
