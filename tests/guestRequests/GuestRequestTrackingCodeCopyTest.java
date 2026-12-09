import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;

public final class GuestRequestTrackingCodeCopyTest {
    private GuestRequestTrackingCodeCopyTest() {}

    public static void main(String[] args) throws Exception {
        Clipboard clipboard = new Clipboard("test");
        String trackingCode = "GA-BB173EE42A26010F";
        gs_ui.copyTrackingCodeToClipboard(clipboard, trackingCode);
        check(trackingCode.equals(clipboard.getData(DataFlavor.stringFlavor)),
                "Copy tracking code did not place the request code on the clipboard.");
        System.out.println("PASS: request tracking code copy action.");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
