import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

public final class AdminSettingsService {
    public record Settings(int auditRetentionDays, boolean requireRejectionNote,
            boolean allowApplicantCancellation, boolean showDecisionNotifications) {}

    private final Path settingsFile;
    private final RbacService accessControl;
    private Settings settings = new Settings(365, true, true, true);

    public AdminSettingsService(Path settingsFile, RbacService accessControl) throws IOException {
        this.settingsFile = settingsFile.toAbsolutePath().normalize();
        this.accessControl = accessControl;
        load();
    }

    public synchronized Settings current() {
        accessControl.requirePermission(Permission.MANAGE_ADMIN_SETTINGS);
        return settings;
    }

    public synchronized Settings settingsForWorkflow() {
        return settings;
    }

    public synchronized void update(Settings updated) throws IOException {
        accessControl.requirePermission(Permission.MANAGE_ADMIN_SETTINGS);
        if (updated == null || updated.auditRetentionDays() < 0
                || updated.auditRetentionDays() > 3650) {
            throw new IllegalArgumentException("Audit retention must be between 0 and 3650 days.");
        }
        Properties properties = new Properties();
        properties.setProperty("auditRetentionDays", Integer.toString(updated.auditRetentionDays()));
        properties.setProperty("requireRejectionNote", Boolean.toString(updated.requireRejectionNote()));
        properties.setProperty("allowApplicantCancellation",
                Boolean.toString(updated.allowApplicantCancellation()));
        properties.setProperty("showDecisionNotifications",
                Boolean.toString(updated.showDecisionNotifications()));
        Path parent = settingsFile.getParent();
        if (parent == null) {
            throw new IOException("Admin settings path has no parent directory.");
        }
        Files.createDirectories(parent);
        Path temporary = Files.createTempFile(parent, "admin-settings-", ".tmp");
        try {
            try (OutputStream output = Files.newOutputStream(temporary)) {
                properties.store(output, "NICA admin settings");
            }
            try {
                Files.move(temporary, settingsFile, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (java.nio.file.AtomicMoveNotSupportedException exception) {
                Files.move(temporary, settingsFile, StandardCopyOption.REPLACE_EXISTING);
            }
            settings = updated;
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private void load() throws IOException {
        if (!Files.exists(settingsFile)) {
            return;
        }
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(settingsFile)) {
            properties.load(input);
        }
        try {
            settings = new Settings(
                    Integer.parseInt(properties.getProperty("auditRetentionDays", "365")),
                    readBoolean(properties, "requireRejectionNote", true),
                    readBoolean(properties, "allowApplicantCancellation", true),
                    readBoolean(properties, "showDecisionNotifications", true));
        } catch (IllegalArgumentException exception) {
            throw new IOException("Invalid admin settings in " + settingsFile + ".", exception);
        }
        if (settings.auditRetentionDays() < 0 || settings.auditRetentionDays() > 3650) {
            throw new IOException("Invalid audit retention value in " + settingsFile + ".");
        }
    }

    private static boolean readBoolean(Properties properties, String key, boolean fallback)
            throws IOException {
        String value = properties.getProperty(key);
        if (value == null) {
            return fallback;
        }
        if (!value.equalsIgnoreCase("true") && !value.equalsIgnoreCase("false")) {
            throw new IOException("Invalid boolean admin setting: " + key + ".");
        }
        return Boolean.parseBoolean(value);
    }
}
