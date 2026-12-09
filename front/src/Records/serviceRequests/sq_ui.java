import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JComboBox;
import javax.swing.JButton;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;

public final class sq_ui {
    private sq_ui() {}

    public static JPanel create(PortalData data, RbacService accessControl, Runnable onChanged) {
        JPanel page = UiComponents.pageContainer();
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        if (accessControl.hasPermission(Permission.CREATE_SERVICE_REQUESTS)) {
            JButton create = UiComponents.creationButton("+  New request");
            create.addActionListener(event -> createRequest(data, onChanged, accessControl));
            header.add(create, BorderLayout.EAST);
        }
        page.add(header, BorderLayout.NORTH);

        Map<String, String> citizenSurnames = new HashMap<>();
        for (CitizenRecord citizen : data.citizenRecords()) {
            citizenSurnames.put(citizen.recordId(), surname(citizen.fullName()));
        }
        Object[][] rows = data.serviceRequests().stream().map(request -> new Object[]{
                request.ticket(), citizenSurnames.getOrDefault(request.citizenId(), "Unknown citizen"),
                request.service(), request.priority(), request.status(), request.description()
        }).toArray(Object[][]::new);
        JTable table = UiComponents.table(new String[]{
                "TICKET", "CITIZEN", "SERVICE", "PRIORITY", "STATUS", "DESCRIPTION"}, rows);
        table.setRowHeight(48);
                table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        page.add(new JScrollPane(table), BorderLayout.CENTER);
                if (accessControl.hasPermission(Permission.UPDATE_SERVICE_REQUESTS)) {
                        JComboBox<String> status = new JComboBox<>(new String[]{"OPEN", "IN PROGRESS", "RESOLVED"});
                        JButton update = UiComponents.primaryButton("Update status");
                        update.setEnabled(false);
                        table.getSelectionModel().addListSelectionListener(event -> {
                                if (event.getValueIsAdjusting()) {
                                        return;
                                }
                                int selectedRow = table.getSelectedRow();
                                update.setEnabled(selectedRow >= 0);
                                if (selectedRow >= 0) {
                                        int modelRow = table.convertRowIndexToModel(selectedRow);
                                        status.setSelectedItem(data.serviceRequests().get(modelRow).status());
                                }
                        });
                        update.addActionListener(event -> {
                                int selectedRow = table.getSelectedRow();
                                if (selectedRow < 0) {
                                        return;
                                }
                                int modelRow = table.convertRowIndexToModel(selectedRow);
                                data.updateServiceRequest(data.serviceRequests().get(modelRow),
                                                (String) status.getSelectedItem());
                                onChanged.run();
                        });
                        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
                        actions.setOpaque(false);
                        actions.add(new JLabel("Status"));
                        actions.add(status);
                        actions.add(update);
                        page.add(actions, BorderLayout.SOUTH);
                }
        return page;
    }

    private static void createRequest(PortalData data, Runnable onChanged, RbacService accessControl) {
        accessControl.requirePermission(Permission.CREATE_SERVICE_REQUESTS);
        List<CitizenRecord> citizens = data.citizenRecords();
        JComboBox<CitizenRecord> citizen = new JComboBox<>(citizens.toArray(CitizenRecord[]::new));
        citizen.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof CitizenRecord record) {
                    setText(surname(record.fullName()));
                }
                return this;
            }
        });
        JComboBox<String> service = new JComboBox<>(new String[]{
                "Certified copy request", "Record correction inquiry", "Appointment assistance",
                "Document verification inquiry", "General registry question"});
        JComboBox<String> priority = new JComboBox<>(new String[]{"NORMAL", "HIGH"});
        JTextArea description = new JTextArea(4, 24);
        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        JPanel form = new JPanel(new java.awt.GridLayout(0, 2, 10, 12));
        form.add(UiComponents.fieldLabel("Citizen"));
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
        CitizenRecord selectedCitizen = (CitizenRecord) citizen.getSelectedItem();
        if (selectedCitizen == null) {
            JOptionPane.showMessageDialog(null, "Select a citizen for this request.",
                    "Citizen required", JOptionPane.WARNING_MESSAGE);
            return;
        }
        data.createServiceRequest(selectedCitizen.recordId(), (String) service.getSelectedItem(),
                description.getText().trim(), (String) priority.getSelectedItem());
        onChanged.run();
    }

    private static String surname(String fullName) {
        String[] parts = fullName.trim().split("\\s+");
        int surnameIndex = parts.length - 1;
        if (surnameIndex > 0 && parts[surnameIndex].matches("\\d+")) {
            surnameIndex--;
        }
        return parts[surnameIndex];
    }
}
