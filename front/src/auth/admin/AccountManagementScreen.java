import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;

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
        JLabel note = new JLabel("Reset issues a temporary password; the account must change it at sign-in.");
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
            int answer = JOptionPane.showConfirmDialog(page,
                    "Issue a temporary password for " + selected.username()
                            + "? Any existing password will stop working.",
                    "Reset account access", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (answer != JOptionPane.YES_OPTION) {
                return;
            }
            try {
                String temporaryPassword = accounts.resetAccountAccess(
                        selected.username(), administrator, accessControl);
                JOptionPane.showMessageDialog(page,
                        "Temporary password (shown once):\n\n" + temporaryPassword
                                + "\n\nThe account must set a new password before accessing the portal.",
                        "Temporary password issued", JOptionPane.INFORMATION_MESSAGE);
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
