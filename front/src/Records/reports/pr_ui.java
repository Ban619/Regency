import java.awt.BorderLayout;
import java.awt.Dimension;
import java.io.IOException;
import java.util.List;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;

public final class pr_ui {
    private pr_ui() {}

    public static JPanel create(PublicReportService reports, Runnable onChanged) {
        JPanel page = UiComponents.pageContainer();
        page.add(UiComponents.sectionHeading("Citizen-submitted reports",
            "Review public reports and record follow-up for Citizen submissions."),
                BorderLayout.NORTH);
        List<PublicReport> entries = reports.allReports();
        Object[][] rows = entries.stream().map(report -> new Object[]{
                report.reference(), report.title(), report.category(), report.location(),
                report.status().label(), report.history().get(0).timestamp()
        }).toArray(Object[][]::new);
        JTable table = UiComponents.table(new String[]{
                "REFERENCE", "TITLE", "CATEGORY", "LOCATION / AGENCY", "STATUS", "SUBMITTED"}, rows);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JPanel detailsCard = UiComponents.card(new BorderLayout(0, 10));
        detailsCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createLineBorder(UiTheme.LINE),
                javax.swing.BorderFactory.createEmptyBorder(14, 16, 14, 16)));
        JLabel heading = new JLabel("Select a report to review");
        heading.setFont(UiTheme.BODY_BOLD);
        JTextArea details = new JTextArea();
        details.setEditable(false);
        details.setOpaque(false);
        details.setLineWrap(true);
        details.setWrapStyleWord(true);
        details.setFont(UiTheme.BODY);

        JComboBox<PublicReport.Status> status = new JComboBox<>();
        JTextField note = new JTextField();
        JPanel updateFields = new JPanel(new java.awt.GridLayout(0, 2, 10, 8));
        updateFields.setOpaque(false);
        updateFields.add(UiComponents.fieldLabel("Set status"));
        updateFields.add(status);
        updateFields.add(UiComponents.fieldLabel("Member note"));
        updateFields.add(note);
        javax.swing.JButton update = UiComponents.primaryButton("Save update");
        update.setEnabled(false);
        JPanel controls = new JPanel(new BorderLayout(10, 0));
        controls.setOpaque(false);
        controls.add(updateFields, BorderLayout.CENTER);
        controls.add(update, BorderLayout.EAST);
        detailsCard.add(heading, BorderLayout.NORTH);
        detailsCard.add(new JScrollPane(details), BorderLayout.CENTER);
        detailsCard.add(controls, BorderLayout.SOUTH);
        detailsCard.setPreferredSize(new Dimension(0, 230));

        table.getSelectionModel().addListSelectionListener(event -> {
            if (event.getValueIsAdjusting() || table.getSelectedRow() < 0) {
                return;
            }
            PublicReport report = entries.get(table.convertRowIndexToModel(table.getSelectedRow()));
            heading.setText(report.title() + "  |  " + report.reference()
                    + "  |  " + report.status().label());
            details.setText("Category: " + report.category()
                    + "\nLocation / agency: " + report.location()
                    + "\nContact: " + (report.contact().isBlank() ? "Not provided" : report.contact())
                        + "\nSubmitted by: " + (report.submittedBy().equalsIgnoreCase("Guest")
                            ? "Citizen" : report.submittedBy())
                    + "\n\nDetails:\n" + report.details()
                    + "\n\nHistory:\n" + report.history().stream()
                    .map(item -> item.status().label() + " — " + item.timestamp()
                            + " — " + item.note())
                    .reduce((first, second) -> first + "\n" + second).orElse(""));
            List<PublicReport.Status> next = switch (report.status()) {
                case SUBMITTED -> List.of(PublicReport.Status.UNDER_REVIEW, PublicReport.Status.CLOSED);
                case UNDER_REVIEW -> List.of(PublicReport.Status.RESOLVED, PublicReport.Status.CLOSED);
                case RESOLVED, CLOSED -> List.of();
            };
            status.setModel(new DefaultComboBoxModel<>(next.toArray(PublicReport.Status[]::new)));
            update.setEnabled(!next.isEmpty());
        });
        update.addActionListener(event -> {
            int row = table.getSelectedRow();
            if (row < 0) {
                return;
            }
            PublicReport report = entries.get(table.convertRowIndexToModel(row));
            try {
                reports.updateStatus(report.reference(),
                        (PublicReport.Status) status.getSelectedItem(), note.getText());
                onChanged.run();
            } catch (IllegalArgumentException | SecurityException exception) {
                JOptionPane.showMessageDialog(page, exception.getMessage(),
                        "Report not updated", JOptionPane.ERROR_MESSAGE);
            } catch (IOException exception) {
                JOptionPane.showMessageDialog(page,
                        "The report update could not be saved: " + exception.getMessage(),
                        "Report not updated", JOptionPane.ERROR_MESSAGE);
            }
        });

        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setOpaque(false);
        content.add(new JScrollPane(table), BorderLayout.CENTER);
        content.add(detailsCard, BorderLayout.SOUTH);
        page.add(content, BorderLayout.CENTER);
        return page;
    }
}
