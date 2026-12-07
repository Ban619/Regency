import java.awt.BorderLayout;
import java.awt.Font;
import java.io.IOException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

public final class aa_ui {
    private aa_ui() {}

    public static JPanel create(MembershipApplicationService applications, AccountService accounts,
            String username, Runnable onCancelled) {
        JPanel page = UiComponents.pageContainer();
        MembershipApplication application = applications.ownApplication(username);
        if (application == null) {
            JTextArea missing = textArea("No application is associated with this temporary account.");
            page.add(missing, BorderLayout.CENTER);
            return page;
        }

        StringBuilder details = new StringBuilder()
                .append("Application reference: ").append(application.reference())
                .append("\nStatus: ").append(application.status().label())
                .append("\nSubmitted: ").append(application.submittedAt())
                .append("\n\nApplication history\n");
        for (MembershipApplication.Event event : application.history()) {
            details.append("\n").append(event.timestamp()).append(" — ")
                    .append(event.status().label()).append("\n")
                    .append(event.note()).append("\n");
        }
        details.append("\nYou can cancel while using this temporary Applicant account. "
                + "Cancellation removes the application, uploaded resume, and temporary login.");
        JTextArea summary = textArea(details.toString());
        page.add(new JScrollPane(summary), BorderLayout.CENTER);

        JButton cancel = UiComponents.secondaryButton("Cancel membership application");
        cancel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        cancel.addActionListener(event -> {
            int choice = JOptionPane.showConfirmDialog(page,
                    "Cancel this application? The application, resume, and temporary account "
                            + "will be permanently removed.",
                    "Cancel application", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (choice != JOptionPane.YES_OPTION) {
                return;
            }
            try {
                applications.cancelOwnApplication(username, accounts);
                JOptionPane.showMessageDialog(page,
                        "Your application and temporary account have been removed.",
                        "Application cancelled", JOptionPane.INFORMATION_MESSAGE);
                onCancelled.run();
            } catch (IllegalArgumentException | SecurityException exception) {
                JOptionPane.showMessageDialog(page, exception.getMessage(),
                        "Unable to cancel application", JOptionPane.ERROR_MESSAGE);
            } catch (IOException exception) {
                JOptionPane.showMessageDialog(page,
                        "The application could not be fully cancelled: " + exception.getMessage(),
                        "Unable to cancel application", JOptionPane.ERROR_MESSAGE);
                if (!accounts.hasApplicantAccount(username)) {
                    onCancelled.run();
                }
            }
        });
        JPanel actions = new JPanel(new BorderLayout());
        actions.setOpaque(false);
        actions.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));
        actions.add(cancel, BorderLayout.EAST);
        page.add(actions, BorderLayout.SOUTH);
        return page;
    }

    private static JTextArea textArea(String text) {
        JTextArea area = new JTextArea(text);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        area.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        area.setBackground(UiTheme.WHITE);
        area.setForeground(UiTheme.INK);
        return area;
    }
}
