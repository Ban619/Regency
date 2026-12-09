import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.io.IOException;
import java.io.UncheckedIOException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;

public final class AdminSettingsScreen {
    private AdminSettingsScreen() {}

    public static JPanel create(AdminSettingsService settings, PortalData data,
            String administrator, Runnable onChanged) {
        JPanel page = UiComponents.pageContainer();
        page.add(UiComponents.sectionHeading("Admin settings",
                "Configure application review, retention, and in-app decision prompts."),
                BorderLayout.NORTH);
        AdminSettingsService.Settings current = settings.current();
        JCheckBox requireNote = new JCheckBox("Require a decision note when rejecting an application",
                current.requireRejectionNote());
        JCheckBox allowCancellation = new JCheckBox("Allow Applicants to cancel before account activation",
                current.allowApplicantCancellation());
        JCheckBox decisionNotifications = new JCheckBox(
                "Show in-app confirmation after rejection decisions (approval codes always display)",
                current.showDecisionNotifications());
        for (JCheckBox box : new JCheckBox[]{requireNote, allowCancellation, decisionNotifications}) {
            box.setOpaque(false);
            box.setFont(UiTheme.BODY);
            box.setForeground(UiTheme.INK);
        }
        JSpinner retention = new JSpinner(new SpinnerNumberModel(
                current.auditRetentionDays(), 0, 3650, 30));
        JLabel retentionLabel = new JLabel("Activity retention in days (0 keeps all):");
        retentionLabel.setFont(UiTheme.BODY);
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 12));
        form.setOpaque(false);
        form.setBorder(BorderFactory.createEmptyBorder(18, 12, 18, 12));
        form.add(requireNote);
        form.add(allowCancellation);
        form.add(decisionNotifications);
        JPanel retentionRow = new JPanel(new BorderLayout(12, 0));
        retentionRow.setOpaque(false);
        retentionRow.add(retentionLabel, BorderLayout.CENTER);
        retentionRow.add(retention, BorderLayout.EAST);
        form.add(retentionRow);
        JLabel localNotice = new JLabel(
                "Notifications are in-app only; this local prototype does not send email or SMS.");
        localNotice.setFont(UiTheme.SMALL);
        localNotice.setForeground(UiTheme.MUTED);
        form.add(localNotice);
        JButton save = UiComponents.creationButton("Save settings");
        save.addActionListener(event -> {
            try {
                settings.update(new AdminSettingsService.Settings(
                        (Integer) retention.getValue(), requireNote.isSelected(),
                        allowCancellation.isSelected(), decisionNotifications.isSelected()));
                boolean auditSaved = true;
                try {
                    data.recordAdminAction("Updated admin settings",
                            "Workflow and retention preferences", administrator);
                } catch (UncheckedIOException exception) {
                    auditSaved = false;
                    JOptionPane.showMessageDialog(page,
                            "Settings were saved, but the activity log could not be updated: "
                                    + exception.getMessage(),
                            "Settings saved with warning", JOptionPane.WARNING_MESSAGE);
                }
                if (auditSaved) {
                    JOptionPane.showMessageDialog(page, "Admin settings saved.",
                            "Settings saved", JOptionPane.INFORMATION_MESSAGE);
                }
                onChanged.run();
            } catch (IOException | IllegalArgumentException | SecurityException exception) {
                JOptionPane.showMessageDialog(page, exception.getMessage(),
                        "Settings not saved", JOptionPane.ERROR_MESSAGE);
            }
        });
        JPanel actions = new JPanel(new BorderLayout());
        actions.setOpaque(false);
        actions.add(save, BorderLayout.EAST);
        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setOpaque(false);
        content.add(form, BorderLayout.NORTH);
        content.add(actions, BorderLayout.SOUTH);
        page.add(content, BorderLayout.CENTER);
        return page;
    }
}
