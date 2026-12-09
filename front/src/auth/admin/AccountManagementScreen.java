import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPasswordField;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import java.util.Arrays;

public final class AccountManagementScreen {
    private AccountManagementScreen() {}

    public static JPanel create(AccountService accounts, RbacService accessControl,
            String administrator, PortalData data, Runnable onChanged) {
        JPanel page = UiComponents.pageContainer();
        page.add(UiComponents.sectionHeading("Account management",
                "Manage access for registered Admin, Member, and Applicant accounts."),
                BorderLayout.NORTH);
        List<AccountService.AccountSummary> entries = accounts.accountSummaries(accessControl);
        Object[][] rows = entries.stream().map(account -> new Object[]{
                account.username(), account.role().displayName(),
                account.active() ? "Active" : "Inactive",
                account.passwordChangeRequired() ? "Required" : "—"
        }).toArray(Object[][]::new);
        JTable table = UiComponents.table(new String[]{
                "USERNAME", "ROLE", "ACCESS", "PASSWORD RESET"}, rows);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JButton access = UiComponents.secondaryButton("Deactivate");
        JButton reset = UiComponents.secondaryButton("Reset access");
        access.setEnabled(false);
        reset.setEnabled(false);
        JLabel note = new JLabel("Choose a generated or custom temporary password; the member changes it at sign-in.");
        note.setFont(UiTheme.SMALL);
        note.setForeground(UiTheme.MUTED);
        JPanel actions = new JPanel(new BorderLayout(8, 0));
        actions.setOpaque(false);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(reset);
        buttons.add(access);
        actions.add(note, BorderLayout.CENTER);
        actions.add(buttons, BorderLayout.EAST);

        table.getSelectionModel().addListSelectionListener(event -> {
            if (event.getValueIsAdjusting()) {
                return;
            }
            AccountService.AccountSummary selected = selected(table, entries);
            access.setEnabled(selected != null && !selected.username().equalsIgnoreCase(administrator));
            reset.setEnabled(selected != null);
            if (selected != null) {
                access.setText(selected.active() ? "Deactivate" : "Reactivate");
            }
        });
        access.addActionListener(event -> {
            AccountService.AccountSummary selected = selected(table, entries);
            if (selected == null) {
                return;
            }
            boolean disabling = selected.active();
            int answer = JOptionPane.showConfirmDialog(page,
                    (disabling ? "Deactivate " : "Reactivate ") + selected.username() + "?",
                    "Confirm account access change", JOptionPane.YES_NO_OPTION,
                    disabling ? JOptionPane.WARNING_MESSAGE : JOptionPane.QUESTION_MESSAGE);
            if (answer != JOptionPane.YES_OPTION) {
                return;
            }
            try {
                if (disabling) {
                    accounts.deactivateAccount(selected.username(), administrator, accessControl);
                } else {
                    accounts.reactivateAccount(selected.username(), administrator, accessControl);
                }
                try {
                    data.recordAdminAction(disabling ? "Deactivated account" : "Reactivated account",
                            selected.username(), administrator);
                } catch (UncheckedIOException exception) {
                    showError(page, "Account access changed, but the activity log could not be updated: "
                            + exception.getMessage());
                }
                onChanged.run();
            } catch (IOException | IllegalArgumentException | SecurityException
                    | UncheckedIOException exception) {
                showError(page, exception.getMessage());
            }
        });
        reset.addActionListener(event -> {
            AccountService.AccountSummary selected = selected(table, entries);
            if (selected == null) {
                return;
            }
            Object[] choices = {"Generate temporary password", "Set custom temporary password", "Cancel"};
            int choice = JOptionPane.showOptionDialog(page,
                    "Reset " + selected.username() + "'s password? Their existing password will stop working. "
                            + "The member must create a new password at their next sign-in.",
                    "Reset account access", JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE,
                    null, choices, choices[0]);
            if (choice == 2 || choice == JOptionPane.CLOSED_OPTION) {
                return;
            }
            try {
                if (choice == 0) {
                    String temporaryPassword = accounts.resetAccountAccess(
                            selected.username(), administrator, accessControl);
                    showTemporaryPassword(page, temporaryPassword, "Generated");
                } else if (choice == 1) {
                    char[] temporaryPassword = customTemporaryPassword(page);
                    if (temporaryPassword == null) {
                        return;
                    }
                    String revealedPassword = new String(temporaryPassword);
                    try {
                        accounts.resetAccountAccess(selected.username(), administrator,
                                accessControl, temporaryPassword);
                        showTemporaryPassword(page, revealedPassword, "Custom");
                    } finally {
                        Arrays.fill(temporaryPassword, '\0');
                    }
                } else {
                    return;
                }
                try {
                    data.recordAdminAction("Reset account access", selected.username(), administrator);
                } catch (UncheckedIOException exception) {
                    showError(page, "Access was reset, but the activity log could not be updated: "
                            + exception.getMessage());
                }
                onChanged.run();
            } catch (IOException | IllegalArgumentException | SecurityException
                    | UncheckedIOException exception) {
                showError(page, exception.getMessage());
            }
        });
        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setOpaque(false);
        content.add(new JScrollPane(table), BorderLayout.CENTER);
        content.add(actions, BorderLayout.SOUTH);
        page.add(content, BorderLayout.CENTER);
        return page;
    }

    private static char[] customTemporaryPassword(JPanel parent) {
        JPasswordField password = new JPasswordField(20);
        JPasswordField confirmation = new JPasswordField(20);
        JPanel fields = new JPanel(new java.awt.GridLayout(0, 1, 0, 6));
        fields.add(new JLabel("Temporary password (3–128 characters)"));
        fields.add(password);
        fields.add(new JLabel("Confirm temporary password"));
        fields.add(confirmation);
        int answer = JOptionPane.showConfirmDialog(parent, fields,
                "Set custom temporary password", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        char[] value = password.getPassword();
        char[] confirmed = confirmation.getPassword();
        password.setText("");
        confirmation.setText("");
        if (answer != JOptionPane.OK_OPTION) {
            Arrays.fill(value, '\0');
            Arrays.fill(confirmed, '\0');
            return null;
        }
        if (!Arrays.equals(value, confirmed)) {
            Arrays.fill(value, '\0');
            Arrays.fill(confirmed, '\0');
            throw new IllegalArgumentException("The temporary passwords do not match.");
        }
        Arrays.fill(confirmed, '\0');
        return value;
    }

    private static void showTemporaryPassword(JPanel parent, String password, String source) {
        JOptionPane.showMessageDialog(parent,
                source + " temporary password (shown once):\n\n" + password
                        + "\n\nGive this password to the member. They must create a new password "
                        + "before accessing the portal.",
                "Temporary password issued", JOptionPane.INFORMATION_MESSAGE);
    }

    private static AccountService.AccountSummary selected(JTable table,
            List<AccountService.AccountSummary> entries) {
        int row = table.getSelectedRow();
        return row < 0 ? null : entries.get(table.convertRowIndexToModel(row));
    }

    private static void showError(JPanel parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Account action failed",
                JOptionPane.ERROR_MESSAGE);
    }
}
