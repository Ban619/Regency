import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFilePermission;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Set;

public final class AuditLogService {
    private static final String HEADER = "#NICA-ACTIVITY-LOG-1";
    private static final DateTimeFormatter DISPLAY_TIME =
            DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", java.util.Locale.ENGLISH);
    private final Path store;
    private final RbacService accessControl;
    private final AdminSettingsService settings;
    private final List<AuditEvent> events = new ArrayList<>();

    public AuditLogService(Path store, RbacService accessControl,
            AdminSettingsService settings) throws IOException {
        this.store = store.toAbsolutePath().normalize();
        this.accessControl = accessControl;
        this.settings = settings;
        load();
    }

    public synchronized List<AuditEvent> events() {
        accessControl.requirePermission(Permission.VIEW_ACTIVITY_LOG);
        return List.copyOf(events);
    }

    public synchronized void append(AuditEvent event) {
        if (event == null || event.time() == null || event.user() == null
                || event.action() == null || event.detail() == null) {
            throw new IllegalArgumentException("Audit event fields must not be null.");
        }
        try {
            LocalDateTime.parse(event.time(), DISPLAY_TIME);
        } catch (java.time.DateTimeException exception) {
            throw new IllegalArgumentException("Audit event time must use the portal display format.");
        }
        List<AuditEvent> updated = new ArrayList<>(events);
        updated.add(0, event);
        prune(updated);
        try {
            save(updated);
        } catch (IOException exception) {
            throw new java.io.UncheckedIOException("Could not persist activity log entry.", exception);
        }
        events.clear();
        events.addAll(updated);
    }

    private void load() throws IOException {
        if (!Files.exists(store)) {
            return;
        }
        List<String> lines = Files.readAllLines(store, StandardCharsets.UTF_8);
        if (lines.isEmpty() || !HEADER.equals(lines.get(0))) {
            throw new IOException("Invalid activity-log store: " + store);
        }
        int lineNumber = 1;
        for (String line : lines.subList(1, lines.size())) {
            lineNumber++;
            if (line.isBlank()) {
                continue;
            }
            String[] fields = line.split("\\t", -1);
            try {
                if (fields.length != 5 || !"v1".equals(fields[0])) {
                    throw new IllegalArgumentException("Invalid activity-log record.");
                }
                events.add(new AuditEvent(decode(fields[1]), decode(fields[2]),
                        decode(fields[3]), decode(fields[4])));
            } catch (IllegalArgumentException exception) {
                throw new IOException("Invalid activity-log record at line " + lineNumber
                        + " in " + store + ".", exception);
            }
        }
        int originalSize = events.size();
        try {
            prune(events);
        } catch (java.time.DateTimeException exception) {
            throw new IOException("Activity-log store contains an invalid event timestamp.", exception);
        }
        if (events.size() != originalSize) {
            save(events);
        }
    }

    private void prune(List<AuditEvent> entries) {
        int retentionDays = settings.settingsForWorkflow().auditRetentionDays();
        if (retentionDays <= 0) {
            return;
        }
        LocalDateTime cutoff = LocalDateTime.now().minusDays(retentionDays);
        entries.removeIf(event -> LocalDateTime.parse(event.time(), DISPLAY_TIME).isBefore(cutoff));
    }

    private void save(List<AuditEvent> entries) throws IOException {
        Path parent = store.getParent();
        if (parent == null) {
            throw new IOException("Activity-log path has no parent directory.");
        }
        Files.createDirectories(parent);
        Path temporary = Files.createTempFile(parent, "activity-log-", ".tmp");
        try {
            restrictPermissions(temporary);
            List<String> lines = new ArrayList<>();
            lines.add(HEADER);
            for (AuditEvent event : entries) {
                lines.add("v1\t" + encode(event.time()) + "\t" + encode(event.user())
                        + "\t" + encode(event.action()) + "\t" + encode(event.detail()));
            }
            Files.write(temporary, lines, StandardCharsets.UTF_8);
            try {
                Files.move(temporary, store, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (java.nio.file.AtomicMoveNotSupportedException exception) {
                Files.move(temporary, store, StandardCopyOption.REPLACE_EXISTING);
            }
            restrictPermissions(store);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static void restrictPermissions(Path path) throws IOException {
        if (FileSystems.getDefault().supportedFileAttributeViews().contains("posix")) {
            Files.setPosixFilePermissions(path, Set.of(PosixFilePermission.OWNER_READ,
                    PosixFilePermission.OWNER_WRITE));
        }
    }

    private static String encode(String value) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String decode(String value) {
        return new String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8);
    }
}
