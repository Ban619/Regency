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
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

public final class PublicReportService {
    private static final String HEADER_V1 = "#NICA-PUBLIC-REPORTS-1";
    private static final String HEADER = "#NICA-PUBLIC-REPORTS-2";
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final List<String> CATEGORIES = List.of(
            "Issue or concern", "Public safety", "Service problem", "Suggestion", "Other");
    private final Path store;
    private final RbacService accessControl;
    private final List<PublicReport> reports = new ArrayList<>();

    public PublicReportService(Path store, RbacService accessControl) throws IOException {
        this.store = store.toAbsolutePath().normalize();
        this.accessControl = accessControl;
        load();
    }

    public static List<String> categories() {
        return CATEGORIES;
    }

    public synchronized void ensureDemoData(int minimumCount) throws IOException {
        if (minimumCount < 1) {
            throw new IllegalArgumentException("The demo report count must be positive.");
        }
        List<PublicReport> updated = reports.stream()
                .filter(report -> !report.isDemo())
                .collect(ArrayList::new, ArrayList::add, ArrayList::addAll);
        int demoCount = Math.max(0, minimumCount - updated.size());
        String[] locations = {"Patag", "Carmen", "Macasandig", "Lapasan", "Kauswagan",
                "Balulang", "Iponan", "Gusa", "Nazareth", "Canitoan"};
        String[] subjects = {"community access", "service coordination", "public safety",
                "registry follow-up", "document assistance"};
        for (int index = 0; index < demoCount; index++) {
            String reference;
            do {
                reference = createReference();
            } while (containsReference(updated, reference));
            PublicReport.Status status = PublicReport.Status.values()[
                    ThreadLocalRandom.current().nextInt(PublicReport.Status.values().length)];
            String location = locations[ThreadLocalRandom.current().nextInt(locations.length)];
            String subject = subjects[ThreadLocalRandom.current().nextInt(subjects.length)];
            String timestamp = LocalDateTime.now().minusHours(
                    ThreadLocalRandom.current().nextInt(24 * 30)).toString();
            updated.add(new PublicReport(reference,
                    "[DEMO] " + subject + " update " + String.format("%02d", index + 1),
                    CATEGORIES.get(ThreadLocalRandom.current().nextInt(CATEGORIES.size())),
                    location + " (demo area)",
                    "Synthetic demonstration report about " + subject + " in " + location
                            + ". Demo reference " + ThreadLocalRandom.current().nextInt(1000, 10000)
                            + "; not a real incident.",
                    "", "Demo Citizen " + String.format("%02d", index + 1),
                    List.of(new PublicReport.Event(status, timestamp,
                            "Synthetic demo record; status varies each launch.")), true));
        }
        save(updated);
        reports.clear();
        reports.addAll(updated);
    }

    private static boolean containsReference(List<PublicReport> entries, String reference) {
        return entries.stream().anyMatch(report -> report.reference().equals(reference));
    }

    public synchronized PublicReport submit(String title, String category, String location,
            String details, String contact, String submittedBy) throws IOException {
        accessControl.requirePermission(Permission.SUBMIT_PUBLIC_REPORT);
        if (accessControl.currentRole() != Role.GUEST) {
            throw new SecurityException("Only a citizen session can submit a public report.");
        }
        String reportTitle = required(title, "Report title", 120);
        String reportCategory = required(category, "Report category", 60);
        if (!CATEGORIES.contains(reportCategory)) {
            throw new IllegalArgumentException("Select a valid report category.");
        }
        String reportLocation = required(location, "Location or agency", 200);
        String reportDetails = required(details, "Report details", 3000);
        String contactValue = contact == null ? "" : contact.trim();
        if (contactValue.length() > 200) {
            throw new IllegalArgumentException("Contact information must be 200 characters or fewer.");
        }
        String guest = required(submittedBy, "Citizen session name", 64);
        String reference;
        do {
            reference = createReference();
        } while (find(reference) != null);
        PublicReport report = new PublicReport(reference, reportTitle, reportCategory,
                reportLocation, reportDetails, contactValue, guest,
                List.of(new PublicReport.Event(PublicReport.Status.SUBMITTED,
                        LocalDateTime.now().toString(), "Report received for Member review.")));
        List<PublicReport> updated = new ArrayList<>(reports);
        updated.add(report);
        save(updated);
        reports.add(report);
        return report;
    }

    public synchronized List<PublicReport> allReports() {
        accessControl.requirePermission(Permission.REVIEW_PUBLIC_REPORTS);
        requireMemberReviewer();
        return reports.stream()
                .sorted(Comparator.comparing((PublicReport report) ->
                        report.history().get(0).timestamp()).reversed())
                .toList();
    }

    public synchronized void updateStatus(String reference, PublicReport.Status status,
                                          String note) throws IOException {
        accessControl.requirePermission(Permission.REVIEW_PUBLIC_REPORTS);
        requireMemberReviewer();
        if (status == null) {
            throw new IllegalArgumentException("Select a report status.");
        }
        PublicReport report = find(reference);
        if (report == null) {
            throw new IllegalArgumentException("Public report was not found.");
        }
        if (report.status() == PublicReport.Status.RESOLVED
                || report.status() == PublicReport.Status.CLOSED) {
            throw new IllegalArgumentException("This report is already closed.");
        }
        List<PublicReport.Status> allowed = switch (report.status()) {
            case SUBMITTED -> List.of(PublicReport.Status.UNDER_REVIEW, PublicReport.Status.CLOSED);
            case UNDER_REVIEW -> List.of(PublicReport.Status.RESOLVED, PublicReport.Status.CLOSED);
            case RESOLVED, CLOSED -> List.of();
        };
        if (!allowed.contains(status)) {
            throw new IllegalArgumentException("That status change is not allowed for this report.");
        }
        String updateNote = required(note, "Status note", 500);
        List<PublicReport.Event> history = new ArrayList<>(report.history());
        history.add(new PublicReport.Event(status, LocalDateTime.now().toString(), updateNote));
        PublicReport updatedReport = new PublicReport(report.reference(), report.title(),
                report.category(), report.location(), report.details(), report.contact(),
                report.submittedBy(), history, report.isDemo());
        List<PublicReport> updatedReports = new ArrayList<>(reports);
        updatedReports.set(updatedReports.indexOf(report), updatedReport);
        save(updatedReports);
        reports.set(reports.indexOf(report), updatedReport);
    }

