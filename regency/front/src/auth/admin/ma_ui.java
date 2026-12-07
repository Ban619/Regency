import java.awt.BorderLayout;
import java.awt.Desktop;
import java.awt.Dimension;
import java.io.IOException;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;

public final class ma_ui {
    private ma_ui() {}

    public static JPanel create(MembershipApplicationService applications, Runnable onChanged) {
        JPanel page = UiComponents.pageContainer();
        page.add(UiComponents.sectionHeading("Membership applications",
                "Review guest applications and decide whether to approve Member access."),
                BorderLayout.NORTH);
        List<MembershipApplication> entries = applications.allApplications();
        Object[][] rows = entries.stream().map(application -> new Object[]{
                application.reference(), application.fullName(), application.email(),
                application.status().label(), application.history().get(0).timestamp()
        }).toArray(Object[][]::new);
        JTable table = UiComponents.table(new String[]{
                "REFERENCE", "APPLICANT", "EMAIL", "STATUS", "SUBMITTED"}, rows);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JPanel details = UiComponents.card(new BorderLayout(0, 10));
        details.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createLineBorder(UiTheme.LINE),
                javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        JLabel heading = new JLabel("Select an application to review");
        heading.setFont(UiTheme.BODY_BOLD);
        JTextArea summary = new JTextArea();
        summary.setFont(UiTheme.SMALL);
        summary.setEditable(false);
        summary.setOpaque(false);
        summary.setLineWrap(true);
        summary.setWrapStyleWord(true);
        JPanel actionRow = new JPanel(new BorderLayout());
        actionRow.setOpaque(false);
        JPanel decisions = new JPanel();
        decisions.setOpaque(false);
        JButton resume = UiComponents.secondaryButton("Open resume");
        JButton reject = UiComponents.secondaryButton("Reject");
        JButton approve = UiComponents.primaryButton("Approve");
        decisions.add(resume);
        decisions.add(reject);
        decisions.add(approve);
        JLabel decisionNote = new JLabel("Approval creates an activation code for the applicant.");
        decisionNote.setFont(UiTheme.SMALL);
        decisionNote.setForeground(UiTheme.MUTED);
        actionRow.add(decisionNote, BorderLayout.CENTER);
        actionRow.add(decisions, BorderLayout.EAST);
        details.add(heading, BorderLayout.NORTH);
        details.add(new JScrollPane(summary), BorderLayout.CENTER);
        details.add(actionRow, BorderLayout.SOUTH);
        details.setPreferredSize(new Dimension(0, 260));

        Runnable selectionChanged = () -> {
            int row = table.getSelectedRow();
            if (row < 0) {
                return;
            }
            MembershipApplication application = entries.get(table.convertRowIndexToModel(row));
            heading.setText(application.fullName() + "  |  " + application.reference()
                    + "  |  " + application.status().label());
            summary.setText("Email: " + application.email()
                    + "\nPhone: " + application.phone()
                    + "\nAddress: " + application.address()
                    + "\nEducation / qualifications: " + application.education()
                    + "\nWork / volunteer experience: " + application.experience()
                    + "\nSkills: " + application.skills()
                    + "\nApplication statement: " + application.statement()
                    + "\nResume: " + application.resumeName()
                    + "\n\nReview history:\n" + application.history().stream()
                    .map(event -> event.status().label() + " — " + event.timestamp()
                            + " — " + event.note())
                    .reduce((first, second) -> first + "\n" + second).orElse(""));
            boolean pending = application.status() == MembershipApplication.Status.SUBMITTED;
            approve.setEnabled(pending);
            reject.setEnabled(pending);
            resume.setEnabled(true);
        };
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                selectionChanged.run();
            }
        });
        resume.addActionListener(event -> {
            MembershipApplication application = selected(table, entries);
            if (application == null) {
                return;
            }
            try {
                java.nio.file.Path file = applications.resumePath(application);
                if (!java.nio.file.Files.isRegularFile(file)) {
                    throw new IOException("The uploaded resume file is missing.");
                }
                if (!Desktop.isDesktopSupported()) {
                    throw new IOException("Opening files is not supported on this system.");
                }
                Desktop.getDesktop().open(file.toFile());
            } catch (IOException | UnsupportedOperationException exception) {
                showError(page, "Could not open resume: " + exception.getMessage());
            }
        });
        approve.addActionListener(event -> {
            MembershipApplication application = selected(table, entries);
            if (application == null) {
                return;
            }
            int answer = JOptionPane.showConfirmDialog(page,
                    "Approve " + application.fullName() + "'s Member application?",
                    "Approve application", JOptionPane.YES_NO_OPTION);
            if (answer != JOptionPane.YES_OPTION) {
                return;
            }
            try {
                String activationCode = applications.approve(application.reference());
                JOptionPane.showMessageDialog(page,
                        "Application approved.\n\nOne-time activation code:\n" + activationCode
                                + "\n\nCopy this code and provide it securely to the applicant. "
                                + "It will not be shown again.",
                        "Membership approved", JOptionPane.INFORMATION_MESSAGE);
                onChanged.run();
            } catch (IOException | IllegalArgumentException | SecurityException exception) {
                showError(page, exception.getMessage());
            }
        });
        reject.addActionListener(event -> {
            MembershipApplication application = selected(table, entries);
            if (application == null) {
                return;
            }
            String reason = JOptionPane.showInputDialog(page,
                    "Enter a short decision note for the applicant:", "Reject application",
                    JOptionPane.QUESTION_MESSAGE);
            if (reason == null) {
                return;
            }
            try {
                applications.reject(application.reference(), reason);
                onChanged.run();
            } catch (IOException | IllegalArgumentException | SecurityException exception) {
                showError(page, exception.getMessage());
            }
        });

        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setOpaque(false);
        content.add(new JScrollPane(table), BorderLayout.CENTER);
        content.add(details, BorderLayout.SOUTH);
        page.add(content, BorderLayout.CENTER);
        return page;
    }

    private static MembershipApplication selected(JTable table,
                                                  List<MembershipApplication> entries) {
        int row = table.getSelectedRow();
        return row < 0 ? null : entries.get(table.convertRowIndexToModel(row));
    }

    private static void showError(JPanel parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Application action failed",
                JOptionPane.ERROR_MESSAGE);
    }
}
