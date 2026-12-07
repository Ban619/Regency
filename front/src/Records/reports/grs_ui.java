import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.IOException;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

public final class grs_ui {
    private grs_ui() {}

    public static JPanel create(PublicReportService reports, String guestName, Runnable onSubmitted) {
        JPanel page = UiComponents.pageContainer();
        page.add(UiComponents.sectionHeading("Submit a report",
                "Tell the agency about an issue, service problem, safety concern, suggestion, or other matter."),
                BorderLayout.NORTH);
        JPanel card = UiComponents.card(new BorderLayout(0, 14));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.LINE),
                BorderFactory.createEmptyBorder(18, 22, 18, 22)));
        JPanel fields = new JPanel(new GridLayout(0, 2, 12, 12));
        fields.setOpaque(false);
        JTextField title = new JTextField();
        JComboBox<String> category = new JComboBox<>(PublicReportService.categories().toArray(String[]::new));
        JTextField location = new JTextField();
        JTextField contact = new JTextField();
        JTextArea details = new JTextArea(7, 30);
        details.setLineWrap(true);
        details.setWrapStyleWord(true);
        fields.add(label("Report title"));
        fields.add(title);
        fields.add(label("What is this report about?"));
        fields.add(category);
        fields.add(label("Location or agency"));
        fields.add(location);
        fields.add(label("Contact information (optional)"));
        fields.add(contact);
        fields.add(label("Describe the issue or report"));
        fields.add(new JScrollPane(details));

        javax.swing.JButton submit = UiComponents.primaryButton("Submit report");
        submit.setFont(new Font("Segoe UI", Font.BOLD, 18));
        submit.setPreferredSize(new java.awt.Dimension(190, 48));
        submit.addActionListener(event -> {
            try {
                PublicReport report = reports.submit(title.getText(),
                        (String) category.getSelectedItem(), location.getText(),
                        details.getText(), contact.getText(), guestName);
                JOptionPane.showMessageDialog(page,
                        "Your report was sent to the Member review queue.\n\nReference: "
                                + report.reference(),
                        "Report submitted", JOptionPane.INFORMATION_MESSAGE);
                title.setText("");
                location.setText("");
                contact.setText("");
                details.setText("");
                onSubmitted.run();
            } catch (IllegalArgumentException | SecurityException exception) {
                showError(page, exception.getMessage());
            } catch (IOException exception) {
                showError(page, "The report could not be saved: " + exception.getMessage());
            }
        });

        JLabel note = new JLabel("Reports are received and processed by Members.");
        note.setFont(UiTheme.SMALL);
        note.setForeground(UiTheme.MUTED);
        note.setHorizontalAlignment(SwingConstants.CENTER);
        JPanel actions = new JPanel(new BorderLayout(12, 0));
        actions.setOpaque(false);
        actions.add(note, BorderLayout.CENTER);
        actions.add(submit, BorderLayout.EAST);
        card.add(fields, BorderLayout.CENTER);
        card.add(actions, BorderLayout.SOUTH);
        page.add(card, BorderLayout.CENTER);
        return page;
    }

    private static JLabel label(String text) {
        JLabel label = UiComponents.fieldLabel(text);
        label.setHorizontalAlignment(SwingConstants.CENTER);
        return label;
    }

    private static void showError(JPanel parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Report not submitted",
                JOptionPane.ERROR_MESSAGE);
    }
}