    private void requireMemberReviewer() {
        if (accessControl.currentRole() != Role.MEMBER
                && accessControl.currentRole() != Role.ADMIN) {
            throw new SecurityException("Only Members or Admins can review Citizen-submitted reports.");
        }
    }

    private PublicReport find(String reference) {
        String normalized = reference == null ? "" : reference.trim().toUpperCase(Locale.ROOT);
        return reports.stream().filter(report -> report.reference().equals(normalized))
                .findFirst().orElse(null);
    }

    private void load() throws IOException {
        if (!Files.exists(store)) {
            return;
        }
        List<String> lines = Files.readAllLines(store, StandardCharsets.UTF_8);
        if (lines.isEmpty()
                || !(HEADER.equals(lines.get(0)) || HEADER_V1.equals(lines.get(0)))) {
            throw new IOException("Public report storage has an unsupported format.");
        }
        boolean legacy = HEADER_V1.equals(lines.get(0));
        try {
            for (int index = 1; index < lines.size(); index++) {
                if (!lines.get(index).isBlank()) {
                    reports.add(decode(lines.get(index), legacy));
                }
            }
        } catch (IllegalArgumentException exception) {
            throw new IOException("Public report storage contains invalid data.", exception);
        }
    }

    private void save(List<PublicReport> entries) throws IOException {
        Files.createDirectories(store.getParent());
        Path temporary = Files.createTempFile(store.getParent(), "public-reports-", ".tmp");
        try {
            List<String> lines = new ArrayList<>();
            lines.add(HEADER);
            entries.forEach(report -> lines.add(encode(report)));
            Files.write(temporary, lines, StandardCharsets.UTF_8);
            try {
                Files.move(temporary, store, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, store, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static String encode(PublicReport report) {
        List<String> fields = new ArrayList<>(List.of(report.reference(), report.title(),
                report.category(), report.location(), report.details(), report.contact(),
                report.submittedBy()));
        String history = report.history().stream().map(event -> String.join(".",
                encodeValue(event.status().name()), encodeValue(event.timestamp()),
                encodeValue(event.note()))).reduce((first, second) -> first + "~" + second).orElseThrow();
        fields.add(history);
        fields.add(Boolean.toString(report.isDemo()));
        return fields.stream().map(PublicReportService::encodeValue)
                .reduce((first, second) -> first + "\t" + second).orElseThrow();
    }

    private static PublicReport decode(String line, boolean legacy) {
        String[] fields = line.split("\t", -1);
        if ((legacy && fields.length != 8) || (!legacy && fields.length != 9)) {
            throw new IllegalArgumentException("Invalid public report record.");
        }
        List<PublicReport.Event> history = new ArrayList<>();
        for (String eventValue : decodeValue(fields[7]).split("~", -1)) {
            String[] eventFields = eventValue.split("\\.", -1);
            if (eventFields.length != 3) {
                throw new IllegalArgumentException("Invalid public report status history.");
            }
            history.add(new PublicReport.Event(PublicReport.Status.valueOf(decodeValue(eventFields[0])),
                    decodeValue(eventFields[1]), decodeValue(eventFields[2])));
        }
        if (history.isEmpty()) {
            throw new IllegalArgumentException("Public report history is empty.");
        }
        boolean demo = legacy
                ? isLegacyDemo(decodeValue(fields[1]), decodeValue(fields[4]),
                        decodeValue(fields[6]), history)
                : decodeBoolean(fields[8]);
        return new PublicReport(decodeValue(fields[0]), decodeValue(fields[1]),
                decodeValue(fields[2]), decodeValue(fields[3]), decodeValue(fields[4]),
                decodeValue(fields[5]), decodeValue(fields[6]), history, demo);
    }

    private static boolean isLegacyDemo(String title, String details, String submittedBy,
            List<PublicReport.Event> history) {
        return title.startsWith("[DEMO] ")
                && submittedBy.matches("Demo Citizen \\d{2}")
                && details.startsWith("Synthetic demonstration report about ")
                && history.size() == 1
                && history.get(0).note().equals(
                        "Synthetic demo record; status varies each launch.");
    }

    private static boolean decodeBoolean(String encoded) {
        return switch (decodeValue(encoded)) {
            case "true" -> true;
            case "false" -> false;
            default -> throw new IllegalArgumentException("Invalid public report demo marker.");
        };
    }

    private static String createReference() {
        byte[] bytes = new byte[8];
        RANDOM.nextBytes(bytes);
        StringBuilder reference = new StringBuilder("GR-");
        for (byte value : bytes) {
            reference.append(String.format("%02X", value));
        }
        return reference.toString();
    }

    private static String encodeValue(String value) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String decodeValue(String value) {
        return new String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8);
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
