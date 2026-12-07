import java.awt.BorderLayout;
import javax.swing.JComboBox;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;

public final class sq_ui {
    private sq_ui() {}

    public static JPanel create(PortalData data, RbacService accessControl, Runnable onChanged) {
        JPanel page = UiComponents.pageContainer();
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(UiComponents.sectionHeading("Service request queue",
                "Track requests through open, in-progress, and resolved statuses"), BorderLayout.WEST);
        if (accessControl.hasPermission(Permission.CREATE_SERVICE_REQUESTS)) {
            JButton create = new JButton("+  New request");
            create.setFont(UiTheme.BODY_BOLD);
            create.setRolloverEnabled(true);
            create.addActionListener(event -> createRequest(data, onChanged, accessControl));
            header.add(create, BorderLayout.EAST);
        }
        page.add(header, BorderLayout.NORTH);

        Object[][] rows = data.serviceRequests().stream().map(request -> new Object[]{
                request.ticket(), request.citizenId(), request.service(), request.priority(),
                request.status(), request.description()
        }).toArray(Object[][]::new);
        JTable table = UiComponents.table(new String[]{
                "TICKET", "SAMPLE CITIZEN", "SERVICE", "PRIORITY", "STATUS", "DESCRIPTION"}, rows);
        table.setRowHeight(48);
        page.add(new JScrollPane(table), BorderLayout.CENTER);
        return page;
    }

    private static void createRequest(PortalData data, Runnable onChanged, RbacService accessControl) {
        accessControl.requirePermission(Permission.CREATE_SERVICE_REQUESTS);
        JComboBox<String> citizen = new JComboBox<>(data.citizenRecords().stream()
                .map(record -> record.recordId() + " — " + record.fullName()).toArray(String[]::new));
        JComboBox<String> service = new JComboBox<>(new String[]{
                "Certified copy request", "Record correction inquiry", "Appointment assistance",
                "Document verification inquiry", "General registry question"});
        JComboBox<String> priority = new JComboBox<>(new String[]{"NORMAL", "HIGH"});
        JTextArea description = new JTextArea(4, 24);
        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        JPanel form = new JPanel(new java.awt.GridLayout(0, 2, 10, 12));
        form.add(UiComponents.fieldLabel("Sample citizen"));
        form.add(citizen);
        form.add(UiComponents.fieldLabel("Service"));
        form.add(service);
        form.add(UiComponents.fieldLabel("Priority"));
        form.add(priority);
        form.add(UiComponents.fieldLabel("Description"));
        form.add(new JScrollPane(description));
        int result = JOptionPane.showConfirmDialog(null, form, "Create service request",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }
        if (description.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(null, "Enter a short description for this request.",
                    "Description required", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String selectedCitizen = (String) citizen.getSelectedItem();
        String citizenId = selectedCitizen.substring(0, selectedCitizen.indexOf(" — "));
        data.createServiceRequest(citizenId, (String) service.getSelectedItem(),
                description.getText().trim(), (String) priority.getSelectedItem());
        onChanged.run();
    }
}
