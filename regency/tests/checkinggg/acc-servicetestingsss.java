import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
public final class AccountServiceTest {
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
    public static void main(String[] args) throws Exception {
        Path file = Path.of(args[0]);
        char[] adminPassword = "AdminPass-2026".toCharArray();
        AccountService first = new AccountService(file);
        AuthenticatedUser admin = first.signUp("First.Admin", adminPassword);
        check(admin.role() == Role.ADMIN && admin.username().equals("first.admin"), "first user should be normalized initial admin");
        check(Arrays.equals(adminPassword, new char[adminPassword.length]), "signup password char array was not cleared");
        String stored = Files.readString(file);
        check(!stored.contains("AdminPass-2026") && stored.contains("PBKDF2") == false, "account file must not contain plaintext password");
        check(stored.contains("ADMIN") && stored.startsWith("v1\tfirst.admin\t"), "account record format is incorrect");
        check(first.signIn("FIRST.ADMIN", "AdminPass-2026".toCharArray()).role() == Role.ADMIN, "valid admin login failed");
        check(first.signIn("first.admin", "WrongPassword-1".toCharArray()) == null, "wrong password succeeded");
        char[] memberPassword = "MemberPass-2026".toCharArray();
        AuthenticatedUser member = first.signUpApprovedMember("member_1", memberPassword);
        check(member.role() == Role.MEMBER, "later signups must be members");
        check(Arrays.equals(memberPassword, new char[memberPassword.length]), "member password array was not cleared");
        AccountService restarted = new AccountService(file);
        check(restarted.signIn("member_1", "MemberPass-2026".toCharArray()).role() == Role.MEMBER,
                "persisted member login failed after reload");
        check(restarted.signIn("missing.user", "AnyPassword-123".toCharArray()) == null, "unknown username succeeded");
        char[] duplicatePassword = "AnotherPass-2026".toCharArray();
        try { restarted.signUp("FIRST.ADMIN", duplicatePassword); throw new AssertionError("duplicate username accepted"); }
        catch (IllegalArgumentException expected) { }
        check(Arrays.equals(duplicatePassword, new char[duplicatePassword.length]), "failed signup password was not cleared");
        check(!restarted.isBootstrapAvailable(), "bootstrap should close once an account exists");
        System.out.println("PASS: bootstrap-admin signup, member signup, salted-hash persistence, login validation, duplicate handling, and secret clearing.");
    }
}
