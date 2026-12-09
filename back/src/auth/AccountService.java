import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.FileSystems;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermission;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class AccountService {
    private static final int ITERATIONS = 310_000;
    private static final int SALT_BYTES = 16;
    private static final int HASH_BITS = 256;
    private static final Pattern USERNAME_PATTERN = Pattern.compile("[a-zA-Z0-9][a-zA-Z0-9._-]{2,31}");

    private final Path accountFile;
    private final Path adminAccountFile;
    private final Path memberAccountFile;
    private final Path applicantAccountFile;
    private final Path accountControlsFile;
    private final SecureRandom secureRandom = new SecureRandom();
    private final Map<String, StoredAccount> accounts = new LinkedHashMap<>();
    private final Set<String> disabledAccounts = new java.util.HashSet<>();
    private final Set<String> passwordChangeRequired = new java.util.HashSet<>();

    public record AccountSummary(String username, Role role, boolean active,
            boolean passwordChangeRequired) {}

    public AccountService(Path accountFile) throws IOException {
        this(accountFile, null);
    }

    private void loadAccountControls() throws IOException {
        if (accountControlsFile == null || !Files.exists(accountControlsFile)) {
            return;
        }
        List<String> lines = Files.readAllLines(accountControlsFile, StandardCharsets.UTF_8);
        if (lines.isEmpty() || !"#NICA-ACCOUNT-CONTROLS-1".equals(lines.get(0))) {
            throw new IOException("Invalid account-controls store: " + accountControlsFile);
        }
        int lineNumber = 1;
        Set<String> seen = new java.util.HashSet<>();
        for (String line : lines.subList(1, lines.size())) {
            lineNumber++;
            if (line.isBlank()) {
                continue;
            }
            String[] fields = line.split("\\t", -1);
            try {
                if (fields.length != 3 || !"v1".equals(fields[0])) {
                    throw new IllegalArgumentException("Invalid control record.");
                }
                String username = normalizeUsername(fields[1]);
                if (!username.equals(fields[1]) || !seen.add(username)) {
                    throw new IllegalArgumentException("Invalid or duplicate account control.");
                }
                if (!accounts.containsKey(username)) {
                    continue;
                }
                if (fields[2].contains("D")) {
                    disabledAccounts.add(username);
                }
                if (fields[2].contains("R")) {
                    passwordChangeRequired.add(username);
                }
                if (!fields[2].matches("D?R?") || fields[2].isEmpty()) {
                    throw new IllegalArgumentException("Invalid account control flags.");
                }
            } catch (IllegalArgumentException exception) {
                throw new IOException("Invalid account control at line " + lineNumber
                        + " in " + accountControlsFile + ".", exception);
            }
        }
    }

    private void saveAccountControls() throws IOException {
        if (accountControlsFile == null) {
            return;
        }
        disabledAccounts.retainAll(accounts.keySet());
        passwordChangeRequired.retainAll(accounts.keySet());
        Path parent = accountControlsFile.getParent();
        if (parent == null) {
            throw new IOException("Account-controls path has no parent directory.");
        }
        Files.createDirectories(parent);
        Path temporary = Files.createTempFile(parent, "account-controls-", ".tmp");
        try {
            List<String> lines = new java.util.ArrayList<>();
            lines.add("#NICA-ACCOUNT-CONTROLS-1");
            accounts.keySet().stream().sorted()
                    .filter(username -> disabledAccounts.contains(username)
                            || passwordChangeRequired.contains(username))
                    .forEach(username -> {
                        StringBuilder flags = new StringBuilder();
                        if (disabledAccounts.contains(username)) {
                            flags.append('D');
                        }
                        if (passwordChangeRequired.contains(username)) {
                            flags.append('R');
                        }
                        lines.add("v1\t" + username + "\t" + flags);
                    });
            Files.write(temporary, lines, StandardCharsets.UTF_8);
            try {
                Files.move(temporary, accountControlsFile, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, accountControlsFile, StandardCopyOption.REPLACE_EXISTING);
            }
            restrictPermissions(accountControlsFile);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    public AccountService(Path accountFile, Path adminAccountFile) throws IOException {
        this(accountFile, adminAccountFile, null);
    }

    public AccountService(Path accountFile, Path adminAccountFile,
                          Path memberAccountFile) throws IOException {
        this(accountFile, adminAccountFile, memberAccountFile, null);
    }

    public AccountService(Path accountFile, Path adminAccountFile,
                          Path memberAccountFile, Path applicantAccountFile) throws IOException {
        this(accountFile, adminAccountFile, memberAccountFile, applicantAccountFile, null);
    }

    public AccountService(Path accountFile, Path adminAccountFile,
                          Path memberAccountFile, Path applicantAccountFile,
                          Path accountControlsFile) throws IOException {
        this.accountFile = accountFile.toAbsolutePath().normalize();
        this.adminAccountFile = adminAccountFile == null
                ? null : adminAccountFile.toAbsolutePath().normalize();
        this.memberAccountFile = memberAccountFile == null
                ? null : memberAccountFile.toAbsolutePath().normalize();
        this.applicantAccountFile = applicantAccountFile == null
                ? null : applicantAccountFile.toAbsolutePath().normalize();
        this.accountControlsFile = accountControlsFile == null
                ? null : accountControlsFile.toAbsolutePath().normalize();
        if (this.accountFile.equals(this.adminAccountFile)
                || this.accountFile.equals(this.memberAccountFile)
                || this.accountFile.equals(this.applicantAccountFile)
                || this.adminAccountFile != null && this.adminAccountFile.equals(this.memberAccountFile)
                || this.applicantAccountFile != null
                        && (this.applicantAccountFile.equals(this.adminAccountFile)
                        || this.applicantAccountFile.equals(this.memberAccountFile))
                || this.accountControlsFile != null
                        && (this.accountControlsFile.equals(this.accountFile)
                        || this.accountControlsFile.equals(this.adminAccountFile)
                        || this.accountControlsFile.equals(this.memberAccountFile)
                        || this.accountControlsFile.equals(this.applicantAccountFile))) {
            throw new IllegalArgumentException("Role account stores must be different files.");
        }
        loadAccounts();
        loadAccountControls();
        if (this.adminAccountFile != null && this.memberAccountFile != null
                && Files.exists(this.accountFile)) {
            saveAccounts();
            Files.delete(this.accountFile);
        } else if (this.adminAccountFile != null && this.memberAccountFile == null) {
            boolean migrateAdmin = !Files.exists(this.adminAccountFile)
                    && accounts.values().stream().anyMatch(account -> account.role() == Role.ADMIN);
            if (migrateAdmin) {
                saveAccounts();
            }
        }
        if (Files.exists(this.accountFile)) {
            restrictPermissions(this.accountFile);
        }
        if (this.adminAccountFile != null && Files.exists(this.adminAccountFile)) {
            restrictPermissions(this.adminAccountFile);
        }
        if (this.memberAccountFile != null && Files.exists(this.memberAccountFile)) {
            restrictPermissions(this.memberAccountFile);
        }
        if (this.applicantAccountFile != null && Files.exists(this.applicantAccountFile)) {
            restrictPermissions(this.applicantAccountFile);
        }
    }

    public synchronized boolean isBootstrapAvailable() {
        return accounts.isEmpty();
    }

    public synchronized AuthenticatedUser signUp(String username, char[] password) throws IOException {
        try {
            if (!accounts.isEmpty()) {
                throw new IllegalArgumentException(
                        "Member accounts require an approved membership application.");
            }
            return register(username, password, Role.ADMIN);
        } finally {
            if (password != null) {
                Arrays.fill(password, '\0');
            }
        }
    }

    synchronized AuthenticatedUser signUpApprovedMember(String username, char[] password)
            throws IOException {
        try {
            if (accounts.values().stream().noneMatch(account -> account.role() == Role.ADMIN)) {
                throw new IllegalStateException("An administrator account must exist before Member activation.");
            }
            return register(username, password, Role.MEMBER);
        } finally {
            if (password != null) {
                Arrays.fill(password, '\0');
            }
        }
    }

    synchronized ApplicantCredentials createApplicantAccount() throws IOException {
        if (applicantAccountFile == null) {
            throw new IllegalStateException("Applicant account storage is not configured.");
        }
        String username;
        do {
            username = "app-" + randomToken(7).toLowerCase(Locale.ROOT);
        } while (accounts.containsKey(username));
        char[] password = generatePassword();
        try {
            register(username, password, Role.APPLICANT);
            return new ApplicantCredentials(username, new String(password));
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    synchronized boolean hasApplicantAccount(String username) {
        StoredAccount account = accounts.get(normalizeUsername(username));
        return account != null && account.role() == Role.APPLICANT;
    }

    synchronized void deleteApplicantAccount(String username) throws IOException {
        String normalized = normalizeUsername(username);
        StoredAccount account = accounts.get(normalized);
        if (account == null) {
            throw new IllegalArgumentException("The temporary Applicant account no longer exists.");
        }
        if (account.role() != Role.APPLICANT) {
            throw new SecurityException("Only temporary Applicant accounts can be removed this way.");
        }
        accounts.remove(normalized);
        boolean wasDisabled = disabledAccounts.remove(normalized);
        boolean requiredChange = passwordChangeRequired.remove(normalized);
        try {
            saveAccounts(Role.APPLICANT);
            saveAccountControls();
        } catch (IOException | RuntimeException exception) {
            accounts.put(normalized, account);
            if (wasDisabled) {
                disabledAccounts.add(normalized);
            }
            if (requiredChange) {
                passwordChangeRequired.add(normalized);
            }
            throw exception;
        }
    }

    synchronized AuthenticatedUser activateApplicantAccount(String applicantUsername,
            String username, char[] password) throws IOException {
        try {
            String applicantName = normalizeUsername(applicantUsername);
            StoredAccount applicant = accounts.get(applicantName);
            if (applicant == null || applicant.role() != Role.APPLICANT) {
                throw new IllegalArgumentException("The temporary Applicant account is no longer available.");
            }
            String normalized = normalizeUsername(username);
            validateUsername(normalized);
            validatePassword(password);
            StoredAccount existing = accounts.get(normalized);
            if (existing != null && !normalized.equals(applicantName)) {
                throw new IllegalArgumentException("That username is already registered.");
            }
            byte[] salt = new byte[SALT_BYTES];
            secureRandom.nextBytes(salt);
            byte[] hash = deriveHash(password, salt, ITERATIONS);
            StoredAccount member = new StoredAccount(normalized, Role.MEMBER, ITERATIONS, salt, hash);
            accounts.remove(applicantName);
            accounts.put(normalized, member);
            boolean wasDisabled = disabledAccounts.remove(applicantName);
            boolean requiredChange = passwordChangeRequired.remove(applicantName);
            try {
                saveAccounts();
                saveAccountControls();
            } catch (IOException | RuntimeException exception) {
                accounts.remove(normalized);
                accounts.put(applicantName, applicant);
                if (wasDisabled) {
                    disabledAccounts.add(applicantName);
                }
                if (requiredChange) {
                    passwordChangeRequired.add(applicantName);
                }
                throw exception;
            } finally {
                Arrays.fill(hash, (byte) 0);
                Arrays.fill(salt, (byte) 0);
            }
            return new AuthenticatedUser(normalized, Role.MEMBER);
        } finally {
            if (password != null) {
                Arrays.fill(password, '\0');
            }
        }
    }

    private AuthenticatedUser register(String username, char[] password, Role role) throws IOException {
        String normalized = normalizeUsername(username);
        validateUsername(normalized);
        validatePassword(password);
        if (accounts.containsKey(normalized)) {
            throw new IllegalArgumentException("That username is already registered.");
        }

        byte[] salt = new byte[SALT_BYTES];
        secureRandom.nextBytes(salt);
        byte[] hash = deriveHash(password, salt, ITERATIONS);
        accounts.put(normalized, new StoredAccount(normalized, role, ITERATIONS, salt, hash));
        try {
            saveAccounts(role);
        } catch (IOException | RuntimeException exception) {
            accounts.remove(normalized);
            throw exception;
        } finally {
            Arrays.fill(hash, (byte) 0);
            Arrays.fill(salt, (byte) 0);
        }
        return new AuthenticatedUser(normalized, role);
    }

    public synchronized AuthenticatedUser signIn(String username, char[] password) {
        String normalized = normalizeUsername(username);
        StoredAccount account = accounts.get(normalized);
        try {
            if (password == null) {
                throw new IllegalArgumentException("Password is required.");
            }
            if (!isValidUsername(normalized) || account == null) {
                byte[] dummySalt = new byte[SALT_BYTES];
                byte[] dummyHash = deriveHash(password, dummySalt, ITERATIONS);
                Arrays.fill(dummySalt, (byte) 0);
                Arrays.fill(dummyHash, (byte) 0);
                return null;
            }
            byte[] salt = account.salt();
            byte[] candidate = deriveHash(password, salt, account.iterations());
            byte[] expected = account.passwordHash();
            try {
                return MessageDigest.isEqual(candidate, expected)
                        && !disabledAccounts.contains(normalized)
                        ? new AuthenticatedUser(account.username(), account.role())
                        : null;
            } finally {
                Arrays.fill(candidate, (byte) 0);
                Arrays.fill(expected, (byte) 0);
                Arrays.fill(salt, (byte) 0);
            }
        } finally {
            if (password != null) {
                Arrays.fill(password, '\0');
            }
        }
    }

    public synchronized List<AccountSummary> accountSummaries(RbacService accessControl) {
        accessControl.requirePermission(Permission.MANAGE_ACCOUNTS);
        return accounts.values().stream()
                .sorted(java.util.Comparator.comparing(StoredAccount::username))
                .map(account -> new AccountSummary(account.username(), account.role(),
                        !disabledAccounts.contains(account.username()),
                        passwordChangeRequired.contains(account.username())))
                .toList();
    }

    public synchronized void deactivateAccount(String username, String administrator,
            RbacService accessControl) throws IOException {
        accessControl.requirePermission(Permission.MANAGE_ACCOUNTS);
        String target = normalizeUsername(username);
        String actor = normalizeUsername(administrator);
        StoredAccount account = requireAccount(target);
        requireActiveAdministrator(actor);
        if (target.equals(actor)) {
            throw new IllegalArgumentException("You cannot deactivate the account you are using.");
        }
        if (account.role() == Role.ADMIN && !disabledAccounts.contains(target)
                && activeAdministratorCount() <= 1) {
            throw new IllegalArgumentException("The last active administrator cannot be deactivated.");
        }
        if (disabledAccounts.add(target)) {
            try {
                saveAccountControls();
            } catch (IOException | RuntimeException exception) {
                disabledAccounts.remove(target);
                throw exception;
            }
        }
    }

    public synchronized void reactivateAccount(String username, String administrator,
            RbacService accessControl) throws IOException {
        accessControl.requirePermission(Permission.MANAGE_ACCOUNTS);
        String target = normalizeUsername(username);
        requireAccount(target);
        requireActiveAdministrator(administrator);
        if (disabledAccounts.remove(target)) {
            try {
                saveAccountControls();
            } catch (IOException | RuntimeException exception) {
                disabledAccounts.add(target);
                throw exception;
            }
        }
    }

    public synchronized String resetAccountAccess(String username, String administrator,
            RbacService accessControl) throws IOException {
        char[] temporaryPassword = generatePassword();
        try {
            resetAccountAccessWithPassword(username, administrator, accessControl, temporaryPassword);
            return new String(temporaryPassword);
        } finally {
            Arrays.fill(temporaryPassword, '\0');
        }
    }

    public synchronized void resetAccountAccess(String username, String administrator,
            RbacService accessControl, char[] temporaryPassword) throws IOException {
        try {
            resetAccountAccessWithPassword(username, administrator, accessControl, temporaryPassword);
        } finally {
            if (temporaryPassword != null) {
                Arrays.fill(temporaryPassword, '\0');
            }
        }
    }

    private void resetAccountAccessWithPassword(String username, String administrator,
            RbacService accessControl, char[] temporaryPassword) throws IOException {
        accessControl.requirePermission(Permission.MANAGE_ACCOUNTS);
        String target = normalizeUsername(username);
        requireActiveAdministrator(administrator);
        StoredAccount existing = requireAccount(target);
        StoredAccount replacement;
        try {
            replacement = accountWithPassword(existing, temporaryPassword);
        } catch (RuntimeException exception) {
            if (temporaryPassword != null) {
                Arrays.fill(temporaryPassword, '\0');
            }
            throw exception;
        }
        boolean wasPasswordChangeRequired = passwordChangeRequired.contains(target);
        accounts.put(target, replacement);
        passwordChangeRequired.add(target);
        try {
            saveAccounts(existing.role());
            saveAccountControls();
        } catch (IOException | RuntimeException exception) {
            accounts.put(target, existing);
            if (!wasPasswordChangeRequired) {
                passwordChangeRequired.remove(target);
            }
            try {
                saveAccounts(existing.role());
                saveAccountControls();
            } catch (IOException | RuntimeException rollbackException) {
                exception.addSuppressed(rollbackException);
            }
            throw exception;
        }
    }

    public synchronized boolean requiresPasswordChange(String username) {
        return passwordChangeRequired.contains(normalizeUsername(username));
    }

    public synchronized void completeRequiredPasswordChange(String username, char[] newPassword)
            throws IOException {
        String normalized = normalizeUsername(username);
        if (!passwordChangeRequired.contains(normalized)) {
            if (newPassword != null) {
                Arrays.fill(newPassword, '\0');
            }
            throw new SecurityException("No required password change is pending for this account.");
        }
        StoredAccount existing = requireAccount(normalized);
        StoredAccount replacement;
        try {
            replacement = accountWithPassword(existing, newPassword);
        } finally {
            if (newPassword != null) {
                Arrays.fill(newPassword, '\0');
            }
        }
        accounts.put(normalized, replacement);
        passwordChangeRequired.remove(normalized);
        try {
            saveAccounts(existing.role());
            saveAccountControls();
        } catch (IOException | RuntimeException exception) {
            accounts.put(normalized, existing);
            passwordChangeRequired.add(normalized);
            try {
                saveAccounts(existing.role());
                saveAccountControls();
            } catch (IOException | RuntimeException rollbackException) {
                exception.addSuppressed(rollbackException);
            }
            throw exception;
        }
    }

    private StoredAccount requireAccount(String username) {
        StoredAccount account = accounts.get(username);
        if (account == null) {
            throw new IllegalArgumentException("Account was not found.");
        }
        return account;
    }

    private void requireActiveAdministrator(String username) {
        String normalized = normalizeUsername(username);
        StoredAccount actor = requireAccount(normalized);
        if (actor.role() != Role.ADMIN || disabledAccounts.contains(normalized)) {
            throw new SecurityException("An active administrator account is required.");
        }
    }

    private long activeAdministratorCount() {
        return accounts.values().stream()
                .filter(account -> account.role() == Role.ADMIN)
                .filter(account -> !disabledAccounts.contains(account.username()))
                .count();
    }

    private StoredAccount accountWithPassword(StoredAccount account, char[] password) {
        validatePassword(password);
        byte[] salt = new byte[SALT_BYTES];
        secureRandom.nextBytes(salt);
        byte[] hash = deriveHash(password, salt, ITERATIONS);
        try {
            return new StoredAccount(account.username(), account.role(), ITERATIONS, salt, hash);
        } finally {
            Arrays.fill(hash, (byte) 0);
            Arrays.fill(salt, (byte) 0);
        }
    }

    private void loadAccounts() throws IOException {
        if (adminAccountFile != null && memberAccountFile != null
                && applicantAccountFile != null) {
            loadRoleStore(adminAccountFile, Role.ADMIN);
            loadRoleStore(memberAccountFile, Role.MEMBER);
            loadRoleStore(applicantAccountFile, Role.APPLICANT);
            if (Files.exists(accountFile)) {
                loadAccountsFrom(accountFile, null, true);
            }
            return;
        }
        if (adminAccountFile != null && memberAccountFile != null) {
            boolean adminExists = Files.exists(adminAccountFile);
            boolean memberExists = Files.exists(memberAccountFile);
            if (adminExists) {
                loadAccountsFrom(adminAccountFile, Role.ADMIN, false);
            }
            if (memberExists) {
                loadAccountsFrom(memberAccountFile, Role.MEMBER, false);
            }
            if (Files.exists(accountFile) && (!adminExists || !memberExists)) {
                loadAccountsFrom(accountFile, null, true);
            }
            return;
        }
        loadAccountsFrom(accountFile,
                adminAccountFile != null && Files.exists(adminAccountFile) ? Role.MEMBER : null, false);
        if (adminAccountFile != null && Files.exists(adminAccountFile)) {
            loadAccountsFrom(adminAccountFile, Role.ADMIN, false);
        }
    }

    private void loadRoleStore(Path path, Role role) throws IOException {
        if (path != null && Files.exists(path)) {
            loadAccountsFrom(path, role, false);
        }
    }

    private void loadAccountsFrom(Path source, Role expectedRole, boolean allowIdenticalDuplicates)
            throws IOException {
        if (!Files.exists(source)) {
            return;
        }
        int lineNumber = 0;
        for (String line : Files.readAllLines(source, StandardCharsets.UTF_8)) {
            lineNumber++;
            if (line.isBlank()) {
                continue;
            }
            String[] fields = line.split("\\t", -1);
            if (fields.length != 6 || !"v1".equals(fields[0])) {
                throw new IOException("Invalid account record at line " + lineNumber + " in " + source);
            }
            try {
                String username = fields[1];
                validateUsername(username);
                Role role = Role.valueOf(fields[2]);
                if (role == Role.GUEST || !username.equals(normalizeUsername(username))
                        || (expectedRole != null && role != expectedRole)) {
                    throw new IllegalArgumentException("Invalid stored username or role.");
                }
                int iterations = Integer.parseInt(fields[3]);
                if (iterations < 100_000 || iterations > 2_000_000) {
                    throw new IllegalArgumentException("Invalid password-hash iteration count.");
                }
                byte[] salt = Base64.getUrlDecoder().decode(fields[4]);
                byte[] hash = Base64.getUrlDecoder().decode(fields[5]);
                try {
                    if (salt.length != SALT_BYTES || hash.length != HASH_BITS / 8) {
                        throw new IllegalArgumentException("Invalid or duplicate account entry.");
                    }
                    StoredAccount stored = new StoredAccount(username, role, iterations, salt, hash);
                    StoredAccount previous = accounts.putIfAbsent(username, stored);
                    if (previous != null && (!allowIdenticalDuplicates
                            || !sameAccount(previous, stored))) {
                        throw new IllegalArgumentException("Invalid or duplicate account entry.");
                    }
                } finally {
                    Arrays.fill(salt, (byte) 0);
                    Arrays.fill(hash, (byte) 0);
                }
            } catch (IllegalArgumentException exception) {
                throw new IOException("Invalid account record at line " + lineNumber
                        + " in " + source + ": " + exception.getMessage(), exception);
            }
        }
    }

    private void saveAccounts() throws IOException {
        if (adminAccountFile != null && memberAccountFile != null
                && applicantAccountFile != null) {
            writeAccounts(memberAccountFile, accounts.values().stream()
                    .filter(account -> account.role() == Role.MEMBER).toList());
            writeAccounts(adminAccountFile, accounts.values().stream()
                    .filter(account -> account.role() == Role.ADMIN).toList());
            writeAccounts(applicantAccountFile, accounts.values().stream()
                    .filter(account -> account.role() == Role.APPLICANT).toList());
            return;
        }
        if (adminAccountFile != null && memberAccountFile != null) {
            writeAccounts(memberAccountFile, accounts.values().stream()
                    .filter(account -> account.role() == Role.MEMBER).toList());
            writeAccounts(adminAccountFile, accounts.values().stream()
                    .filter(account -> account.role() == Role.ADMIN).toList());
            return;
        }
        if (adminAccountFile == null) {
            writeAccounts(accountFile, accounts.values());
            return;
        }
        writeAccounts(accountFile, accounts.values().stream()
                .filter(account -> account.role() == Role.MEMBER).toList());
        writeAccounts(adminAccountFile, accounts.values().stream()
                .filter(account -> account.role() == Role.ADMIN).toList());
    }

    private void saveAccounts(Role changedRole) throws IOException {
        if (applicantAccountFile != null && changedRole == Role.APPLICANT) {
            writeAccounts(applicantAccountFile, accounts.values().stream()
                    .filter(account -> account.role() == Role.APPLICANT).toList());
            return;
        }
        if (adminAccountFile != null && memberAccountFile != null) {
            Path target = changedRole == Role.ADMIN ? adminAccountFile : memberAccountFile;
            writeAccounts(target, accounts.values().stream()
                    .filter(account -> account.role() == changedRole).toList());
            return;
        }
        saveAccounts();
    }

    private static boolean sameAccount(StoredAccount first, StoredAccount second) {
        byte[] firstSalt = first.salt();
        byte[] secondSalt = second.salt();
        byte[] firstHash = first.passwordHash();
        byte[] secondHash = second.passwordHash();
        try {
            return first.role() == second.role()
                    && first.iterations() == second.iterations()
                    && MessageDigest.isEqual(firstSalt, secondSalt)
                    && MessageDigest.isEqual(firstHash, secondHash);
        } finally {
            Arrays.fill(firstSalt, (byte) 0);
            Arrays.fill(secondSalt, (byte) 0);
            Arrays.fill(firstHash, (byte) 0);
            Arrays.fill(secondHash, (byte) 0);
        }
    }

    private String randomToken(int length) {
        final String alphabet = "abcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder token = new StringBuilder(length);
        for (int index = 0; index < length; index++) {
            token.append(alphabet.charAt(secureRandom.nextInt(alphabet.length())));
        }
        return token.toString();
    }

    private char[] generatePassword() {
        final String upper = "ABCDEFGHJKLMNPQRSTUVWXYZ";
        final String lower = "abcdefghijkmnopqrstuvwxyz";
        final String digits = "23456789";
        final String symbols = "!@#$%_-+";
        final String alphabet = upper + lower + digits + symbols;
        char[] password = new char[20];
        password[0] = upper.charAt(secureRandom.nextInt(upper.length()));
        password[1] = lower.charAt(secureRandom.nextInt(lower.length()));
        password[2] = digits.charAt(secureRandom.nextInt(digits.length()));
        password[3] = symbols.charAt(secureRandom.nextInt(symbols.length()));
        for (int index = 4; index < password.length; index++) {
            password[index] = alphabet.charAt(secureRandom.nextInt(alphabet.length()));
        }
        for (int index = password.length - 1; index > 0; index--) {
            int other = secureRandom.nextInt(index + 1);
            char swap = password[index];
            password[index] = password[other];
            password[other] = swap;
        }
        return password;
    }

    record ApplicantCredentials(String username, String password) {}

    private void writeAccounts(Path target, Iterable<StoredAccount> accountsToWrite) throws IOException {
        Path parent = target.getParent();
        if (parent == null) {
            throw new IOException("Account file must have a parent directory: " + target);
        }
        Files.createDirectories(parent);
        Path temporary = Files.createTempFile(parent, "accounts-", ".tmp");
        try {
            restrictPermissions(temporary);
            StringBuilder contents = new StringBuilder();
            Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
            for (StoredAccount account : accountsToWrite) {
                byte[] salt = account.salt();
                byte[] hash = account.passwordHash();
                try {
                    contents.append("v1\t").append(account.username()).append('\t')
                            .append(account.role().name()).append('\t').append(account.iterations()).append('\t')
                            .append(encoder.encodeToString(salt)).append('\t')
                            .append(encoder.encodeToString(hash)).append('\n');
                } finally {
                    Arrays.fill(salt, (byte) 0);
                    Arrays.fill(hash, (byte) 0);
                }
            }
            byte[] bytes = contents.toString().getBytes(StandardCharsets.UTF_8);
            try (FileChannel channel = FileChannel.open(temporary, StandardOpenOption.WRITE,
                    StandardOpenOption.TRUNCATE_EXISTING)) {
                ByteBuffer buffer = ByteBuffer.wrap(bytes);
                while (buffer.hasRemaining()) {
                    channel.write(buffer);
                }
                channel.force(true);
            } finally {
                Arrays.fill(bytes, (byte) 0);
            }
            try {
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
            restrictPermissions(target);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static void restrictPermissions(Path path) throws IOException {
        if (FileSystems.getDefault().supportedFileAttributeViews().contains("posix")) {
            Files.setPosixFilePermissions(path, Set.of(
                    PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE));
        }
    }

    private static byte[] deriveHash(char[] password, byte[] salt, int iterations) {
        PBEKeySpec keySpec = new PBEKeySpec(password, salt, iterations, HASH_BITS);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(keySpec).getEncoded();
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("PBKDF2 password hashing is unavailable.", exception);
        } finally {
            keySpec.clearPassword();
        }
    }

    private static String normalizeUsername(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }

    private static boolean isValidUsername(String username) {
        return USERNAME_PATTERN.matcher(username).matches();
    }

    private static void validateUsername(String username) {
        if (!isValidUsername(username)) {
            throw new IllegalArgumentException(
                    "Username must be 3–32 characters: letters, numbers, dot, underscore, or hyphen.");
        }
    }

    private static void validatePassword(char[] password) {
        if (password == null || password.length < 3 || password.length > 128) {
            throw new IllegalArgumentException("Password must be between 3 and 128 characters.");
        }
    }

    private record StoredAccount(String username, Role role, int iterations, byte[] salt,
                                 byte[] passwordHash) {
        private StoredAccount {
            salt = salt.clone();
            passwordHash = passwordHash.clone();
        }

        @Override
        public byte[] salt() {
            return salt.clone();
        }

        @Override
        public byte[] passwordHash() {
            return passwordHash.clone();
        }
    }
}
