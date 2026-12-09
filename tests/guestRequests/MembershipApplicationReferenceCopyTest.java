import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;

public final class MembershipApplicationReferenceCopyTest {
    private MembershipApplicationReferenceCopyTest() {}

    public static void main(String[] args) throws Exception {
        Clipboard clipboard = new Clipboard("test");
        String reference = "MA-5AC6C06A0FF6120C";
        gs_ui.copyApplicationReferenceToClipboard(clipboard, reference);
        check(reference.equals(clipboard.getData(DataFlavor.stringFlavor)),
                "Copy reference did not place the membership application reference on the clipboard.");
        System.out.println("PASS: membership application reference copy action.");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
