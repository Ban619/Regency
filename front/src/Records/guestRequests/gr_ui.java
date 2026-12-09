import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.io.IOException;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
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

        public static JPanel create(GuestRequestService requests, boolean canProcess, Runnable onChanged,
                Predicate<PublicServiceRequest> canScheduleAppointment,
                Consumer<PublicServiceRequest> onScheduleAppointment,
                Consumer<PublicServiceRequest> onUploadDocument) {
        JPanel page = UiComponents.pageContainer();
        page.add(UiComponents.sectionHeading("Request review",
                "Review public submissions and monitor or update their service workflow status."),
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
        JPanel linkedActions = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));
        linkedActions.setOpaque(false);
        JButton scheduleAppointment = onScheduleAppointment == null
                ? null : UiComponents.secondaryButton("Schedule appointment");
        JButton uploadDocument = onUploadDocument == null
                ? null : UiComponents.creationButton("+  Upload supporting document");
        if (scheduleAppointment != null) {
            scheduleAppointment.setEnabled(false);
            linkedActions.add(scheduleAppointment);
            scheduleAppointment.addActionListener(event -> {
                PublicServiceRequest request = selectedRequest(table, allRequests);
                if (request != null) {
                    onScheduleAppointment.accept(request);
                }
            });
        }
        if (uploadDocument != null) {
            uploadDocument.setEnabled(false);
            linkedActions.add(uploadDocument);
            uploadDocument.addActionListener(event -> {
                PublicServiceRequest request = selectedRequest(table, allRequests);
                if (request != null) {
                    onUploadDocument.accept(request);
                }
            });
        }

        Runnable populateSelected = () -> {
            int row = table.getSelectedRow();
            if (row < 0) {
                selected.setText("Select a request to review");
                summary.setText("");
                update.setEnabled(false);
                if (scheduleAppointment != null) {
                    scheduleAppointment.setEnabled(false);
                }
                if (uploadDocument != null) {
                    uploadDocument.setEnabled(false);
                }
                return;
            }
            PublicServiceRequest request = selectedRequest(table, allRequests);
            if (request == null) {
                return;
            }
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
            if (scheduleAppointment != null) {
                scheduleAppointment.setEnabled(canScheduleAppointment.test(request));
            }
            if (uploadDocument != null) {
                uploadDocument.setEnabled(true);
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
        JPanel reviewActions = new JPanel(new BorderLayout(0, 8));
        reviewActions.setOpaque(false);
        if (linkedActions.getComponentCount() > 0) {
            reviewActions.add(linkedActions, BorderLayout.NORTH);
        }
        if (canProcess) {
            updateFields.add(UiComponents.fieldLabel("Move to"));
            updateFields.add(nextStatus);
            updateFields.add(UiComponents.fieldLabel("Update note"));
            updateFields.add(note);
            JPanel statusActions = new JPanel(new BorderLayout(8, 0));
            statusActions.setOpaque(false);
            statusActions.add(updateFields, BorderLayout.CENTER);
            statusActions.add(update, BorderLayout.EAST);
            reviewActions.add(statusActions, BorderLayout.SOUTH);
        } else if (linkedActions.getComponentCount() > 0) {
            reviewActions.add(linkedActions, BorderLayout.CENTER);
        }
        if (reviewActions.getComponentCount() > 0) {
            controls.add(reviewActions, BorderLayout.CENTER);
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

    private static PublicServiceRequest selectedRequest(JTable table,
            List<PublicServiceRequest> requests) {
        int row = table.getSelectedRow();
        if (row < 0) {
            return null;
        }
        int modelRow = table.convertRowIndexToModel(row);
        return modelRow < requests.size() ? requests.get(modelRow) : null;
    }

}
