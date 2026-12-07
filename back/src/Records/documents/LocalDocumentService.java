import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermission;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class LocalDocumentService {
    private static final long MAX_FILE_SIZE = 25L * 1024 * 1024;
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(".pdf", ".png", ".jpg", ".jpeg");

    private final Path storageDirectory;
    private final Path attachmentDirectory;
    private final Path metadataFile;
    private final RbacService accessControl;
    private final List<ManagedDocument> documents = new ArrayList<>();

    public LocalDocumentService(Path storageDirectory, RbacService accessControl) throws IOException {
        this.storageDirectory = storageDirectory.toAbsolutePath().normalize();
        this.attachmentDirectory = this.storageDirectory.resolve("attachments");
        this.metadataFile = this.storageDirectory.resolve("documents.db");
        this.accessControl = accessControl;
        Files.createDirectories(attachmentDirectory);
        restrictPermissions(this.storageDirectory);
        restrictPermissions(attachmentDirectory);
        load();
    }

    public synchronized List<ManagedDocument> documents() {
        accessControl.requirePermission(Permission.VIEW_DOCUMENT_REVIEW);
        return List.copyOf(documents);
    }

    public synchronized ManagedDocument addDocument(String applicantName, String caseReference,
            String documentType, Path sourceFile, String submittedBy) throws IOException {
        accessControl.requirePermission(Permission.MANAGE_DOCUMENTS);
        String name = required(applicantName, "Applicant name");
        String type = required(documentType, "Document type");
        String submitter = required(submittedBy, "Submitting user");
        String reference = caseReference == null ? "" : caseReference.trim();
        Path source = sourceFile.toAbsolutePath().normalize();
        if (!Files.isRegularFile(source, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalArgumentException("Select a regular document file.");
        }
        long size = Files.size(source);
        if (size <= 0 || size > MAX_FILE_SIZE) {
            throw new IllegalArgumentException("Document files must be between 1 byte and 25 MB.");
        }
        String originalName = source.getFileName().toString();
        String extension = extensionOf(originalName);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("Only PDF, PNG, JPG, and JPEG files are supported.");
        }

        String id = UUID.randomUUID().toString();
        String storedName = id + extension;
        Path storedFile = attachmentDirectory.resolve(storedName);
        try {
            Files.copy(source, storedFile);
            restrictPermissions(storedFile);
            ManagedDocument document = new ManagedDocument(id, name, reference, type,
                    originalName, storedName, submitter, Instant.now(),
                    ManagedDocument.Status.RECEIVED, "");
            documents.add(document);
            try {
                save();
            } catch (IOException | RuntimeException exception) {
                documents.remove(document);
                throw exception;
            }
            return document;
        } catch (IOException | RuntimeException exception) {
            Files.deleteIfExists(storedFile);
            throw exception;
        }
    }

    public synchronized void updateReview(String id, ManagedDocument.Status status, String note)
            throws IOException {
        accessControl.requirePermission(Permission.MANAGE_DOCUMENTS);
        if (status == null) {
            throw new IllegalArgumentException("Choose a review status.");
        }
        int index = findIndex(id);
        ManagedDocument previous = documents.get(index);
        documents.set(index, previous.withReview(status, note == null ? "" : note.trim()));
        try {
            save();
        } catch (IOException | RuntimeException exception) {
            documents.set(index, previous);
            throw exception;
        }
    }

    public Path attachmentPath(ManagedDocument document) {
        accessControl.requirePermission(Permission.VIEW_DOCUMENT_REVIEW);
        Path file = attachmentDirectory.resolve(document.storedFileName()).normalize();
        if (!file.getParent().equals(attachmentDirectory)) {
            throw new SecurityException("Invalid document attachment path.");
        }
        return file;
    }

    private void load() throws IOException {
        if (!Files.exists(metadataFile)) {
            return;
        }
        int lineNumber = 0;
        for (String line : Files.readAllLines(metadataFile, StandardCharsets.UTF_8)) {
            lineNumber++;
            if (line.isBlank()) {
                continue;
            }
            try {
                String[] fields = line.split("\\t", -1);
                if (fields.length != 11 || !"v1".equals(fields[0])) {
                    throw new IllegalArgumentException("Invalid record format.");
                }
                String storedName = decode(fields[6]);
                if (!storedName.matches("[0-9a-fA-F-]{36}\\.(pdf|png|jpg|jpeg)")) {
                    throw new IllegalArgumentException("Invalid attachment reference.");
                }
                if (!storedName.startsWith(UUID.fromString(fields[1]).toString())) {
                    throw new IllegalArgumentException("Attachment does not match its document record.");
                }
                ManagedDocument document = new ManagedDocument(
                        fields[1], decode(fields[2]), decode(fields[3]), decode(fields[4]),
                        decode(fields[5]), storedName, decode(fields[7]),
                        Instant.parse(decode(fields[8])),
                        ManagedDocument.Status.valueOf(fields[9]), decode(fields[10]));
                if (documents.stream().anyMatch(existing -> existing.id().equals(document.id()))) {
                    throw new IllegalArgumentException("Duplicate document record.");
                }
                documents.add(document);
            } catch (IllegalArgumentException exception) {
                throw new IOException("Invalid document record at line " + lineNumber
                        + " in " + metadataFile + ": " + exception.getMessage(), exception);
            }
        }
    }

    private void save() throws IOException {
        StringBuilder contents = new StringBuilder();
        for (ManagedDocument document : documents) {
            contents.append("v1\t").append(document.id()).append('\t')
                    .append(encode(document.applicantName())).append('\t')
                    .append(encode(document.caseReference())).append('\t')
                    .append(encode(document.documentType())).append('\t')
                    .append(encode(document.originalFileName())).append('\t')
                    .append(encode(document.storedFileName())).append('\t')
                    .append(encode(document.submittedBy())).append('\t')
                    .append(encode(document.submittedAt().toString())).append('\t')
                    .append(document.status().name()).append('\t')
                    .append(encode(document.reviewNote())).append('\n');
        }
        Path temporary = Files.createTempFile(storageDirectory, "documents-", ".tmp");
        try {
            restrictPermissions(temporary);
            Files.writeString(temporary, contents, StandardCharsets.UTF_8,
                    StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING);
            try {
                Files.move(temporary, metadataFile, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, metadataFile, StandardCopyOption.REPLACE_EXISTING);
            }
            restrictPermissions(metadataFile);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private int findIndex(String id) {
        for (int index = 0; index < documents.size(); index++) {
            if (documents.get(index).id().equals(id)) {
                return index;
            }
        }
        throw new IllegalArgumentException("The selected document no longer exists.");
    }

    private static String required(String value, String label) {
        String trimmed = value == null ? "" : value.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException(label + " is required.");
        }
        return trimmed;
    }

    private static String extensionOf(String fileName) {
        int separator = fileName.lastIndexOf('.');
        return separator < 0 ? "" : fileName.substring(separator).toLowerCase(java.util.Locale.ROOT);
    }

    private static String encode(String value) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String decode(String value) {
        return new String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8);
    }

    private static void restrictPermissions(Path path) throws IOException {
        if (FileSystems.getDefault().supportedFileAttributeViews().contains("posix")) {
            Set<PosixFilePermission> permissions = Files.isDirectory(path)
                    ? Set.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE,
                            PosixFilePermission.OWNER_EXECUTE)
                    : Set.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE);
            Files.setPosixFilePermissions(path, permissions);
        }
    }
}
