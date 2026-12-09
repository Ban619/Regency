import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

public final class gm_ui {
    private gm_ui() {}

    public static JPanel create(GuestRequestService requests) {
        return create(requests, null);
    }

    public static JPanel create(GuestRequestService requests, String initialReference) {
        JPanel page = UiComponents.pageContainer();
        page.add(UiComponents.sectionHeading("Monitor a request",
                "Enter the tracking code you received to see the latest status and update history."),
                BorderLayout.NORTH);

        JPanel lookup = UiComponents.card(new BorderLayout(10, 0));
        lookup.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.LINE),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)));
        JTextField reference = new JTextField();
        reference.setToolTipText("Example: GA-0123456789ABCDEF");
        JButton search = UiComponents.primaryButton("Find request");
        JPanel lookupRow = new JPanel(new BorderLayout(10, 0));
        lookupRow.setOpaque(false);
        lookupRow.add(reference, BorderLayout.CENTER);
        lookupRow.add(search, BorderLayout.EAST);
        lookup.add(UiComponents.fieldLabel("Tracking code"), BorderLayout.WEST);
        lookup.add(lookupRow, BorderLayout.CENTER);

        JPanel result = UiComponents.card(new BorderLayout(0, 12));
        result.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.LINE),
                BorderFactory.createEmptyBorder(18, 20, 18, 20)));
        JLabel title = new JLabel("Your request progress will appear here");
        title.setFont(UiTheme.BODY_BOLD);
        title.setForeground(UiTheme.INK);
        result.add(title, BorderLayout.NORTH);
        JTextArea content = new JTextArea();
        content.setEditable(false);
        content.setOpaque(false);
        content.setFont(UiTheme.BODY);
        content.setForeground(UiTheme.INK);
        content.setLineWrap(true);
        content.setWrapStyleWord(true);
        result.add(new JScrollPane(content), BorderLayout.CENTER);

        Runnable searchRequest = () -> {
            PublicServiceRequest request = requests.findByReference(reference.getText());
            if (request == null) {
                title.setText("Request not found");
                content.setText("Check the tracking code and try again. The code is shown in the "
                        + "submission confirmation.");
                return;
            }
            title.setText(request.type().label() + "  |  " + request.status().label()
                    + "  |  " + request.reference());
            content.setText(formatRequest(request));
            content.setCaretPosition(0);
        };
        search.addActionListener(event -> searchRequest.run());
        reference.addActionListener(event -> searchRequest.run());

        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);
        center.add(lookup, BorderLayout.NORTH);
        center.add(result, BorderLayout.CENTER);
        page.add(center, BorderLayout.CENTER);
        if (initialReference != null && !initialReference.isBlank()) {
            reference.setText(initialReference);
            searchRequest.run();
        }
        return page;
    }

    private static String formatRequest(PublicServiceRequest request) {
        StringBuilder text = new StringBuilder();
        text.append("Applicant: ").append(request.applicantName()).append('\n');
        text.append("Submitted: ")
                .append(new PublicServiceRequest.StatusEvent(PublicServiceRequest.Status.SUBMITTED,
                        request.submittedAt(), "").displayTimestamp()).append('\n');
        text.append("Details: ").append(request.details()).append("\n\n");
        text.append("Progress\n");
        for (PublicServiceRequest.StatusEvent event : request.history()) {
            text.append("  ").append(event.status().label())
                    .append("  ·  ").append(event.displayTimestamp())
                    .append("\n     ").append(event.note()).append('\n');
        }
        text.append("\nNext step: ");
        if (request.status() == PublicServiceRequest.Status.COMPLETED
                || request.status() == PublicServiceRequest.Status.REJECTED) {
            text.append("This request is closed.");
        } else {
            text.append("The agency will update this status as the request is reviewed.");
        }
        return text.toString();
    }
}
