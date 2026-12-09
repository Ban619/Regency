import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;

public final class ReportReferenceCopyTest {
    private ReportReferenceCopyTest() {}

    public static void main(String[] args) throws Exception {
        Clipboard clipboard = new Clipboard("test");
        String reference = "GR-FC47D08043F71207";
        grs_ui.copyReferenceToClipboard(clipboard, reference);
        check(reference.equals(clipboard.getData(DataFlavor.stringFlavor)),
                "Copy reference did not place the report reference on the clipboard.");
        System.out.println("PASS: report reference copy action.");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
