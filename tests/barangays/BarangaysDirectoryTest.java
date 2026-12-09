import java.awt.Component;
import java.awt.Container;
import java.util.HashSet;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

public final class BarangaysDirectoryTest {
    private BarangaysDirectoryTest() {}

    public static void main(String[] args) throws Exception {
        RbacService access = RbacService.load();
        access.setCurrentRole(Role.MEMBER);
        PortalData data = new PortalData(access);
        List<String> barangays = data.barangays();
        check(barangays.size() == 80, "Cagayan de Oro must have 80 barangays.");
        check(new HashSet<>(barangays).size() == 80, "Barangay names must be unique.");
        for (int number = 1; number <= 40; number++) {
            check(barangays.contains("Barangay " + number),
                    "Missing numbered barangay " + number + ".");
        }
        List<String> namedBarangays = List.of(
                "Agusan", "Baikingon", "Balubal", "Balulang", "Bayabas", "Bayanga", "Besigan",
                "Bonbon", "Bugo", "Bulua", "Camaman-an", "Canito-an", "Carmen", "Consolacion",
                "Cugman", "Dansolihon", "F. S. Catanico", "Gusa", "Indahag", "Iponan",
                "Kauswagan", "Lapasan", "Lumbia", "Macabalan", "Macasandig", "Mambuaya",
                "Nazareth", "Pagalungan", "Pagatpat", "Patag", "Pigsag-an", "Puerto", "Puntod",
                "San Simon", "Tablon", "Taglimao", "Tagpangi", "Tignapoloan", "Tuburan", "Tumpagon");
        check(barangays.subList(40, 80).equals(namedBarangays),
                "The named barangay list is incomplete or misspelled.");

        JPanel[] page = new JPanel[1];
        SwingUtilities.invokeAndWait(() -> {
            page[0] = ad_ui.create(barangays);
            page[0].setSize(1200, 700);
            layoutTree(page[0]);
            check(containsText(page[0], "Agusan") && containsText(page[0], "Barangay 40"),
                    "The Barangays page did not render the directory.");
            JTextField search = findSearchField(page[0]);
            search.setText("Camaman");
            layoutTree(page[0]);
            check(containsText(page[0], "Showing 1 of 80"),
                    "Searching the barangay list did not update its result count.");
            check(containsText(page[0], "Camaman-an"),
                    "Searching did not display the matching barangay.");
            JLabel result = findLabel(page[0], "Camaman-an");
            JPanel card = (JPanel) result.getParent().getParent();
            check(card.getHeight() < 150 && card.getWidth() > 800,
                    "A single search result stretched vertically or failed to use the page width.");
            search.setText("not-a-barangay");
            check(containsText(page[0], "No barangays match your search.")
                            && containsText(page[0], "Showing 0 of 80"),
                    "The empty search state is missing or incorrect.");
        });
        access.setCurrentRole(Role.GUEST);
        try {
            data.barangays();
            throw new AssertionError("Guest accessed the member Barangays directory.");
        } catch (SecurityException expected) {
            // Expected permission denial.
        }
        access.setCurrentRole(Role.ADMIN);
        check(access.canAccessPage("Barangays") && data.barangays().size() == 80,
                "Admin cannot access the Member Barangays directory.");
        System.out.println("PASS: all 80 Cagayan de Oro barangays, search, and access controls.");
    }

    private static JTextField findSearchField(Component component) {
        if (component instanceof JTextField field
                && "Search by barangay name".equals(field.getToolTipText())) {
            return field;
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                JTextField field = findSearchFieldOrNull(child);
                if (field != null) {
                    return field;
                }
            }
        }
        throw new AssertionError("Barangay search field was not found.");
    }

    private static JTextField findSearchFieldOrNull(Component component) {
        if (component instanceof JTextField field
                && "Search by barangay name".equals(field.getToolTipText())) {
            return field;
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                JTextField field = findSearchFieldOrNull(child);
                if (field != null) {
                    return field;
                }
            }
        }
        return null;
    }

    private static JLabel findLabel(Component component, String text) {
        if (component instanceof JLabel label && text.equals(label.getText())) {
            return label;
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                JLabel label = findLabelOrNull(child, text);
                if (label != null) {
                    return label;
                }
            }
        }
        throw new AssertionError("Label was not found: " + text);
    }

    private static JLabel findLabelOrNull(Component component, String text) {
        if (component instanceof JLabel label && text.equals(label.getText())) {
            return label;
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                JLabel label = findLabelOrNull(child, text);
                if (label != null) {
                    return label;
                }
            }
        }
        return null;
    }

    private static boolean containsText(Component component, String text) {
        if (component instanceof JLabel label && text.equals(label.getText())) {
            return true;
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                if (containsText(child, text)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void layoutTree(Container container) {
        container.doLayout();
        for (Component child : container.getComponents()) {
            if (child instanceof Container nested) {
                layoutTree(nested);
            }
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
