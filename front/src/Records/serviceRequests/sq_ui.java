import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.FlowLayout;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.awt.Window;
import javax.swing.JComboBox;
import javax.swing.JButton;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.JTabbedPane;
import javax.swing.ListSelectionModel;

public final class sq_ui {
    private sq_ui() {}

    public static JPanel create(PortalData data, RbacService accessControl, Runnable onChanged) {
        return createMemberQueue(data, null, "", accessControl, page -> onChanged.run());
        }

        public static JPanel create(PortalData data, LocalDocumentService documents, String username,
                        RbacService accessControl, Consumer<String> onNavigate) {
        return create(data, documents, username, null, accessControl, onNavigate);
    }

    public static JPanel create(PortalData data, LocalDocumentService documents, String username,
            GuestRequestService citizenRequests, RbacService accessControl,
            Consumer<String> onNavigate) {
        if (citizenRequests == null || !accessControl.hasPermission(Permission.VIEW_GUEST_REQUEST_QUEUE)) {
            return createMemberQueue(data, documents, username, accessControl, onNavigate);
        }
        JPanel page = UiComponents.pageContainer();
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Service requests", createMemberQueue(
                data, documents, username, accessControl, onNavigate));
        JPanel citizenInbox = gr_ui.create(citizenRequests,
                accessControl.hasPermission(Permission.PROCESS_GUEST_REQUESTS),
                () -> onNavigate.accept("Service requests"),
                request -> data.appointments().stream().noneMatch(appointment ->
                        request.reference().equals(appointment.requestReference())
                                && !appointment.isCancelled()),
                accessControl.hasPermission(Permission.BOOK_APPOINTMENTS)
                        ? request -> ap_ui.scheduleForRequest(data,
                                () -> onNavigate.accept("Appointments"), accessControl, request)
                        : null,
                accessControl.hasPermission(Permission.MANAGE_DOCUMENTS)
                        ? request -> dc_ui.uploadDocumentForRequest(page, documents,
                                username, request.applicantName(), request.reference(),
                                () -> onNavigate.accept("Documents"))
                        : null);
        tabs.addTab("Citizen submissions", citizenInbox);
        page.add(tabs, BorderLayout.CENTER);
        return page;
    }

    private static JPanel createMemberQueue(PortalData data, LocalDocumentService documents,
            String username, RbacService accessControl, Consumer<String> onNavigate) {
        JPanel page = UiComponents.pageContainer();
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        if (accessControl.hasPermission(Permission.CREATE_SERVICE_REQUESTS)) {
            JButton create = UiComponents.creationButton("+  New request");
                            create.addActionListener(event -> createRequest(data, page,
                                    () -> onNavigate.accept("Service requests"), accessControl));
            header.add(create, BorderLayout.EAST);
        }
        page.add(header, BorderLayout.NORTH);

        Map<String, String> citizenSurnames = new HashMap<>();
                Map<String, String> citizenNames = new HashMap<>();
        for (CitizenRecord citizen : data.citizenRecords()) {
            citizenSurnames.put(citizen.recordId(), surname(citizen.fullName()));
                        citizenNames.put(citizen.recordId(), citizen.fullName());
        }
                List<ServiceRequest> requests = data.serviceRequests();
                Object[][] rows = requests.stream().map(request -> new Object[]{
                request.ticket(), citizenSurnames.getOrDefault(request.citizenId(), "Unknown citizen"),
                request.service(), request.priority(), request.status(), request.description()
        }).toArray(Object[][]::new);
        JTable table = UiComponents.table(new String[]{
                "TICKET", "CITIZEN", "SERVICE", "PRIORITY", "STATUS", "DESCRIPTION"}, rows);
        table.setRowHeight(48);
                table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        page.add(new JScrollPane(table), BorderLayout.CENTER);

                JComboBox<String> status = new JComboBox<>(new String[]{"OPEN", "IN PROGRESS", "RESOLVED"});
                JButton update = UiComponents.primaryButton("Update status");
                update.setEnabled(false);
                boolean canUpload = documents != null
                                && accessControl.hasPermission(Permission.MANAGE_DOCUMENTS);
                boolean canSchedule = documents != null
                                && accessControl.hasPermission(Permission.BOOK_APPOINTMENTS);
                JButton upload = UiComponents.secondaryButton("Upload requirements");
                upload.setEnabled(false);
                upload.setVisible(canUpload);
                JButton schedule = UiComponents.secondaryButton("Schedule collection");
                schedule.setEnabled(false);
                schedule.setVisible(canSchedule);

                table.getSelectionModel().addListSelectionListener(event -> {
                        if (event.getValueIsAdjusting()) {
                                return;
                        }
                        ServiceRequest request = selectedRequest(table, requests);
                        update.setEnabled(request != null
                                        && accessControl.hasPermission(Permission.UPDATE_SERVICE_REQUESTS));
                        upload.setEnabled(request != null && canUpload
                                        && !request.status().equals("RESOLVED"));
                        if (request == null) {
                                schedule.setEnabled(false);
                                return;
                        }
                        status.setSelectedItem(request.status());
                        boolean documentUploaded = hasLinkedDocument(documents, request.ticket());
                        boolean appointmentScheduled = data.appointments().stream()
                                        .anyMatch(appointment -> request.ticket().equals(appointment.requestReference())
                                                        && !appointment.isCancelled());
                        schedule.setEnabled(canSchedule && documentUploaded && !appointmentScheduled);
                });
                update.addActionListener(event -> {
                        ServiceRequest request = selectedRequest(table, requests);
                        if (request != null) {
                                data.updateServiceRequest(request, (String) status.getSelectedItem());
                                onNavigate.accept("Service requests");
                        }
                });
                upload.addActionListener(event -> {
                        ServiceRequest request = selectedRequest(table, requests);
                        if (request == null) {
                                return;
                        }
                        String applicant = citizenNames.getOrDefault(request.citizenId(), "Unknown citizen");
                        dc_ui.uploadDocumentForRequest(page, documents, username, applicant,
                                        request.ticket(), () -> onNavigate.accept("Documents"));
                });
                schedule.addActionListener(event -> {
                        ServiceRequest request = selectedRequest(table, requests);
                        if (request == null || !hasLinkedDocument(documents, request.ticket())) {
                                return;
                        }
                        String applicant = citizenNames.getOrDefault(request.citizenId(), "Unknown citizen");
                        ap_ui.scheduleForServiceRequest(data, () -> onNavigate.accept("Appointments"),
                                        accessControl, request, applicant);
                });

                JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
                actions.setOpaque(false);
                if (canUpload) actions.add(upload);
                if (canSchedule) actions.add(schedule);
                if (accessControl.hasPermission(Permission.UPDATE_SERVICE_REQUESTS)) {
                        actions.add(new JLabel("Status"));
                        actions.add(status);
                        actions.add(update);
                }
                if (actions.getComponentCount() > 0) {
                        page.add(actions, BorderLayout.SOUTH);
                }
        return page;
    }

        private static ServiceRequest selectedRequest(JTable table, List<ServiceRequest> requests) {
                int selectedRow = table.getSelectedRow();
                if (selectedRow < 0) {
                        return null;
                }
                int modelRow = table.convertRowIndexToModel(selectedRow);
                return modelRow >= 0 && modelRow < requests.size() ? requests.get(modelRow) : null;
        }

        private static boolean hasLinkedDocument(LocalDocumentService documents, String ticket) {
                return documents != null && documents.documents().stream()
                                .anyMatch(document -> ticket.equals(document.caseReference()));
        }

    private static void createRequest(PortalData data, JPanel parent, Runnable onChanged,
            RbacService accessControl) {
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
                JTextArea description = new JTextArea(5, 28);
        description.setLineWrap(true);
        description.setWrapStyleWord(true);
                description.setFont(UiTheme.BODY);
                description.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                                javax.swing.BorderFactory.createLineBorder(UiTheme.LINE),
                                javax.swing.BorderFactory.createEmptyBorder(8, 10, 8, 10)));

                Window owner = SwingUtilities.getWindowAncestor(parent);
                JDialog dialog = new JDialog(owner, "New service request", Dialog.ModalityType.APPLICATION_MODAL);
                dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
                JPanel content = new JPanel(new BorderLayout(0, 16));
                content.setBackground(UiTheme.CANVAS);
                content.setBorder(javax.swing.BorderFactory.createEmptyBorder(20, 22, 18, 22));

                JPanel heading = new JPanel();
                heading.setOpaque(false);
                heading.setLayout(new javax.swing.BoxLayout(heading, javax.swing.BoxLayout.Y_AXIS));
                JLabel title = new JLabel("New Service Request");
                title.setFont(UiTheme.TITLE);
                title.setForeground(UiTheme.INK);
                JLabel subtitle = new JLabel("Create a registry-service ticket for a citizen.");
                subtitle.setFont(UiTheme.SMALL);
                subtitle.setForeground(UiTheme.MUTED);
                heading.add(title);
                heading.add(javax.swing.Box.createVerticalStrut(3));
                heading.add(subtitle);

                JPanel fields = new JPanel(new java.awt.GridLayout(0, 2, 12, 12));
                fields.setOpaque(false);
                fields.add(fieldGroup("Citizen", citizen));
                fields.add(fieldGroup("Service", service));
                fields.add(fieldGroup("Priority", priority));
                fields.add(new JPanel());
                JPanel descriptionField = fieldGroup("Request details", new JScrollPane(description));
                JPanel body = new JPanel(new BorderLayout(0, 14));
                body.setOpaque(false);
                body.add(fields, BorderLayout.NORTH);
                body.add(descriptionField, BorderLayout.CENTER);

                JLabel validation = new JLabel(" ");
                validation.setFont(UiTheme.SMALL);
                validation.setForeground(new Color(175, 58, 58));
                JButton cancel = UiComponents.secondaryButton("Cancel");
                JButton submit = UiComponents.primaryButton("Create request");
                JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
                buttons.setOpaque(false);
                buttons.add(cancel);
                buttons.add(submit);
                JPanel footer = new JPanel(new BorderLayout(8, 0));
                footer.setOpaque(false);
                footer.add(validation, BorderLayout.CENTER);
                footer.add(buttons, BorderLayout.EAST);

                cancel.addActionListener(event -> dialog.dispose());
                submit.addActionListener(event -> {
                        CitizenRecord selectedCitizen = (CitizenRecord) citizen.getSelectedItem();
                        if (selectedCitizen == null) {
                                validation.setText("Select a citizen.");
                                return;
                        }
                        if (description.getText().isBlank()) {
                                validation.setText("Request details must not be blank.");
                                description.requestFocusInWindow();
                                return;
                        }
                        try {
                                data.createServiceRequest(selectedCitizen.recordId(),
                                                (String) service.getSelectedItem(), description.getText().trim(),
                                                (String) priority.getSelectedItem());
                                onChanged.run();
                                dialog.dispose();
                        } catch (IllegalArgumentException | SecurityException exception) {
                                validation.setText(exception.getMessage());
                        }
                });

                content.add(heading, BorderLayout.NORTH);
                content.add(body, BorderLayout.CENTER);
                content.add(footer, BorderLayout.SOUTH);
                dialog.setContentPane(content);
                dialog.setSize(610, 470);
                dialog.setLocationRelativeTo(parent);
                dialog.setVisible(true);
    }

        private static JPanel fieldGroup(String label, Component field) {
                JPanel group = new JPanel(new BorderLayout(0, 5));
                group.setOpaque(false);
                group.add(UiComponents.fieldLabel(label), BorderLayout.NORTH);
                group.add(field, BorderLayout.CENTER);
                return group;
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
