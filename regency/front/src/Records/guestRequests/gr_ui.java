import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.io.IOException;
import java.util.List;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;

public final class gr_ui {
    private gr_ui() {}

    public static JPanel create(GuestRequestService requests, boolean canProcess, Runnable onChanged) {
        JPanel page = UiComponents.pageContainer();
        page.add(UiComponents.sectionHeading(canProcess ? "Request review" : "Request monitoring",
                canProcess
                        ? "Review public submissions and move them through the service workflow."
                        : "Monitor Guest public-service submissions and their current status."),
                BorderLayout.NORTH);
        List<PublicServiceRequest> allRequests = requests.allRequests();
        Object[][] rows = allRequests.stream().map(request -> new Object[]{
                request.reference(), request.type().label(), request.applicantName(),
                request.status().label(), request.history().get(0).displayTimestamp()
        }).toArray(Object[][]::new);
        JTable table = UiComponents.table(new String[]{
                "TRACKING CODE", "REQUEST", "APPLICANT", "STATUS", "SUBMITTED"}, rows);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JPanel details = UiComponents.card(new BorderLayout(12, 8));
        details.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createLineBorder(UiTheme.LINE),
                javax.swing.BorderFactory.createEmptyBorder(14, 16, 14, 16)));
        JLabel selected = new JLabel("Select a request to review");
        selected.setFont(UiTheme.BODY_BOLD);
        JTextArea summary = new JTextArea();
        summary.setEditable(false);
        summary.setOpaque(false);
        summary.setFont(UiTheme.SMALL);
        summary.setLineWrap(true);
        summary.setWrapStyleWord(true);
        JComboBox<PublicServiceRequest.Status> nextStatus = new JComboBox<>();
        JTextField note = new JTextField();
        JPanel updateFields = new JPanel(new GridLayout(0, 2, 10, 8));
        updateFields.setOpaque(false);
        JButton update = UiComponents.primaryButton("Save status update");
        update.setEnabled(false);

        Runnable populateSelected = () -> {
            int row = table.getSelectedRow();
            if (row < 0 || row >= allRequests.size()) {
                return;
            }
            PublicServiceRequest request = allRequests.get(table.convertRowIndexToModel(row));
            selected.setText(request.type().label() + "  |  " + request.reference());
            summary.setText("Applicant: " + request.applicantName()
                    + "\nContact: " + request.contact()
                    + "\nSubmitted by: " + request.submittedBy()
                    + "\nDetails: " + request.details());
            if (canProcess) {
                List<PublicServiceRequest.Status> next = GuestRequestService.allowedNextStatuses(request);
                nextStatus.setModel(new DefaultComboBoxModel<>(next.toArray(
                        PublicServiceRequest.Status[]::new)));
                update.setEnabled(!next.isEmpty());
            }
        };
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                populateSelected.run();
            }
        });
        update.addActionListener(event -> {
            int row = table.getSelectedRow();
            if (row < 0) {
                return;
            }
            PublicServiceRequest request = allRequests.get(table.convertRowIndexToModel(row));
            try {
                requests.updateStatus(request.reference(),
                        (PublicServiceRequest.Status) nextStatus.getSelectedItem(), note.getText());
                onChanged.run();
            } catch (IllegalArgumentException | SecurityException exception) {
                JOptionPane.showMessageDialog(page, exception.getMessage(),
                        "Status not updated", JOptionPane.ERROR_MESSAGE);
            } catch (IOException exception) {
                JOptionPane.showMessageDialog(page,
                        "The status could not be saved: " + exception.getMessage(),
                        "Status not updated", JOptionPane.ERROR_MESSAGE);
            }
        });

        JPanel controls = new JPanel(new BorderLayout(0, 9));
        controls.setOpaque(false);
        if (canProcess) {
            updateFields.add(UiComponents.fieldLabel("Move to"));
            updateFields.add(nextStatus);
            updateFields.add(UiComponents.fieldLabel("Update note"));
            updateFields.add(note);
            controls.add(updateFields, BorderLayout.CENTER);
            controls.add(update, BorderLayout.EAST);
        }
        details.add(selected, BorderLayout.NORTH);
        details.add(new JScrollPane(summary), BorderLayout.CENTER);
        details.add(controls, BorderLayout.SOUTH);
        details.setPreferredSize(new Dimension(0, 200));

        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setOpaque(false);
        content.add(new JScrollPane(table), BorderLayout.CENTER);
        content.add(details, BorderLayout.SOUTH);
        page.add(content, BorderLayout.CENTER);
        return page;
    }

}
