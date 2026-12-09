import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.format.DateTimeFormatter;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.TableModel;
import javax.swing.table.TableRowSorter;

public final class ap_ui {
    private static final String[] SERVICES = {
            "Birth record inquiry",
            "Certified copy request",
            "Record correction inquiry",
            "Marriage record inquiry",
            "General registry consultation",
            "Appointment assistance",
            "Document verification inquiry"
    };
    private static final LocalTime[] APPOINTMENT_TIMES = {
            LocalTime.of(9, 0),
            LocalTime.of(10, 0),
            LocalTime.of(11, 0),
            LocalTime.of(13, 0),
            LocalTime.of(14, 0)
    };
    private static final DateTimeFormatter SLOT_FORMATTER =
            DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.ENGLISH);

    private ap_ui() {}

    public static JPanel create(PortalData data, RbacService accessControl, Runnable onChanged) {
        List<Appointment> appointments = data.appointments();
        JPanel page = new JPanel(new BorderLayout(0, 14));
        page.setBackground(UiTheme.CANVAS);
        page.setBorder(BorderFactory.createEmptyBorder(18, 24, 18, 24));

        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setOpaque(false);
        JPanel heading = new JPanel(new GridLayout(0, 1, 0, 4));
        heading.setOpaque(false);
        JLabel title = new JLabel("Appointments");
        title.setFont(UiTheme.TITLE);
        title.setForeground(UiTheme.INK);
        JLabel subtitle = new JLabel("Schedule and manage citizen-service visits");
        subtitle.setFont(UiTheme.SMALL);
        subtitle.setForeground(UiTheme.MUTED);
        heading.add(title);
        heading.add(subtitle);
        header.add(heading, BorderLayout.WEST);
        if (accessControl.hasPermission(Permission.BOOK_APPOINTMENTS)) {
            JButton bookButton = UiComponents.creationButton("+  Book appointment");
            bookButton.addActionListener(event -> showBookingDialog(data, onChanged, accessControl));
            header.add(bookButton, BorderLayout.EAST);
        }
        page.add(header, BorderLayout.NORTH);

        long bookedCount = appointments.stream().filter(appointment -> !appointment.isCancelled()).count();
        long cancelledCount = appointments.size() - bookedCount;
        JPanel summary = new JPanel(new GridLayout(1, 3, 10, 0));
        summary.setOpaque(false);
        summary.add(metric(Long.toString(bookedCount), "Booked", UiTheme.TEAL));
        summary.add(metric(Long.toString(cancelledCount), "Cancelled", new Color(177, 91, 73)));
        summary.add(metric(Integer.toString(appointments.size()), "Total appointments", UiTheme.INK));

        Object[][] rows = appointments.stream()
                .map(appointment -> new Object[]{
                        appointment.reference(),
                appointment.applicantName(),
                appointment.requestReference().isBlank() ? "—" : appointment.requestReference(),
                        appointment.service(),
                        appointment.slot(),
                        appointment.status()
                })
                .toArray(Object[][]::new);
        JTable table = UiComponents.table(
            new String[]{"REFERENCE", "CITIZEN / APPLICANT", "REQUEST CODE", "SERVICE", "TIME SLOT", "STATUS"},
                rows);
        table.setRowHeight(38);
        table.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        table.setAutoCreateRowSorter(true);
        table.getColumnModel().getColumn(0).setPreferredWidth(105);
        table.getColumnModel().getColumn(1).setPreferredWidth(170);
        table.getColumnModel().getColumn(2).setPreferredWidth(130);
        table.getColumnModel().getColumn(3).setPreferredWidth(220);
        table.getColumnModel().getColumn(4).setPreferredWidth(165);
        table.getColumnModel().getColumn(5).setPreferredWidth(105);

        JTextField search = new JTextField(22);
        search.setFont(UiTheme.BODY);
        search.setPreferredSize(new Dimension(250, 36));
        search.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.LINE),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        search.setToolTipText("Search by appointment, citizen, request code, service, time, or status");
        JComboBox<String> statusFilter = new JComboBox<>(
            new String[]{"All Status", "BOOKED", "CANCELLED"});
        statusFilter.setFont(UiTheme.BODY);
        JLabel resultCount = new JLabel();
        resultCount.setFont(UiTheme.SMALL);
        resultCount.setForeground(UiTheme.MUTED);

        TableRowSorter<TableModel> sorter = new TableRowSorter<>(table.getModel());
        table.setRowSorter(sorter);
        Runnable applyFilters = () -> {
            List<RowFilter<Object, Object>> filters = new ArrayList<>();
            String query = search.getText().trim();
            if (!query.isEmpty()) {
                filters.add(RowFilter.regexFilter("(?i)" + Pattern.quote(query)));
            }
            String selectedStatus = (String) statusFilter.getSelectedItem();
            if (selectedStatus != null && !selectedStatus.equals("All Status")) {
                filters.add(RowFilter.regexFilter("^" + Pattern.quote(selectedStatus) + "$", 5));
            }
            sorter.setRowFilter(filters.isEmpty() ? null : RowFilter.andFilter(filters));
            resultCount.setText("Showing " + table.getRowCount() + " of " + appointments.size());
        };
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) { applyFilters.run(); }
            @Override
            public void removeUpdate(DocumentEvent event) { applyFilters.run(); }
            @Override
            public void changedUpdate(DocumentEvent event) { applyFilters.run(); }
        });
        statusFilter.addActionListener(event -> applyFilters.run());
        applyFilters.run();

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        toolbar.setOpaque(false);
        JLabel searchLabel = UiComponents.fieldLabel("Search");
        toolbar.add(searchLabel);
        toolbar.add(search);
        toolbar.add(UiComponents.fieldLabel("Status"));
        toolbar.add(statusFilter);
        toolbar.add(resultCount);

        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createLineBorder(UiTheme.LINE));
        tableScroll.getViewport().setBackground(UiTheme.WHITE);
        JPanel tablePanel = new JPanel(new BorderLayout(0, 8));
        tablePanel.setOpaque(false);
        tablePanel.add(toolbar, BorderLayout.NORTH);
        tablePanel.add(tableScroll, BorderLayout.CENTER);

        page.add(tablePanel, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        boolean canCancel = accessControl.hasPermission(Permission.CANCEL_APPOINTMENTS);
        boolean canEdit = accessControl.hasPermission(Permission.UPDATE_APPOINTMENTS);
        boolean canDelete = accessControl.hasPermission(Permission.DELETE_APPOINTMENTS);
        if (canCancel || canEdit || canDelete) {
            JLabel selectionHint = new JLabel("Select appointments; use Shift to select a range");
            selectionHint.setFont(UiTheme.SMALL);
            selectionHint.setForeground(UiTheme.MUTED);
            JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            actions.setOpaque(false);
            JButton cancelButton = UiComponents.secondaryButton("Cancel selected");
            cancelButton.setEnabled(false);
            JButton editButton = UiComponents.secondaryButton("Edit selected");
            editButton.setEnabled(false);
            JButton deleteButton = UiComponents.secondaryButton("Delete selected");
            deleteButton.setEnabled(false);
            table.getSelectionModel().addListSelectionListener(event -> {
                if (event.getValueIsAdjusting()) {
                    return;
                }
                int selectedCount = table.getSelectedRowCount();
                selectionHint.setText(selectedCount == 0
                        ? "Select appointments; use Shift to select a range"
                        : selectedCount + " selected");
                cancelButton.setEnabled(hasBookedSelection(table, appointments));
                editButton.setEnabled(selectedCount == 1 && hasBookedSelection(table, appointments));
                deleteButton.setEnabled(selectedCount > 0);
            });
            cancelButton.addActionListener(event ->
                    cancelSelectedAppointments(table, page, data, onChanged));
                editButton.addActionListener(event ->
                    editSelectedAppointment(table, page, data, onChanged));
                deleteButton.addActionListener(event ->
                    deleteSelectedAppointments(table, page, data, onChanged));
                if (canCancel) actions.add(cancelButton);
                if (canEdit) actions.add(editButton);
                if (canDelete) actions.add(deleteButton);
            footer.add(selectionHint, BorderLayout.WEST);
                footer.add(actions, BorderLayout.EAST);
        }
        JPanel bottom = new JPanel(new BorderLayout(0, 10));
        bottom.setOpaque(false);
        if (footer.getComponentCount() > 0) {
            bottom.add(footer, BorderLayout.NORTH);
        }
        bottom.add(summary, BorderLayout.SOUTH);
        page.add(bottom, BorderLayout.SOUTH);
        return page;
    }

    private static JPanel metric(String value, String label, Color valueColor) {
        JPanel panel = new JPanel(new BorderLayout(0, 4));
        panel.setBackground(UiTheme.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.LINE),
                BorderFactory.createEmptyBorder(9, 12, 9, 12)));
        JLabel number = new JLabel(value);
        number.setFont(new Font("Segoe UI", Font.BOLD, 20));
        number.setForeground(valueColor);
        JLabel description = new JLabel(label);
        description.setFont(UiTheme.SMALL);
        description.setForeground(UiTheme.MUTED);
        panel.add(number, BorderLayout.CENTER);
        panel.add(description, BorderLayout.SOUTH);
        return panel;
    }

    private static boolean hasBookedSelection(JTable table, List<Appointment> appointments) {
        for (int selectedViewRow : table.getSelectedRows()) {
            int modelRow = table.convertRowIndexToModel(selectedViewRow);
            if (modelRow < appointments.size() && !appointments.get(modelRow).isCancelled()) {
                return true;
            }
        }
        return false;
    }

    private static void cancelSelectedAppointments(JTable table, JPanel page,
            PortalData data, Runnable onChanged) {
        List<Integer> selectedModelRows = new ArrayList<>();
        for (int selectedViewRow : table.getSelectedRows()) {
            selectedModelRows.add(table.convertRowIndexToModel(selectedViewRow));
        }
        if (selectedModelRows.isEmpty()) {
            JOptionPane.showMessageDialog(
                    page,
                    "Select at least one booked appointment first.",
                    "No appointment selected",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        List<Appointment> appointments = data.appointments();
        List<Appointment> toCancel = new ArrayList<>();
        for (int modelRow : selectedModelRows) {
            if (modelRow < appointments.size() && !appointments.get(modelRow).isCancelled()) {
                toCancel.add(appointments.get(modelRow));
            }
        }
        if (toCancel.isEmpty()) {
            JOptionPane.showMessageDialog(
                    page,
                    "Select at least one booked appointment first.",
                    "No booked appointment selected",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        for (Appointment appointment : toCancel) {
            data.cancelAppointment(appointment);
        }
        if (!toCancel.isEmpty()) {
            onChanged.run();
        }
    }

    private static void editSelectedAppointment(JTable table, JPanel page,
            PortalData data, Runnable onChanged) {
        if (table.getSelectedRowCount() != 1) {
            return;
        }
        int modelRow = table.convertRowIndexToModel(table.getSelectedRow());
        List<Appointment> appointments = data.appointments();
        if (modelRow < 0 || modelRow >= appointments.size()) {
            return;
        }
        Appointment appointment = appointments.get(modelRow);
        JComboBox<String> service = new JComboBox<>(SERVICES);
        service.setSelectedItem(appointment.service());
        List<String> available = availableSlots(data);
        appointments.stream()
                .filter(existing -> existing != appointment && !existing.isCancelled())
                .map(Appointment::slot)
                .forEach(available::remove);
        available.add(0, appointment.slot());
        JComboBox<String> slot = new JComboBox<>(available.toArray(String[]::new));
        slot.setSelectedItem(appointment.slot());

        JPanel form = new JPanel(new GridLayout(0, 2, 10, 12));
        form.add(UiComponents.fieldLabel("Citizen / applicant"));
        form.add(new JLabel(appointment.applicantName()));
        form.add(UiComponents.fieldLabel("Service"));
        form.add(service);
        form.add(UiComponents.fieldLabel("Appointment slot"));
        form.add(slot);
        int result = JOptionPane.showConfirmDialog(page, form, "Edit appointment",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }
        runAppointmentAction(page, () -> data.updateAppointment(appointment,
                (String) service.getSelectedItem(), (String) slot.getSelectedItem()), onChanged);
    }

    private static void deleteSelectedAppointments(JTable table, JPanel page,
            PortalData data, Runnable onChanged) {
        List<Appointment> toDelete = selectedAppointments(table, data);
        if (toDelete.isEmpty()) {
            return;
        }
        int result = JOptionPane.showConfirmDialog(page,
                "Permanently delete " + toDelete.size() + " selected appointment(s)?",
                "Confirm appointment deletion", JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (result != JOptionPane.YES_OPTION) {
            return;
        }
        runAppointmentAction(page, () -> toDelete.forEach(data::deleteAppointment), onChanged);
    }

    private static List<Appointment> selectedAppointments(JTable table, PortalData data) {
        List<Appointment> appointments = data.appointments();
        List<Appointment> selected = new ArrayList<>();
        for (int viewRow : table.getSelectedRows()) {
            int modelRow = table.convertRowIndexToModel(viewRow);
            if (modelRow >= 0 && modelRow < appointments.size()) {
                selected.add(appointments.get(modelRow));
            }
        }
        return selected;
    }

    private static void runAppointmentAction(JPanel page, Runnable action, Runnable onChanged) {
        try {
            action.run();
            onChanged.run();
        } catch (IllegalArgumentException | SecurityException exception) {
            JOptionPane.showMessageDialog(page, exception.getMessage(),
                    "Appointment not saved", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static void showBookingDialog(PortalData data, Runnable onChanged, RbacService accessControl) {
        showBookingDialog(data, onChanged, accessControl, null);
        }

        public static void scheduleForRequest(PortalData data, Runnable onChanged,
            RbacService accessControl, PublicServiceRequest request) {
        accessControl.requirePermission(Permission.BOOK_APPOINTMENTS);
        showBookingDialog(data, onChanged, accessControl, request);
        }

        public static void scheduleForServiceRequest(PortalData data, Runnable onChanged,
            RbacService accessControl, ServiceRequest request, String applicantName) {
        accessControl.requirePermission(Permission.BOOK_APPOINTMENTS);
        showLinkedBookingDialog(data, onChanged, accessControl, applicantName,
            request.ticket(), serviceForServiceRequest(request.service()));
        }

        private static void showBookingDialog(PortalData data, Runnable onChanged,
            RbacService accessControl, PublicServiceRequest request) {
        if (request == null) {
            showLinkedBookingDialog(data, onChanged, accessControl, null, null, null);
            return;
        }
        showLinkedBookingDialog(data, onChanged, accessControl, request.applicantName(),
                request.reference(), serviceForRequest(request));
        }

        private static void showLinkedBookingDialog(PortalData data, Runnable onChanged,
                RbacService accessControl, String applicantName, String requestReference,
                String requestedService) {
        accessControl.requirePermission(Permission.BOOK_APPOINTMENTS);
        boolean linkedRequest = requestReference != null;
        JComboBox<String> citizen = !linkedRequest
            ? new JComboBox<>(data.citizenRecords().stream()
                .map(record -> record.recordId() + " — " + record.fullName())
                .toArray(String[]::new))
            : null;
        JComboBox<String> service = new JComboBox<>(SERVICES);
        if (requestedService != null) {
            service.setSelectedItem(requestedService);
        }

        List<String> available = availableSlots(data);
        data.appointments().stream()
                .filter(appointment -> !appointment.isCancelled())
                .map(Appointment::slot)
                .forEach(available::remove);
        if (available.isEmpty()) {
            JOptionPane.showMessageDialog(
                    null,
                    "There are no appointment slots available.",
                    "No available appointments",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        JComboBox<String> slot = new JComboBox<>(available.toArray(String[]::new));

        JPanel form = new JPanel(new GridLayout(0, 2, 10, 12));
        if (!linkedRequest) {
            form.add(UiComponents.fieldLabel("Citizen"));
            form.add(citizen);
        } else {
            form.add(UiComponents.fieldLabel("Applicant"));
            form.add(new JLabel(applicantName));
            form.add(UiComponents.fieldLabel("Request reference"));
            form.add(new JLabel(requestReference));
        }
        form.add(UiComponents.fieldLabel("Service"));
        form.add(service);
        form.add(UiComponents.fieldLabel("Available slot"));
        form.add(slot);
        form.add(new JLabel(" "));
        int result = JOptionPane.showConfirmDialog(
                null,
                form,
                "Book appointment",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        if (!linkedRequest) {
            String selectedCitizen = (String) citizen.getSelectedItem();
            if (selectedCitizen == null) {
                JOptionPane.showMessageDialog(
                        null,
                        "No Civil Registry citizens are available. Add a registry record first.",
                        "No citizen available",
                        JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            String citizenId = selectedCitizen.substring(0, selectedCitizen.indexOf(" — "));
            data.bookAppointment(
                    citizenId,
                    (String) service.getSelectedItem(),
                    (String) slot.getSelectedItem());
        } else {
            data.bookAppointmentForRequest(requestReference, applicantName,
                    (String) service.getSelectedItem(), (String) slot.getSelectedItem());
        }
        onChanged.run();
    }

    private static String serviceForRequest(PublicServiceRequest request) {
        return switch (request.type()) {
            case BIRTH_CERTIFICATE, MARRIAGE_CERTIFICATE, DEATH_CERTIFICATE -> "Certified copy request";
            case HEARING -> "Appointment assistance";
            case RECORD_CHANGE -> "Record correction inquiry";
        };
    }

    private static String serviceForServiceRequest(String service) {
        return switch (service) {
            case "General registry question" -> "General registry consultation";
            default -> service;
        };
    }

    private static List<String> availableSlots(PortalData data) {
        List<String> slots = new ArrayList<>();
        for (int day = 1; day <= 30; day++) {
            LocalDate date = LocalDate.now().plusDays(day);
            for (LocalTime time : APPOINTMENT_TIMES) {
                slots.add(date.atTime(time).format(SLOT_FORMATTER));
            }
        }
        return slots;
    }
}
